package com.maskedsyntax.patterns.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.local
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.data.records.BehavioralExperiment
import com.maskedsyntax.patterns.data.records.ExperimentStatus
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.rememberDates
import com.maskedsyntax.patterns.ui.rememberNumbers
import com.maskedsyntax.patterns.ui.components.DoodlePose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId
import kotlin.math.roundToInt
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.theme.rememberStepTick

private fun StringTable.experiment(key: String) = string("behavioralExperimentText", "key" to key)

private fun BehavioralExperiment.isCompleted() = status == ExperimentStatus.Completed.ordinal.toLong()

/**
 * `BehavioralExperimentsScreen`: experiments, planned or completed. A planned one can have
 * its outcome recorded; any can be deleted after asking.
 */
@Composable
fun BehavioralExperimentsScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val experiments by remember(repository) { repository.behavioralExperiments().loadable() }.collectAsStateWithLifecycle(Loadable.Loading)
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }

    fun create() = navigator.open(Route.BehavioralExperimentEdit())

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = ::create,
                icon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                text = { Text(strings.experiment("newAction"), fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        ToolPage(strings.experiment("title"), strings.experiment("subtitle"), Modifier.padding(padding)) {
            SectionIntro("behavioralExperiments", container.preferences)
            when (val current = experiments) {
                Loadable.Loading -> ToolSpinner()
                Loadable.Failed -> ToolMuted(strings.experiment("loadError"))
                is Loadable.Ready -> if (current.items.isEmpty()) {
                    ToolEmpty(DoodlePose.Think, strings.experiment("emptyTitle"), strings.experiment("emptyBody"), strings.experiment("emptyAction"), ::create)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (e in current.items) {
                            ExperimentCard(
                                e,
                                onRecord = { e.id?.let { navigator.open(Route.BehavioralExperimentEdit(it)) } },
                                onDelete = { deleting = e.id },
                            )
                        }
                    }
                }
            }
        }
    }

    val deleteId = deleting
    if (deleteId != null) {
        ConfirmSheet(
            title = strings.experiment("deleteTitle"),
            body = strings.experiment("deleteBody"),
            keep = strings.experiment("cancel"),
            confirm = strings.experiment("deleteAction"),
            onDismiss = { deleting = null },
            onConfirm = {
                deleting = null
                scope.launch {
                    val deleted = runCatching { withContext(Dispatchers.IO) { repository.deleteBehavioralExperiment(deleteId) } }.isSuccess
                    navigator.showMessage(strings.experiment(if (deleted) "deleteSuccess" else "deleteError"))
                }
            },
        )
    }
}

