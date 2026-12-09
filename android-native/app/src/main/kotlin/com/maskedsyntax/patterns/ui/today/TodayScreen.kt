package com.maskedsyntax.patterns.ui.today

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.ActivitySnapshot
import com.maskedsyntax.patterns.data.analytics.CalmInsightsSummary
import com.maskedsyntax.patterns.data.analytics.ProEntryPoint
import com.maskedsyntax.patterns.data.analytics.RecoveryDashboard
import com.maskedsyntax.patterns.data.analytics.RecoveryInsights
import com.maskedsyntax.patterns.data.analytics.RecoveryStep
import com.maskedsyntax.patterns.data.analytics.activitySnapshot
import com.maskedsyntax.patterns.data.onboarding.OnboardingAnswers
import com.maskedsyntax.patterns.data.onboarding.OnboardingRecommendations
import com.maskedsyntax.patterns.data.onboarding.PatternsTool
import com.maskedsyntax.patterns.data.onboarding.ValuesReminder
import com.maskedsyntax.patterns.data.prefs.FirstRunPath
import com.maskedsyntax.patterns.data.prefs.MobileTab
import com.maskedsyntax.patterns.data.records.DelaySession
import com.maskedsyntax.patterns.data.records.JournalEntry
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.dayKey
import com.maskedsyntax.patterns.ui.components.ContourArt
import com.maskedsyntax.patterns.ui.components.DoodleMascot
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.theme.screenMargin
import com.maskedsyntax.patterns.ui.components.DoodlePose
import com.maskedsyntax.patterns.ui.components.showPaywall
import com.maskedsyntax.patterns.ui.journal.today
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Navigator
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.onboarding.conversation.AccessTag
import com.maskedsyntax.patterns.ui.onboarding.conversation.icon
import com.maskedsyntax.patterns.ui.onboarding.conversation.proSource
import com.maskedsyntax.patterns.ui.onboarding.conversation.route
import com.maskedsyntax.patterns.ui.onboarding.conversation.storedAnswers
import com.maskedsyntax.patterns.ui.onboarding.conversation.toolLine
import com.maskedsyntax.patterns.ui.onboarding.conversation.toolName
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.catch
import com.maskedsyntax.patterns.ui.components.TabTitle
import com.maskedsyntax.patterns.ui.components.CollapsedTabBar
import com.maskedsyntax.patterns.ui.components.titleScrolledAway
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import com.maskedsyntax.patterns.ui.components.StaggerColumn
import com.maskedsyntax.patterns.ui.theme.rememberFirstShow
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.maskedsyntax.patterns.ui.theme.pressScale
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.maskedsyntax.patterns.ui.theme.Durations
import com.maskedsyntax.patterns.ui.theme.EmphasizedDecelerate
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.draw.alpha

/** Flutter's `_usesLargeText`: text at 150% or more stacks what sits side by side. */
@Composable
private fun usesLargeText() = LocalDensity.current.fontScale >= 1.5f

/** The copy of a "next step" card. */
private class NextStepCopy(val title: String, val body: String, val action: String)

@Composable
private fun RecoveryStep.copy() = when (this) {
    RecoveryStep.SelfCheck -> NextStepCopy(l10n("todayNextSelfCheckTitle"), l10n("todayNextSelfCheckBody"), l10n("todayNextSelfCheckAction"))
    RecoveryStep.BuildHierarchy -> NextStepCopy(l10n("todayNextHierarchyTitle"), l10n("todayNextHierarchyBody"), l10n("todayNextHierarchyAction"))
    RecoveryStep.DailyPractice -> NextStepCopy(l10n("todayNextPracticeTitle"), l10n("todayNextPracticeBody"), l10n("todayNextPracticeAction"))
    RecoveryStep.Reflect -> NextStepCopy(l10n("todayNextReflectTitle"), l10n("todayNextReflectBody"), l10n("todayNextReflectAction"))
    RecoveryStep.Journal -> NextStepCopy(l10n("todayNextJournalTitle"), l10n("todayNextJournalBody"), l10n("todayNextJournalAction"))
}

