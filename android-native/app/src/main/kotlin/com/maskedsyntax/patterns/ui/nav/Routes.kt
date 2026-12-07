package com.maskedsyntax.patterns.ui.nav

import androidx.navigation3.runtime.NavKey
import com.maskedsyntax.patterns.data.prefs.FirstRunPath
import kotlinx.serialization.Serializable

/**
 * Screens on the app's back stack, above the tabs. Serializable so the stack survives
 * rotation, a language change and process death.
 */
@Serializable
sealed interface Route : NavKey {
    /** The five tabs (`MobileHome`). Always at the bottom of the stack. */
    @Serializable data object Home : Route

    /** The activity a new user picked on "What would help right now?". */
    @Serializable data class FirstRunActivity(val path: FirstRunPath) : Route

    /** `FirstRunResultScreen`: the close of that first activity. */
    @Serializable data class FirstRunResult(
        val path: FirstRunPath,
        val intensityBefore: Int? = null,
        val intensityAfter: Int? = null,
    ) : Route

    @Serializable data object Settings : Route

    /** `JournalEntryEditor` for one day, as Flutter's `yyyy-MM-dd` key. */
    @Serializable data class JournalEditor(val date: String) : Route

    /**
     * `OcdEventFlow`: a new event (no [id]) or an existing one. [type] is the stored
     * `OcdType` index, 0 obsession and 1 compulsion.
     */
    @Serializable data class OcdEvent(val type: Int = 0, val id: Long? = null) : Route

    /** `CompulsionDelayFlow`, ported with the free tools (Phase 3 step 7). */
    @Serializable data object CompulsionDelay : Route

    // The next-step destinations on Today. Stand-ins until their screens are ported
    // (the self-check and ERP practice in step 7, the Pro tools in step 8).
    @Serializable data object SelfCheck : Route
    @Serializable data object ErpExercises : Route

    /** `ErpPlanEditorScreen`: a new plan, or the plan with [id]. */
    @Serializable data class ErpPlanEditor(val id: Long? = null) : Route

    /** `ErpPlanPracticeFlow` for the saved plan [planId]. */
    @Serializable data class ErpPractice(val planId: Long) : Route
    @Serializable data object ExposureHierarchy : Route
    @Serializable data object ExposureReflection : Route

    // The Practice tab's own screens (Phase 3 step 6).
    @Serializable data object EmergencyToolkit : Route
    @Serializable data object Breathing : Route
    @Serializable data object CopingLibrary : Route
    @Serializable data object RecoveryMetrics : Route

    /** `UrgeSurfScreen`: past surfs and a button to start one. */
    @Serializable data object UrgeSurf : Route

    /** `UrgeSurfFlow`; the emergency toolkit's surf keeps no record. */
    @Serializable data class UrgeSurfFlow(val record: Boolean = true) : Route

    // The other Practice tools. Stand-ins until their screens are ported in step 8.
    @Serializable data object ExposureMaterials : Route
    @Serializable data object StructuredPrograms : Route
    @Serializable data object ActionPlanner : Route
    @Serializable data object ImplementationIntentions : Route
    @Serializable data object ResponsePrevention : Route
    @Serializable data object UncertaintyTraining : Route
    @Serializable data object BehavioralExperiments : Route

    /** The Pro purchase. A stand-in until billing lands in Phase 4. */
    @Serializable data object Paywall : Route

    /** `DebugFunnelScreen`: debug builds only. */
    @Serializable data object DebugFunnel : Route
}

/**
 * `FirstRunActivityResult`: what a first-run activity reports when the user completes it
 * (backing out reports nothing). Urge/anxiety before and after, if the activity measured it.
 */
data class FirstRunActivityResult(val intensityBefore: Int? = null, val intensityAfter: Int? = null)
