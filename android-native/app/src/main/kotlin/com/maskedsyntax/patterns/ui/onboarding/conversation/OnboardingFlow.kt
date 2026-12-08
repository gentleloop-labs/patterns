package com.maskedsyntax.patterns.ui.onboarding.conversation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.onboarding.OnboardingAnswers
import com.maskedsyntax.patterns.data.onboarding.OnboardingPath
import com.maskedsyntax.patterns.data.onboarding.OnboardingQuestions
import com.maskedsyntax.patterns.data.onboarding.OnboardingRecommendations
import com.maskedsyntax.patterns.data.onboarding.OnboardingScreen
import com.maskedsyntax.patterns.data.onboarding.PatternsTool
import com.maskedsyntax.patterns.data.onboarding.ProductInterest
import com.maskedsyntax.patterns.data.onboarding.QuestionId
import com.maskedsyntax.patterns.data.prefs.AnalyticsConsentDecision
import com.maskedsyntax.patterns.ui.components.DoodleMascot
import com.maskedsyntax.patterns.ui.components.DoodlePose
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import kotlinx.coroutines.launch

/** How the conversation ends, for the app shell to act on. */
sealed interface OnboardingExit {
    /** "Go to my space". */
    data object Home : OnboardingExit

    /** A toolkit card: open [tool] (or, for a locked Pro tool, the paywall for it). */
    data class Tool(val tool: PatternsTool) : OnboardingExit

    /** "Need immediate access to tools?": the activity-first choices. */
    data object ImmediateAccess : OnboardingExit

    /** "Import existing data". */
    data object Import : OnboardingExit

    /** The support link on the privacy step: the emergency toolkit, now. */
    data object Support : OnboardingExit
}

/** Doodle stays at or under the pose images' sharp size. */
private val DoodleSize = 96.dp

/**
 * The conversational onboarding: welcome, six questions each followed by a response, why
 * Patterns exists, privacy, the Pro step when purchases work, and a toolkit that opens a real
 * tool. The screen and every answer are saved as they change, so closing the app resumes here.
 */
