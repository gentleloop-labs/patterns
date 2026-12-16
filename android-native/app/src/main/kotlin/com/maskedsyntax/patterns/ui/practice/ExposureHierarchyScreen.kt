package com.maskedsyntax.patterns.ui.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.ExposureHierarchy
import com.maskedsyntax.patterns.data.records.ExposureStep
import com.maskedsyntax.patterns.data.records.ExposureStepStatus
import com.maskedsyntax.patterns.data.records.stepStatus
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.rememberNumbers
import com.maskedsyntax.patterns.ui.components.DoodleMascot
import com.maskedsyntax.patterns.ui.components.DoodlePose
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.maskedsyntax.patterns.ui.theme.screenMargin
import com.maskedsyntax.patterns.ui.theme.rememberStepTick

/** The five OCD tracks' hierarchy themes, as the builder suggests them (`ocdTracks`). */
internal val ocdTrackKeys = listOf("contamination", "checking", "harm", "relationship", "justRight")

private fun StringTable.hierarchy(key: String) = string("exposureHierarchyText", "key" to key)

/** `_displayTheme`: the stored "General" shown in the reader's language. */
private fun StringTable.displayTheme(theme: String?) =
    if (theme == null || theme == "General") hierarchy("generalTheme") else theme

private fun ExposureStep.isDone() = stepStatus == ExposureStepStatus.Completed

/**
 * `ExposureHierarchyScreen`: every active ladder with how far up it is (hidden with calm
 * insights), a menu to archive one, and a button to build a new ladder.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExposureHierarchyScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val calm = container.preferences.calmInsightsEnabled
    val ladders by remember(repository) {
        repository.activeExposureHierarchies().combine(repository.exposureSteps()) { h, s -> listOf(h to s) }.loadable()
    }.collectAsStateWithLifecycle(Loadable.Loading)
    var archiving by rememberSaveable { mutableStateOf<Long?>(null) }

    fun build() = navigator.open(Route.ExposureHierarchyBuilder)

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = ::build,
                icon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                text = { Text(strings.hierarchy("newAction"), fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        ToolPage(
            title = strings.hierarchy("title"),
            subtitle = strings.hierarchy("subtitle"),
            modifier = Modifier.padding(padding),
        ) {
            SectionIntro("exposureHierarchy", container.preferences)
            when (val current = ladders) {
                Loadable.Loading -> ToolSpinner()
                Loadable.Failed -> ToolMuted(strings.hierarchy("loadError"))
                is Loadable.Ready -> {
                    val (hierarchies, steps) = current.items.single()
                    if (hierarchies.isEmpty()) {
                        ToolEmpty(
                            pose = DoodlePose.Walk,
                            title = strings.hierarchy("emptyTitle"),
                            body = strings.hierarchy("emptyBody"),
                            action = strings.hierarchy("buildAction"),
                            onAction = ::build,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (h in hierarchies) {
                                HierarchyCard(
                                    hierarchy = h,
                                    steps = steps.filter { it.hierarchyId == h.id },
                                    calm = calm,
                                    onOpen = { h.id?.let { navigator.open(Route.ExposureHierarchyDetail(it)) } },
                                    onArchive = { archiving = h.id },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val archiveId = archiving
    if (archiveId != null) {
        ConfirmSheet(
            title = strings.hierarchy("archiveTitle"),
            body = strings.hierarchy("archiveBody"),
            keep = strings.hierarchy("keepAction"),
            confirm = strings.hierarchy("archiveAction"),
            onDismiss = { archiving = null },
            onConfirm = {
                archiving = null
                scope.launch {
                    val saved = runCatching { withContext(Dispatchers.IO) { repository.archiveExposureHierarchy(archiveId) } }.isSuccess
                    navigator.showMessage(strings.hierarchy(if (saved) "archiveSuccess" else "archiveError"))
                }
            },
        )
    }
}

/** `_HierarchyCard`: progress ring (unless calm), title, steps done and theme, archive menu. */
@Composable
private fun HierarchyCard(hierarchy: ExposureHierarchy, steps: List<ExposureStep>, calm: Boolean, onOpen: () -> Unit, onArchive: () -> Unit) {
    val strings = LocalStrings.current
    val done = steps.count { it.isDone() }
    val total = steps.size
    val theme = strings.displayTheme(hierarchy.theme)
    val summary = if (calm) theme else strings.string("exposureHierarchySummary", "done" to done, "count" to total, "theme" to theme)
    var menu by remember { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.clickable(role = Role.Button, onClickLabel = strings.hierarchy("openHierarchy"), onClick = onOpen)
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!calm) {
                ProgressRing(if (total == 0) 0f else done.toFloat() / total)
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(hierarchy.title.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(painterResource(R.drawable.ic_more), contentDescription = strings.hierarchy("archiveHierarchy"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(strings.hierarchy("archiveAction")) }, onClick = { menu = false; onArchive() })
                }
            }
        }
    }
}

