package com.maskedsyntax.patterns.platform

import android.app.Activity

/** The outcome of a purchase or restore attempt. */
enum class PurchaseOutcome { Purchased, Restored, Pending, Canceled, NotFound, Failed }

/** What looking up the Pro price found; the three failures carry Flutter's three messages. */
sealed interface PriceLookup {
    data class Found(val price: String) : PriceLookup
    data object StoreUnavailable : PriceLookup
    data object ProductUnavailable : PriceLookup
    data object Failed : PriceLookup
}

/** The one-time Pro purchase. [PlayBillingGateway] is the real one. */
interface PurchaseGateway {
    /** Whether a store exists on this device; onboarding skips its Pro step without one. */
    val isAvailable: Boolean

    suspend fun lookUpPrice(): PriceLookup

    /** The localized price from the store, or null when it can't be loaded. */
    suspend fun price(): String? = (lookUpPrice() as? PriceLookup.Found)?.price

    suspend fun purchase(activity: Activity): PurchaseOutcome

    suspend fun restore(): PurchaseOutcome

    /**
     * Checks the store for an owned Pro, on launch and when the app returns (a redeemed code
     * or a pending purchase that completed). Never locks Pro because the store is unreachable.
     */
    suspend fun reconcile(force: Boolean = false) {}

    object Unavailable : PurchaseGateway {
        override val isAvailable = false
        override suspend fun lookUpPrice() = PriceLookup.StoreUnavailable
        override suspend fun purchase(activity: Activity) = PurchaseOutcome.Failed
        override suspend fun restore() = PurchaseOutcome.NotFound
    }
}
