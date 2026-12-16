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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.rememberNumbers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import com.maskedsyntax.patterns.ui.theme.Keylines

// Content ------------------------------------------------------------------------------------

/** `OcdTrack`: a themed program, and the self-check categories it suits. */
internal data class OcdTrack(val id: String, val ybocsCategories: List<String>, val weeks: List<Pair<String, List<String>>>) {
    val programId get() = "track_$id"
    val key get() = if (id == "just-right") "justRight" else id
    fun matches(themes: Collection<String>) = ybocsCategories.isNotEmpty() && themes.any { it in ybocsCategories }
}

private fun weeks(vararg ids: String) = ids.map { w -> w to listOf("${w}a", "${w}b") }

/** `ocdTracks`, in Flutter's order. Each week has two tasks, `<week>a` and `<week>b`. */
internal val ocdTracks = listOf(
    OcdTrack("contamination", listOf("contamination", "washing"), weeks("ct1", "ct2", "ct3")),
    OcdTrack("checking", listOf("checking", "counting"), weeks("ck1", "ck2", "ck3")),
    OcdTrack("harm", listOf("aggressive", "sexual", "religious"), weeks("hm1", "hm2", "hm3")),
    OcdTrack("relationship", emptyList(), weeks("rl1", "rl2", "rl3")),
    OcdTrack("just-right", listOf("symmetry_obs", "ordering", "repeating"), weeks("jr1", "jr2", "jr3")),
)

/** A program as the catalogue and detail show it: a themed track or a general program. */
internal data class ErpProgram(val id: String, val track: OcdTrack?, val weeks: List<Pair<String, List<String>>>) {
    val totalTasks get() = weeks.sumOf { it.second.size }
    private val key get() = when (id) { "delay-4wk" -> "delay4wk"; "uncertainty-3wk" -> "uncertainty3wk"; else -> id }
    fun title(s: StringTable) = track?.let { s.string("ocdTrackTitle", "track" to it.key) } ?: s.string("structuredProgramTitle", "program" to key)
    fun subtitle(s: StringTable) = track?.let { s.string("ocdTrackBlurb", "track" to it.key) } ?: s.string("structuredProgramSubtitle", "program" to key)
    fun weekTitle(s: StringTable, week: String) = if (track != null) s.string("ocdTrackWeek", "week" to week) else s.string("structuredProgramWeek", "week" to week)
    fun taskLabel(s: StringTable, task: String) = if (track != null) s.string("ocdTrackTask", "task" to task) else s.string("structuredProgramTask", "task" to task)
}

/** `erpPrograms`: the two general programs. */
private val generalPrograms = listOf(
    ErpProgram(
        "delay-4wk", null,
        listOf("delayW1" to listOf("w1a", "w1b"), "delayW2" to listOf("w2a", "w2b"), "delayW3" to listOf("w3a", "w3b"), "delayW4" to listOf("w4a", "w4b")),
    ),
    ErpProgram(
        "uncertainty-3wk", null,
        listOf("uncertaintyW1" to listOf("u1a", "u1b"), "uncertaintyW2" to listOf("u2a", "u2b"), "uncertaintyW3" to listOf("u3a", "u3b")),
    ),
)

private fun programForTrack(track: OcdTrack) = ErpProgram(track.programId, track, track.weeks)

internal fun programById(id: String): ErpProgram? =
    ocdTracks.firstOrNull { it.programId == id }?.let(::programForTrack) ?: generalPrograms.firstOrNull { it.id == id }

private fun StringTable.programs(key: String) = string("structuredProgramText", "key" to key)

// Catalogue ----------------------------------------------------------------------------------

/**
 * `StructuredProgramsScreen`: the themed tracks (a track matching the newest self-check is
 * marked, never hidden or reordered), then the general programs. Opening one enrolls in it.
 */
