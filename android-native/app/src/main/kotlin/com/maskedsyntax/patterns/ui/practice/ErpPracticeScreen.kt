package com.maskedsyntax.patterns.ui.practice

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.DelayOutcome
import com.maskedsyntax.patterns.data.records.ErpExercisePlan
import com.maskedsyntax.patterns.data.records.ErpExerciseSession
import com.maskedsyntax.patterns.platform.Reminders
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.CompletionKind
import com.maskedsyntax.patterns.ui.components.QuietCompletionSheet
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.FirstRunActivityResult
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.onboarding.conversation.ValuesBeforeExercise
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.theme.screenMargin

private enum class ErpPhase { Setup, Countdown, Reflection }

/**
 * `ErpPlanPracticeFlow` for a saved plan ([planId]) or, in first run, the ready-made plan
 * ([firstRunPlan] with [onFirstRunDone]): rate the anxiety, practise for the plan's time,
 * then reflect. Stopping early is always allowed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ErpPracticeScreen(
    container: AppContainer,
    planId: Long?,
    firstRunPlan: ErpExercisePlan? = null,
    onFirstRunDone: ((FirstRunActivityResult) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val requestPermission = rememberNotificationPermissionRequest()
    val leave = onBack ?: navigator::back
    fun t(key: String) = strings.string("erpFlowText", "key" to key)

    var plan by remember { mutableStateOf(firstRunPlan) }
    var missing by remember { mutableStateOf(false) }
    LaunchedEffect(planId) {
        if (firstRunPlan != null || planId == null) return@LaunchedEffect
        plan = runCatching {
            withContext(Dispatchers.IO) { repository.activeErpPlans().first().firstOrNull { it.id == planId } }
        }.getOrNull()
        missing = plan == null
    }

    var phase by rememberSaveable { mutableStateOf(ErpPhase.Setup) }
    var before by rememberSaveable { mutableIntStateOf(5) }
    var after by rememberSaveable { mutableIntStateOf(5) }
    var outcome by rememberSaveable { mutableStateOf<DelayOutcome?>(null) }
    var whatHappened by rememberSaveable { mutableStateOf("") }
    var learning by rememberSaveable { mutableStateOf("") }
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var completed by rememberSaveable { mutableStateOf(false) }
    var actualSeconds by rememberSaveable { mutableIntStateOf(0) }
    var confirmingStop by rememberSaveable { mutableStateOf(false) }
    var finishing by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    val current = plan
    val planned = (current?.defaultSeconds ?: 0L).toInt()

    fun begin() {
        container.events.logErpSessionStarted()
        after = before
        startedAt = System.currentTimeMillis()
        if (onFirstRunDone == null) requestPermission()
        phase = ErpPhase.Countdown
    }

    fun finishTimer(ranToEnd: Boolean, haptic: Boolean = true) {
        if (phase != ErpPhase.Countdown) return
        actualSeconds = if (ranToEnd) planned else ((System.currentTimeMillis() - startedAt) / 1000).toInt().coerceIn(0, planned)
        if (ranToEnd && haptic) view.completionHaptic()
        completed = ranToEnd
        confirmingStop = false
        phase = ErpPhase.Reflection
    }

    fun save() {
        val p = plan ?: return
        val chosen = outcome ?: return navigator.showMessage(t("outcomeValidation"))
        saving = true
        scope.launch {
            val session = ErpExerciseSession(
                planId = p.id,
                exerciseId = p.exerciseId,
                exerciseTitle = p.exerciseTitle,
                triggerOrExposure = p.triggerOrExposure,
                fearPrediction = p.fearPrediction,
                preventionCommitment = p.preventionCommitment,
                plannedSeconds = p.defaultSeconds,
                actualSeconds = actualSeconds.toLong(),
                completed = if (completed) 1 else 0,
                anxietyBefore = before.toLong(),
                anxietyAfter = after.toLong(),
                outcome = chosen.ordinal.toLong(),
                whatHappened = whatHappened.trim(),
                learning = learning.trim(),
                createdAt = DartTimestamp.now(),
            )
            val stored = runCatching { withContext(Dispatchers.IO) { repository.insertErpSession(session) } }.isSuccess
            if (!stored) {
                saving = false
                return@launch navigator.showMessage(t("saveError"))
            }
            // Milestone only: the exposure text, predictions and reflections stay on the device.
            container.events.logFirstExposureCompleted(ranToCompletion = completed)
            runCatching { container.preferences.recordReviewPracticeCompleted() }
            saving = false
            if (onFirstRunDone != null) onFirstRunDone(FirstRunActivityResult(before, after)) else finishing = true
        }
    }

    when (phase) {
        ErpPhase.Setup -> BackHandler(onBack = leave)
        ErpPhase.Countdown -> BackHandler { confirmingStop = true }
        // Flutter's back arrow here goes back to the start of the practice.
        ErpPhase.Reflection -> BackHandler { phase = ErpPhase.Setup }
    }

    val title = current?.let { erpExerciseTitle(strings, it.exerciseId, it.exerciseTitle) }.orEmpty()
    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        val motion = !reduceMotion()
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            if (current == null) {
                Column(Modifier.fillMaxSize()) {
                    PracticeHeader("", leave)
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (missing) Text(strings.string("erpPlanText", "key" to "plansError")) else CircularProgressIndicator()
                    }
                }
                return@Box
            }
            AnimatedContent(
                phase,
                transitionSpec = {
                    if (motion) fadeIn(tween(220)) togetherWith fadeOut(tween(120)) else fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                },
                label = "erpPhase",
            ) { step ->
                when (step) {
                    ErpPhase.Setup -> FormPage(title, onBack = leave) {
                        ErpIconBadge(ErpTemplate.of(current.exerciseId))
                        PlanReview(current)
                        IntensityCard(t("anxietyBefore"), before) { before = it }
                        LabeledBox(t("duration"), formatRemaining(planned * 1000L))
                        if (firstRunPlan == null) ValuesBeforeExercise(container)
                        Button(onClick = ::begin, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text(t("start"), fontWeight = FontWeight.Bold)
                        }
                    }
                    ErpPhase.Countdown -> ErpCountdown(
                        container = container,
                        title = title,
                        commitment = current.preventionCommitment.orEmpty(),
                        startedAt = startedAt,
                        totalMillis = planned * 1000L,
                        onFinished = { away -> finishTimer(ranToEnd = true, haptic = !away) },
                        onStop = { confirmingStop = true },
                    )
                    ErpPhase.Reflection -> FormPage(t("reflectionTitle"), onBack = { phase = ErpPhase.Setup }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                l10n("erpReflectionStatus", "status" to if (completed) "completed" else "early"),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(t("reflectionBody"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        PlanReview(current)
                        IntensityCard(t("anxietyAfter"), after) { after = it }
                        Column {
                            QuestionLabel(t("outcomeQuestion"))
                            Spacer(Modifier.height(12.dp))
                            ChoiceGroup(
                                l10n("delayOutcomeGroupLabel"),
                                DelayOutcome.entries.map { it to strings.string("erpOutcome", "outcome" to it.name.lowercase()) },
                                selected = outcome,
                            ) { outcome = it }
                        }
                        LabeledField(t("whatHappened"), t("whatHappenedHint"), whatHappened, minLines = 3) { whatHappened = it }
                        LabeledField(t("learning"), t("learningHint"), learning, minLines = 3) { learning = it }
                        Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text(t(if (saving) "saving" else "save"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (confirmingStop && phase == ErpPhase.Countdown) {
        ModalBottomSheet(onDismissRequest = { confirmingStop = false }) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = screenMargin(), end = screenMargin(), bottom = 24.dp)) {
                Text(t("stopTitle"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(t("stopBody"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                StackOrRow(
                    first = { m -> OutlinedButton(onClick = { confirmingStop = false }, modifier = m.heightIn(min = 52.dp)) { Text(t("keepGoing")) } },
                    second = { m -> Button(onClick = { finishTimer(ranToEnd = false) }, modifier = m.heightIn(min = 52.dp)) { Text(t("stop")) } },
                )
            }
        }
    }

    if (finishing) {
        QuietCompletionSheet(CompletionKind.Erp, onDone = {
            finishing = false
            navigator.returnToToday()
        })
    }
}

/** `_RatingCard`: the intensity, read out as "Intensity 4 out of 10". */
@Composable
private fun IntensityCard(label: String, value: Int, onChange: (Int) -> Unit) {
    LevelCard(
        label = label,
        value = value,
        onChange = onChange,
        valueText = l10n("trackerDistressShortValue", "value" to value),
        spoken = l10n("erpIntensityValue", "value" to value),
        valueColor = MaterialTheme.colorScheme.primary,
    )
}

