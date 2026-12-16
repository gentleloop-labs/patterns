package com.maskedsyntax.patterns.ui.journal

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.PatternsRepository
import com.maskedsyntax.patterns.data.codec.JournalContent
import com.maskedsyntax.patterns.data.records.JournalEntry
import com.maskedsyntax.patterns.data.records.body
import com.maskedsyntax.patterns.data.records.dayKey
import com.maskedsyntax.patterns.ui.Dates
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.rememberDates
import com.maskedsyntax.patterns.ui.components.DoodleMascot
import com.maskedsyntax.patterns.ui.components.DoodlePose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.theme.screenMargin
import androidx.compose.ui.platform.LocalDensity
import com.maskedsyntax.patterns.ui.components.TabTitle
import com.maskedsyntax.patterns.ui.components.CollapsedTabBar
import com.maskedsyntax.patterns.ui.components.titleScrolledAway
import androidx.compose.foundation.lazy.rememberLazyListState
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.lazy.itemsIndexed
import com.maskedsyntax.patterns.ui.theme.rememberRevealWindow
import com.maskedsyntax.patterns.ui.theme.entrance
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.maskedsyntax.patterns.ui.theme.pressScale

/** Today in local time. */
fun today(): LocalDate = LocalDate.now()

/** The journal list's states: Flutter's `AsyncValue` for `journalProvider`. */
private sealed interface Entries {
    data object Loading : Entries
    data object Failed : Entries
    data class Loaded(val entries: List<JournalEntry>) : Entries
}

