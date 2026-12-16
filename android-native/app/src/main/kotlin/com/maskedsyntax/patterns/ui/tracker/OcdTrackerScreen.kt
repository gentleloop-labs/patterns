package com.maskedsyntax.patterns.ui.tracker

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.unit.sp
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.records.OcdEntry
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.ocdType
import com.maskedsyntax.patterns.ui.Dates
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.rememberDates
import com.maskedsyntax.patterns.ui.components.DoodleMascot
import com.maskedsyntax.patterns.ui.components.DoodlePose
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.theme.screenMargin
import com.maskedsyntax.patterns.ui.components.TabTitle
import com.maskedsyntax.patterns.ui.components.CollapsedTabBar
import com.maskedsyntax.patterns.ui.components.titleScrolledAway
import androidx.compose.foundation.lazy.rememberLazyListState
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import com.maskedsyntax.patterns.ui.components.SlidingSegments
import androidx.compose.foundation.lazy.itemsIndexed
import com.maskedsyntax.patterns.ui.theme.rememberRevealWindow
import com.maskedsyntax.patterns.ui.theme.entrance
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.maskedsyntax.patterns.ui.theme.pressScale

/** A stored type this build doesn't know shows as an obsession. */
internal fun OcdEntry.kind(): OcdType = ocdType ?: OcdType.Obsession

private sealed interface Events {
    data object Loading : Events
    data object Failed : Events
    data class Loaded(val entries: List<OcdEntry>) : Events
}

/**
 * `OcdTrackerScreen`: the Track tab. Every tracked moment, newest first, filtered by type,
 * with "Pause an urge" on top. A row opens the event for editing; its menu also deletes it.
 */
@Composable
fun OcdTrackerScreen(modifier: Modifier = Modifier) {
    val repository = LocalRepository.current
    val navigator = LocalNavigator.current
    val dates = rememberDates()

    val state by remember(repository) {
        repository.ocdEntries()
            .map<List<OcdEntry>, Events> { Events.Loaded(it) }
            .catch { emit(Events.Failed) }
    }.collectAsStateWithLifecycle(Events.Loading)

    // null is "All".
    var filter by rememberSaveable { mutableStateOf<OcdType?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }

    fun add() = navigator.open(Route.OcdEvent())

    val list = rememberLazyListState()
    val reveal = rememberRevealWindow(if (state is Events.Loaded) "track" else null)
    val haze = rememberHazeState()
    Box(modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().hazeSource(haze), state = list, contentPadding = PaddingValues(bottom = 96.dp)) {
        item(key = "header") {
            Column(Modifier.padding(horizontal = screenMargin())) {
                TabTitle(l10n("trackerTitle"))
                Spacer(Modifier.height(20.dp))
                FilterBar(filter, onChange = { filter = it })
                Spacer(Modifier.height(16.dp))
                PauseUrgeCard(onClick = { navigator.open(Route.CompulsionDelay) })
                Spacer(Modifier.height(16.dp))
            }
        }
        when (val s = state) {
            Events.Loading -> item(key = "loading") {
                val label = l10n("trackerLoadingLabel")
                Box(
                    Modifier.fillMaxWidth().padding(top = 48.dp).semantics {
                        contentDescription = label
                        liveRegion = LiveRegionMode.Polite
                    },
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
            }
            Events.Failed -> item(key = "failed") {
                Text(
                    l10n("trackerLoadError"),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = screenMargin(), vertical = 48.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            is Events.Loaded -> {
                val shown = s.entries.filter { filter == null || it.kind() == filter }
                if (shown.isEmpty()) {
                    item(key = "empty") { EmptyTrackState(onAdd = ::add) }
                } else {
                    // Rows glide into place when filtered, added or deleted.
                    itemsIndexed(shown, key = { _, it -> it.id ?: it.hashCode().toLong() }) { index, entry ->
                        Box(Modifier.animateItem().entrance(reveal, index)) {
                            EventRow(
                                entry,
                                dates,
                                onEdit = { navigator.open(Route.OcdEvent(entry.kind().ordinal, entry.id)) },
                                onDelete = { deleting = entry.id },
                            )
                        }
                    }
                }
            }
        }
    }
    CollapsedTabBar(visible = list.titleScrolledAway(), title = l10n("trackerTitle"), haze = haze)
    }

    deleting?.let { id ->
        DeleteEventDialog(id, onDismiss = { deleting = null }, onDone = { message ->
            deleting = null
            navigator.showMessage(message)
        })
    }
}

/** `_FilterBar`: All, Obsessions, Compulsions. Above 130% text it scrolls, as in Flutter. */
@Composable
private fun FilterBar(selected: OcdType?, onChange: (OcdType?) -> Unit) {
    val options = listOf(
        null to l10n("trackerFilterAll"),
        OcdType.Obsession to l10n("trackerFilterObsessions"),
        OcdType.Compulsion to l10n("trackerFilterCompulsions"),
    )
    val groupLabel = l10n("trackerFilterGroupLabel")
    if (LocalDensity.current.fontScale > 1.3f) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .semantics { contentDescription = groupLabel }
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for ((type, label) in options) {
                FilterChip(selected = selected == type, onClick = { onChange(type) }, label = { Text(label) })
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
                ) {
                    SegmentLabel(label, bold = selected == type)
                }
            }
        }
    }
}

