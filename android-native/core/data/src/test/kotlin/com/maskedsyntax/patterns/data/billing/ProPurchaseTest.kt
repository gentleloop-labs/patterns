package com.maskedsyntax.patterns.data.billing

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
