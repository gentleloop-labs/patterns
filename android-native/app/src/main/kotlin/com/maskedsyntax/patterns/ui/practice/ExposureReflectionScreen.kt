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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.maskedsyntax.patterns.data.records.ExposureReflection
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

private fun StringTable.reflection(key: String) = string("exposureReflectionText", "key" to key)

/** `ExposureReflectionScreen`: past reflections, newest first, each deletable after asking. */
@Composable
fun ExposureReflectionScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val reflections by remember(repository) { repository.exposureReflections().loadable() }.collectAsStateWithLifecycle(Loadable.Loading)
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }

    fun create() = navigator.open(Route.ExposureReflectionEdit)

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = ::create,
                icon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                text = { Text(strings.reflection("newAction"), fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        ToolPage(strings.reflection("title"), strings.reflection("subtitle"), Modifier.padding(padding)) {
            SectionIntro("exposureReflection", container.preferences)
            when (val current = reflections) {
                Loadable.Loading -> ToolSpinner()
                Loadable.Failed -> ToolMuted(strings.reflection("loadError"))
                is Loadable.Ready -> if (current.items.isEmpty()) {
                    ToolEmpty(DoodlePose.Journal, strings.reflection("emptyTitle"), strings.reflection("emptyBody"), strings.reflection("emptyAction"), ::create)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (r in current.items) ReflectionCard(r, onDelete = { deleting = r.id })
                    }
                }
            }
        }
    }

    val deleteId = deleting
    if (deleteId != null) {
        ConfirmSheet(
            title = strings.reflection("deleteTitle"),
            body = strings.reflection("deleteBody"),
            keep = strings.reflection("cancel"),
            confirm = strings.reflection("deleteAction"),
            onDismiss = { deleting = null },
            onConfirm = {
                deleting = null
                scope.launch {
                    val deleted = runCatching { withContext(Dispatchers.IO) { repository.deleteExposureReflection(deleteId) } }.isSuccess
                    navigator.showMessage(strings.reflection(if (deleted) "deleteSuccess" else "deleteError"))
                }
            },
        )
    }
}

/** `_ReflectionCard`: what happened, the day, and what was learned. */
@Composable
private fun ReflectionCard(reflection: ExposureReflection, onDelete: () -> Unit) {
    val strings = LocalStrings.current
    val dates = rememberDates()
    val day = reflection.datetime?.local(ZoneId.systemDefault())?.toLocalDate()?.let(dates::monthDay).orEmpty()
    val happened = reflection.whatHappened.orEmpty()
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    Modifier.weight(1f).padding(top = 8.dp).semantics(mergeDescendants = true) {
                        contentDescription = strings.string("exposureReflectionCardSummary", "date" to day, "whatHappened" to happened)
                    },
                ) {
                    Text(happened, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(day, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = strings.reflection("deleteTooltip"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val learned = reflection.whatILearned.orEmpty()
            if (learned.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(learned, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
            }
        }
    }
}

/**
 * `ExposureReflectionEditScreen`: what happened (required), what OCD predicted, what
 * actually happened, what was learned and what to do differently.
 */
@Composable
fun ExposureReflectionEditScreen() {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    var happened by rememberSaveable { mutableStateOf("") }
    var predicted by rememberSaveable { mutableStateOf("") }
    var actual by rememberSaveable { mutableStateOf("") }
    var learned by rememberSaveable { mutableStateOf("") }
    var next by rememberSaveable { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    fun save() {
        if (happened.isBlank()) { navigator.showMessage(strings.reflection("validation")); return }
        saving = true
        scope.launch {
            val now = DartTimestamp.now()
            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    repository.insertExposureReflection(
                        ExposureReflection(
                            datetime = now,
                            whatHappened = happened.trim(),
                            ocdPredicted = predicted.trim(),
                            actuallyHappened = actual.trim(),
                            whatILearned = learned.trim(),
                            doDifferently = next.trim(),
                            createdAt = now,
                        ),
                    )
                }
            }.isSuccess
            if (!saved) {
                saving = false
                navigator.showMessage(strings.reflection("saveError"))
                return@launch
            }
            navigator.back()
            navigator.showMessage(strings.reflection("saveSuccess"))
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.padding(padding)) {
            FormPage(strings.reflection("editorTitle"), onBack = navigator::back) {
                LabeledField(strings.reflection("whatHappenedLabel"), strings.reflection("whatHappenedHint"), happened) { happened = it }
                LabeledField(strings.reflection("predictionLabel"), strings.reflection("predictionHint"), predicted) { predicted = it }
                LabeledField(strings.reflection("actualLabel"), strings.reflection("actualHint"), actual) { actual = it }
                LabeledField(strings.reflection("learningLabel"), strings.reflection("learningHint"), learned) { learned = it }
                LabeledField(strings.reflection("nextTimeLabel"), strings.reflection("nextTimeHint"), next) { next = it }
                Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    if (saving) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    else Text(strings.reflection("saveAction"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
