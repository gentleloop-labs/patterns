package com.maskedsyntax.patterns.ui.practice

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.data.records.ImplementationIntention
import com.maskedsyntax.patterns.data.records.UncertaintyLog
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.components.DoodlePose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.maskedsyntax.patterns.ui.theme.Keylines

// Uncertainty training -----------------------------------------------------------------------

/** `uncertaintyExercises`, in Flutter's order. */
internal val uncertaintyExerciseIds = listOf("maybe", "unanswered", "resist")

private fun StringTable.uncertainty(key: String) = string("uncertaintyTrainingText", "key" to key)

/**
 * `UncertaintyTrainingScreen`: the three exercises, each with how often it was practised
 * (hidden with calm insights).
 */
@Composable
fun UncertaintyTrainingScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val calm = container.preferences.calmInsightsEnabled
    var failed by remember { mutableStateOf(false) }
    val logs by remember(repository) {
        repository.uncertaintyLogs().catch { failed = true; emit(emptyList()) }
    }.collectAsStateWithLifecycle(emptyList())

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        ToolPage(strings.uncertainty("title"), strings.uncertainty("subtitle"), Modifier.padding(padding)) {
            SectionIntro("uncertaintyTraining", container.preferences)
            if (failed) ToolMuted(strings.uncertainty("loadError"))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (id in uncertaintyExerciseIds) {
                    ExerciseCard(id, count = if (calm) null else logs.count { it.exerciseId == id }) {
                        navigator.open(Route.UncertaintyPractice(id))
                    }
                }
            }
        }
    }
}

