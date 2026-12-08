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
}