/** `_ExperimentCard`: status, certainty, day, the prediction and the test; then the result or a button to record it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExperimentCard(experiment: BehavioralExperiment, onRecord: () -> Unit, onDelete: () -> Unit) {
    val strings = LocalStrings.current
    val dates = rememberDates()
    val numbers = rememberNumbers()
    val completed = experiment.isCompleted()
    val status = strings.experiment(if (completed) "statusCompleted" else "statusPlanned")
    val confidence = strings.string("behavioralExperimentConfidence", "percent" to numbers.wholePercent((experiment.confidence ?: 0L).toInt()))
    val day = experiment.datetime?.local(ZoneId.systemDefault())?.toLocalDate()?.let(dates::monthDay).orEmpty()
    val tint = if (completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    Modifier.weight(1f).padding(top = 8.dp).clearAndSetSemantics {
                        contentDescription = strings.string(
                            "behavioralExperimentCardSummary",
                            "status" to status, "date" to day, "confidence" to confidence,
                            "prediction" to experiment.fearPrediction.orEmpty(), "experiment" to experiment.experiment.orEmpty(),
                        )
                    },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                        Surface(color = tint.copy(alpha = 0.16f), contentColor = tint, shape = MaterialTheme.shapes.small) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(if (completed) R.drawable.ic_check_circle else R.drawable.ic_clock), contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(status, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(confidence, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(day, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(experiment.fearPrediction.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(experiment.experiment.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = strings.experiment("deleteTooltip"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.padding(end = 12.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (completed) {
                    LabeledBlock(strings.experiment("outcomeLabel"), experiment.outcome.orEmpty())
                    val learning = experiment.learning.orEmpty()
                    if (learning.isNotBlank()) LabeledBlock(strings.experiment("learningLabel"), learning)
                } else {
                    OutlinedButton(onClick = onRecord, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(strings.experiment("recordAction"))
                    }
                }
            }
        }
    }
}

/** `_LabeledBlock`: a small capitalised label over a value. */
@Composable
private fun LabeledBlock(label: String, value: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * `BehavioralExperimentEditScreen`. Without [id]: the prediction, how certain it feels (in
 * steps of 5%) and the test, both texts required. With [id]: that experiment's outcome
 * (required) and what was learned, which completes it.
 */
@Composable
fun BehavioralExperimentEditScreen(id: Long?) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val numbers = rememberNumbers()
    val scope = rememberCoroutineScope()
    val existing by remember(repository, id) {
        repository.behavioralExperiments().map { list -> list.firstOrNull { it.id == id } }.catch { emit(null) }
    }.collectAsStateWithLifecycle(null)
    var prediction by rememberSaveable { mutableStateOf("") }
    var test by rememberSaveable { mutableStateOf("") }
    var outcome by rememberSaveable { mutableStateOf("") }
    var learning by rememberSaveable { mutableStateOf("") }
    var confidence by rememberSaveable { mutableIntStateOf(70) }
    var saving by remember { mutableStateOf(false) }
    val outcomeMode = id != null

    fun save() {
        if (outcomeMode) {
            val current = existing ?: return
            val o = outcome.trim()
            if (o.isEmpty()) { navigator.showMessage(strings.experiment("outcomeValidation")); return }
            saving = true
            scope.launch {
                val saved = runCatching {
                    withContext(Dispatchers.IO) {
                        repository.updateBehavioralExperiment(
                            current.copy(outcome = o, learning = learning.trim(), status = ExperimentStatus.Completed.ordinal.toLong()),
                        )
                    }
                }.isSuccess
                if (!saved) { saving = false; navigator.showMessage(strings.experiment("saveError")); return@launch }
                navigator.back()
                navigator.showMessage(strings.experiment("outcomeSaveSuccess"))
            }
            return
        }
        val p = prediction.trim()
        val t = test.trim()
        if (p.isEmpty() || t.isEmpty()) { navigator.showMessage(strings.experiment("planValidation")); return }
        saving = true
        scope.launch {
            val now = DartTimestamp.now()
            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    repository.insertBehavioralExperiment(
                        BehavioralExperiment(
                            datetime = now,
                            fearPrediction = p,
                            confidence = confidence.toLong(),
                            experiment = t,
                            outcome = "",
                            learning = "",
                            status = ExperimentStatus.Planned.ordinal.toLong(),
                            createdAt = now,
                        ),
                    )
                }
            }.isSuccess
            if (!saved) { saving = false; navigator.showMessage(strings.experiment("saveError")); return@launch }
            navigator.back()
            navigator.showMessage(strings.experiment("planSaveSuccess"))
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.padding(padding)) {
            FormPage(strings.experiment(if (outcomeMode) "outcomeEditorTitle" else "newEditorTitle"), onBack = navigator::back) {
                if (outcomeMode) {
                    val current = existing
                    if (current != null) {
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                LabeledBlock(strings.experiment("predictedLabel"), current.fearPrediction.orEmpty())
                                LabeledBlock(strings.experiment("testActionLabel"), current.experiment.orEmpty())
                            }
                        }
                    }
                    LabeledField(strings.experiment("outcomeInputLabel"), strings.experiment("outcomeInputHint"), outcome) { outcome = it }
                    LabeledField(strings.experiment("learningInputLabel"), strings.experiment("learningInputHint"), learning) { learning = it }
                } else {
                    LabeledField(strings.experiment("predictionInputLabel"), strings.experiment("predictionInputHint"), prediction) { prediction = it }
                    ConfidenceCard(confidence, numbers.wholePercent(confidence)) { confidence = it }
                    LabeledField(strings.experiment("experimentInputLabel"), strings.experiment("experimentInputHint"), test) { test = it }
                }
                Button(onClick = ::save, enabled = !saving && (!outcomeMode || existing != null), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    if (saving) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    else Text(strings.experiment(if (outcomeMode) "saveOutcome" else "saveExperiment"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** How certain the prediction feels: 0 to 100% in steps of 5. */
@Composable
private fun ConfidenceCard(value: Int, percent: String, onChange: (Int) -> Unit) {
    val strings = LocalStrings.current
    val question = strings.experiment("confidenceQuestion")
    val spoken = strings.string("behavioralExperimentConfidence", "percent" to percent)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = Keylines.Card, end = Keylines.Card, top = Keylines.Card, bottom = 8.dp)) {
            if (stacksControls()) {
                Text(question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(spoken, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(spoken, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 12.dp))
                }
            }
            val tick = rememberStepTick()
            Slider(
                value = value.toFloat(),
                onValueChange = { val next = ((it / 5f).roundToInt() * 5).coerceIn(0, 100); tick(next != value); onChange(next) },
                valueRange = 0f..100f,
                steps = 19,
                colors = SliderDefaults.colors(
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier.semantics {
                    contentDescription = question
                    stateDescription = spoken
                },
            )
        }
    }
}
