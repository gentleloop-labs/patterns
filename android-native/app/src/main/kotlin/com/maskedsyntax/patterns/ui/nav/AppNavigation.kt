package com.maskedsyntax.patterns.ui.nav

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.BuildConfig
import com.maskedsyntax.patterns.data.prefs.FirstRunPath
import com.maskedsyntax.patterns.data.prefs.MobileTab
import com.maskedsyntax.patterns.ui.debug.DebugFunnelScreen
import com.maskedsyntax.patterns.ui.practice.CompulsionDelayScreen
import com.maskedsyntax.patterns.ui.practice.ActionPlanEditScreen
import com.maskedsyntax.patterns.ui.practice.ActionPlannerScreen
import com.maskedsyntax.patterns.ui.practice.BehavioralExperimentEditScreen
import com.maskedsyntax.patterns.ui.practice.BehavioralExperimentsScreen
import com.maskedsyntax.patterns.ui.practice.ErpExercisesScreen
import com.maskedsyntax.patterns.ui.practice.ExposureHierarchyBuilderScreen
import com.maskedsyntax.patterns.ui.practice.ExposureHierarchyDetailScreen
import com.maskedsyntax.patterns.ui.practice.ExposureHierarchyScreen
import com.maskedsyntax.patterns.ui.practice.ExposureMaterialEditScreen
import com.maskedsyntax.patterns.ui.practice.ExposureMaterialsScreen
import com.maskedsyntax.patterns.ui.practice.ExposureReflectionEditScreen
import com.maskedsyntax.patterns.ui.practice.ExposureReflectionScreen
import com.maskedsyntax.patterns.ui.practice.ImplementationIntentionEditScreen
import com.maskedsyntax.patterns.ui.practice.ImplementationIntentionsScreen
import com.maskedsyntax.patterns.ui.practice.ProgramDetailScreen
import com.maskedsyntax.patterns.ui.practice.ResponsePreventionLogScreen
import com.maskedsyntax.patterns.ui.practice.ResponsePreventionScreen
import com.maskedsyntax.patterns.ui.practice.StructuredProgramsScreen
import com.maskedsyntax.patterns.ui.practice.UncertaintyPracticeScreen
import com.maskedsyntax.patterns.ui.practice.UncertaintyTrainingScreen
import com.maskedsyntax.patterns.ui.practice.ErpPlanEditorScreen
import com.maskedsyntax.patterns.ui.practice.ErpPracticeScreen
import com.maskedsyntax.patterns.ui.practice.UrgeSurfFlowScreen
import com.maskedsyntax.patterns.ui.practice.UrgeSurfScreen
import com.maskedsyntax.patterns.ui.practice.YbocsScreen
import com.maskedsyntax.patterns.ui.practice.firstRunErpPlan
import com.maskedsyntax.patterns.ui.recovery.BreathingScreen
import com.maskedsyntax.patterns.ui.recovery.CopingLibraryScreen
import com.maskedsyntax.patterns.ui.recovery.EmergencyToolkitScreen
import com.maskedsyntax.patterns.ui.recovery.RecoveryMetricsScreen
import com.maskedsyntax.patterns.ui.settings.SettingsScreen
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.onboarding.FirstRunResultScreen
import com.maskedsyntax.patterns.ui.journal.JournalEditorScreen
import com.maskedsyntax.patterns.ui.shell.MainShell
import com.maskedsyntax.patterns.ui.shell.logTabOpened
import com.maskedsyntax.patterns.ui.tracker.OcdEventScreen
import com.maskedsyntax.patterns.data.records.OcdType
import androidx.activity.compose.BackHandler
import java.time.LocalDate
import com.maskedsyntax.patterns.ui.components.showPaywall
import com.maskedsyntax.patterns.ui.pro.PaywallScreen
import com.maskedsyntax.patterns.data.analytics.ProEntryPoint
import com.maskedsyntax.patterns.data.onboarding.PatternsTool
import com.maskedsyntax.patterns.ui.onboarding.conversation.EditPreferenceScreen
import com.maskedsyntax.patterns.ui.onboarding.conversation.PersonaliseScreen
import com.maskedsyntax.patterns.ui.onboarding.conversation.YourPreferencesScreen
import com.maskedsyntax.patterns.ui.onboarding.conversation.proSource
import com.maskedsyntax.patterns.ui.onboarding.conversation.route

