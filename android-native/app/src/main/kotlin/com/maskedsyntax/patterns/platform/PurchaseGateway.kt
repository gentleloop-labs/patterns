package com.maskedsyntax.patterns.platform

/** The outcome of a purchase or restore attempt. */
enum class PurchaseOutcome { Purchased, Restored, Pending, Canceled, NotFound, Failed }

/**
 * The one-time Pro purchase, as the onboarding paywall sees it. Phase 4 provides the Play
 * Billing implementation. Until then [Unavailable] reports no store, and onboarding skips its
 * Pro step instead of showing a paywall that can't work.
 */
interface PurchaseGateway {
    /** Whether a store is connected and the Pro product can be bought. */
    val isAvailable: Boolean

    /** The localized price from the store, or null while loading or unavailable. */
    suspend fun price(): String?

    suspend fun purchase(): PurchaseOutcome

    suspend fun restore(): PurchaseOutcome

    object Unavailable : PurchaseGateway {
        override val isAvailable = false
        override suspend fun price(): String? = null
        override suspend fun purchase() = PurchaseOutcome.Failed
        override suspend fun restore() = PurchaseOutcome.NotFound
    }
}