/** `_PlanReviewCard`: the situation, the prediction (if any) and the response to resist. */
@Composable
private fun PlanReview(plan: ErpExercisePlan) {
    val strings = LocalStrings.current
    fun t(key: String) = strings.string("erpFlowText", "key" to key)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ReviewLine(t("exposure"), plan.triggerOrExposure.orEmpty())
            plan.fearPrediction?.takeIf { it.isNotEmpty() }?.let { ReviewLine(t("prediction"), it) }
            ReviewLine(t("commitment"), plan.preventionCommitment.orEmpty())
        }
    }
}

@Composable
private fun ReviewLine(label: String, value: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

/** `_CommitmentCard`: a gold label above a line of text. */
@Composable
private fun LabeledBox(label: String, text: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.padding(Keylines.Card)) { ReviewLine(label, text) }
    }
}

/** `_buildCountdown`: the ring with its cue, the response being resisted, and Stop early. */
@Composable
private fun ErpCountdown(
    container: AppContainer,
    title: String,
    commitment: String,
    startedAt: Long,
    totalMillis: Long,
    onFinished: (whileAway: Boolean) -> Unit,
    onStop: () -> Unit,
) {
    val strings = LocalStrings.current
    fun t(key: String) = strings.string("erpFlowText", "key" to key)
    val elapsed by rememberPracticeElapsed(startedAt, totalMillis, onFinished)
    PracticeTimerNotification(container, Reminders.ERP_TIMER_ID, startedAt + totalMillis, "erpWindowCompleteTitle", "erpWindowCompleteBody")
    val remaining = totalMillis - elapsed
    val display = formatRemaining(remaining)
    val spoken = l10n("timerRemaining", "time" to display)
    Column(Modifier.fillMaxSize()) {
        PracticeHeader(title, onStop)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = screenMargin(), vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.semantics { contentDescription = spoken; if (remaining <= 0) liveRegion = LiveRegionMode.Polite }) {
                    TimerRing(remainingFraction = remaining.toFloat() / totalMillis, size = 240.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clearAndSetSemantics {}) {
                            Text(display, fontSize = 52.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(t("countdownCue"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(26.dp))
                LabeledBox(t("resisting"), commitment)
                Spacer(Modifier.height(18.dp))
                Text(t("countdownBody"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        OutlinedButton(
            onClick = onStop,
            modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp).fillMaxWidth()
                .padding(horizontal = screenMargin(), vertical = 16.dp).heightIn(min = 52.dp),
        ) { Text(t("stopEarly")) }
    }
}