@Composable
fun ConversationOnboarding(container: AppContainer, onExit: (OnboardingExit) -> Unit) {
    val progress = container.onboarding
    val events = container.events
    val scope = rememberCoroutineScope()

    var answers by remember { mutableStateOf(storedAnswers(container)) }
    var skipped by remember { mutableStateOf(progress.skippedPersonalisation) }
    val paywallAvailable = remember { container.purchases.isAvailable && !container.preferences.proUnlocked }
    val path = OnboardingPath(answers, skipped, paywallAvailable)
    var screen by remember { mutableStateOf(path.resume(progress.screen)) }
    var analytics by remember { mutableStateOf(container.preferences.analyticsConsent == AnalyticsConsentDecision.Granted) }

    LaunchedEffect(Unit) {
        events.logOnboardingStarted()
        if (screen != OnboardingScreen.Welcome) events.logOnboardingResumed(path.stepOf(screen))
    }
    LaunchedEffect(screen) { events.logOnboardingStepViewed(path.stepOf(screen)) }

    fun go(to: OnboardingScreen, from: OnboardingPath = path) {
        val fromStep = from.stepOf(screen)
        if (from.stepOf(to) > fromStep) events.logOnboardingStepCompleted(fromStep)
        progress.screen = to
        screen = to
    }

    fun next(updated: OnboardingPath = path) {
        updated.next(screen)?.let { go(it, updated) }
    }

    fun back() {
        path.previous(screen)?.let { previous ->
            progress.screen = previous
            screen = previous
        }
    }

    fun saveAnswer(id: QuestionId, values: List<String>): OnboardingPath {
        if (id.health) container.healthProfile.set(id, values) else container.productInterests.answers = values
        answers = answers + (id to values)
        return OnboardingPath(answers, skipped, paywallAvailable)
    }

    fun skipAll() {
        events.logOnboardingSkipped(path.stepOf(screen))
        skipped = true
        progress.skippedPersonalisation = true
        val updated = OnboardingPath(answers, true, paywallAvailable)
        go(OnboardingScreen.Why, updated)
    }

    fun finish(exit: OnboardingExit) {
        if (exit is OnboardingExit.Home || exit is OnboardingExit.Tool) {
            events.logOnboardingStepCompleted(path.totalSteps)
            events.logOnboardingCompleted("conversation")
            if (exit is OnboardingExit.Tool) events.logFirstToolLaunched()
        }
        // Immediate access completes only once a choice is made there; Back returns here.
        if (exit is OnboardingExit.ImmediateAccess) events.logOnboardingImmediateAccess() else progress.completed = true
        progress.screen = null
        onExit(exit)
    }

    fun saveConsent(share: Boolean) {
        val preferences = container.preferences
        preferences.analyticsConsent = if (share) AnalyticsConsentDecision.Granted else AnalyticsConsentDecision.Declined
        preferences.usageAnalyticsEnabled = share
        scope.launch {
            runCatching { container.usageAnalytics?.setCollectionEnabled(share) }
            if (share) {
                events.logOnboardingConsentGranted(skippedPersonalisation = skipped)
                container.flushAnalytics()
            }
        }
    }

    BackHandler(enabled = screen != OnboardingScreen.Welcome) { back() }

    val motion = !reduceMotion()
    val questionsLeft = !skipped && (screen is OnboardingScreen.Question || screen is OnboardingScreen.Response)
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (screen != OnboardingScreen.Welcome) {
            OnboardingTopBar(
                step = path.stepOf(screen),
                total = path.totalSteps,
                onBack = ::back,
                onSkipAll = if (questionsLeft) ::skipAll else null,
            )
        }
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                if (!motion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    val forward = path.screens.indexOf(targetState) >= path.screens.indexOf(initialState)
                    val d = if (forward) 1 else -1
                    (slideInHorizontally(tween(300)) { d * it / 5 } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(300)) { -d * it / 5 } + fadeOut(tween(180)))
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "onboarding",
        ) { current ->
            when (current) {
                OnboardingScreen.Welcome -> WelcomePage(
                    onStart = { next() },
                    onImmediate = { finish(OnboardingExit.ImmediateAccess) },
                    onImport = { finish(OnboardingExit.Import) },
                )
                is OnboardingScreen.Question -> {
                    val question = OnboardingQuestions.of(current.id)
                    QuestionPage(
                        question = question,
                        initial = answers[current.id].orEmpty(),
                        onContinue = { values -> next(saveAnswer(current.id, values)) },
                        onSkip = if (question.optional) {
                            { next(saveAnswer(current.id, emptyList())) }
                        } else {
                            null
                        },
                    )
                }
                is OnboardingScreen.Response -> {
                    val response = OnboardingQuestions.responseFor(current.id, answers[current.id])
                    if (response != null) ResponsePage(response, onContinue = { next() })
                }
                OnboardingScreen.Why -> WhyPage(onContinue = { next() })
                OnboardingScreen.Privacy -> PrivacyPage(
                    analytics = analytics,
                    onAnalytics = { analytics = it },
                    onSupport = { saveConsent(analytics); finish(OnboardingExit.Support) },
                    onContinue = { saveConsent(analytics); next() },
                )
                OnboardingScreen.Paywall -> OnboardingPaywallPage(
                    gateway = container.purchases,
                    events = events,
                    // Only explicit tool interests, and none when the questions were skipped.
                    interests = if (skipped) emptySet() else container.productInterests.interests.toSet(),
                    onDone = { next() },
                )
                OnboardingScreen.Toolkit -> ToolkitPage(
                    tools = OnboardingRecommendations.toolkit(
                        if (skipped) emptyMap() else answers,
                        pro = container.preferences.proUnlocked,
                    ),
                    personalised = !skipped,
                    pro = container.preferences.proUnlocked,
                    onTool = { finish(OnboardingExit.Tool(it)) },
                    onHome = { finish(OnboardingExit.Home) },
                )
            }
        }
    }
}

internal fun storedAnswers(container: AppContainer): OnboardingAnswers =
    container.healthProfile.answers() + (QuestionId.Interests to container.productInterests.answers)

