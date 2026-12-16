package com.maskedsyntax.patterns.platform

import android.app.Activity
import android.app.Application
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.maskedsyntax.patterns.data.billing.ProPurchase
import com.maskedsyntax.patterns.data.prefs.AppPreferences
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Duration
import java.time.Instant
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

/**
 * `ProService` on Google Play Billing: one non-consumable, [ProPurchase.PRODUCT_ID]. An
 * accepted purchase sets `proUnlocked` first and is then acknowledged. The flag is the offline
 * cache: it is never cleared because the store is unreachable or answers with an error, but a
 * successful check that finds no Pro purchase (refunded or revoked) turns it off. Unlike
 * Flutter's `ProService`, which only ever turned it on. `backend/play-rtdn` stays the backup
 * acknowledger.
 */
class PlayBillingGateway(
    private val app: Application,
    private val preferences: AppPreferences,
    private val scope: CoroutineScope,
    /** Pro was turned on (true) or off after a refund (false). */
    private val onChanged: (Boolean) -> Unit,
) : PurchaseGateway, PurchasesUpdatedListener {
    private val client = BillingClient.newBuilder(app)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()
    private val connecting = Mutex()
    @Volatile private var product: ProductDetails? = null
    @Volatile private var waiting: CompletableDeferred<PurchaseOutcome>? = null
    @Volatile private var lastReconcile: Instant? = null
    /**
     * Counts unlocks, so a check that started before an unlock can't undo it. A counter, not a
     * clock: the earlier `Long.MIN_VALUE - System.nanoTime()` overflowed to a positive number,
     * so every check looked older than an unlock and a refund never turned Pro off.
     */
    private val unlocks = AtomicLong()

    override val isAvailable: Boolean by lazy {
        runCatching { app.packageManager.getPackageInfo(PLAY_STORE, 0); true }.getOrDefault(false)
    }

    /** Waits at most [CONNECT_TIMEOUT] for Play, so a store that never answers can't hold things up. */
    private suspend fun connect(): Boolean = connecting.withLock {
        if (client.isReady) return true
        withTimeoutOrNull(CONNECT_TIMEOUT) { startConnection() } ?: false
    }

    private suspend fun startConnection(): Boolean =
        suspendCancellableCoroutine { continuation ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (continuation.isActive) continuation.resume(result.responseCode == BillingResponseCode.OK)
                }
                override fun onBillingServiceDisconnected() {
                    if (continuation.isActive) continuation.resume(false)
                }
            })
        }

    private suspend fun queryProduct(): Pair<BillingResult, ProductDetails?> = suspendCancellableCoroutine { continuation ->
        val params = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(ProPurchase.PRODUCT_ID)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build(),
            ),
        ).build()
        client.queryProductDetailsAsync(params) { result, details ->
            if (continuation.isActive) continuation.resume(result to details.productDetailsList.firstOrNull())
        }
    }

    /** Three tries, as the Flutter paywall's `_fetchProductWithRetry`. */
    override suspend fun lookUpPrice(): PriceLookup {
        if (!isAvailable || !connect()) return PriceLookup.StoreUnavailable
        var failed = false
        for (attempt in 1..3) {
            val (result, details) = runCatching { queryProduct() }.getOrDefault(BillingResult() to null)
            val price = details?.oneTimePurchaseOfferDetails?.formattedPrice
            if (details != null && price != null) {
                product = details
                return PriceLookup.Found(price)
            }
            // Play can't sell here (no billing on this device or account, or no connection to
            // the Play service): Flutter's "unavailable", without more tries.
            if (result.responseCode in UNAVAILABLE_CODES) return PriceLookup.StoreUnavailable
            failed = result.responseCode != BillingResponseCode.OK
            if (attempt < 3) delay(400L * attempt)
        }
        return if (failed) PriceLookup.Failed else PriceLookup.ProductUnavailable
    }

    override suspend fun purchase(activity: Activity): PurchaseOutcome {
        if (!connect()) return PurchaseOutcome.Failed
        val details = product ?: (lookUpPrice() as? PriceLookup.Found)?.let { product } ?: return PurchaseOutcome.Failed
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
        details.oneTimePurchaseOfferDetails?.offerToken?.let(productParams::setOfferToken)
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(productParams.build())).build()
        val outcome = CompletableDeferred<PurchaseOutcome>()
        waiting = outcome
        val launched = withContext(Dispatchers.Main) { client.launchBillingFlow(activity, params) }
        return when (launched.responseCode) {
            BillingResponseCode.OK -> outcome.await()
            else -> {
                waiting = null
                outcomeFor(launched.responseCode)
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        scope.launch {
            val outcome = if (result.responseCode == BillingResponseCode.OK) {
                handle(purchases.orEmpty(), restored = false) ?: PurchaseOutcome.Failed
            } else {
                outcomeFor(result.responseCode)
            }
            waiting?.complete(outcome)
            waiting = null
        }
    }

    private suspend fun outcomeFor(code: Int): PurchaseOutcome = when (code) {
        BillingResponseCode.USER_CANCELED -> PurchaseOutcome.Canceled
        // Already bought on this account: unlock it from the store's record.
        BillingResponseCode.ITEM_ALREADY_OWNED -> restore().let { if (it == PurchaseOutcome.NotFound) PurchaseOutcome.Failed else it }
        else -> PurchaseOutcome.Failed
    }

    override suspend fun restore(): PurchaseOutcome {
        if (!isAvailable || !connect()) return PurchaseOutcome.Failed
        val unlocksBefore = unlocks.get()
        val (result, purchases) = suspendCancellableCoroutine { continuation ->
            val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
            client.queryPurchasesAsync(params) { result, list -> if (continuation.isActive) continuation.resume(result to list) }
        }
        if (result.responseCode != BillingResponseCode.OK) return PurchaseOutcome.Failed
        lastReconcile = Instant.now()
        val outcome = handle(purchases, restored = true)
        // Play answered: this is the account's full list. No accepted Pro purchase in it, and
        // none pending, means it was refunded or revoked.
        val revoke = ProPurchase.shouldRevoke(
            unlocked = preferences.proUnlocked,
            owned = outcome == PurchaseOutcome.Restored,
            pending = outcome == PurchaseOutcome.Pending,
            unlockedSinceQuery = unlocks.get() != unlocksBefore,
        )
        if (revoke) {
            preferences.proUnlocked = false
            onChanged(false)
        }
        return outcome ?: PurchaseOutcome.NotFound
    }

    override suspend fun reconcile(force: Boolean) {
        val last = lastReconcile
        if (!force && last != null && Duration.between(last, Instant.now()) < RECONCILE_INTERVAL) return
        lastReconcile = Instant.now()
        runCatching { restore() }
    }

    /** The Pro purchases among [purchases], or null when there are none. */
    private suspend fun handle(purchases: List<Purchase>, restored: Boolean): PurchaseOutcome? {
        var outcome: PurchaseOutcome? = null
        for (purchase in purchases) {
            if (ProPurchase.PRODUCT_ID !in purchase.products) continue
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PENDING -> if (outcome == null) outcome = PurchaseOutcome.Pending
                Purchase.PurchaseState.PURCHASED -> {
                    // Google's signature as well: a faked Play answer can't make one. An unsigned
                    // purchase is never unlocked or acknowledged, and counts as not owned.
                    val acceptable = ProPurchase.isAcceptable(purchase.packageName, purchase.products, purchased = true, token = purchase.purchaseToken) &&
                        ProPurchase.isSignedByPlay(purchase.originalJson, purchase.signature)
                    if (!acceptable) {
                        if (outcome == null) outcome = PurchaseOutcome.Failed
                        continue
                    }
                    unlocks.incrementAndGet()
                    preferences.proUnlocked = true
                    onChanged(true)
                    if (!purchase.isAcknowledged) acknowledge(purchase.purchaseToken)
                    outcome = if (restored) PurchaseOutcome.Restored else PurchaseOutcome.Purchased
                }
            }
        }
        return outcome
    }

    /** Best effort; Pro stays unlocked, and the next check or `play-rtdn` acknowledges it. */
    private suspend fun acknowledge(token: String) {
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()
        suspendCancellableCoroutine { continuation ->
            client.acknowledgePurchase(params) { if (continuation.isActive) continuation.resume(Unit) }
        }
    }

    private companion object {
        const val PLAY_STORE = "com.android.vending"
        val RECONCILE_INTERVAL: Duration = Duration.ofMinutes(15)
        const val CONNECT_TIMEOUT = 10_000L
        val UNAVAILABLE_CODES = setOf(
            BillingResponseCode.BILLING_UNAVAILABLE,
            BillingResponseCode.SERVICE_DISCONNECTED,
            BillingResponseCode.SERVICE_UNAVAILABLE,
        )
    }
}