/** The actions Today hands out, as `MainShell` wires them in Flutter. */
private class TodayActions(private val container: AppContainer, private val navigator: Navigator) {
    fun journal() {
        // `_openJournalEditor`: today's entry, from wherever Today sends you.
        container.events.logJournalOpened()
        navigator.open(Route.JournalEditor(today().toString()))
    }

    fun track() = navigator.open(Route.OcdEvent(OcdType.Obsession.ordinal))
    fun delay() = navigator.open(Route.CompulsionDelay)
    fun erp() = navigator.showTab(MobileTab.Erp)
    fun insights() = navigator.showTab(MobileTab.Insights)
    fun settings() = navigator.open(Route.Settings)
    fun paywall() = showPaywall(container, navigator, ProEntryPoint.TodayNextStep)

    /** `_openNextStep`. Pro steps are only suggested to Pro users; the check is defensive, as in Flutter. */
    fun nextStep(step: RecoveryStep, pro: Boolean) {
        when (step) {
            RecoveryStep.SelfCheck -> navigator.open(Route.SelfCheck)
            RecoveryStep.BuildHierarchy -> if (pro) navigator.open(Route.ExposureHierarchy) else proRequired()
            RecoveryStep.DailyPractice -> {
                container.events.logErpOpened()
                navigator.open(Route.ErpExercises)
            }
            RecoveryStep.Reflect -> if (pro) navigator.open(Route.ExposureReflection) else proRequired()
            RecoveryStep.Journal -> journal()
        }
    }

    /** A tool suggested from onboarding answers; a locked Pro tool opens the paywall. */
    fun tool(tool: PatternsTool, pro: Boolean) {
        if (tool.pro && !pro) {
            showPaywall(container, navigator, tool.proSource ?: ProEntryPoint.TodayNextStep)
        } else {
            navigator.open(tool.route())
        }
    }

    private fun proRequired() {
        container.events.logProFeatureTapped(ProEntryPoint.TodayNextStep)
        paywall()
    }
}

/**
 * `TodayScreen` (in `lib/mobile/screens/journal_screen.dart`). Before any real activity it
 * is the calm first-run layout: one suggested step, three choices and an optional
 * self-check. After that it is the full home: progress, the next step, practice and quick
 * actions. The layout is the concept's; the content and its order are Flutter's.
 */
@Composable
fun TodayScreen(container: AppContainer, modifier: Modifier = Modifier) {
    val repository = LocalRepository.current
    val navigator = LocalNavigator.current
    val actions = remember(container, navigator) { TodayActions(container, navigator) }
    // Until the first read, an empty snapshot: the first-run layout, never a flash of the full one.
    val data by remember(repository) {
        repository.activitySnapshot().catch { emit(ActivitySnapshot()) }
    }.collectAsStateWithLifecycle(null)

    val prefs = container.preferences
    val calm = prefs.calmInsightsEnabled
    val pro = container.proUnlocked
    // Bumped when the Pro card is hidden, so the card re-reads the preference.
    var proCardRevision by remember { mutableIntStateOf(0) }
    var inviteRevision by remember { mutableIntStateOf(0) }
    // Onboarding answers: read each time Today is shown, so edits in Your preferences apply.
    val answers = remember { storedAnswers(container) }

    val scroll = rememberScrollState()
    val haze = rememberHazeState()
    Box(modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().hazeSource(haze).verticalScroll(scroll),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val snapshot = data
        // Cards rise in once, when the first data arrives; not on every return to Today.
        if (snapshot != null) StaggerColumn(
            play = rememberFirstShow("today"),
            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(start = screenMargin(), end = screenMargin(), bottom = 32.dp),
            spacing = 16.dp,
        ) {
            val metrics = remember(snapshot) { RecoveryInsights.metrics(snapshot) }
            val streak = metrics.practiceStreakDays
            val valuesLine = valuesLineFor(container, snapshot, inviteRevision)
            Header(
                streak = if (snapshot.hasActivity && !calm && streak > 0) streak else null,
                valuesLine = valuesLine,
                onSettings = actions::settings,
            )
            val invite: @Composable () -> Unit = {
                if (showInvite(container, inviteRevision)) {
                    InviteCard(
                        onOpen = { navigator.open(Route.Personalise) },
                        onHide = {
                            container.onboarding.inviteDismissed = true
                            inviteRevision++
                        },
                    )
                }
            }
            if (snapshot.hasActivity) {
                Established(snapshot, calm, pro, actions, showProCard(container, pro, proCardRevision), answers, invite) {
                    prefs.proCardDismissedUntil = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000
                    proCardRevision++
                }
            } else {
                FirstRun(snapshot, prefs.firstRunPath, pro, actions, answers, invite)
            }
        }
    }
    // Settings stays reachable once the greeting has scrolled away; no title, as a pinned
    // "Good evening" would read oddly.
    CollapsedTabBar(visible = scroll.titleScrolledAway(), title = null, haze = haze) { SettingsAction(actions::settings) }
    }
}

