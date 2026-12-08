package com.maskedsyntax.patterns.ui.practice

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.data.records.ActionPlan
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.rememberDates
import com.maskedsyntax.patterns.ui.components.DoodlePose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private fun StringTable.plan(key: String) = string("actionPlanText", "key" to key)

/** `ActionPlannerScreen`: planned responses, each ticked off when done or deleted after asking. */
@Composable
fun ActionPlannerScreen(container: AppContainer) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val plans by remember(repository) { repository.actionPlans().loadable() }.collectAsStateWithLifecycle(Loadable.Loading)
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }

    fun create() = navigator.open(Route.ActionPlanEdit)

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = ::create,
                icon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                text = { Text(strings.plan("newAction"), fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        ToolPage(strings.plan("title"), strings.plan("subtitle"), Modifier.padding(padding)) {
            SectionIntro("actionPlanner", container.preferences)
            when (val current = plans) {
                Loadable.Loading -> ToolSpinner()
                Loadable.Failed -> ToolMuted(strings.plan("loadError"))
                is Loadable.Ready -> if (current.items.isEmpty()) {
                    ToolEmpty(DoodlePose.Wait, strings.plan("emptyTitle"), strings.plan("emptyBody"), strings.plan("emptyAction"), ::create)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (p in current.items) {
                            PlanCard(
                                p,
                                onToggle = { done ->
                                    val id = p.id ?: return@PlanCard
                                    scope.launch {
                                        val saved = runCatching { withContext(Dispatchers.IO) { repository.setActionPlanCompleted(id, done) } }.isSuccess
                                        navigator.showMessage(
                                            strings.plan(
                                                when {
                                                    !saved -> "toggleError"
                                                    done -> "toggleSuccessComplete"
                                                    else -> "toggleSuccessIncomplete"
                                                },
                                            ),
                                        )
                                    }
                                },
                                onDelete = { deleting = p.id },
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
            title = strings.plan("deleteTitle"),
            body = strings.plan("deleteBody"),
            keep = strings.plan("cancel"),
            confirm = strings.plan("deleteAction"),
            onDismiss = { deleting = null },
            onConfirm = {
                deleting = null
                scope.launch {
                    val deleted = runCatching { withContext(Dispatchers.IO) { repository.deleteActionPlan(deleteId) } }.isSuccess
                    navigator.showMessage(strings.plan(if (deleted) "deleteSuccess" else "deleteError"))
                }
            },
        )
    }
}

/** `_PlanCard`: done toggle, situation, planned response, the day, notes, delete. */
@Composable
private fun PlanCard(plan: ActionPlan, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    val strings = LocalStrings.current
    val dates = rememberDates()
    val done = (plan.completed ?: 0L) != 0L
    val state = strings.plan(if (done) "stateCompleted" else "statePlanned")
    val date = plan.date?.let { iso -> runCatching { dates.fullDateWithWeekday(LocalDate.parse(iso.take(10))) }.getOrDefault(iso) }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 12.dp), verticalAlignment = Alignment.Top) {
            IconToggleButton(checked = done, onCheckedChange = onToggle) {
                Icon(
                    painterResource(if (done) R.drawable.ic_check_circle else R.drawable.ic_circle),
                    contentDescription = strings.plan(if (done) "toggleMarkIncomplete" else "toggleMarkComplete"),
                    tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(Modifier.weight(1f).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(
                    Modifier.clearAndSetSemantics {
                        contentDescription = strings.string(
                            "actionPlanCardSummary",
                            "status" to state, "situation" to plan.situation.orEmpty(), "action" to plan.plannedAction.orEmpty(),
                        )
                    },
                ) {
                    Text(plan.situation.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(plan.plannedAction.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (date != null) {
                    Row(
                        Modifier.clearAndSetSemantics { contentDescription = strings.string("actionPlanDateSummary", "date" to date) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(painterResource(R.drawable.ic_calendar), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                val notes = plan.notes?.trim().orEmpty()
                if (notes.isNotEmpty()) Text(notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = strings.plan("deleteTooltip"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * `ActionPlanEditScreen`: the situation and the planned response (both required), an
 * optional day (stored as `yyyy-MM-dd`, as Flutter does) and notes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionPlanEditScreen() {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val dates = rememberDates()
    val scope = rememberCoroutineScope()
    var situation by rememberSaveable { mutableStateOf("") }
    var action by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf<String?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    fun save() {
        val s = situation.trim()
        val a = action.trim()
        if (s.isEmpty() || a.isEmpty()) { navigator.showMessage(strings.plan("validation")); return }
        saving = true
        scope.launch {
            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    repository.insertActionPlan(
                        ActionPlan(
                            situation = s,
                            plannedAction = a,
                            date = date,
                            notes = notes.trim().ifEmpty { null },
                            completed = 0,
                            createdAt = DartTimestamp.now(),
                        ),
                    )
                }
            }.isSuccess
            if (!saved) {
                saving = false
                navigator.showMessage(strings.plan("saveError"))
                return@launch
            }
            navigator.back()
            navigator.showMessage(strings.plan("saveSuccess"))
        }
    }

    val chosen = date?.let { LocalDate.parse(it) }
    val label = chosen?.let(dates::fullDateWithWeekday) ?: strings.plan("pickDate")

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.padding(padding)) {
            FormPage(strings.plan("editorTitle"), onBack = navigator::back) {
                LabeledField(strings.plan("situationLabel"), strings.plan("situationHint"), situation) { situation = it }
                LabeledField(strings.plan("actionLabel"), strings.plan("actionHint"), action) { action = it }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuestionLabel(strings.plan("dateLabel"))
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                Modifier.weight(1f).clickable { picking = true }
                                    .clearAndSetSemantics { contentDescription = label; role = Role.Button }
                                    .heightIn(min = 56.dp).padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(painterResource(R.drawable.ic_calendar), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (chosen == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (chosen != null) {
                                IconButton(onClick = { date = null }) {
                                    Icon(painterResource(R.drawable.ic_close), contentDescription = strings.plan("clearDate"))
                                }
                            }
                        }
                    }
                }
                LabeledField(strings.plan("notesLabel"), strings.plan("notesHint"), notes) { notes = it }
                Button(onClick = ::save, enabled = !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    if (saving) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    else Text(strings.plan("saveAction"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (picking) {
        // From the start of last year to the end of the year after next, as Flutter allows.
        val today = LocalDate.now()
        val initial = (chosen ?: today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val years = (today.year - 1)..(today.year + 2)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initial,
            yearRange = years,
            selectableDates = object : SelectableDates {
                override fun isSelectableYear(year: Int) = year in years
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }
                        picking = false
                    },
                    enabled = state.selectedDateMillis != null,
                ) { Text(l10n("doneAction")) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(l10n("cancelAction")) } },
        ) { DatePicker(state = state) }
    }
}
