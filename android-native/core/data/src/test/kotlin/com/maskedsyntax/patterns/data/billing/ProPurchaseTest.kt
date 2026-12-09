package com.maskedsyntax.patterns.data.billing

import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.RSAPublicKey
import java.security.spec.X509EncodedKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalEncodingApi::class)
class ProPurchaseTest {
    private val pro = listOf(ProPurchase.PRODUCT_ID)

    @Test fun aPurchasedProFromThisAppIsAccepted() {
        assertTrue(ProPurchase.isAcceptable(ProPurchase.PACKAGE_NAME, pro, purchased = true, token = "t"))
    }

    @Test fun otherAppsProductsPendingAndTokenlessPurchasesAreRefused() {
        assertFalse(ProPurchase.isAcceptable("com.other.app", pro, purchased = true, token = "t"))
        assertFalse(ProPurchase.isAcceptable(ProPurchase.PACKAGE_NAME, listOf("tip"), purchased = true, token = "t"))
        assertFalse(ProPurchase.isAcceptable(ProPurchase.PACKAGE_NAME, pro, purchased = false, token = "t"))
        assertFalse(ProPurchase.isAcceptable(ProPurchase.PACKAGE_NAME, pro, purchased = true, token = " "))
    }

    @Test fun aRefundedPurchaseTurnsProOff() {
        assertTrue(ProPurchase.shouldRevoke(unlocked = true, owned = false, pending = false, unlockedSinceQuery = false))
    }

    @Test fun proStaysWhileOwnedPendingOrJustBought() {
        assertFalse(ProPurchase.shouldRevoke(unlocked = true, owned = true, pending = false, unlockedSinceQuery = false))
        assertFalse(ProPurchase.shouldRevoke(unlocked = true, owned = false, pending = true, unlockedSinceQuery = false))
        assertFalse(ProPurchase.shouldRevoke(unlocked = true, owned = false, pending = false, unlockedSinceQuery = true))
    }

    @Test fun nothingToTurnOffWhenProIsOff() {
        assertFalse(ProPurchase.shouldRevoke(unlocked = false, owned = false, pending = false, unlockedSinceQuery = false))
    }

    private val keys = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    private val publicKey = Base64.encode(keys.public.encoded)
    private val json = """{"orderId":"GPA.1","packageName":"com.maskedsyntax.patterns","productId":"com.maskedsyntax.patterns.pro","purchaseState":0}"""
    private fun sign(data: String): String = Base64.encode(
        Signature.getInstance("SHA1withRSA").run {
            initSign(keys.private)
            update(data.toByteArray(Charsets.UTF_8))
            sign()
        },
    )

    @Test fun aPurchaseSignedWithTheKeyIsAccepted() {
        assertTrue(ProPurchase.isSignedByPlay(json, sign(json), publicKey))
    }

    @Test fun editedUnsignedOrGarbledPurchasesAreRefused() {
        val signature = sign(json)
        assertFalse(ProPurchase.isSignedByPlay(json.replace("GPA.1", "GPA.2"), signature, publicKey))
        assertFalse(ProPurchase.isSignedByPlay(json, "", publicKey))
        assertFalse(ProPurchase.isSignedByPlay("", signature, publicKey))
        assertFalse(ProPurchase.isSignedByPlay(json, "not base64!", publicKey))
        assertFalse(ProPurchase.isSignedByPlay(json, sign("{}"), publicKey))
    }

    @Test fun theAppsLicenseKeyIsA2048BitRsaKey() {
        val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.decode(ProPurchase.LICENSE_KEY)))
        assertEquals(2048, (key as RSAPublicKey).modulus.bitLength())
        // A purchase signed by some other key fails against the real one.
        assertFalse(ProPurchase.isSignedByPlay(json, sign(json)))
    }
}