@Composable
private fun WelcomePage(onStart: () -> Unit, onImmediate: () -> Unit, onImport: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OnboardingPage {
        Text(
            l10n("appTitle"),
            style = MaterialTheme.typography.titleLarge,
            color = colors.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 20.dp),
        )
        DoodleMascot(DoodlePose.Wave, DoodleSize, Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.size(28.dp))
        Text(
            ot("welcomeHeadline"),
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 40.sp),
            color = colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.size(12.dp))
        Text(
            ot("welcomeBody"),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 26.sp),
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.size(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = colors.secondary, modifier = Modifier.size(19.dp))
            Text(ot("privacyLine"), style = MaterialTheme.typography.bodyMedium, color = colors.secondary)
        }
        Spacer(Modifier.weight(1f).heightIn(min = 28.dp))
        PrimaryAction(l10n("getStartedAction"), onClick = onStart)
        SecondaryAction(ot("immediateAccess"), onClick = onImmediate)
        SecondaryAction(l10n("importExistingDataAction"), onClick = onImport)
        Text(
            l10n("onboardingSafetyFootnote"),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        )
    }
}

/** A question: its options, Continue once something is chosen, and Skip when optional. */
@Composable
internal fun QuestionPage(
    question: com.maskedsyntax.patterns.data.onboarding.OnboardingQuestion,
    initial: List<String>,
    onContinue: (List<String>) -> Unit,
    onSkip: (() -> Unit)?,
    continueLabel: String = ot("continue"),
) {
    // Survives rotation; the saved answer is the starting point when coming back.
    var selection by rememberSaveable(question.id) { mutableStateOf(initial) }
    val interests = question.id == QuestionId.Interests
    OnboardingPage(
        actions = {
            PrimaryAction(continueLabel, enabled = selection.isNotEmpty()) { onContinue(selection) }
            if (onSkip != null) SecondaryAction(ot("skip"), onClick = onSkip)
        },
    ) {
        Spacer(Modifier.size(16.dp))
        PageTitle(oq(question.titleKey))
        Spacer(Modifier.size(8.dp))
        PageBody(oq(question.hintKey))
        Spacer(Modifier.size(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (option in question.options) {
                val interest = if (interests) ProductInterest.fromStored(option) else null
                OptionCard(
                    title = oo(question.optionKey(option)),
                    detail = interest?.let { oo("interests_${it.stored}Detail") },
                    icon = interest?.icon,
                    selected = option in selection,
                    multi = question.multi,
                    onClick = { selection = question.toggle(selection, option) },
                    trailing = interest?.let { i -> { InterestTags(i) } },
                )
            }
        }
    }
}

/** Free, Pro, or both, for an interest that spans free and Pro tools. */
@Composable
private fun InterestTags(interest: ProductInterest) {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (interest.tools.any { !it.pro }) AccessTag(pro = false)
        if (interest.hasPro) AccessTag(pro = true)
    }
}