@Composable
fun StructuredProgramsScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val calm = container.preferences.calmInsightsEnabled
    val enrollments by remember(repository) { repository.programEnrollments().catch { emit(emptyList()) } }.collectAsStateWithLifecycle(emptyList())
    val progress by remember(repository) { repository.programTaskProgress().catch { emit(emptyList()) } }.collectAsStateWithLifecycle(emptyList())
    val assessments by remember(repository) { repository.ybocsAssessments().catch { emit(emptyList()) } }.collectAsStateWithLifecycle(emptyList())
    // The newest self-check by date, not by the query's order.
    val themes = assessments.maxByOrNull { it.datetime?.raw.orEmpty() }?.themes.orEmpty().split(',').filter { it.isNotEmpty() }

    fun enrollmentId(programId: String) = enrollments.firstOrNull { it.programId == programId }?.id
    fun completed(enrollmentId: Long?) = if (enrollmentId == null) 0 else progress.count { it.enrollmentId == enrollmentId }
    fun open(program: ErpProgram) {
        scope.launch {
            val id = runCatching { withContext(Dispatchers.IO) { repository.enroll(program.id) } }.getOrNull()
            if (id == null) navigator.showMessage(strings.programs("enrollError"))
            else navigator.open(Route.ProgramDetail(program.id, id))
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        ToolPage(strings.programs("title"), strings.programs("subtitle"), Modifier.padding(padding)) {
            SectionIntro("structuredPrograms", container.preferences)
            GroupLabel(strings.programs("themeGroup"), strings.programs(if (themes.isEmpty()) "themeGroupEmpty" else "themeGroupMatched"))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (track in ocdTracks) {
                    val program = programForTrack(track)
                    val enrolled = enrollmentId(program.id)
                    ProgramCard(program, enrolled != null, completed(enrolled), calm, suggested = track.matches(themes)) { open(program) }
                }
            }
            GroupLabel(strings.programs("generalGroup"), strings.programs("generalCaption"))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (program in generalPrograms) {
                    val enrolled = enrollmentId(program.id)
                    ProgramCard(program, enrolled != null, completed(enrolled), calm, suggested = false) { open(program) }
                }
            }
        }
    }
}