/** One line that shrinks (down to 11sp) rather than cut off a long word such as German's. */
@Composable
internal fun SegmentLabel(label: String, bold: Boolean, maxLines: Int = 1) {
    val style = LocalTextStyle.current.merge(
        color = LocalContentColor.current,
        fontWeight = if (bold) FontWeight.Bold else null,
        textAlign = TextAlign.Center,
    )
    BasicText(
        label,
        style = style,
        maxLines = maxLines,
        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize),
    )
}

@Composable
internal fun segmentColors() = SegmentedButtonDefaults.colors(
    // SlidingSegments draws the chosen fill behind the row, so it can slide.
    activeContainerColor = Color.Transparent,
    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    inactiveContainerColor = Color.Transparent,
    // The quieter outline, so the dividers frame the choices without drawing attention.
    activeBorderColor = MaterialTheme.colorScheme.outlineVariant,
    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
)

/** `_PauseUrgePill`, as the concept's green card. */
@Composable
private fun PauseUrgeCard(onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = press,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.pressScale(press).fillMaxWidth(),
    ) {
        Row(Modifier.padding(Keylines.Card), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_clock), contentDescription = null)
            Text(
                l10n("trackerPauseUrgeAction"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            )
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}

/** `_OcdEventCard`, as a concept list row: type, time, the moment, distress and response. */
@Composable
private fun EventRow(entry: OcdEntry, dates: Dates, onEdit: () -> Unit, onDelete: () -> Unit) {
    val type = entry.kind()
    val typeLabel = l10n(if (type == OcdType.Obsession) "trackerTypeObsession" else "trackerTypeCompulsion")
    val dateTime = entry.datetime?.toInstant()?.atZone(ZoneId.systemDefault())?.toLocalDateTime()
    val date = dateTime?.let(dates::monthDayTime).orEmpty()
    val distress = (entry.distressLevel ?: 0).toInt()
    val response = entry.response.orEmpty().ifEmpty { l10n("trackerNoStrategy") }
    val content = entry.content.orEmpty()
    val summary = l10n(
        "trackerEventSummary",
        "type" to typeLabel, "date" to date, "distress" to distress, "content" to content, "response" to response,
    )
    val editLabel = l10n("trackerEditTooltip")
    val deleteLabel = l10n("trackerDeleteTooltip")
    var menu by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = entry.id != null, onClickLabel = editLabel, onClick = onEdit)
            .semantics(mergeDescendants = true) {
                contentDescription = summary
                if (entry.id != null) customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
            }
            .padding(start = screenMargin(), end = screenMargin() - Keylines.IconButtonInset, top = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TypeChip(type, typeLabel, Modifier.clearAndSetSemantics {})
            // The time takes what is left, so the menu button always fits at large text.
            Text(
                date,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f).padding(start = 12.dp).clearAndSetSemantics {},
            )
            Box {
                // The row's own actions cover TalkBack; the menu is for touch.
                IconButton(onClick = { menu = true }, enabled = entry.id != null, modifier = Modifier.clearAndSetSemantics {}) {
                    Icon(painterResource(R.drawable.ic_more), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(editLabel) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_edit), contentDescription = null) },
                        onClick = { menu = false; onEdit() },
                    )
                    DropdownMenuItem(
                        text = { Text(deleteLabel) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_delete), contentDescription = null) },
                        onClick = { menu = false; onDelete() },
                    )
                }
            }
        }
        Column(Modifier.padding(end = 12.dp).clearAndSetSemantics {}) {
            Text(
                content,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                l10n("trackerDistressValue", "value" to distress),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = distressColor(distress),
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                response,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        HorizontalDivider(Modifier.padding(top = 16.dp, end = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** `_TypeChip`: the concept's amber compulsion and green obsession tags. */
@Composable
private fun TypeChip(type: OcdType, label: String, modifier: Modifier = Modifier) {
    val (container, content) = when (type) {
        OcdType.Compulsion -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        OcdType.Obsession -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/** `_distressColor`: calm up to 3, amber up to 7, then the error colour. */
@Composable
internal fun distressColor(level: Int): Color = when {
    level <= 3 -> MaterialTheme.colorScheme.secondary
    level <= 7 -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.error
}

@Composable
private fun EmptyTrackState(onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 42.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DoodleMascot(DoodlePose.Think, height = 96.dp)
        Text(
            l10n("trackerEmptyTitle"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            l10n("trackerEmptyBody"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Button(onClick = onAdd, modifier = Modifier.padding(top = 20.dp)) { Text(l10n("trackerEmptyAction")) }
    }
}

/** `_confirmDelete`. */
@Composable
private fun DeleteEventDialog(id: Long, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = { Text(l10n("trackerDeleteTitle")) },
        text = { Text(l10n("trackerDeleteBody")) },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !working) { Text(l10n("cancelAction")) } },
        confirmButton = {
            Button(
                onClick = {
                    working = true
                    scope.launch {
                        val deleted = runCatching { withContext(Dispatchers.IO) { repository.deleteOcdEntry(id) } }.isSuccess
                        onDone(strings.string(if (deleted) "trackerDeletedMessage" else "trackerDeleteError"))
                    }
                },
                enabled = !working,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text(l10n("trackerDeleteAction")) }
        },
    )
}
