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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.painterResource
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
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.local
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.UrgeSurfSession
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.rememberDates
import com.maskedsyntax.patterns.ui.theme.reduceMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.theme.screenMargin

/** `UrgeSurfScreen`: start a surf, and the surfs recorded so far. */
@Composable
fun UrgeSurfScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    fun t(key: String) = strings.string("urgeSurfText", "key" to key)
    val sessions by remember(repository) { repository.urgeSurfSessions().loadable() }.collectAsStateWithLifecycle(Loadable.Loading)

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            FormPage(t("title"), onBack = navigator::back) {
                Text(t("subtitle"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SectionIntro("urgeSurf", container.preferences)
                Button(onClick = { navigator.open(Route.UrgeSurfFlow()) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Icon(painterResource(R.drawable.ic_waves), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t("startAction"), fontWeight = FontWeight.Bold)
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        t("historyTitle"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    when (val current = sessions) {
                        Loadable.Loading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        Loadable.Failed -> Text(t("loadError"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        is Loadable.Ready -> if (current.items.isEmpty()) {
                            Text(t("emptyHistory"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            current.items.forEach { SurfCard(it) }
                        }
                    }
                }
            }
        }
    }
}

/** `_SurfCard`: what the urge was, when, and how it moved. */
@Composable
private fun SurfCard(session: UrgeSurfSession) {
    val strings = LocalStrings.current
    val dates = rememberDates()
    val seconds = (session.durationSeconds ?: 0L).toInt()
    val trigger = session.trigger.orEmpty().ifEmpty { strings.string("urgeSurfText", "key" to "triggerFallback") }
    val duration = strings.string("urgeSurfRecordedDuration", "minutes" to seconds / 60, "seconds" to seconds % 60)
    val summary = strings.string(
        "urgeSurfHistorySummary",
        "initial" to (session.initialUrge ?: 0L),
        "peak" to (session.peakUrge ?: 0L),
        "finalLevel" to (session.finalUrge ?: 0L),
        "duration" to duration,
    )
    val date = session.datetime?.local(ZoneId.systemDefault())?.let { dates.monthDay(it.toLocalDate()) }.orEmpty()
    val spoken = strings.string("urgeSurfSessionSemantics", "trigger" to trigger, "date" to date, "summary" to summary)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken },
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(trigger, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private enum class SurfPhase { Setup, Surfing, Reflection }

private val surfDurations = listOf(60, 180, 300)

/**
 * `UrgeSurfFlow`: rate the urge, observe it for one, three or five minutes while noting how
 * strong it is, then record where it ended. From the emergency toolkit ([record] false)
 * nothing is saved.
 */
@Composable
fun UrgeSurfFlowScreen(record: Boolean) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    fun t(key: String) = strings.string("urgeSurfText", "key" to key)
    fun rating(value: Int) = strings.string("urgeSurfRating", "value" to value)

    var phase by rememberSaveable { mutableStateOf(SurfPhase.Setup) }
    var trigger by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var initial by rememberSaveable { mutableIntStateOf(6) }
    var current by rememberSaveable { mutableIntStateOf(6) }
    var final by rememberSaveable { mutableIntStateOf(4) }
    var peak by rememberSaveable { mutableIntStateOf(6) }
    var planned by rememberSaveable { mutableIntStateOf(180) }
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var actualSeconds by rememberSaveable { mutableIntStateOf(0) }
    var timerEnded by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    fun begin() {
        current = initial
        peak = initial
        final = initial
        startedAt = System.currentTimeMillis()
        phase = SurfPhase.Surfing
    }

    fun finish(ranToEnd: Boolean) {
        if (phase != SurfPhase.Surfing) return
        actualSeconds = if (ranToEnd) planned else ((System.currentTimeMillis() - startedAt) / 1000).toInt().coerceIn(0, planned)
        view.completionHaptic()
        timerEnded = ranToEnd
        phase = SurfPhase.Reflection
    }

    fun save() {
        saving = true
        scope.launch {
            var saved = true
            if (record) {
                val now = DartTimestamp.now()
                val session = UrgeSurfSession(
                    datetime = now,
                    trigger = trigger.trim(),
                    initialUrge = initial.toLong(),
                    peakUrge = peak.toLong(),
                    finalUrge = final.toLong(),
                    durationSeconds = (if (actualSeconds == 0) planned else actualSeconds).toLong(),
                    note = note.trim().ifEmpty { null },
                    createdAt = now,
                )
                saved = runCatching { withContext(Dispatchers.IO) { repository.insertUrgeSurfSession(session) } }.isSuccess
            }
            val message = t(if (!saved) "saveError" else if (record) "saveSuccess" else "finishSuccess")
            if (!saved) {
                saving = false
                return@launch navigator.showMessage(message)
            }
            navigator.back()
            navigator.showMessage(message)
        }
    }

    // Leaving mid-surf is the same as "Done for now", as Flutter's flow has no stop sheet.
    when (phase) {
        SurfPhase.Setup -> BackHandler(onBack = navigator::back)
        SurfPhase.Surfing -> BackHandler { finish(ranToEnd = false) }
        SurfPhase.Reflection -> BackHandler(onBack = navigator::back)
    }

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        val motion = !reduceMotion()
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            AnimatedContent(
                phase,
                transitionSpec = {
                    if (motion) fadeIn(tween(220)) togetherWith fadeOut(tween(120)) else fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                },
                label = "surfPhase",
            ) { step ->
                when (step) {
                    SurfPhase.Setup -> FormPage(t("setupTitle"), onBack = navigator::back) {
                        LabeledField(t("triggerLabel"), t("triggerHint"), trigger, minLines = 1) { trigger = it }
                        LevelCard(t("initialUrgeLabel"), initial, { initial = it }, rating(initial), rating(initial), MaterialTheme.colorScheme.primary)
                        Column {
                            QuestionLabel(t("durationQuestion"))
                            Spacer(Modifier.height(12.dp))
                            ChoiceGroup(
                                t("durationQuestion"),
                                surfDurations.map { it to strings.string("urgeSurfDuration", "minutes" to it / 60) },
                                selected = planned,
                            ) { planned = it }
                        }
                        Button(onClick = ::begin, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text(t("begin"), fontWeight = FontWeight.Bold)
                        }
                    }
                    SurfPhase.Surfing -> Surfing(
                        startedAt = startedAt,
                        plannedSeconds = planned,
                        current = current,
                        onCurrent = { current = it; if (it > peak) peak = it },
                        onFinished = { finish(ranToEnd = true) },
                        onDone = { finish(ranToEnd = false) },
                    )
                    SurfPhase.Reflection -> FormPage(t("reflectionTitle"), onBack = null) {
                        if (timerEnded) {
                            // `SemanticsService.sendAnnouncement(timerComplete)`.
                            Text(
                                t("timerComplete"),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(Keylines.Card).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(t("waveTitle"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    strings.string("urgeSurfWaveSummary", "initial" to initial, "peak" to peak),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        LevelCard(t("finalUrgeLabel"), final, { final = it }, rating(final), rating(final), MaterialTheme.colorScheme.primary)
                        LabeledField(t("noteLabel"), t("noteHint"), note) { note = it }
                        Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            if (saving) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text(t(if (record) "saveAction" else "finishAction"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** `_buildSurfing`: the observe timer and the urge as it is now. */
@Composable
private fun Surfing(
    startedAt: Long,
    plannedSeconds: Int,
    current: Int,
    onCurrent: (Int) -> Unit,
    onFinished: () -> Unit,
    onDone: () -> Unit,
) {
    val strings = LocalStrings.current
    fun t(key: String) = strings.string("urgeSurfText", "key" to key)
    val totalMillis = plannedSeconds * 1000L
    val elapsed by rememberPracticeElapsed(startedAt, totalMillis) { onFinished() }
    val remaining = ((totalMillis - elapsed + 999) / 1000).toInt().coerceAtLeast(0)
    val minutes = remaining / 60
    val seconds = remaining % 60
    val spoken = strings.string("urgeSurfTimeRemaining", "minutes" to minutes, "seconds" to seconds)
    val display = strings.string("urgeSurfTimerDisplay", "minutes" to minutes, "seconds" to seconds.toString().padStart(2, '0'))
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = screenMargin(), vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                t("surfingTitle"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(10.dp))
            Text(t("surfingBody"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            Box(Modifier.clearAndSetSemantics { contentDescription = spoken }) {
                TimerRing(remainingFraction = (totalMillis - elapsed).toFloat() / totalMillis, size = 220.dp, stroke = 8.dp) {
                    Text(display, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(28.dp))
            LevelCard(
                t("currentUrgeLabel"), current, onCurrent,
                strings.string("urgeSurfRating", "value" to current), strings.string("urgeSurfRating", "value" to current),
                MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(20.dp))
            OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(t("doneAction")) }
        }
    }
}