/** `_ProProgressionCard` shows after two meaningful actions, unless Pro or hidden for 7 days. */
private fun showProCard(container: AppContainer, pro: Boolean, @Suppress("UNUSED_PARAMETER") revision: Int): Boolean {
    val prefs = container.preferences
    return !pro && prefs.meaningfulActionCount >= 2 && System.currentTimeMillis() >= prefs.proCardDismissedUntil
}

/**
 * "Make Patterns yours": for people with no onboarding answers (immediate access, or installs
 * from before the conversation), until hidden. Not for people who chose to skip the questions.
 */
private fun showInvite(container: AppContainer, @Suppress("UNUSED_PARAMETER") revision: Int): Boolean {
    val onboarding = container.onboarding
    return !onboarding.inviteDismissed && !onboarding.skippedPersonalisation &&
        container.healthProfile.isEmpty
}

/** The values line for Today's greeting, or null (most days). */
@Composable
private fun valuesLineFor(container: AppContainer, data: ActivitySnapshot, @Suppress("UNUSED_PARAMETER") revision: Int): String? {
    val profile = container.healthProfile
    val value = ValuesReminder.forToday(profile.shownValues(), profile.valuesRemindersEnabled, today(), ValuesReminder.highDistressOn(data, today()))
        ?: return null
    return l10n("onboardingValuesLine", "value" to l10n("onboardingValueShort", "value" to value))
}

// region Header

@Composable
private fun greeting(hour: Int): String = l10n(
    when {
        hour < 12 -> "todayGreetingMorning"
        hour < 17 -> "todayGreetingAfternoon"
        else -> "todayGreetingEvening"
    },
)

/** Doodle's pose for the greeting: waving in the morning, standing by in the afternoon, resting in the evening. */
private fun greetingPose(hour: Int): DoodlePose = when {
    hour < 12 -> DoodlePose.Wave
    hour < 17 -> DoodlePose.Neutral
    else -> DoodlePose.Rest
}

/**
 * The greeting large with settings on its line, directly under the status bar; Flutter's
 * encouragement (or a values line) under it, with Doodle beside that.
 */
@Composable
private fun Header(streak: Int?, valuesLine: String?, onSettings: () -> Unit) {
    val hour = remember { LocalTime.now().hour }
    Column {
        TabTitle(greeting(hour)) {
            if (streak != null) StreakChip(streak)
            SettingsAction(onSettings)
        }
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                valuesLine ?: l10n("todayEncouragement"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            // With large text the line needs the whole width.
            if (LocalDensity.current.fontScale <= 1.3f) {
                Spacer(Modifier.width(12.dp))
                val pose = greetingPose(hour)
                // The figure, not its transparent canvas, ends on the inner keyline, under settings.
                DoodleMascot(pose, height = 84.dp, modifier = Modifier.padding(end = Keylines.Card).offset(x = pose.trailingInset(84.dp)))
            }
        }
    }
}

