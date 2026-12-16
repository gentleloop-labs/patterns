package com.maskedsyntax.patterns.ui.practice

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.DelayOutcome
import com.maskedsyntax.patterns.data.records.DelaySession
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.ocdType
import com.maskedsyntax.patterns.platform.Reminders
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.CompletionKind
import com.maskedsyntax.patterns.ui.components.QuietCompletionSheet
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.FirstRunActivityResult
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.onboarding.conversation.ValuesBeforeExercise
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import com.maskedsyntax.patterns.ui.tracker.distressColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.maskedsyntax.patterns.ui.theme.screenMargin

private enum class DelayPhase { Setup, Countdown, Reflection }

/** `_DurationPicker._presets`. */
private val delayPresets = listOf(60, 300, 900)

/**
 * `CompulsionDelayFlow` (`lib/mobile/screens/compulsion_delay_screen.dart`): name an urge,
 * choose how long to sit with it, ride out a countdown, then note what happened. Stopping
 * early is always allowed. In first-run mode ([onFirstRunDone] set) it starts at two
 * minutes, saves quietly and hands the before and after urge to the result screen; the
 * notification permission is asked there instead of at the start.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompulsionDelayScreen(
    container: AppContainer,
    onFirstRunDone: ((FirstRunActivityResult) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    val firstRun = onFirstRunDone != null
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val requestPermission = rememberNotificationPermissionRequest()
    val leave = onBack ?: navigator::back

    // Everything survives rotation and process death, the running timer included.
    var phase by rememberSaveable { mutableStateOf(DelayPhase.Setup) }
    var compulsion by rememberSaveable { mutableStateOf("") }
    var urgeBefore by rememberSaveable { mutableIntStateOf(5) }
    var plannedSeconds by rememberSaveable { mutableIntStateOf(if (firstRun) 120 else 300) }
    var custom by rememberSaveable { mutableStateOf(false) }
    var customMinutes by rememberSaveable { mutableIntStateOf(10) }
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var urgeAfter by rememberSaveable { mutableIntStateOf(5) }
    var outcome by rememberSaveable { mutableStateOf<DelayOutcome?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    var completed by rememberSaveable { mutableStateOf(false) }
    var actualSeconds by rememberSaveable { mutableIntStateOf(0) }
    var confirmingStop by rememberSaveable { mutableStateOf(false) }
    var finishing by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    // Up to six recent compulsions, newest first, each once.
    val suggestions by remember(repository) {
        repository.ocdEntries().map { entries ->
            val seen = HashSet<String>()
            entries.asSequence()
                .filter { it.ocdType == OcdType.Compulsion }
                .mapNotNull { it.content?.trim()?.takeIf(String::isNotEmpty) }
                .filter { seen.add(it.lowercase()) }
                .take(6).toList()
        }.catch { emit(emptyList()) }
    }.collectAsStateWithLifecycle(emptyList())

    fun begin() {
        if (compulsion.isBlank()) {
            navigator.showMessage(strings.string("delayNameUrgeValidation"))
            return
        }
        if (custom) plannedSeconds = customMinutes * 60
        // The urge the user named is intentionally not recorded in the event.
        container.events.logFirstCompulsionDelayStarted()
        urgeAfter = urgeBefore
        startedAt = System.currentTimeMillis()
        if (!firstRun) requestPermission()
        phase = DelayPhase.Countdown
    }

    fun finishTimer(ranToEnd: Boolean, haptic: Boolean = true) {
        if (phase != DelayPhase.Countdown) return
        actualSeconds = if (ranToEnd) {
            plannedSeconds
        } else {
            ((System.currentTimeMillis() - startedAt) / 1000).toInt().coerceIn(0, plannedSeconds)
        }
        if (ranToEnd && haptic) view.completionHaptic()
        completed = ranToEnd
        confirmingStop = false
        phase = DelayPhase.Reflection
    }

    fun save() {
        val chosen = outcome
        if (chosen == null) {
            navigator.showMessage(strings.string("delayOutcomeValidation"))
            return
        }
        saving = true
        scope.launch {
            val session = DelaySession(
                compulsion = compulsion.trim(),
                plannedSeconds = plannedSeconds.toLong(),
                actualSeconds = actualSeconds.toLong(),
                completed = if (completed) 1 else 0,
                urgeBefore = urgeBefore.toLong(),
                urgeAfter = urgeAfter.toLong(),
                outcome = chosen.ordinal.toLong(),
                note = note.trim().ifEmpty { null },
                createdAt = DartTimestamp.now(),
            )
            val stored = runCatching { withContext(Dispatchers.IO) { repository.insertDelaySession(session) } }.isSuccess
            if (!stored) {
                saving = false
                navigator.showMessage(strings.string("delaySaveError"))
                return@launch
            }
            container.events.logFirstCompulsionDelayCompleted(ranToCompletion = completed)
            runCatching { container.preferences.recordReviewPracticeCompleted() }
            saving = false
            if (onFirstRunDone != null) {
                onFirstRunDone(FirstRunActivityResult(urgeBefore, urgeAfter))
            } else {
                finishing = true
            }
        }
    }

    when (phase) {
        DelayPhase.Setup -> BackHandler(onBack = leave)
        DelayPhase.Countdown -> BackHandler { confirmingStop = true }
        DelayPhase.Reflection -> Unit
    }

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        val motion = !reduceMotion()
        AnimatedContent(
            phase,
            transitionSpec = {
                if (motion) fadeIn(tween(220)) togetherWith fadeOut(tween(120)) else fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            },
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
            label = "delayPhase",
        ) { current ->
            when (current) {
                DelayPhase.Setup -> FormPage(l10n("delaySetupTitle"), onBack = leave) {
                    SectionIntro("compulsionDelay", container.preferences)
                    Column {
                        QuestionLabel(l10n("delayUrgeQuestion"))
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = compulsion,
                            onValueChange = { compulsion = it },
                            placeholder = { Text(l10n("delayUrgeHint")) },
                            minLines = 1,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (suggestions.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (suggestion in suggestions) {
                                    FilterChip(
                                        selected = compulsion.trim().equals(suggestion, ignoreCase = true),
                                        onClick = { compulsion = suggestion },
                                        label = { Text(suggestion) },
                                    )
                                }
                            }
                        }
                    }
                    UrgeLevel(l10n("delayUrgeBeforeLabel"), urgeBefore) { urgeBefore = it }
                    Column {
                        QuestionLabel(l10n("delayDurationQuestion"))
                        Spacer(Modifier.height(12.dp))
                        val options: List<Pair<Int, String>> =
                            delayPresets.map { it to strings.string("delayMinutes", "count" to it / 60) } +
                                (CUSTOM to strings.string("delayCustomAction"))
                        ChoiceGroup(
                            l10n("delayDurationGroupLabel"),
                            options,
                            selected = if (custom) CUSTOM else plannedSeconds.takeIf { it in delayPresets },
                        ) { choice ->
                            if (choice == CUSTOM) {
                                custom = true
                            } else {
                                custom = false
                                plannedSeconds = choice
                            }
                        }
                        if (custom) {
                            Spacer(Modifier.height(16.dp))
                            LevelCard(
                                label = l10n("delayCustomTitle"),
                                value = customMinutes - 1,
                                onChange = { customMinutes = it + 1 },
                                valueText = l10n("delayMinutes", "count" to customMinutes),
                                spoken = l10n("delayCustomMinutesValue", "count" to customMinutes),
                                valueColor = MaterialTheme.colorScheme.primary,
                                max = 59,
                            )
                        }
                    }
                    if (!firstRun) ValuesBeforeExercise(container)
                    Button(onClick = ::begin, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(l10n("delayBeginAction"), fontWeight = FontWeight.Bold)
                    }
                }
                DelayPhase.Countdown -> Countdown(
                    container = container,
                    startedAt = startedAt,
                    totalMillis = plannedSeconds * 1000L,
                    onFinished = { away -> finishTimer(ranToEnd = true, haptic = !away) },
                    onStop = { confirmingStop = true },
                )
                DelayPhase.Reflection -> FormPage(l10n("delayReflectionTitle"), onBack = null) {
                    Text(
                        l10n("delayReflectionStatus", "status" to if (completed) "completed" else "early"),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    UrgeLevel(l10n("delayUrgeAfterLabel"), urgeAfter) { urgeAfter = it }
                    Column {
                        QuestionLabel(l10n("delayOutcomeQuestion"))
                        Spacer(Modifier.height(12.dp))
                        ChoiceGroup(
                            l10n("delayOutcomeGroupLabel"),
                            DelayOutcome.entries.map { it to strings.string("delayOutcome", "outcome" to it.name.lowercase()) },
                            selected = outcome,
                        ) { outcome = it }
                    }
                    Column {
                        QuestionLabel(l10n("delayNoteLabel"))
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            placeholder = { Text(l10n("delayNoteHint")) },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(l10n(if (saving) "delaySavingAction" else "delaySaveAction"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (confirmingStop && phase == DelayPhase.Countdown) {
        ModalBottomSheet(onDismissRequest = { confirmingStop = false }) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = screenMargin(), end = screenMargin(), bottom = 24.dp)) {
                Text(l10n("delayStopEarlyTitle"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(l10n("delayStopEarlyBody"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                StackOrRow(
                    first = { m -> OutlinedButton(onClick = { confirmingStop = false }, modifier = m.heightIn(min = 52.dp)) { Text(l10n("delayKeepGoingAction")) } },
                    second = { m -> Button(onClick = { finishTimer(ranToEnd = false) }, modifier = m.heightIn(min = 52.dp)) { Text(l10n("delayStopAction")) } },
                )
            }
        }
    }

    if (finishing) {
        QuietCompletionSheet(CompletionKind.CompulsionDelay, onDone = {
            finishing = false
            navigator.returnToToday()
        })
    }
}

private const val CUSTOM = -1

@Composable
private fun UrgeLevel(label: String, value: Int, onChange: (Int) -> Unit) {
    LevelCard(
        label = label,
        value = value,
        onChange = onChange,
        valueText = l10n("trackerDistressShortValue", "value" to value),
        spoken = l10n("delayUrgeValue", "value" to value),
        valueColor = distressColor(value),
    )
}

/** Two buttons side by side, or one above the other at large text or in a narrow space. */
@Composable
internal fun StackOrRow(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    BoxWithConstraints {
        if (stacksControls() || maxWidth < 300.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                first(Modifier.weight(1f))
                second(Modifier.weight(1f))
            }
        }
    }
}