/** What the shell should open once, right after the first-run screens. */
enum class StartAction { None, FirstRunActivity, Import, Tool }

/**
 * The tabs and every screen pushed above them. A new user who picked a path on the
 * first-run screen goes straight into that activity (`_startFirstRun` in Flutter), and on
 * completion to the result screen. Predictive back comes from [NavDisplay].
 */
@Composable
fun AppNavigation(
    container: AppContainer,
    initialTab: MobileTab,
    firstRunPath: FirstRunPath?,
    start: StartAction,
    startTool: PatternsTool? = null,
) {
    val backStack = rememberNavBackStack(Route.Home)
    // The selected tab lives here, so an activity screen can return to Today.
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    val messages = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val navigator = remember(backStack) {
        Navigator(backStack, messages, scope) { next ->
            if (next != tab) {
                container.preferences.selectedTab = next
                logTabOpened(container, next)
                tab = next
            }
        }
    }
    // Once per install of this screen, not on every recreation.
    var startHandled by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (startHandled) return@LaunchedEffect
        startHandled = true
        when (start) {
            StartAction.None -> Unit
            // Flutter's onImport: land on a normal home, then open Settings for the import.
            StartAction.Import -> backStack.add(Route.Settings)
            // A toolkit card from the end of onboarding; a locked Pro tool opens its paywall.
            StartAction.Tool -> startTool?.let { tool ->
                val source = tool.proSource
                if (source != null && !container.proUnlocked) showPaywall(container, navigator, source) else backStack.add(tool.route())
            }
            StartAction.FirstRunActivity -> if (firstRunPath != null && firstRunPath != FirstRunPath.Explore) {
                container.telemetry.log("activity.started", mapOf("kind" to firstRunPath.stored))
                if (firstRunPath == FirstRunPath.SelfCheck) container.telemetry.log("selfcheck.started")
                backStack.add(Route.FirstRunActivity(firstRunPath))
            }
        }
    }

    CompositionLocalProvider(LocalNavigator provides navigator) {
    val animate = !reduceMotion()
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.pop() },
        transitionSpec = forwardMotion(animate),
        popTransitionSpec = backMotion(animate),
        predictivePopTransitionSpec = predictiveBackMotion(animate),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Route.Home> {
                MainShell(
                    container,
                    selected = tab,
                    onSelect = { next ->
                        container.preferences.selectedTab = next
                        logTabOpened(container, next)
                        tab = next
                    },
                    offerAnalyticsConsent = firstRunPath == null,
                )
            }
            entry<Route.FirstRunActivity> { route ->
                FirstRunActivityHost(
                    container = container,
                    path = route.path,
                    onCompleted = { result -> completeFirstRun(container, backStack, route.path, result) },
                    onAbandoned = {
                        container.telemetry.log("activity.abandoned", mapOf("kind" to route.path.stored))
                        backStack.pop()
                    },
                )
            }
            entry<Route.FirstRunResult> { route ->
                FirstRunResultScreen(container, route.path, onDone = { backStack.pop() })
            }
            entry<Route.Settings> {
                SettingsScreen(container, onBack = { backStack.pop() }, onOpenDebugFunnel = { backStack.add(Route.DebugFunnel) })
            }
            entry<Route.Personalise> { PersonaliseScreen(container, onDone = { backStack.pop() }) }
            entry<Route.YourPreferences> { YourPreferencesScreen(container, onBack = { backStack.pop() }) }
            entry<Route.EditPreference> { EditPreferenceScreen(container, it.question, onDone = { backStack.pop() }) }
            entry<Route.JournalEditor> { route ->
                JournalEditorScreen(container, LocalDate.parse(route.date))
            }
            entry<Route.OcdEvent> { route ->
                OcdEventScreen(container, OcdType.entries.getOrElse(route.type) { OcdType.Obsession }, route.id)
            }
            entry<Route.CompulsionDelay> { CompulsionDelayScreen(container) }
            entry<Route.SelfCheck> { YbocsScreen() }
            entry<Route.ErpExercises> { ErpExercisesScreen(container) }
            entry<Route.ErpPlanEditor> { ErpPlanEditorScreen(it.id) }
            entry<Route.ErpPractice> { ErpPracticeScreen(container, it.planId) }
            entry<Route.ExposureHierarchy> { ProOnly(container, ProEntryPoint.ExposureHierarchy, { backStack.pop() }) { ExposureHierarchyScreen(container) } }
            entry<Route.ExposureHierarchyBuilder> { ProOnly(container, ProEntryPoint.ExposureHierarchy, { backStack.pop() }) { ExposureHierarchyBuilderScreen(container) } }
            entry<Route.ExposureHierarchyDetail> { ProOnly(container, ProEntryPoint.ExposureHierarchy, { backStack.pop() }) { ExposureHierarchyDetailScreen(container, it.id) } }
            entry<Route.ExposureReflection> { ProOnly(container, ProEntryPoint.ReflectionJournal, { backStack.pop() }) { ExposureReflectionScreen(container) } }
            entry<Route.ExposureReflectionEdit> { ProOnly(container, ProEntryPoint.ReflectionJournal, { backStack.pop() }) { ExposureReflectionEditScreen() } }
            entry<Route.EmergencyToolkit> { EmergencyToolkitScreen(container) }
            entry<Route.Breathing> { BreathingScreen() }
            entry<Route.CopingLibrary> { CopingLibraryScreen(container) }
            entry<Route.RecoveryMetrics> { ProOnly(container, ProEntryPoint.RecoveryMetrics, { backStack.pop() }) { RecoveryMetricsScreen(container) } }
            entry<Route.UrgeSurf> { ProOnly(container, ProEntryPoint.UrgeSurfing, { backStack.pop() }) { UrgeSurfScreen(container) } }
            // The emergency toolkit's surf keeps no record and stays free.
            entry<Route.UrgeSurfFlow> { route ->
                if (route.record) ProOnly(container, ProEntryPoint.UrgeSurfing, { backStack.pop() }) { UrgeSurfFlowScreen(true) }
                else UrgeSurfFlowScreen(false)
            }
            entry<Route.ExposureMaterials> { ProOnly(container, ProEntryPoint.ExposureMaterials, { backStack.pop() }) { ExposureMaterialsScreen(container, it.stepId, it.hierarchyId) } }
            entry<Route.ExposureMaterialEdit> { ProOnly(container, ProEntryPoint.ExposureMaterials, { backStack.pop() }) { ExposureMaterialEditScreen(container, it.type, it.stepId, it.hierarchyId) } }
            entry<Route.StructuredPrograms> { ProOnly(container, ProEntryPoint.StructuredPrograms, { backStack.pop() }) { StructuredProgramsScreen(container) } }
            entry<Route.ProgramDetail> { ProOnly(container, ProEntryPoint.StructuredPrograms, { backStack.pop() }) { ProgramDetailScreen(container, it.programId, it.enrollmentId) } }
            entry<Route.ActionPlanner> { ProOnly(container, ProEntryPoint.ActionPlanner, { backStack.pop() }) { ActionPlannerScreen(container) } }
            entry<Route.ActionPlanEdit> { ProOnly(container, ProEntryPoint.ActionPlanner, { backStack.pop() }) { ActionPlanEditScreen() } }
            entry<Route.ImplementationIntentions> { ProOnly(container, ProEntryPoint.ImplementationIntentions, { backStack.pop() }) { ImplementationIntentionsScreen(container) } }
            entry<Route.ImplementationIntentionEdit> { ProOnly(container, ProEntryPoint.ImplementationIntentions, { backStack.pop() }) { ImplementationIntentionEditScreen() } }
            entry<Route.ResponsePrevention> { ProOnly(container, ProEntryPoint.ResponsePrevention, { backStack.pop() }) { ResponsePreventionScreen(container) } }
            entry<Route.ResponsePreventionLog> { ProOnly(container, ProEntryPoint.ResponsePrevention, { backStack.pop() }) { ResponsePreventionLogScreen() } }
            entry<Route.UncertaintyTraining> { ProOnly(container, ProEntryPoint.UncertaintyTraining, { backStack.pop() }) { UncertaintyTrainingScreen(container) } }
            entry<Route.UncertaintyPractice> { ProOnly(container, ProEntryPoint.UncertaintyTraining, { backStack.pop() }) { UncertaintyPracticeScreen(it.id) } }
            entry<Route.BehavioralExperiments> { ProOnly(container, ProEntryPoint.BehavioralExperiments, { backStack.pop() }) { BehavioralExperimentsScreen(container) } }
            entry<Route.BehavioralExperimentEdit> { ProOnly(container, ProEntryPoint.BehavioralExperiments, { backStack.pop() }) { BehavioralExperimentEditScreen(it.id) } }
            entry<Route.Paywall> { route ->
                PaywallScreen(container, ProEntryPoint.fromWire(route.source), onClose = { backStack.pop() })
            }
            entry<Route.DebugFunnel> {
                // A restored back stack can hold it only in the build that pushed it.
                if (BuildConfig.DEBUG) DebugFunnelScreen(container, onBack = { backStack.pop() })
            }
        },
    )
    }
}

