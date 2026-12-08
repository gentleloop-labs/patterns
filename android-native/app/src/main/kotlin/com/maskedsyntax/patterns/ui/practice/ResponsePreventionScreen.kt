package com.maskedsyntax.patterns.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.local
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.data.records.ResponseOutcome
import com.maskedsyntax.patterns.data.records.ResponsePreventionLog
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.rememberDates
import com.maskedsyntax.patterns.ui.components.DoodlePose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId

private fun StringTable.prevention(key: String) = string("responsePreventionText", "key" to key)

private fun StringTable.outcomeLabel(outcome: ResponseOutcome) = prevention(
    when (outcome) {
        ResponseOutcome.Resisted -> "outcomeResisted"
        ResponseOutcome.Delayed -> "outcomeDelayed"
        ResponseOutcome.Partial -> "outcomePartial"
        ResponseOutcome.Performed -> "outcomePerformed"
    },
)

/** `_outcomeColor`: resisted green, delayed gold, partial rose, performed red. */
@Composable
private fun ResponseOutcome.color(): Color = when (this) {
    ResponseOutcome.Resisted -> MaterialTheme.colorScheme.secondary
    ResponseOutcome.Delayed -> MaterialTheme.colorScheme.primary
    ResponseOutcome.Partial -> MaterialTheme.colorScheme.tertiary
    ResponseOutcome.Performed -> MaterialTheme.colorScheme.error
}

/** `ResponsePreventionScreen`: every logged response, newest first, deletable after asking. */
@Composable
fun ResponsePreventionScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val logs by remember(repository) { repository.responsePreventionLogs().loadable() }.collectAsStateWithLifecycle(Loadable.Loading)
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }

    fun log() = navigator.open(Route.ResponsePreventionLog)

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = ::log,
                icon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                text = { Text(strings.prevention("logAction"), fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        ToolPage(strings.prevention("title"), strings.prevention("subtitle"), Modifier.padding(padding)) {
            SectionIntro("responsePrevention", container.preferences)
            when (val current = logs) {
                Loadable.Loading -> ToolSpinner()
                Loadable.Failed -> ToolMuted(strings.prevention("loadError"))
                is Loadable.Ready -> if (current.items.isEmpty()) {
                    ToolEmpty(DoodlePose.Heart, strings.prevention("emptyTitle"), strings.prevention("emptyBody"), strings.prevention("emptyAction"), ::log)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (entry in current.items) LogCard(entry, onDelete = { deleting = entry.id })
                    }
                }
            }
        }
    }

    val deleteId = deleting
    if (deleteId != null) {
        ConfirmSheet(
            title = strings.prevention("deleteTitle"),
            body = strings.prevention("deleteBody"),
            keep = strings.prevention("cancel"),
            confirm = strings.prevention("deleteAction"),
            onDismiss = { deleting = null },
            onConfirm = {
                deleting = null
                scope.launch {
                    val deleted = runCatching { withContext(Dispatchers.IO) { repository.deleteResponsePreventionLog(deleteId) } }.isSuccess
                    navigator.showMessage(strings.prevention(if (deleted) "deleteSuccess" else "deleteError"))
                }
            },
        )
    }
}

/** `_LogCard`: the outcome as a tinted label, the day, the situation, distress and note. */
@Composable
private fun LogCard(log: ResponsePreventionLog, onDelete: () -> Unit) {
    val strings = LocalStrings.current
    val dates = rememberDates()
    val outcome = ResponseOutcome.entries.getOrElse((log.outcome ?: 0L).toInt()) { ResponseOutcome.Resisted }
    val label = strings.outcomeLabel(outcome)
    val day = log.datetime?.local(ZoneId.systemDefault())?.toLocalDate()?.let(dates::monthDay).orEmpty()
    val distress = (log.anxietyLevel ?: 0L)
    val color = outcome.color()
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {
                        contentDescription = strings.string(
                            "responsePreventionLogSummary",
                            "outcome" to label, "date" to day, "distress" to distress, "situation" to log.situation.orEmpty(),
                        )
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(color = color.copy(alpha = 0.16f), contentColor = color, shape = MaterialTheme.shapes.small) {
                        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Text(day, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = strings.prevention("deleteTooltip"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(log.situation.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(strings.string("responsePreventionDistress", "value" to distress), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val note = log.note?.trim().orEmpty()
                if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * `ResponsePreventionLogScreen`: the situation (required), how the response went, distress
 * and an optional note.
 */
@Composable
fun ResponsePreventionLogScreen() {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    var situation by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var outcome by rememberSaveable { mutableStateOf(ResponseOutcome.Resisted) }
    var distress by rememberSaveable { mutableIntStateOf(5) }
    var saving by remember { mutableStateOf(false) }

    fun save() {
        val text = situation.trim()
        if (text.isEmpty()) { navigator.showMessage(strings.prevention("situationValidation")); return }
        saving = true
        scope.launch {
            val now = DartTimestamp.now()
            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    repository.insertResponsePreventionLog(
                        ResponsePreventionLog(
                            datetime = now,
                            situation = text,
                            outcome = outcome.ordinal.toLong(),
                            anxietyLevel = distress.toLong(),
                            note = note.trim().ifEmpty { null },
                            createdAt = now,
                        ),
                    )
                }
            }.isSuccess
            if (!saved) {
                saving = false
                navigator.showMessage(strings.prevention("saveError"))
                return@launch
            }
            navigator.back()
            navigator.showMessage(strings.prevention("saveSuccess"))
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.padding(padding)) {
            FormPage(strings.prevention("editorTitle"), onBack = navigator::back) {
                LabeledField(strings.prevention("situationLabel"), strings.prevention("situationHint"), situation) { situation = it }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuestionLabel(strings.prevention("outcomeQuestion"))
                    ChipChoices(
                        groupLabel = strings.prevention("outcomeQuestion"),
                        options = ResponseOutcome.entries.map { it to strings.outcomeLabel(it) },
                        selected = outcome,
                        onSelect = { outcome = it },
                    )
                }
                val spoken = strings.string("responsePreventionDistress", "value" to distress)
                LevelCard(strings.prevention("distressLabel"), distress, { distress = it }, valueText = spoken, spoken = spoken)
                LabeledField(strings.prevention("noteLabel"), strings.prevention("noteHint"), note) { note = it }
                Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    if (saving) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    else Text(strings.prevention("saveAction"), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(0.dp))
            }
        }
    }
}
