package com.maskedsyntax.patterns.data.billing

import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** The one-time Pro product on Google Play (`ProService.productIdPro`). */
@OptIn(ExperimentalEncodingApi::class)
object ProPurchase {
    /**
     * The app's Google Play licensing key (Play Console › Monetize with Play › Monetization
     * setup › Licensing). A public key: it can only check Google's signature, not make one.
     */
    const val LICENSE_KEY =
        "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAtTdj1L3Atb3lruSMoySUyaF4J1F9kJ5U0QZW3mszJBjG" +
            "WAM/hBMsrMtBheaLZ6st9GC/RlNwZaM8r5KpIVfaS+i705nREqyaWjEWZWnLnJKA9P5FeJydo9oKObO1p4MC" +
            "SexyiyPvutEzEU0xsDnmyeKtPB2kBM4wCNKk9yv5eBSkeX8g+NyXs346NRZ9F9cb5NI4nRbH4MAB+Ak6Kf4o" +
            "vHTXoVfT1UApV4Gtacf7Q4Xpy8ZBXHdHn8B+eR8BLNFhjNbz91VBfTXo2tSgDt0acsTA9M0497RSgMVdoflj" +
            "4D69peHdHoLFLsBv1M0yM0eHQfC4M0XryNRXxyXZDNEpAQIDAQAB"

    /**
     * Whether Google signed this purchase: [json] is the purchase's original JSON and
     * [signature] Play's base64 SHA1withRSA signature of it. Tools that fake Play's answer on
     * a rooted phone can't produce this signature. Anything malformed counts as unsigned.
     */
    fun isSignedByPlay(json: String, signature: String, key: String = LICENSE_KEY): Boolean {
        if (json.isEmpty() || signature.isEmpty()) return false
        return runCatching {
            val publicKey = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.decode(key)))
            Signature.getInstance("SHA1withRSA").run {
                initVerify(publicKey)
                update(json.toByteArray(Charsets.UTF_8))
                verify(Base64.decode(signature))
            }
        }.getOrDefault(false)
    }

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