/**
 * `JournalScreen`, the Journal tab: the last ten days to jump into, search, a date picker
 * for any earlier day, and every entry, newest first. Long-press an entry to clear its day.
 * Laid out as in the Material 3 concept, with Flutter's content and behaviour.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(modifier: Modifier = Modifier) {
    val repository = LocalRepository.current
    val navigator = LocalNavigator.current
    val dates = rememberDates()
    val state by remember(repository) {
        repository.journalEntries()
            .map<List<JournalEntry>, Entries> { Entries.Loaded(it) }
            .catch { emit(Entries.Failed) }
    }.collectAsStateWithLifecycle(Entries.Loading)

    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var clearing by rememberSaveable { mutableStateOf<String?>(null) }
    val today = today()

    fun open(date: LocalDate) = navigator.open(Route.JournalEditor(date.toString()))

    // Back closes the search first, like Cancel.
    BackHandler(enabled = searching) { query = ""; searching = false }

    val list = rememberLazyListState()
    val reveal = rememberRevealWindow(if (state is Entries.Loaded) "journal" else null)
    val haze = rememberHazeState()
    Box(modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().hazeSource(haze), state = list, contentPadding = PaddingValues(bottom = 96.dp)) {
        item(key = "header") {
            if (searching) {
                SearchField(query, onQueryChange = { query = it }, onCancel = { query = ""; searching = false })
            } else {
                Header(dates, today, onSearch = { searching = true }, onPickDate = { pickingDate = true })
            }
        }
        if (!searching) item(key = "days") { DayStrip(dates, today, ::open) }

        when (val s = state) {
            Entries.Loading -> item(key = "loading") {
                val label = l10n("journalLoadingLabel")
                Box(
                    Modifier.fillMaxWidth().padding(top = 48.dp).semantics {
                        contentDescription = label
                        liveRegion = LiveRegionMode.Polite
                    },
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
            }
            Entries.Failed -> item(key = "failed") {
                Text(
                    l10n("journalLoadError"),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = screenMargin(), vertical = 48.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            is Entries.Loaded -> {
                val needle = query.lowercase()
                val shown = s.entries
                    .filter { entry ->
                        !searching || needle.isEmpty() ||
                            entry.body.plainText.lowercase().contains(needle) || entry.date.orEmpty().contains(needle)
                    }
                    .sortedByDescending { it.date }
                val todayKey = JournalEntry.dayKey(today)
                if (!searching && s.entries.none { it.date == todayKey }) {
                    item(key = "today") { TodayEntryRow(dates, today) { open(today) } }
                }
                if (shown.isEmpty()) {
                    item(key = "empty") {
                        val noMatches = searching && query.isNotEmpty()
                        EmptyState(
                            icon = if (noMatches) R.drawable.ic_search else R.drawable.ic_edit,
                            title = if (noMatches) l10n("journalNoMatchesTitle") else l10n("journalEmptyTitle"),
                            body = if (noMatches) l10n("journalNoMatchesBody", "query" to query) else l10n("journalEmptyBody"),
                            pose = if (noMatches) null else DoodlePose.Journal,
                        )
                    }
                } else {
                    // Rows glide into place as search narrows them or a day is cleared.
                    itemsIndexed(shown, key = { _, it -> it.id ?: it.date.orEmpty() }) { index, entry ->
                        val date = entry.date?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@itemsIndexed
                        Box(Modifier.animateItem().entrance(reveal, index)) {
                            EntryRow(dates, date, entry.body, today, onOpen = { open(date) }, onClear = { clearing = date.toString() })
                        }
                    }
                }
            }
        }
    }

    CollapsedTabBar(visible = !searching && list.titleScrolledAway(), title = l10n("journalTitle"), haze = haze) {
        JournalActions(onSearch = { searching = true }, onPickDate = { pickingDate = true })
    }
    }
    if (pickingDate) {
        PickDateDialog(today, onDismiss = { pickingDate = false }, onPick = { pickingDate = false; open(it) })
    }
    clearing?.let { key ->
        ClearDayDialog(
            date = LocalDate.parse(key),
            onDismiss = { clearing = null },
            onCleared = {
                clearing = null
                navigator.showMessage(it)
            },
        )
    }
}

@Composable
private fun Header(dates: Dates, today: LocalDate, onSearch: () -> Unit, onPickDate: () -> Unit) {
    Column(Modifier.padding(horizontal = screenMargin())) {
        TabTitle(l10n("journalTitle")) { JournalActions(onSearch, onPickDate) }
        Text(
            dates.monthYear(today),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun JournalActions(onSearch: () -> Unit, onPickDate: () -> Unit) {
    IconButton(onClick = onSearch) {
        Icon(painterResource(R.drawable.ic_search), contentDescription = l10n("journalSearchAction"))
    }
    IconButton(onClick = onPickDate) {
        Icon(painterResource(R.drawable.ic_calendar), contentDescription = l10n("journalChooseDateAction"))
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onCancel: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(l10n("journalSearchHint")) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            trailingIcon = if (query.isEmpty()) null else {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = l10n("journalClearSearchAction"))
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = RoundedCornerShape(28.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            modifier = Modifier.weight(1f).focusRequester(focus),
        )
        TextButton(onClick = onCancel) { Text(l10n("cancelAction")) }
    }
}

/**
 * The last seven days, today at the end, sharing the width equally so the week fits the
 * screen. With large text the pills can't shrink that far, so the week scrolls instead.
 */