/** A scrolling form under a [PracticeHeader], centred and no wider than 640dp. */
@Composable
internal fun FormPage(
    title: String,
    onBack: (() -> Unit)?,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        PracticeHeader(title, onBack, subtitle, actions)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = screenMargin(), end = screenMargin(), top = 6.dp, bottom = 28.dp),
                verticalArrangement = FormSpacing,
            ) { content() }
        }
    }
}

/** `_buildCountdown`: the ring, the time left, and a way to stop. */
@Composable
private fun Countdown(
    container: AppContainer,
    startedAt: Long,
    totalMillis: Long,
    onFinished: (whileAway: Boolean) -> Unit,
    onStop: () -> Unit,
) {
    val elapsed by rememberPracticeElapsed(startedAt, totalMillis, onFinished)
    PracticeTimerNotification(container, Reminders.PAUSE_TIMER_ID, startedAt + totalMillis)
    val remaining = totalMillis - elapsed
    val display = formatRemaining(remaining)
    val spoken = l10n("timerRemaining", "time" to display)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            l10n("delayCountdownTitle"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            l10n("delayCountdownBody"),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(40.dp))
        Box(
            Modifier.semantics {
                contentDescription = spoken
                if (remaining <= 0) liveRegion = LiveRegionMode.Polite
            },
        ) {
            TimerRing(remainingFraction = remaining.toFloat() / totalMillis, size = 240.dp) {
                Text(
                    display,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
        Spacer(Modifier.height(40.dp))
        OutlinedButton(onClick = onStop, modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().heightIn(min = 52.dp)) {
            Text(l10n("delayStopAction"))
        }
    }
}