/** What Patterns says back: Doodle, a title, a short body, and sometimes tools or a preview. */
@Composable
internal fun ResponsePage(
    response: com.maskedsyntax.patterns.data.onboarding.OnboardingResponse,
    onContinue: () -> Unit,
    continueLabel: String = ot("continue"),
) {
    OnboardingPage(
        actions = {
            PrimaryAction(continueLabel, onClick = onContinue)
        },
    ) {
        Spacer(Modifier.size(20.dp))
        DoodleMascot(response.pose.doodle, DoodleSize)
        Spacer(Modifier.size(20.dp))
        PageTitle(orr(response.titleKey))
        Spacer(Modifier.size(10.dp))
        PageBody(orr(response.bodyKey))
        if (response.tools.isNotEmpty()) {
            Spacer(Modifier.size(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (tool in response.tools) ToolRow(tool, showAccess = true)
            }
        }
        for (preview in response.previews) {
            Spacer(Modifier.size(16.dp))
            ToolPreviewCard(preview)
        }
    }
}

/** A tool's icon, name and one line, with its Free or Pro label. */
@Composable
internal fun ToolRow(tool: PatternsTool, showAccess: Boolean, locked: Boolean = false, onClick: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val texts: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(toolName(tool), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(toolLine(tool), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
    val marks: @Composable () -> Unit = {
        if (showAccess) AccessTag(tool.pro)
        if (locked) Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
        if (onClick != null) {
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
    // As on the option cards: at large text sizes the words get the full width.
    val stacked = LocalDensity.current.fontScale > 1.3f
    val content: @Composable () -> Unit = {
        if (stacked) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconBadge(tool.icon, size = 40)
                    Spacer(Modifier.weight(1f))
                    marks()
                }
                texts(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconBadge(tool.icon, size = 40)
                texts(Modifier.weight(1f))
                marks()
            }
        }
    }
    val shape = RoundedCornerShape(20.dp)
    val cardColors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow)
    if (onClick != null) {
        Card(onClick = onClick, shape = shape, colors = cardColors, modifier = Modifier.fillMaxWidth()) { content() }
    } else {
        Card(shape = shape, colors = cardColors, modifier = Modifier.fillMaxWidth()) { content() }
    }
}

/** Step 8: the founder's own words. */
@Composable
private fun WhyPage(onContinue: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OnboardingPage(
        actions = {
            PrimaryAction(ot("continue"), onClick = onContinue)
        },
    ) {
        Spacer(Modifier.size(20.dp))
        DoodleMascot(DoodlePose.Rest, DoodleSize)
        Spacer(Modifier.size(20.dp))
        PageTitle(ot("whyHeadline"))
        Spacer(Modifier.size(14.dp))
        for (key in listOf("whyBody1", "whyBody2", "whyBody3")) {
            PageBody(ot(key))
            Spacer(Modifier.size(12.dp))
        }
        Text(
            ot("whySignature"),
            style = MaterialTheme.typography.bodyLarge,
            fontStyle = FontStyle.Italic,
            color = colors.onSurface,
        )
    }
}

/** Step 9: what stays on the device, the analytics choice (off unless turned on), and safety. */
@Composable
private fun PrivacyPage(analytics: Boolean, onAnalytics: (Boolean) -> Unit, onSupport: () -> Unit, onContinue: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OnboardingPage(
        actions = {
            PrimaryAction(ot("continue"), onClick = onContinue)
        },
    ) {
        Spacer(Modifier.size(20.dp))
        DoodleMascot(DoodlePose.Neutral, DoodleSize)
        Spacer(Modifier.size(20.dp))
        PageTitle(ot("privacyHeadline"))
        Spacer(Modifier.size(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (key in listOf("privacyNoAccount", "privacyLocal", "privacyAnswers", "privacyNoSync", "privacyControl")) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = colors.primary, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                    Text(ot(key), style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                }
            }
        }
        Spacer(Modifier.size(20.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth().toggleable(value = analytics, role = Role.Switch, onValueChange = onAnalytics),
        ) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(ot("analyticsTitle"), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(ot("analyticsBody"), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                // The row handles the tap and TalkBack; the switch only shows the state.
                Switch(checked = analytics, onCheckedChange = null)
            }
        }
        Spacer(Modifier.size(20.dp))
        Text(ot("safetyBody"), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        SecondaryAction(ot("safetyAction"), onClick = onSupport)
    }
}

/** Step 11: a few real tools to start with, and the way home. */
@Composable
private fun ToolkitPage(
    tools: List<PatternsTool>,
    personalised: Boolean,
    pro: Boolean,
    onTool: (PatternsTool) -> Unit,
    onHome: () -> Unit,
) {
    OnboardingPage(
        actions = {
            PrimaryAction(ot("goToSpace"), onClick = onHome)
        },
    ) {
        Spacer(Modifier.size(20.dp))
        DoodleMascot(DoodlePose.Walk, DoodleSize)
        Spacer(Modifier.size(20.dp))
        PageTitle(ot("toolkitHeadline"))
        Spacer(Modifier.size(10.dp))
        PageBody(ot(if (personalised) "toolkitBody" else "toolkitStandardBody"))
        Spacer(Modifier.size(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (tool in tools) {
                val locked = tool.pro && !pro
                ToolRow(tool, showAccess = tool.pro, locked = locked, onClick = { onTool(tool) })
            }
        }
    }
}