/**
 * A Pro screen, shown only with Pro. Every way in already checks first; this is the last
 * check, for a back stack Android restores after Pro was refunded, or an entry point that
 * forgets. Without Pro it shows that tool's paywall in its place, and buying there shows
 * the tool.
 */
@Composable
private fun ProOnly(container: AppContainer, source: ProEntryPoint, onClose: () -> Unit, content: @Composable () -> Unit) {
    if (container.proUnlocked) content() else PaywallScreen(container, source, onClose)
}

private fun NavBackStack<NavKey>.pop() {
    if (size > 1) removeAt(lastIndex)
}

/** `_startFirstRun` after the activity pops a result. */
private fun completeFirstRun(
    container: AppContainer,
    backStack: NavBackStack<NavKey>,
    path: FirstRunPath,
    result: FirstRunActivityResult,
) {
    container.preferences.firstActivityDone = true
    container.telemetry.log(
        "activity.completed",
        buildMap {
            put("kind", path.stored)
            result.intensityBefore?.let { put("before", it) }
            result.intensityAfter?.let { put("after", it) }
        },
    )
    if (path == FirstRunPath.SelfCheck) {
        container.telemetry.log("selfcheck.completed")
        container.events.logFirstSelfCheckCompleted()
    }
    backStack.pop()
    backStack.add(Route.FirstRunResult(path, result.intensityBefore, result.intensityAfter))
}