/** `_ProgressRing`: share of steps marked done, the percentage inside. */
@Composable
private fun ProgressRing(value: Float) {
    val strings = LocalStrings.current
    val numbers = rememberNumbers()
    val percent = (value * 100).let { kotlin.math.round(it).toInt() }
    Box(
        Modifier.size(48.dp).semantics(mergeDescendants = true) { contentDescription = strings.string("exposureProgress", "percent" to percent) },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            progress = { value },
            strokeWidth = 4.dp,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.fillMaxSize(),
        )
        Text(numbers.wholePercent(percent), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

// Builder ------------------------------------------------------------------------------------

/** `_DraftStep`, kept as plain values so the draft survives rotation. */
private data class DraftStep(val key: Long, val text: String = "", val difficulty: Int = 3, val anxiety: Int = 5)

private val draftSaver = listSaver<androidx.compose.runtime.MutableState<List<DraftStep>>, Any>(
    save = { state -> state.value.flatMap { listOf(it.key, it.text, it.difficulty, it.anxiety) } },
    restore = { flat ->
        mutableStateOf(flat.chunked(4).map { DraftStep(it[0] as Long, it[1] as String, it[2] as Int, it[3] as Int) })
    },
)

/**
 * `ExposureHierarchyBuilderScreen`: a name, a theme (free text, with the track themes as
 * shortcuts) and the steps, each with its difficulty and anticipated anxiety, in order.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExposureHierarchyBuilderScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf("") }
    var theme by rememberSaveable { mutableStateOf("") }
    var nextKey by rememberSaveable { mutableLongStateOf(1L) }
    var steps by rememberSaveable(saver = draftSaver) { mutableStateOf(listOf(DraftStep(0L))) }
    var saving by remember { mutableStateOf(false) }

    fun update(key: Long, change: (DraftStep) -> DraftStep) { steps = steps.map { if (it.key == key) change(it) else it } }
    fun move(index: Int, delta: Int) {
        val target = index + delta
        if (target !in steps.indices) return
        steps = steps.toMutableList().apply { add(target, removeAt(index)) }
    }

    fun save() {
        val name = title.trim()
        val filled = steps.filter { it.text.isNotBlank() }
        when {
            name.isEmpty() -> { navigator.showMessage(strings.hierarchy("titleValidation")); return }
            filled.isEmpty() -> { navigator.showMessage(strings.hierarchy("stepValidation")); return }
        }
        saving = true
        scope.launch {
            val now = DartTimestamp.now()
            val hierarchy = ExposureHierarchy(
                title = name,
                theme = theme.trim().ifEmpty { "General" },
                archived = 0,
                createdAt = now,
                updatedAt = now,
            )
            val models = filled.map {
                ExposureStep(
                    description = it.text.trim(),
                    difficulty = it.difficulty.toLong(),
                    anxietyRating = it.anxiety.toLong(),
                    status = ExposureStepStatus.NotStarted.ordinal.toLong(),
                )
            }
            val saved = runCatching { withContext(Dispatchers.IO) { repository.insertExposureHierarchy(hierarchy, models) } }.isSuccess
            if (!saved) {
                saving = false
                navigator.showMessage(strings.hierarchy("createError"))
                return@launch
            }
            // Step count only: no title, theme or step text.
            container.events.logFirstExposureCreated(stepCount = models.size)
            navigator.back()
            navigator.showMessage(strings.hierarchy("createSuccess"))
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.padding(padding)) {
            FormPage(strings.hierarchy("newTitle"), onBack = navigator::back) {
                LabeledField(strings.hierarchy("nameLabel"), strings.hierarchy("nameHint"), title, minLines = 1) { title = it }
                Column {
                    LabeledField(strings.hierarchy("themeLabel"), strings.hierarchy("themeHint"), theme, minLines = 1) { theme = it }
                    Spacer(Modifier.height(10.dp))
                    // Shortcuts, not a fixed list: the field stays free text.
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (track in ocdTrackKeys) {
                            val label = strings.string("ocdTrackTheme", "track" to track)
                            SuggestionChip(onClick = { theme = label }, label = { Text(label) })
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            strings.hierarchy("stepsTitle"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        TextButton(onClick = {
                            steps = steps + DraftStep(nextKey)
                            nextKey++
                        }) {
                            Icon(painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.hierarchy("addAction"))
                        }
                    }
                    steps.forEachIndexed { index, draft ->
                        StepEditor(
                            index = index,
                            total = steps.size,
                            draft = draft,
                            onChange = { change -> update(draft.key, change) },
                            onUp = { move(index, -1) },
                            onDown = { move(index, 1) },
                            onRemove = {
                                steps = steps.filterNot { it.key == draft.key }.ifEmpty { listOf(DraftStep(nextKey++)) }
                            },
                        )
                    }
                }
                Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    if (saving) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text(strings.hierarchy("createAction"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** `_StepEditorCard`: the step's number, move up, move down, remove, its text and ratings. */
@Composable
private fun StepEditor(
    index: Int,
    total: Int,
    draft: DraftStep,
    onChange: ((DraftStep) -> DraftStep) -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val strings = LocalStrings.current
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            val label: @Composable () -> Unit = {
                Text(
                    strings.string("exposureStepLabel", "number" to index + 1),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            val controls: @Composable () -> Unit = {
                IconButton(onClick = onUp, enabled = index > 0) {
                    Icon(painterResource(R.drawable.ic_up), contentDescription = strings.hierarchy("moveUp"))
                }
                IconButton(onClick = onDown, enabled = index < total - 1) {
                    Icon(painterResource(R.drawable.ic_down), contentDescription = strings.hierarchy("moveDown"))
                }
                IconButton(onClick = onRemove) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = strings.hierarchy("removeStep"))
                }
            }
            if (stacksControls()) {
                Box(Modifier.padding(top = 8.dp)) { label() }
                Row(Modifier.align(Alignment.End)) { controls() }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { label() }
                    controls()
                }
            }
            OutlinedTextField(
                value = draft.text,
                onValueChange = { text -> onChange { it.copy(text = text) } },
                placeholder = { Text(strings.hierarchy("stepHint")) },
                minLines = 1,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
            )
            Spacer(Modifier.height(8.dp))
            RatingRow(strings.hierarchy("difficulty"), draft.difficulty) { v -> onChange { it.copy(difficulty = v) } }
            RatingRow(strings.hierarchy("anxiety"), draft.anxiety) { v -> onChange { it.copy(anxiety = v) } }
        }
    }
}