/** `_ExerciseCard`: title, how often practised, and the exercise's introduction. */
@Composable
private fun ExerciseCard(id: String, count: Int?, onOpen: () -> Unit) {
    val strings = LocalStrings.current
    val title = strings.string("uncertaintyExerciseTitle", "exercise" to id)
    val intro = strings.string("uncertaintyExerciseIntro", "exercise" to id)
    val summary = if (count == null) {
        strings.string("uncertaintyExerciseSummary", "title" to title, "intro" to intro)
    } else {
        strings.string("uncertaintyExerciseSummaryWithCount", "title" to title, "intro" to intro, "count" to count)
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.clickable(onClick = onOpen).clearAndSetSemantics { contentDescription = summary; role = Role.Button }
                .heightIn(min = 48.dp).padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (count != null && count > 0) {
                    Text(
                        strings.string("uncertaintyPracticeCount", "count" to count),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(intro, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * `UncertaintyPracticeScreen`: the exercise's introduction and why it helps, its prompt,
 * how willing you were to stay with the uncertainty, and an optional note.
 */
@Composable
fun UncertaintyPracticeScreen(id: String) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    var willingness by rememberSaveable { mutableIntStateOf(5) }
    var note by rememberSaveable { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    fun save() {
        saving = true
        scope.launch {
            val now = DartTimestamp.now()
            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    repository.insertUncertaintyLog(
                        UncertaintyLog(
                            datetime = now,
                            exerciseId = id,
                            willingness = willingness.toLong(),
                            note = note.trim().ifEmpty { null },
                            createdAt = now,
                        ),
                    )
                }
            }.isSuccess
            if (!saved) {
                saving = false
                navigator.showMessage(strings.uncertainty("saveError"))
                return@launch
            }
            navigator.back()
            navigator.showMessage(strings.uncertainty("saveSuccess"))
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.padding(padding)) {
            FormPage(strings.string("uncertaintyExerciseTitle", "exercise" to id), onBack = navigator::back) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.string("uncertaintyExerciseIntro", "exercise" to id), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            strings.uncertainty("whyLabel").uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(strings.string("uncertaintyExerciseWhy", "exercise" to id), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        strings.string("uncertaintyExercisePrompt", "exercise" to id),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(18.dp),
                    )
                }
                val spoken = strings.string("uncertaintyWillingness", "value" to willingness)
                LevelCard(strings.uncertainty("willingnessLabel"), willingness, { willingness = it }, valueText = spoken, spoken = spoken)
                LabeledField(strings.uncertainty("noteLabel"), strings.uncertainty("noteHint"), note) { note = it }
                Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    if (saving) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    else Text(strings.uncertainty("saveAction"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// Implementation intentions ------------------------------------------------------------------

private fun StringTable.intention(key: String) = string("implementationIntentionText", "key" to key)

/** `ImplementationIntentionsScreen`: every "if, then" plan, deletable after asking. */
@Composable
fun ImplementationIntentionsScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val intentions by remember(repository) { repository.implementationIntentions().loadable() }.collectAsStateWithLifecycle(Loadable.Loading)
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }

    fun create() = navigator.open(Route.ImplementationIntentionEdit)

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = ::create,
                icon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                text = { Text(strings.intention("newAction"), fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        ToolPage(strings.intention("title"), strings.intention("subtitle"), Modifier.padding(padding)) {
            SectionIntro("implementationIntentions", container.preferences)
            when (val current = intentions) {
                Loadable.Loading -> ToolSpinner()
                Loadable.Failed -> ToolMuted(strings.intention("loadError"))
                is Loadable.Ready -> if (current.items.isEmpty()) {
                    ToolEmpty(DoodlePose.Think, strings.intention("emptyTitle"), strings.intention("emptyBody"), strings.intention("emptyAction"), ::create)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (i in current.items) IntentionCard(i, onDelete = { deleting = i.id })
                    }
                }
            }
        }
    }

    val deleteId = deleting
    if (deleteId != null) {
        ConfirmSheet(
            title = strings.intention("deleteTitle"),
            body = strings.intention("deleteBody"),
            keep = strings.intention("cancel"),
            confirm = strings.intention("deleteAction"),
            onDismiss = { deleting = null },
            onConfirm = {
                deleting = null
                scope.launch {
                    val deleted = runCatching { withContext(Dispatchers.IO) { repository.deleteImplementationIntention(deleteId) } }.isSuccess
                    navigator.showMessage(strings.intention(if (deleted) "deleteSuccess" else "deleteError"))
                }
            },
        )
    }
}

/** `_IntentionCard`: "If …, then I will …." */
@Composable
private fun IntentionCard(intention: ImplementationIntention, onDelete: () -> Unit) {
    val strings = LocalStrings.current
    val statement = strings.string(
        "implementationIntentionStatement",
        "trigger" to intention.trigger.orEmpty(),
        "response" to intention.response.orEmpty(),
    )
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = Keylines.Card, end = Keylines.Card - Keylines.IconButtonInset, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(statement, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(vertical = 10.dp).semantics { })
            IconButton(onClick = onDelete) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = strings.intention("deleteTooltip"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** `ImplementationIntentionEditScreen`: the trigger and the response, both required. */
@Composable
fun ImplementationIntentionEditScreen() {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    var trigger by rememberSaveable { mutableStateOf("") }
    var response by rememberSaveable { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    fun save() {
        val t = trigger.trim()
        val r = response.trim()
        if (t.isEmpty() || r.isEmpty()) { navigator.showMessage(strings.intention("validation")); return }
        saving = true
        scope.launch {
            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    repository.insertImplementationIntention(ImplementationIntention(trigger = t, response = r, createdAt = DartTimestamp.now()))
                }
            }.isSuccess
            if (!saved) {
                saving = false
                navigator.showMessage(strings.intention("saveError"))
                return@launch
            }
            navigator.back()
            navigator.showMessage(strings.intention("saveSuccess"))
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.padding(padding)) {
            FormPage(strings.intention("editorTitle"), onBack = navigator::back) {
                LabeledField(strings.intention("triggerLabel"), strings.intention("triggerHint"), trigger) { trigger = it }
                LabeledField(strings.intention("responseLabel"), strings.intention("responseHint"), response) { response = it }
                Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    if (saving) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    else Text(strings.intention("saveAction"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