@Composable
private fun StreakChip(streak: Int) {
    val label = l10n("recoveryMetricsDayStreak", "days" to streak)
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.heightIn(min = 40.dp).clearAndSetSemantics { contentDescription = label },
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_sparkle), contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text("$streak", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

/** Settings, on the cards' inner keyline, in line with their chevrons, close buttons and Doodle. */
@Composable
private fun SettingsAction(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.padding(start = 4.dp, end = Keylines.Card)) {
        Icon(painterResource(R.drawable.ic_settings), contentDescription = l10n("settingsTitle"))
    }
}

@Composable
private fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        // The label, not the button padding, ends on the margin.
        if (action != null && onAction != null) {
            TextButton(onClick = onAction, modifier = Modifier.offset(x = Keylines.IconButtonInset)) { Text(action) }
        }
    }
}

// endregion

// region Layouts

@Composable
private fun Established(
    data: ActivitySnapshot,
    calm: Boolean,
    pro: Boolean,
    actions: TodayActions,
    showProCard: Boolean,
    answers: OnboardingAnswers,
    invite: @Composable () -> Unit,
    onHideProCard: () -> Unit,
) {
    if (calm) {
        CalmActivityCard(remember(data) { RecoveryInsights.calmInsights(data) }, onClick = actions::insights)
    } else {
        ScoreCard(
            remember(data) { RecoveryInsights.dashboard(data) },
            enoughData = remember(data) { RecoveryInsights.hasEnoughForProgress(data) },
            onClick = actions::insights,
        )
    }
    val step = RecoveryInsights.nextStep(
        isPro = pro,
        hasYbocs = data.ybocsAssessments.isNotEmpty(),
        hasHierarchy = data.exposureSteps.isNotEmpty(),
        practicedToday = RecoveryInsights.practicedToday(data),
    )
    NextStepCard(step.copy(), eyebrow = l10n("todayNextStep")) { actions.nextStep(step, pro) }
    invite()
    val suggested = remember(answers, pro) { OnboardingRecommendations.suggestions(answers, pro) }
    if (suggested.isNotEmpty()) {
        SectionHeader(l10n("onboardingText", "key" to "suggestedTitle"))
        Column {
            suggested.forEachIndexed { i, tool ->
                ToolSuggestionRow(tool, pro, actions, divider = i < suggested.lastIndex)
            }
        }
    }
    if (showProCard) ProCard(onClick = actions::paywall, onHide = onHideProCard)

    SectionHeader(l10n("todayContinuePractice"), l10n("todaySeeAllAction"), actions::erp)
    val latest = remember(data) { data.delaySessions.maxByOrNull { it.createdAt?.raw.orEmpty() } }
    ContinuePractice(latest, onClick = if (latest == null) actions::erp else actions::delay)

    SectionHeader(l10n("todayQuickActions"))
    QuickActionGrid(actions)

    val todayKey = JournalEntry.dayKey(today())
    DailyCheckIn(checkedIn = data.journals.any { it.date == todayKey }, onClick = actions::journal)
}