/** `_RatingSlider`: a 0 to 10 slider with "n of 10" beside its label. */
@Composable
private fun RatingRow(label: String, value: Int, onChange: (Int) -> Unit) {
    val strings = LocalStrings.current
    val spoken = strings.string("exposureRating", "value" to value)
    Column(Modifier.padding(end = 8.dp)) {
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(spoken, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        val tick = rememberStepTick()
        androidx.compose.material3.Slider(
            value = value.toFloat(),
            onValueChange = { val next = kotlin.math.round(it).toInt(); tick(next != value); onChange(next) },
            valueRange = 0f..10f,
            steps = 9,
            colors = androidx.compose.material3.SliderDefaults.colors(
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                activeTickColor = androidx.compose.ui.graphics.Color.Transparent,
                inactiveTickColor = androidx.compose.ui.graphics.Color.Transparent,
            ),
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = spoken
            },
        )
    }
}

// Detail -------------------------------------------------------------------------------------

/**
 * `ExposureHierarchyDetailScreen`: the ladder's steps in order, each with its ratings, a
 * status to set, its linked materials and a way to add one.
 */
@Composable
fun ExposureHierarchyDetailScreen(container: AppContainer, id: Long) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val calm = container.preferences.calmInsightsEnabled
    val hierarchy by remember(repository) {
        repository.activeExposureHierarchies().map { list -> list.firstOrNull { it.id == id } }.catch { emit(null) }
    }.collectAsStateWithLifecycle(null)
    val steps by remember(repository, id) {
        repository.exposureSteps(id).map { list -> list.sortedBy { it.orderIndex ?: 0L } }.catch { emit(emptyList()) }
    }.collectAsStateWithLifecycle(emptyList())
    val materials by remember(repository) { repository.exposureMaterials().catch { emit(emptyList()) } }.collectAsStateWithLifecycle(emptyList())
    var deleting by remember { mutableStateOf<com.maskedsyntax.patterns.data.records.ExposureMaterial?>(null) }

    val h = hierarchy
    val done = steps.count { it.isDone() }
    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.padding(padding)) {
            FormPage(
                title = h?.title.orEmpty(),
                subtitle = h?.let { strings.displayTheme(it.theme) },
                onBack = navigator::back,
                actions = {
                    if (!calm && steps.isNotEmpty()) Box(Modifier.padding(start = 8.dp)) { ProgressRing(done.toFloat() / steps.size) }
                },
            ) {
                steps.forEachIndexed { index, step ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClimbStep(index + 1, step) { status ->
                            scope.launch {
                                val updated = step.copy(
                                    status = status.ordinal.toLong(),
                                    completedAt = if (status == ExposureStepStatus.Completed) DartTimestamp.now() else null,
                                )
                                val saved = runCatching { withContext(Dispatchers.IO) { repository.updateExposureStep(updated) } }.isSuccess
                                if (!saved) navigator.showMessage(strings.hierarchy("statusError"))
                            }
                        }
                        for (m in materials.filter { it.linkedStepId != null && it.linkedStepId == step.id }) {
                            Box(Modifier.padding(start = 12.dp)) { MaterialCard(container, m, onDelete = { deleting = m }) }
                        }
                        TextButton(onClick = {
                            step.id?.let { navigator.open(Route.ExposureMaterials(stepId = it, hierarchyId = id)) }
                        }) {
                            Icon(painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.hierarchy("materialAction"))
                        }
                    }
                }
            }
        }
    }
    deleting?.let { m -> ConfirmMaterialDelete(container, m, onDone = { deleting = null }) }
}

