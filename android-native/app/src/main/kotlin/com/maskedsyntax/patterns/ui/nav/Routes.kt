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

    /** "Make Patterns yours": the onboarding questions alone, from Today's card. */
    @Serializable data object Personalise : Route

    /** Settings › Your preferences, and one answer edited from it ([question] is its stored id). */
    @Serializable data object YourPreferences : Route
    @Serializable data class EditPreference(val question: String) : Route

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
    /** `ExposureHierarchyScreen`: every active ladder. */
    @Serializable data object ExposureHierarchy : Route

    /** `ExposureHierarchyBuilderScreen`: a new ladder and its steps. */
    @Serializable data object ExposureHierarchyBuilder : Route

    /** `ExposureHierarchyDetailScreen`: climbing the ladder [id]. */
    @Serializable data class ExposureHierarchyDetail(val id: Long) : Route
    /** `ExposureReflectionScreen`: past reflections. */
    @Serializable data object ExposureReflection : Route

    /** `ExposureReflectionEditScreen`: a new reflection. */
    @Serializable data object ExposureReflectionEdit : Route

    // The Practice tab's own screens (Phase 3 step 6).
    @Serializable data object EmergencyToolkit : Route
    @Serializable data object Breathing : Route
    @Serializable data object CopingLibrary : Route
    @Serializable data object RecoveryMetrics : Route

    /** `UrgeSurfScreen`: past surfs and a button to start one. */
    @Serializable data object UrgeSurf : Route

    /** `UrgeSurfFlow`; the emergency toolkit's surf keeps no record. */
    @Serializable data class UrgeSurfFlow(val record: Boolean = true) : Route

    /** `ExposureMaterialsScreen`: all materials, or those of the hierarchy step [stepId]. */
    @Serializable data class ExposureMaterials(val stepId: Long? = null, val hierarchyId: Long? = null) : Route

    /** `ExposureMaterialEditScreen` for a new material of `MaterialType` index [type]. */
    @Serializable data class ExposureMaterialEdit(val type: Int, val stepId: Long? = null, val hierarchyId: Long? = null) : Route

    // The other Practice tools.
    @Serializable data object StructuredPrograms : Route

    /** `ProgramDetailScreen` for [programId], enrolled as [enrollmentId]. */
    @Serializable data class ProgramDetail(val programId: String, val enrollmentId: Long) : Route
    @Serializable data object ActionPlanner : Route
    @Serializable data object ActionPlanEdit : Route
    @Serializable data object ImplementationIntentions : Route
    @Serializable data object ImplementationIntentionEdit : Route
    @Serializable data object ResponsePrevention : Route
    @Serializable data object ResponsePreventionLog : Route
    @Serializable data object UncertaintyTraining : Route

    /** `UncertaintyPracticeScreen` for the exercise [id]. */
    @Serializable data class UncertaintyPractice(val id: String) : Route
    @Serializable data object BehavioralExperiments : Route

    /** `BehavioralExperimentEditScreen`: a new experiment, or the outcome of experiment [id]. */
    @Serializable data class BehavioralExperimentEdit(val id: Long? = null) : Route

    /** The Pro purchase. A stand-in until billing lands in Phase 4. */
    /** [source] is a [com.maskedsyntax.patterns.data.analytics.ProEntryPoint] wire name. */
    @Serializable data class Paywall(val source: String) : Route

    /** `DebugFunnelScreen`: debug builds only. */
    @Serializable data object DebugFunnel : Route
}

/**
 * `FirstRunActivityResult`: what a first-run activity reports when the user completes it
 * (backing out reports nothing). Urge/anxiety before and after, if the activity measured it.
 */
data class FirstRunActivityResult(val intensityBefore: Int? = null, val intensityAfter: Int? = null)