/**
 * The four first-run flows, each in first-run mode: `OcdEventFlow`, `CompulsionDelayFlow`,
 * `ErpPlanPracticeFlow` with a ready-made plan, and `YbocsScreen`.
 */
@Composable
private fun FirstRunActivityHost(
    container: AppContainer,
    path: FirstRunPath,
    onCompleted: (FirstRunActivityResult) -> Unit,
    onAbandoned: () -> Unit,
) {
    // "Write something down" tracks an obsession (`OcdEventFlow(firstRun: true)`).
    if (path == FirstRunPath.Journal) {
        BackHandler(onBack = onAbandoned)
        OcdEventScreen(
            container,
            OcdType.Obsession,
            onFirstRunDone = { onCompleted(FirstRunActivityResult()) },
            onBack = onAbandoned,
        )
        return
    }
    if (path == FirstRunPath.Urge) {
        CompulsionDelayScreen(container, onFirstRunDone = onCompleted, onBack = onAbandoned)
        return
    }
    // "Practise responding differently": a ready plan, so nothing has to be written first.
    if (path == FirstRunPath.Erp) {
        val strings = LocalStrings.current
        val plan = remember(strings) { firstRunErpPlan(strings) }
        ErpPracticeScreen(container, planId = null, firstRunPlan = plan, onFirstRunDone = onCompleted, onBack = onAbandoned)
        return
    }
    // "Understand my patterns": the self-check; closing after a save goes on to the result.
    if (path == FirstRunPath.SelfCheck) {
        YbocsScreen(onFirstRunDone = { onCompleted(FirstRunActivityResult()) }, onBack = onAbandoned)
        return
    }
    // "Just exploring" has no activity; the welcome flow never opens this host for it.
    LaunchedEffect(Unit) { onAbandoned() }
}