@Composable
private fun DayStrip(dates: Dates, today: LocalDate, onOpen: (LocalDate) -> Unit) {
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }
    if (LocalDensity.current.fontScale > 1.3f) {
        LazyRow(
            reverseLayout = true,
            contentPadding = PaddingValues(horizontal = screenMargin(), vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(week.reversed()) { date -> DayPill(dates, date, isToday = date == today, onClick = { onOpen(date) }) }
        }
    } else {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = screenMargin(), vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (date in week) {
                DayPill(dates, date, isToday = date == today, onClick = { onOpen(date) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DayPill(dates: Dates, date: LocalDate, isToday: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val full = dates.fullDate(date)
    val label = if (isToday) l10n("journalTodayEntry") else full
    val hint = l10n("journalOpenEntryHint", "date" to full)
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = press,
        shape = RoundedCornerShape(50),
        color = if (isToday) colors.primary else colors.surfaceContainer,
        contentColor = if (isToday) colors.onPrimary else colors.onSurface,
        modifier = modifier.pressScale(press).widthIn(min = 40.dp).clearAndSetSemantics {
            contentDescription = "$label. $hint"
            role = Role.Button
            onClick { onClick(); true }
        },
    ) {
        Column(
            Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                dates.shortWeekday(date),
                style = MaterialTheme.typography.labelLarge,
                color = if (isToday) colors.onPrimary else colors.onSurfaceVariant,
                maxLines = 1,
            )
            Text(dates.dayOfMonth(date), style = MaterialTheme.typography.headlineSmall, maxLines = 1)
        }
    }
}

/** `_TodayEntryCard`: shown until today has an entry. */
@Composable
private fun TodayEntryRow(dates: Dates, today: LocalDate, onClick: () -> Unit) {
    val hint = l10n("journalOpenEntryHint", "date" to dates.fullDate(today))
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = press,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.pressScale(press).fillMaxWidth().padding(horizontal = 16.dp).semantics { contentDescription = hint },
    ) {
        Row(Modifier.padding(Keylines.Card), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_edit), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                l10n("journalTodayEntry"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            )
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
    Spacer(Modifier.height(8.dp))
}

/** `_JournalListCard`, in the concept's style: the day, then two lines of the entry. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryRow(
    dates: Dates,
    date: LocalDate,
    content: JournalContent,
    today: LocalDate,
    onOpen: () -> Unit,
    onClear: () -> Unit,
) {
    val hint = l10n("journalOpenEntryHint", "date" to dates.fullDate(date))
    val clearLabel = l10n("journalClearDayAction")
    Column(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onOpen, onClickLabel = hint, onLongClick = onClear, onLongClickLabel = clearLabel)
            .padding(horizontal = screenMargin()),
    ) {
        Text(
            dates.weekdayMonthDay(date, today),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text(
            preview(content),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** `richPreviewSpan`: bold and italic kept, bullets shown as "•". */
private fun preview(content: JournalContent): AnnotatedString = buildAnnotatedString {
    for (run in content.richRuns) {
        val style = SpanStyle(
            fontWeight = if (run.bold) FontWeight.Bold else null,
            fontStyle = if (run.italic) FontStyle.Italic else null,
        )
        withStyle(style) { append(run.text) }
    }
}

@Composable
private fun EmptyState(icon: Int, title: String, body: String, pose: DoodlePose? = null) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 42.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (pose != null) {
            DoodleMascot(pose, height = 96.dp)
        } else {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(38.dp),
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** `_DatePickerSheet`: any day up to today, then "Open entry". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickDateDialog(today: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    // The picker works in UTC midnights.
    val todayMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = todayMillis,
        yearRange = 2000..today.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
            override fun isSelectableYear(year: Int) = year <= today.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis ?: return@TextButton
                    onPick(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                },
                enabled = state.selectedDateMillis != null,
            ) { Text(l10n("journalOpenEntryAction")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(l10n("cancelAction")) } },
    ) {
        DatePicker(
            state = state,
            title = {
                Text(
                    l10n("journalChooseDateAction"),
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp),
                )
            },
        )
    }
}

/**
 * `confirmClearJournalDay`: confirm, then delete everything saved for [date]. Shared by the
 * editor's bin button and a long press on an entry. [onCleared] gets the message to show.
 */
@Composable
internal fun ClearDayDialog(date: LocalDate, onDismiss: () -> Unit, onCleared: (String) -> Unit) {
    val repository = LocalRepository.current
    val scope = rememberCoroutineScope()
    val dates = rememberDates()
    val message = l10n("journalClearedMessage")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(l10n("journalClearDayTitle")) },
        text = { Text(l10n("journalClearDayBody", "date" to dates.fullDate(date))) },
        dismissButton = { TextButton(onClick = onDismiss) { Text(l10n("journalKeepEntryAction")) } },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        clearDay(repository, date)
                        onCleared(message)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text(l10n("journalClearDayAction")) }
        },
    )
}

internal suspend fun clearDay(repository: PatternsRepository, date: LocalDate) =
    withContext(Dispatchers.IO) { repository.deleteJournalEntry(JournalEntry.dayKey(date)) }