/** `_ClimbStepCard`: number (a tick once done), text, ratings, and the status picker. */
@Composable
private fun ClimbStep(number: Int, step: ExposureStep, onStatus: (ExposureStepStatus) -> Unit) {
    val strings = LocalStrings.current
    val done = step.isDone()
    val metrics = strings.string("exposureStepMetrics", "difficulty" to (step.difficulty ?: 0L), "anxiety" to (step.anxietyRating ?: 0L))
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription = strings.string("exposureStepLabel", "number" to number) + ", " + step.description.orEmpty() + ", " + metrics
                },
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    Modifier.size(28.dp).background(
                        if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                        CircleShape,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                    } else {
                        Text("$number", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(step.description.orEmpty(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(metrics, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            ChoiceGroup(
                groupLabel = strings.string("exposureStepLabel", "number" to number),
                options = listOf(
                    ExposureStepStatus.NotStarted to strings.hierarchy("statusNotStarted"),
                    ExposureStepStatus.InProgress to strings.hierarchy("statusInProgress"),
                    ExposureStepStatus.Completed to strings.hierarchy("statusDone"),
                ),
                selected = step.stepStatus ?: ExposureStepStatus.NotStarted,
                onSelect = onStatus,
            )
        }
    }
}

// Shared pieces for the Pro tool pages -------------------------------------------------------

/** A tool's list page: back, a large title, its subtitle, then the content, at most 640dp wide. */
@Composable
internal fun ToolPage(title: String, subtitle: String?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val navigator = LocalNavigator.current
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = screenMargin()).padding(bottom = 112.dp),
        ) {
            IconButton(onClick = navigator::back, modifier = Modifier.padding(top = 8.dp).offset(x = (-12).dp)) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction"))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.semantics { heading() })
            if (subtitle != null) {
                Spacer(Modifier.height(8.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(20.dp))
            content()
        }
    }
}

@Composable
internal fun ToolSpinner() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
internal fun ToolMuted(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
}

/**
 * A tool's empty state: Doodle in [pose] beside the title and body, then the button that starts
 * the tool. With large text Doodle sits above the words so they keep the card's full width.
 */
@Composable
internal fun ToolEmpty(pose: DoodlePose, title: String, body: String, action: String?, onAction: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val words: @Composable () -> Unit = {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(10.dp))
                Text(body, style = MaterialTheme.typography.bodyLarge)
            }
            if (LocalDensity.current.fontScale > 1.3f) {
                DoodleMascot(pose, height = 80.dp, modifier = Modifier.offset(x = -pose.leadingInset(80.dp)))
                Column { words() }
            } else {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) { words() }
                    Spacer(Modifier.width(16.dp))
                    DoodleMascot(pose, height = 88.dp, modifier = Modifier.offset(x = pose.trailingInset(88.dp)))
                }
            }
            if (action != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) { Text(action, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** A confirmation sheet: title, what happens, keep or go ahead. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConfirmSheet(title: String, body: String, keep: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = screenMargin(), end = screenMargin(), bottom = 24.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(10.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            StackOrRow(
                first = { m -> OutlinedButton(onClick = onDismiss, modifier = m.heightIn(min = 52.dp)) { Text(keep) } },
                second = { m -> Button(onClick = onConfirm, modifier = m.heightIn(min = 52.dp)) { Text(confirm) } },
            )
        }
    }
}