@Composable
private fun FirstRun(
    data: ActivitySnapshot,
    path: FirstRunPath?,
    pro: Boolean,
    actions: TodayActions,
    answers: OnboardingAnswers,
    invite: @Composable () -> Unit,
) {
    val personalised = (path == null || path == FirstRunPath.Explore) && answers.values.any { it.isNotEmpty() }
    // The suggestion echoes what the person picked on the welcome screen, or their onboarding answers.
    if (personalised) {
        val tool = remember(answers) { OnboardingRecommendations.hero(answers) }
        NextStepCard(NextStepCopy(toolName(tool), toolLine(tool), l10n("todayOpenAction"))) { actions.tool(tool, pro) }
    } else when (path) {
        FirstRunPath.Journal -> NextStepCard(
            NextStepCopy(l10n("todayFirstJournalTitle"), l10n("todayFirstJournalBody"), l10n("journalNewEntryAction")),
            onClick = actions::track,
        )
        FirstRunPath.Erp -> NextStepCard(
            NextStepCopy(l10n("todayFirstErpTitle"), l10n("todayFirstErpBody"), l10n("todayStartPracticeAction")),
            onClick = actions::erp,
        )
        else -> NextStepCard(
            NextStepCopy(l10n("todayFirstDelayTitle"), l10n("todayFirstDelayBody"), l10n("todayStartDelayAction")),
            onClick = actions::delay,
        )
    }

    invite()
    SectionHeader(l10n("todayChooseActivity"))
    Column {
        ActionRow(R.drawable.ic_edit, l10n("todayWriteSomethingTitle"), l10n("todayWriteSomethingBody"), actions::track)
        ActionRow(R.drawable.ic_hourglass, l10n("todayDelayUrgeTitle"), l10n("todayDelayUrgeBody"), actions::delay)
        ActionRow(R.drawable.ic_leaf, l10n("todayPracticeErpTitle"), l10n("todayPracticeErpBody"), actions::erp, divider = false)
    }
    if (data.ybocsAssessments.isEmpty()) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
            ActionRow(
                R.drawable.ic_clipboard,
                l10n("todaySelfCheckTitle"),
                l10n("todaySelfCheckDuration"),
                onClick = { actions.nextStep(RecoveryStep.SelfCheck, pro) },
                divider = false,
                inset = Keylines.Card,
            )
        }
    }
    // `_InsightsPlaceholder`: where analytics will grow, without inventing any yet.
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_insights), contentDescription = null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Text(l10n("todayInsightsPlaceholder"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// endregion

// region Cards

/** The concept's next-step card: an eyebrow, the step, its reason, one button, and contour art. */
@Composable
private fun NextStepCard(copy: NextStepCopy, eyebrow: String? = null, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
    ) {
        Box {
            if (!usesLargeText()) {
                ContourArt(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), modifier = Modifier.align(Alignment.TopEnd).padding(top = Keylines.Card, end = Keylines.Card).size(width = 88.dp, height = 64.dp))
            }
            Column(Modifier.padding(Keylines.Card)) {
                if (eyebrow != null) {
                    Text(
                        eyebrow.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    copy.title,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(end = if (usesLargeText()) 0.dp else 96.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(copy.body, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(20.dp))
                Button(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(copy.action, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** `_HomeScoreCard`: no number until there is enough activity; then a ring and what changed. */
@Composable
private fun ScoreCard(summary: RecoveryDashboard, enoughData: Boolean, onClick: () -> Unit) {
    val hint = l10n("todayInsightsBody")
    val scoreLabel = scoreLabel(summary)
    val spoken = if (enoughData) {
        l10n("todayScoreA11y", "score" to summary.recoveryScore, "label" to scoreLabel)
    } else {
        l10n("todayPracticeProgress")
    }
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = press,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.pressScale(press).fillMaxWidth().clearAndSetSemantics {
            contentDescription = spoken
            role = Role.Button
            onClick(label = hint) { onClick(); true }
        },
    ) {
        Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val eyebrow = @Composable {
                Text(
                    l10n("todayPracticeProgress"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (!enoughData) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    eyebrow()
                    Text(l10n("todayProgressStartedTitle"), style = MaterialTheme.typography.titleMedium)
                    Muted(l10n("todayProgressPendingBody"))
                }
                return@Column
            }
            val details = @Composable { mod: Modifier ->
                Column(mod, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    eyebrow()
                    Text(
                        l10n(if (summary.hasAnyData) "todaySteadyPractice" else "todayStartGently"),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        deltaText(summary),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (usesLargeText()) {
                ScoreRing(summary.recoveryScore, scoreLabel)
                details(Modifier)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScoreRing(summary.recoveryScore, scoreLabel)
                    Spacer(Modifier.width(18.dp))
                    details(Modifier.weight(1f))
                    Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // The "not a diagnosis" note sits with the full chart on Insights, one tap away.
        }
    }
}

@Composable
private fun scoreLabel(summary: RecoveryDashboard): String {
    val score = summary.recoveryScore
    return l10n(
        when {
            !summary.hasAnyData -> "todayScoreNew"
            score >= 80 -> "todayScoreStrong"
            score >= 60 -> "todayScoreSteady"
            score >= 40 -> "todayScoreBuilding"
            else -> "todayScoreStarting"
        },
    )
}

@Composable
private fun deltaText(summary: RecoveryDashboard): String {
    if (!summary.hasAnyData) return l10n("todayBeginCheckIn")
    val rounded = summary.scoreDelta.value.roundToInt()
    return when {
        rounded == 0 -> l10n("todayNoChange")
        rounded > 0 -> l10n("todayPointsUp", "points" to abs(rounded))
        else -> l10n("todayPointsDown", "points" to abs(rounded))
    }
}

/** `_HomeScoreRing`: 108dp, the score and its label inside. */
@Composable
private fun ScoreRing(score: Int, label: String) {
    // The first time it's seen this session, the ring fills to the score and the number
    // counts up with it.
    val play = rememberFirstShow("today-ring")
    val fill = remember { Animatable(if (play) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (play) {
            delay(Durations.Medium.toLong())
            // An even curve, so the count climbs steadily instead of leaping then crawling.
            fill.animateTo(1f, tween(Durations.Long + 400, easing = FastOutSlowInEasing))
        }
    }
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val accent = MaterialTheme.colorScheme.primary
    val glow = MaterialTheme.colorScheme.inversePrimary
    Box(Modifier.size(108.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            val stroke = 8.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(
                Brush.sweepGradient(listOf(accent, glow, accent)),
                -90f,
                360f * score.coerceIn(0, 100) / 100f * fill.value,
                false,
                Offset(inset, inset),
                arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // The live number is decorative; the card's description already says the score.
            // Equal-width digits, in a box sized for the final number, so nothing shifts as it counts.
            val digits = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
            Box(contentAlignment = Alignment.Center) {
                Text("$score", style = digits, modifier = Modifier.alpha(0f))
                Text("${(score * fill.value).roundToInt()}", style = digits)
            }
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun CalmActivityCard(summary: CalmInsightsSummary, onClick: () -> Unit) {
    val facts = listOfNotNull(
        summary.journalCount.takeIf { it > 0 }?.let { R.drawable.ic_book to l10n("calmJournalActivity", "count" to it) },
        summary.trackedMomentCount.takeIf { it > 0 }?.let { R.drawable.ic_track to l10n("calmTrackedActivity", "count" to it) },
        summary.delayCount.takeIf { it > 0 }?.let { R.drawable.ic_hourglass to l10n("calmDelayActivity", "count" to it) },
        summary.erpPracticeCount.takeIf { it > 0 }?.let { R.drawable.ic_practice to l10n("calmErpActivity", "count" to it) },
        summary.exposureCount.takeIf { it > 0 }?.let { R.drawable.ic_layers to l10n("calmExposureActivity", "count" to it) },
    )
    val title = l10n("calmRecentActivityTitle")
    val value = if (facts.isEmpty()) l10n("calmNoRecentActivity") else facts.joinToString(", ") { it.second }
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = press,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.pressScale(press).fillMaxWidth().clearAndSetSemantics {
            contentDescription = "$title. $value"
            role = Role.Button
        },
    ) {
        Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_leaf), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
            }
            if (facts.isEmpty()) {
                Text(value, style = MaterialTheme.typography.bodyMedium)
            } else {
                for ((icon, text) in facts) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconChip(icon, MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), LocalContentColor.current, size = 32.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProCard(onClick: () -> Unit, onHide: () -> Unit) {
    val hide = l10n("todayHideSevenDays")
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().semantics {
            customActions = listOf(CustomAccessibilityAction(hide) { onHide(); true })
        },
    ) {
        Row(Modifier.padding(start = Keylines.Card, top = 8.dp, bottom = 8.dp, end = Keylines.Card - Keylines.IconButtonInset), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).clickable(onClick = onClick).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_sparkle), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(l10n("todayProTitle"), style = MaterialTheme.typography.titleSmall)
                    Muted(l10n("todayProBody"))
                }
            }
            IconButton(onClick = onHide) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = hide, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** `_ContinuePracticeCard`: the last compulsion delay as a timer to resume, or a start. */
@Composable
private fun ContinuePractice(session: DelaySession?, onClick: () -> Unit) {
    val planned = session?.plannedSeconds ?: 0L
    val actual = session?.actualSeconds ?: 0L
    // With no session yet, Flutter shows an illustrative half-full timer.
    val progress = if (session == null) 0.58f else if (planned > 0) (actual.toFloat() / planned).coerceIn(0f, 1f) else 0f
    val elapsed = if (session == null) "2:30" else clock(actual)
    val total = if (session == null) "5:00" else clock(planned)
    val timerLabel = l10n("todayTimerA11y", "elapsed" to elapsed, "planned" to total)
    val title = l10n(if (session == null) "todayStartErp" else "todayCompulsionDelay")
    val body = l10n(if (session == null) "todayBuildToleranceBody" else "todayResistUrgeBody")
    val action = l10n(if (session == null) "todayStartAction" else "todayResumeAction")
    val large = usesLargeText()

    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = if (large) Alignment.Top else Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).clearAndSetSemantics { contentDescription = timerLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    val track = MaterialTheme.colorScheme.surfaceContainerHighest
                    val ring = MaterialTheme.colorScheme.secondary
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(16.dp)))
                    Canvas(Modifier.size(44.dp)) {
                        val s = 4.dp.toPx()
                        val arc = Size(size.width - s, size.height - s)
                        drawArc(track, 0f, 360f, false, Offset(s / 2, s / 2), arc, style = Stroke(s))
                        drawArc(ring, -90f, 360f * progress, false, Offset(s / 2, s / 2), arc, style = Stroke(s, cap = StrokeCap.Round))
                    }
                    Icon(painterResource(R.drawable.ic_clock), contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Muted(body)
                    Row(
                        Modifier.padding(top = 10.dp).clearAndSetSemantics {},
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            drawStopIndicator = {},
                            gapSize = 0.dp,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("$elapsed / $total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (!large) {
                    Spacer(Modifier.width(12.dp))
                    Button(onClick = onClick) { Text(action) }
                }
            }
            if (large) Button(onClick = onClick) { Text(action) }
        }
    }
}

private fun clock(seconds: Long): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

/** `_QuickActionGrid` as the concept's coloured tiles, two by two. */
@Composable
private fun QuickActionGrid(actions: TodayActions) {
    val colors = MaterialTheme.colorScheme
    val tiles = listOf(
        Tile(R.drawable.ic_edit, l10n("navJournal"), l10n("todayJournalBody"), colors.secondaryContainer, colors.onSecondaryContainer, actions::journal),
        Tile(R.drawable.ic_leaf, l10n("todayStartErp"), l10n("todayBuildToleranceBody"), colors.tertiaryContainer, colors.onTertiaryContainer, actions::erp),
        Tile(R.drawable.ic_layers, l10n("todayExposureTools"), l10n("todayExposureToolsBody"), colors.primaryContainer, colors.primary, actions::erp),
        Tile(R.drawable.ic_insights, l10n("navInsights"), l10n("todayInsightsBody"), colors.surfaceContainerHigh, colors.onSurface, actions::insights),
    )
    BoxWithConstraints {
        val perRow = if (usesLargeText() || maxWidth < 320.dp) 1 else if (maxWidth >= 600.dp) 4 else 2
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (row in tiles.chunked(perRow)) {
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (tile in row) QuickTile(tile, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

private class Tile(
    @DrawableRes val icon: Int,
    val title: String,
    val body: String,
    val container: Color,
    val accent: Color,
    val onClick: () -> Unit,
)

@Composable
private fun QuickTile(tile: Tile, modifier: Modifier) {
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = tile.onClick,
        interactionSource = press,
        color = tile.container,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier.pressScale(press).semantics(mergeDescendants = true) {},
    ) {
        Column(Modifier.padding(16.dp).heightIn(min = 72.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(painterResource(tile.icon), contentDescription = null, tint = tile.accent)
            Spacer(Modifier.height(10.dp))
            // Long compound words ("Expositionswerkzeuge") break at a syllable, with a hyphen.
            Text(tile.title, style = MaterialTheme.typography.titleMedium.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph))
            Muted(tile.body)
        }
    }
}

@Composable
private fun DailyCheckIn(checkedIn: Boolean, onClick: () -> Unit) {
    val title = l10n(if (checkedIn) "todayDailyCheckInComplete" else "todayDailyCheckIn")
    val body = l10n(if (checkedIn) "todayDailyCompleteBody" else "todayDailyBody")
    val action = l10n(if (checkedIn) "todayOpenAction" else "todayCheckInAction")
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        if (usesLargeText()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Muted(body)
                OutlinedButton(onClick = onClick) { Text(action) }
            }
        } else {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconChip(R.drawable.ic_leaf, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary, size = 44.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Muted(body)
                }
                Spacer(Modifier.width(12.dp))
                OutlinedButton(onClick = onClick) { Text(action) }
            }
        }
    }
}

// endregion

// region Building blocks

@Composable
private fun Muted(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(alpha = 0.75f))
}

@Composable
private fun IconChip(@DrawableRes icon: Int, container: Color, tint: Color, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size).background(container, RoundedCornerShape(size / 3)), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(size / 2), tint = tint)
    }
}

/** The concept's list row: an icon chip, a title and a line, a chevron. */
@Composable
private fun ActionRow(@DrawableRes icon: Int, title: String, body: String, onClick: () -> Unit, divider: Boolean = true, inset: Dp = 0.dp) {
    Column {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = inset, vertical = 12.dp)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconChip(icon, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary, size = 44.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (divider) HorizontalDivider(Modifier.padding(start = inset + Keylines.ListTextStart, end = inset), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** A "Suggested for you" row: the tool, what it does, and a Pro tag when it is locked. */
@Composable
private fun ToolSuggestionRow(tool: PatternsTool, pro: Boolean, actions: TodayActions, divider: Boolean) {
    Column {
        Row(
            Modifier.fillMaxWidth().clickable { actions.tool(tool, pro) }.padding(vertical = 12.dp)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconChip(tool.icon, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary, size = 44.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(toolName(tool), style = MaterialTheme.typography.titleMedium)
                Text(toolLine(tool), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (tool.pro && !pro) AccessTag(pro = true, modifier = Modifier.padding(top = 4.dp))
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (divider) HorizontalDivider(Modifier.padding(start = Keylines.ListTextStart), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** "Make Patterns yours": opens the onboarding questions; hidden for good once closed. */
@Composable
private fun InviteCard(onOpen: () -> Unit, onHide: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(start = Keylines.Card, end = Keylines.Card - Keylines.IconButtonInset, top = 8.dp, bottom = Keylines.Card)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    l10n("onboardingText", "key" to "inviteTitle"),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(top = 8.dp).semantics { heading() },
                )
                IconButton(onClick = onHide) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = l10n("closeAction"))
                }
            }
            Text(
                l10n("onboardingText", "key" to "inviteBody"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = Keylines.IconButtonInset),
            )
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onOpen, modifier = Modifier.offset(x = (-12).dp)) {
                Text(l10n("onboardingText", "key" to "inviteAction"))
            }
        }
    }
}

// endregion