/** `_GroupLabel`: a capitalised group name and its caption. */
@Composable
private fun GroupLabel(label: String, caption: String) {
    Column(Modifier.padding(top = 20.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(caption, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** `_ProgramCard`: title, a self-check match or progress, weeks and subtitle, a bar or "tap to start". */
@Composable
private fun ProgramCard(program: ErpProgram, started: Boolean, done: Int, calm: Boolean, suggested: Boolean, onOpen: () -> Unit) {
    val strings = LocalStrings.current
    val numbers = rememberNumbers()
    val total = program.totalTasks
    val fraction = if (total == 0) 0f else done.toFloat() / total
    val percent = (fraction * 100).roundToInt()
    val title = program.title(strings)
    val state = when {
        !started -> strings.programs("notStarted")
        calm -> strings.programs("started")
        else -> strings.string("structuredProgramProgress", "done" to done, "total" to total, "percent" to percent)
    }
    val openHint = strings.programs("openHint")
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.clickable(onClickLabel = openHint, onClick = onOpen)
                .clearAndSetSemantics {
                    contentDescription = title
                    stateDescription = state
                    role = Role.Button
                    onClick(label = openHint) { onOpen(); true }
                }
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (suggested && !started) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer, shape = MaterialTheme.shapes.small) {
                        Text(strings.programs("selfCheckMatch"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                if (started && !calm) {
                    Text(numbers.wholePercent(percent), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp))
                }
            }
            Text(
                strings.string("structuredProgramSummary", "count" to program.weeks.size, "subtitle" to program.subtitle(strings)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (started && !calm) {
                LinearProgressIndicator(
                    progress = { fraction },
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.small),
                )
            } else if (!started) {
                Text(strings.programs("tapToStart"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// Detail -------------------------------------------------------------------------------------

/**
 * `ProgramDetailScreen`: overall progress (or "activity recorded" with calm insights), then
 * each week with its tasks. The first unfinished week starts open.
 */
@Composable
fun ProgramDetailScreen(container: AppContainer, programId: String, enrollmentId: Long) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val numbers = rememberNumbers()
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val calm = container.preferences.calmInsightsEnabled
    val program = remember(programId) { programById(programId) }
    var failed by remember { mutableStateOf(false) }
    val all by remember(repository) {
        repository.programTaskProgress().catch { failed = true; emit(emptyList()) }
    }.collectAsStateWithLifecycle(emptyList())
    // -1 closes every week; null follows the current week.
    var expanded by rememberSaveable { mutableStateOf<Int?>(null) }

    if (program == null) {
        Scaffold { padding -> ToolPage("", null, Modifier.padding(padding)) {} }
        return
    }
    val progress = all.filter { it.enrollmentId == enrollmentId }
    fun isDone(week: Int, task: String) = progress.any { it.weekIndex == week.toLong() && it.taskId == task }
    val current = program.weeks.indices.firstOrNull { w -> !program.weeks[w].second.all { isDone(w, it) } } ?: program.weeks.lastIndex
    val open = expanded ?: current
    val total = program.totalTasks
    val done = progress.size
    val percent = if (total == 0) 0 else (done * 100f / total).roundToInt()

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.padding(padding)) {
            FormPage(program.title(strings), onBack = navigator::back) {
                program.track?.takeIf { it.ybocsCategories.isEmpty() }?.let {
                    Text(strings.string("ocdTrackChecklistNote", "track" to it.key), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (failed) ToolMuted(strings.programs("progressLoadError"))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(Keylines.Card).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            when {
                                calm -> strings.programs("activityRecorded")
                                done == total -> strings.string("structuredProgramComplete", "count" to total)
                                else -> strings.string("structuredProgramTaskProgress", "done" to done, "total" to total)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        if (!calm) {
                            Text(numbers.wholePercent(percent), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    program.weeks.forEachIndexed { index, (week, tasks) ->
                        WeekSection(
                            title = program.weekTitle(strings, week),
                            tasks = tasks.map { it to program.taskLabel(strings, it) },
                            expanded = open == index,
                            calm = calm,
                            isDone = { isDone(index, it) },
                            onToggleExpand = { expanded = if (open == index) -1 else index },
                            onToggleTask = { task, completed ->
                                scope.launch {
                                    val saved = runCatching {
                                        withContext(Dispatchers.IO) { repository.setProgramTask(enrollmentId, index.toLong(), task, completed) }
                                    }.isSuccess
                                    if (saved) {
                                        @Suppress("DEPRECATION")
                                        view.announceForAccessibility(strings.string("structuredProgramTaskChanged", "status" to if (completed) "completed" else "notCompleted"))
                                    } else {
                                        navigator.showMessage(strings.programs("taskSaveError"))
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/** `_WeekSection`: done mark, title, n/m (unless calm), and its tasks when open. */
@Composable
private fun WeekSection(
    title: String,
    tasks: List<Pair<String, String>>,
    expanded: Boolean,
    calm: Boolean,
    isDone: (String) -> Boolean,
    onToggleExpand: () -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
) {
    val strings = LocalStrings.current
    val doneCount = tasks.count { isDone(it.first) }
    val allDone = doneCount == tasks.size
    val state = strings.programs(if (allDone) "weekComplete" else "weekNotComplete")
    val hint = strings.programs("weekToggleHint")
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable(onClickLabel = hint, onClick = onToggleExpand)
                    .clearAndSetSemantics {
                        contentDescription = title
                        stateDescription = state
                        role = Role.Button
                        onClick(label = hint) { onToggleExpand(); true }
                    }
                    .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(if (allDone) R.drawable.ic_check_circle else R.drawable.ic_circle),
                    contentDescription = null,
                    tint = if (allDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (!calm) {
                    Text(
                        strings.string("structuredProgramCompactProgress", "done" to doneCount, "total" to tasks.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                Icon(
                    painterResource(if (expanded) R.drawable.ic_up else R.drawable.ic_down),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
                Column(Modifier.padding(vertical = 6.dp)) {
                    for ((id, label) in tasks) TaskRow(label, isDone(id)) { onToggleTask(id, it) }
                }
            }
        }
    }
}

/** `_TaskRow`: a checkbox row; done tasks are muted. */
@Composable
private fun TaskRow(label: String, done: Boolean, onChange: (Boolean) -> Unit) {
    val hint = LocalStrings.current.programs("taskToggleHint")
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = hint) { onChange(!done) }
            .clearAndSetSemantics {
                contentDescription = label
                toggleableState = ToggleableState(done)
                role = Role.Checkbox
                onClick(label = hint) { onChange(!done); true }
            }
            .heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = done, onCheckedChange = null, modifier = Modifier.padding(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
    }
}
