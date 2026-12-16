package com.maskedsyntax.patterns.ui.tracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.OcdEntry
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.stored
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.CompletionKind
import com.maskedsyntax.patterns.ui.components.QuietCompletionSheet
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import com.maskedsyntax.patterns.ui.theme.screenMargin
import com.maskedsyntax.patterns.ui.components.SlidingSegments
import com.maskedsyntax.patterns.ui.theme.rememberStepTick

/**
 * `OcdEventFlow`: track a new obsession or compulsion, or edit one ([id]). Saving shows the
 * quiet completion and returns to Today. In first-run mode ([onFirstRunDone]) it reports
 * back quietly instead, and the first-run result screen follows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcdEventScreen(
    container: AppContainer,
    initialType: OcdType,
    id: Long? = null,
    onFirstRunDone: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    val repository = LocalRepository.current
    val navigator = LocalNavigator.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val editing = id != null

    // The form survives rotation and process death.
    var type by rememberSaveable { mutableStateOf(initialType) }
    var content by rememberSaveable { mutableStateOf("") }
    var action by rememberSaveable { mutableStateOf("") }
    var response by rememberSaveable { mutableStateOf("") }
    var distress by rememberSaveable { mutableFloatStateOf(5f) }
    var loaded by rememberSaveable { mutableStateOf(!editing) }
    var completing by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var existing by remember { mutableStateOf<OcdEntry?>(null) }

    LaunchedEffect(id) {
        if (id == null) return@LaunchedEffect
        val entry = runCatching {
            withContext(Dispatchers.IO) { repository.ocdEntries().first().firstOrNull { it.id == id } }
        }.getOrNull()
        existing = entry
        if (entry != null && !loaded) {
            type = entry.kind()
            content = entry.content.orEmpty()
            action = entry.actionTaken.orEmpty()
            response = entry.response.orEmpty()
            distress = (entry.distressLevel ?: 5).toFloat()
        }
        loaded = true
    }

    // Editing needs the stored row for its id and timestamps, even after the form is restored.
    val ready = loaded && (!editing || existing != null)

    fun save() {
        if (!ready) return
        if (content.isBlank()) {
            navigator.showMessage(strings.string("trackerContentRequired"))
            return
        }
        saving = true
        scope.launch {
            val now = DartTimestamp.now()
            val level = distress.roundToInt()
            val entry = OcdEntry(
                id = existing?.id,
                type = type.stored,
                datetime = existing?.datetime ?: now,
                content = content.trim(),
                distressLevel = level.toLong(),
                response = response.trim(),
                actionTaken = action.trim().ifEmpty { null },
                createdAt = existing?.createdAt ?: now,
            )
            val stored = runCatching {
                withContext(Dispatchers.IO) {
                    if (editing) repository.updateOcdEntry(entry) else repository.insertOcdEntry(entry)
                }
            }.isSuccess
            if (!stored) {
                saving = false
                navigator.showMessage(strings.string(if (editing) "trackerUpdateError" else "trackerSaveError"))
                return@launch
            }
            // The event is stored; review eligibility must never turn that into a failure.
            runCatching { container.preferences.recordReviewOcdSaved() }
            saving = false
            if (onFirstRunDone != null) onFirstRunDone() else completing = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack ?: navigator::back) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = screenMargin()),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(
                    l10n(if (editing) "trackerEditTitle" else "trackerAddTitle"),
                    style = MaterialTheme.typography.displaySmall,
                )
                TypeToggle(type, onChange = { type = it })
                val obsession = type == OcdType.Obsession
                Field(
                    content, { content = it },
                    label = l10n(if (obsession) "trackerThoughtLabel" else "trackerUrgeLabel"),
                    hint = l10n(if (obsession) "trackerThoughtHint" else "trackerUrgeHint"),
                    minLines = 3,
                    enabled = loaded,
                )
                Field(action, { action = it }, l10n("trackerActionLabel"), l10n("trackerActionHint"), minLines = 2, enabled = loaded)
                Field(response, { response = it }, l10n("trackerResponseLabel"), l10n("trackerResponseHint"), minLines = 2, enabled = loaded)
                Distress(distress, onChange = { distress = it })
                Button(
                    onClick = ::save,
                    enabled = ready && !saving,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Text(
                        l10n(
                            when {
                                saving -> "trackerSavingAction"
                                editing -> "trackerUpdateAction"
                                else -> "trackerSaveAction"
                            },
                        ),
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (completing) {
        QuietCompletionSheet(if (editing) CompletionKind.TrackedMomentUpdated else CompletionKind.TrackedMoment, onDone = {
            completing = false
            navigator.returnToToday()
        })
    }
}

/** `_TypeToggle`: two segments, or two chips one above the other above 130% text. */
@Composable
private fun TypeToggle(selected: OcdType, onChange: (OcdType) -> Unit) {
    val options = listOf(OcdType.Obsession to l10n("trackerTypeObsession"), OcdType.Compulsion to l10n("trackerTypeCompulsion"))
    val groupLabel = l10n("trackerTypeGroupLabel")
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(Modifier.fillMaxWidth().semantics { contentDescription = groupLabel }.selectableGroup()) {
            for ((type, label) in options) {
                FilterChip(
                    selected = selected == type,
                    onClick = { onChange(type) },
                    label = { Text(label) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else {
        SlidingSegments(options.size, options.indexOfFirst { it.first == selected }, Modifier.fillMaxWidth().semantics { contentDescription = groupLabel }) {
            options.forEachIndexed { index, (type, label) ->
                SegmentedButton(
                    selected = selected == type,
                    onClick = { onChange(type) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    icon = {},
                    colors = segmentColors(),
                ) { SegmentLabel(label, bold = selected == type) }
            }
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, hint: String, minLines: Int, enabled: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(hint) },
        minLines = minLines,
        maxLines = minLines + 3,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** `_DistressCard`: 0 to 10 in whole steps, read out as "Distress 4 out of 10". */
@Composable
private fun Distress(value: Float, onChange: (Float) -> Unit) {
    val level = value.roundToInt()
    val label = l10n("trackerDistressLabel")
    val spoken = l10n("trackerDistressValue", "value" to level)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                l10n("trackerDistressShortValue", "value" to level),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = distressColor(level),
            )
        }
        val tick = rememberStepTick()
        Slider(
            value = value,
            onValueChange = { val next = it.roundToInt().toFloat(); tick(next != value); onChange(next) },
            valueRange = 0f..10f,
            steps = 9,
            // The concept's slider: no tick marks, a neutral track.
            colors = SliderDefaults.colors(
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = spoken
            },
        )
    }
}
