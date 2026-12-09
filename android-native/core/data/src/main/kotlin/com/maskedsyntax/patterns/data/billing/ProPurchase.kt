package com.maskedsyntax.patterns.data.billing

/** The one-time Pro product on Google Play (`ProService.productIdPro`). */
object ProPurchase {
    const val PRODUCT_ID = "com.maskedsyntax.patterns.pro"
    const val PACKAGE_NAME = "com.maskedsyntax.patterns"

    /**
     * Flutter's `isAcceptablePurchase` for Google Play: the purchase names this app's package
     * and the Pro product, is in the purchased state and has a token. It is not signature
     * verification, which needs a server. A purchase that fails this is never acknowledged,
     * so Play refunds it automatically if nothing else does within 3 days.
     */
    fun isAcceptable(packageName: String, products: List<String>, purchased: Boolean, token: String): Boolean =
        packageName == PACKAGE_NAME && PRODUCT_ID in products && purchased && token.isNotBlank()

    /**
     * Whether a full, successful purchase query should turn Pro off. It does only when Pro is
     * on, the account holds no accepted Pro purchase and none is pending (Play removes a
     * refunded or revoked purchase from the account), and no purchase was unlocked after the
     * query started. A query that failed or never reached Play never gets here: Pro is the
     * offline cache and stays as it is.
     */
    fun shouldRevoke(unlocked: Boolean, owned: Boolean, pending: Boolean, unlockedSinceQuery: Boolean): Boolean =
        unlocked && !owned && !pending && !unlockedSinceQuery
}
