package com.maskedsyntax.patterns.ui.report

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.ReportData
import com.maskedsyntax.patterns.data.analytics.ReportFilter
import com.maskedsyntax.patterns.data.analytics.ReportRange
import com.maskedsyntax.patterns.data.analytics.activitySnapshot
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.rememberDates
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.maskedsyntax.patterns.ui.theme.screenMargin

private enum class DateField { Start, End }

/**
 * `ExportReportSheet` (`lib/widgets/export_report_sheet.dart`): pick a range and sections,
 * see how many entries that covers, then save a PDF where the system save screen says.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportReportSheet(initialRange: ReportRange = ReportRange.Thirty, onDismiss: () -> Unit) {
    val repository = LocalRepository.current
    val navigator = LocalNavigator.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val dates = rememberDates()
    val scope = rememberCoroutineScope()
    val snapshot by remember(repository) { repository.activitySnapshot() }.collectAsStateWithLifecycle(null)

    var range by rememberSaveable { mutableStateOf(initialRange) }
    var customStart by rememberSaveable { mutableStateOf(LocalDate.now().minusDays(29)) }
    var customEnd by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var sections by remember { mutableStateOf(ReportSections()) }
    var picking by remember { mutableStateOf<DateField?>(null) }
    var generating by remember { mutableStateOf(false) }

    val filter = ReportFilter(range, customStart, customEnd)
    val data = snapshot?.let { ReportData(it, filter) }
    val journalCount = data?.journals?.size ?: 0
    val ocdCount = data?.ocds?.size ?: 0
    val selfChecks = data?.ybocs?.size ?: 0
    val total = journalCount + ocdCount
    // `hasExportableContent`: a summary needs entries; self-checks alone are enough for a report.
    val hasContent = (sections.analytics && total > 0) || (sections.journal && journalCount > 0) ||
        (sections.ocd && ocdCount > 0) || (sections.ybocs && selfChecks > 0)

    fun rangeLabel(): String = when (range) {
        ReportRange.Seven -> strings.string("rangeLastSevenDays")
        ReportRange.Thirty -> strings.string("rangeLastThirtyDays")
        ReportRange.Ninety -> strings.string("rangeLastNinetyDays")
        ReportRange.Year -> strings.string("rangeLastYear")
        ReportRange.AllTime -> strings.string("rangeAllTime")
        ReportRange.Custom -> "${dates.mediumDate(customStart)} – ${dates.mediumDate(customEnd)}"
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val report = data
        if (uri == null || report == null) {
            generating = false
            return@rememberLauncherForActivityResult
        }
        val label = rangeLabel()
        val chosen = sections
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { out ->
                        ReportPdf(strings).write(report, chosen, label, filter, out)
                    }
                }.isSuccess
            }
            generating = false
            if (ok) {
                onDismiss()
                navigator.showMessage(strings.string("exportReportSaved"))
            } else {
                navigator.showMessage(strings.string("exportReportFailed"))
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = screenMargin()).padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    l10n("exportReportTitle"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(onClick = onDismiss) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = l10n("cancelAction"))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(l10n("exportReportDescription"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            SectionLabel(l10n("exportTimeWindow"))
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((option, key) in RANGE_KEYS) {
                    FilterChip(
                        selected = range == option,
                        onClick = { range = option },
                        label = { Text(l10n(key)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
            if (range == ReportRange.Custom) {
                Spacer(Modifier.height(12.dp))
                DateRow(l10n("exportStart"), dates.mediumDate(customStart)) { picking = DateField.Start }
                Spacer(Modifier.height(8.dp))
                DateRow(l10n("exportEnd"), dates.mediumDate(customEnd)) { picking = DateField.End }
            }
            Spacer(Modifier.height(20.dp))
            SectionLabel(l10n("exportIncludeSections"))
            Spacer(Modifier.height(8.dp))
            SectionSwitch(l10n("exportAnalyticsSummary"), sections.analytics) { sections = sections.copy(analytics = it) }
            SectionSwitch(l10n("exportJournalEntries"), sections.journal) { sections = sections.copy(journal = it) }
            SectionSwitch(l10n("exportOcdEvents"), sections.ocd) { sections = sections.copy(ocd = it) }
            SectionSwitch(l10n("exportYbocsSelfChecks"), sections.ybocs) { sections = sections.copy(ybocs = it) }
            Spacer(Modifier.height(16.dp))
            val muted = MaterialTheme.colorScheme.onSurfaceVariant
            Text(
                l10n(
                    "exportEntrySummary",
                    "total" to total + selfChecks, "journal" to journalCount, "ocd" to ocdCount, "selfChecks" to selfChecks,
                ),
                color = muted,
            )
            if (total > 500) {
                Spacer(Modifier.height(8.dp))
                Text(l10n("exportLargeReport"), color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(12.dp))
            Text(l10n("exportPrivacyWarning"), color = muted)
            if (data != null && (!sections.hasAny || !hasContent)) {
                Spacer(Modifier.height(12.dp))
                Text(
                    l10n(if (sections.hasAny) "exportNoEntriesError" else "exportSelectSectionError"),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    generating = true
                    save.launch(filter.suggestedFileName())
                },
                enabled = data != null && sections.hasAny && hasContent && !generating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                if (generating) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text(l10n("exportSavePdf"), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    picking?.let { field ->
        val today = LocalDate.now()
        PickDayDialog(
            initial = if (field == DateField.Start) customStart else customEnd,
            min = if (field == DateField.End) customStart else null,
            max = if (field == DateField.Start) customEnd else today,
            onDismiss = { picking = null },
        ) { day ->
            picking = null
            if (field == DateField.Start) {
                customStart = day
                if (customEnd < day) customEnd = day
            } else {
                customEnd = minOf(day, today)
                if (customEnd < customStart) customStart = customEnd
            }
        }
    }
}

private val RANGE_KEYS = listOf(
    ReportRange.Seven to "rangeSevenDays",
    ReportRange.Thirty to "rangeThirtyDays",
    ReportRange.Ninety to "rangeNinetyDays",
    ReportRange.Year to "rangeYear",
    ReportRange.AllTime to "rangeAll",
    ReportRange.Custom to "rangeCustom",
)

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.semantics { heading() })
}

@Composable
private fun SectionSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun DateRow(label: String, value: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
        Text(value, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.size(8.dp))
        Icon(painterResource(R.drawable.ic_calendar), contentDescription = null, Modifier.size(18.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickDayDialog(initial: LocalDate, min: LocalDate?, max: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    // The picker works in UTC midnights.
    fun millis(day: LocalDate) = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val minMillis = min?.let(::millis)
    val maxMillis = millis(max)
    val state = rememberDatePickerState(
        initialSelectedDateMillis = millis(initial),
        yearRange = 2000..max.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) =
                utcTimeMillis <= maxMillis && (minMillis == null || utcTimeMillis >= minMillis)
            override fun isSelectableYear(year: Int) = year <= max.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val picked = state.selectedDateMillis ?: return@TextButton
                    onPick(Instant.ofEpochMilli(picked).atZone(ZoneOffset.UTC).toLocalDate())
                },
                enabled = state.selectedDateMillis != null,
            ) { Text(l10n("doneAction")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(l10n("cancelAction")) } },
    ) { DatePicker(state = state) }
}
