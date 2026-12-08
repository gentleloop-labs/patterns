package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.analytics.Telemetry.Companion.slug
import com.maskedsyntax.patterns.data.prefs.MeaningfulAction

/** Where a Pro screen was opened from (`lib/services/pro_entry_point.dart`). */
enum class ProEntryPoint(val wireName: String, val context: UsageContext) {
    Settings("settings", UsageContext.Settings),
    TodayNextStep("today_next_step", UsageContext.TodayNextStep),
    RecoveryMetrics("recovery_metrics", UsageContext.RecoveryMetrics),
    ExposureHierarchy("exposure_hierarchy", UsageContext.ExposureHierarchy),
    ExposureMaterials("exposure_materials", UsageContext.ExposureMaterials),
    StructuredPrograms("structured_programs", UsageContext.StructuredPrograms),
    ActionPlanner("action_planner", UsageContext.ActionPlanner),
    ImplementationIntentions("implementation_intentions", UsageContext.ImplementationIntentions),
    UrgeSurfing("urge_surfing", UsageContext.UrgeSurfing),
    ResponsePrevention("response_prevention", UsageContext.ResponsePrevention),
    UncertaintyTraining("uncertainty_training", UsageContext.UncertaintyTraining),
    BehavioralExperiments("behavioral_experiments", UsageContext.BehavioralExperiments),
    ReflectionJournal("reflection_journal", UsageContext.ReflectionJournal),
    /** The paywall step of the conversational onboarding. */
    Onboarding("onboarding", UsageContext.Onboarding),
    ;

    companion object {
        /** The entry point for [wire], or Settings for an unknown one (a restored older route). */
        fun fromWire(wire: String): ProEntryPoint = entries.firstOrNull { it.wireName == wire } ?: Settings
    }
}

/**
 * Product events, a port of `lib/services/app_events.dart`: each one goes to the local
 * [Telemetry] log and, where Flutter does, to consent-gated [UsageAnalytics].
 */
class AppEvents(private val telemetry: Telemetry, private val usage: UsageAnalytics?) {

    fun logFirstOpen() { telemetry.logOnce("first_open"); track(UsageEvent.AppOpened) }
    fun logOnboardingStarted() { telemetry.logOnce("onboarding_started"); track(UsageEvent.OnboardingStarted) }
    fun logOnboardingCompleted(path: String) {
        telemetry.logOnce("onboarding_completed", mapOf("path" to slug(path)))
        track(UsageEvent.OnboardingCompleted)
    }
    // Conversational onboarding: local counters always, remote events only with consent, which
    // comes at step 9, so earlier steps stay on the device.
    fun logOnboardingStepViewed(step: Int) {
        telemetry.log("onboarding.step_viewed", mapOf("step" to step))
        track(UsageEvent.OnboardingStepViewed, UsageContext.step(step))
    }
    fun logOnboardingStepCompleted(step: Int) {
        telemetry.log("onboarding.step_completed", mapOf("step" to step))
        track(UsageEvent.OnboardingStepCompleted, UsageContext.step(step))
    }
    fun logOnboardingSkipped(step: Int) { telemetry.log("onboarding.skipped", mapOf("step" to step)); track(UsageEvent.OnboardingSkipped) }
    fun logOnboardingImmediateAccess() { telemetry.log("onboarding.immediate_access"); track(UsageEvent.OnboardingImmediateAccess) }
    fun logOnboardingResumed(step: Int) {
        telemetry.log("onboarding.resumed", mapOf("step" to step))
        track(UsageEvent.OnboardingResumed, UsageContext.step(step))
    }
    fun logFirstToolLaunched() { telemetry.logOnce("first_tool_launched"); track(UsageEvent.FirstToolLaunched) }

    /**
     * Consent given on the privacy step. Only what happens from here on is sent: the consent
     * itself (in onboarding) and, if the questions were skipped, that one fact. No history.
     */
    fun logOnboardingConsentGranted(skippedPersonalisation: Boolean) {
        track(UsageEvent.AnalyticsConsentGranted, UsageContext.Onboarding)
        if (skippedPersonalisation) track(UsageEvent.OnboardingSkipped)
    }

    fun logFirstJournalEntryCreated() {
        telemetry.logOnce("first_journal_entry_created")
        track(UsageEvent.JournalEntryCreated)
        firstMeaningfulAction("journal")
    }
    fun logFirstCompulsionDelayStarted() { telemetry.logOnce("first_compulsion_delay_started"); track(UsageEvent.CompulsionDelayStarted) }
    fun logFirstCompulsionDelayCompleted(ranToCompletion: Boolean) {
        telemetry.logOnce("first_compulsion_delay_completed", mapOf("completed" to ranToCompletion))
        if (ranToCompletion) track(UsageEvent.CompulsionDelayCompleted)
        firstMeaningfulAction("compulsion_delay")
    }
    fun logFirstExposureCreated(stepCount: Int) {
        telemetry.logOnce("first_exposure_created", mapOf("steps" to stepCount.coerceIn(0, 60)))
    }
    fun logFirstExposureCompleted(ranToCompletion: Boolean) {
        telemetry.logOnce("first_exposure_completed", mapOf("completed" to ranToCompletion))
        if (ranToCompletion) track(UsageEvent.ErpSessionCompleted)
        firstMeaningfulAction("exposure")
    }
    fun logJournalOpened() = track(UsageEvent.JournalOpened)
    fun logErpOpened() = track(UsageEvent.ErpOpened)
    fun logErpSessionStarted() = track(UsageEvent.ErpSessionStarted)
    fun logInsightsOpened() = track(UsageEvent.InsightsOpened)
    fun logFirstSelfCheckCompleted() = firstMeaningfulAction("self_check")
    fun logProFeatureTapped(source: ProEntryPoint) = track(UsageEvent.ProFeatureTapped, source.context)
    fun logSupporterScreenViewed(source: ProEntryPoint) {
        telemetry.log("supporter_screen_viewed", mapOf("source" to source.wireName))
        track(UsageEvent.PaywallViewed, source.context)
    }
    fun logSupporterPurchaseStarted(source: ProEntryPoint) {
        telemetry.log("supporter_purchase_started")
        track(UsageEvent.PurchaseStarted, source.context)
    }
    fun logSupporterPurchaseCompleted(restored: Boolean, source: ProEntryPoint) {
        telemetry.log("supporter_purchase_completed", mapOf("restored" to restored))
        track(if (restored) UsageEvent.RestoreCompleted else UsageEvent.PurchaseCompleted, source.context)
    }
    fun logProductLoadResult(result: UsageContext) = track(UsageEvent.ProductLoadResult, result)
    fun logPurchaseCanceled(source: ProEntryPoint) = track(UsageEvent.PurchaseCanceled, source.context)
    fun logPurchaseFailed(source: ProEntryPoint) = track(UsageEvent.PurchaseFailed, source.context)
    fun logRestoreStarted(source: ProEntryPoint) = track(UsageEvent.RestoreStarted, source.context)
    fun logRestoreNotFound(source: ProEntryPoint) = track(UsageEvent.RestoreNotFound, source.context)
    fun logRestoreFailed(source: ProEntryPoint) = track(UsageEvent.RestoreFailed, source.context)

    fun logAnalyticsConsentGranted(action: MeaningfulAction? = null) {
        track(UsageEvent.AnalyticsConsentGranted)
        if (action == null) return
        track(UsageEvent.ActivationCompleted, when (action) {
            MeaningfulAction.Journal -> UsageContext.Journal
            MeaningfulAction.CompulsionDelay -> UsageContext.CompulsionDelay
            MeaningfulAction.GuidedErp -> UsageContext.GuidedErp
            MeaningfulAction.SelfCheck -> UsageContext.SelfCheck
        })
    }

    fun logReviewEligible(trigger: String, platform: String = PLATFORM) =
        telemetry.log("review_eligible", mapOf("trigger" to slug(trigger), "platform" to slug(platform)))
    fun logReviewRequestSkipped(trigger: String, reason: String, platform: String = PLATFORM) =
        telemetry.log("review_request_skipped", mapOf("trigger" to slug(trigger), "reason" to slug(reason), "platform" to slug(platform)))
    fun logReviewRequestAttempted(trigger: String, platform: String = PLATFORM) =
        telemetry.log("review_request_attempted", mapOf("trigger" to slug(trigger), "platform" to slug(platform)))
    fun logReviewRequestUnavailable(trigger: String, platform: String = PLATFORM) =
        telemetry.log("review_request_unavailable", mapOf("trigger" to slug(trigger), "platform" to slug(platform)))
    fun logReviewRequestFailed(trigger: String, platform: String = PLATFORM) =
        telemetry.log("review_request_failed", mapOf("trigger" to slug(trigger), "platform" to slug(platform)))
    fun logReviewManualStoreOpened(platform: String = PLATFORM) =
        telemetry.log("review_manual_store_opened", mapOf("platform" to slug(platform)))
    fun logFeedbackStarted(platform: String = PLATFORM) =
        telemetry.log("feedback_started", mapOf("platform" to slug(platform)))

    private fun firstMeaningfulAction(kind: String) = telemetry.logOnce("first_meaningful_action", mapOf("kind" to slug(kind)))
    private fun track(event: UsageEvent, context: UsageContext? = null) { usage?.track(event, context) }

    private companion object { const val PLATFORM = "android" }
}
