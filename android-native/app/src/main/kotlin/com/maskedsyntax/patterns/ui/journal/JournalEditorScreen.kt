package com.maskedsyntax.patterns.ui.journal

import android.util.TypedValue
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.PatternsRepository
import com.maskedsyntax.patterns.data.codec.RichDocument
import com.maskedsyntax.patterns.data.prefs.MeaningfulAction
import com.maskedsyntax.patterns.data.records.JournalEntry
import com.maskedsyntax.patterns.data.records.dayKey
import com.maskedsyntax.patterns.ui.components.CompletionKind
import com.maskedsyntax.patterns.ui.components.QuietCompletionSheet
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.rememberDates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.maskedsyntax.patterns.ui.theme.screenMargin

private const val AUTOSAVE_DELAY_MILLIS = 2_000L

/**
 * `JournalEntryEditor`: one day's entry, with bold, italic and bullets. Save marks the
 * activity done (the quiet "Saved" sheet, then Today). Unlike Flutter, which dropped
 * unsaved writing on Back, the text is also saved two seconds after typing stops, when the
 * app goes to the background and when the screen closes, as the iOS app does.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalEditorScreen(container: AppContainer, date: java.time.LocalDate) {
    val repository = LocalRepository.current
    val navigator = LocalNavigator.current
    val dates = rememberDates()
    val scope = rememberCoroutineScope()
    val activity = LocalActivity.current
    val dayKey = remember(date) { JournalEntry.dayKey(date) }
    val strings = LocalStrings.current

    val editor = remember { RichEditorState() }
    // Survive rotation and process death: the text being written and what was last saved.
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    var savedSnapshot by rememberSaveable { mutableStateOf<String?>(null) }
    var countedReview by rememberSaveable { mutableStateOf(false) }
    var cleared by rememberSaveable { mutableStateOf(false) }
    var completing by rememberSaveable { mutableStateOf(false) }
    var confirmingClear by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }

    val hasEntry by remember(repository, dayKey) {
        repository.journalEntries().map { entries -> entries.any { it.date == dayKey } }
    }.collectAsStateWithLifecycle(false)

    LaunchedEffect(dayKey) {
        val stored = draft ?: withContext(Dispatchers.IO) { repository.journalEntry(dayKey)?.content.orEmpty() }
        editor.load(RichDocument.fromStored(stored))
        if (savedSnapshot == null) savedSnapshot = editor.stored
        loaded = true
    }
    val saved = !loaded || editor.stored == savedSnapshot

    /** Writes the entry; true when it was stored. */
    suspend fun persist(): Boolean {
        val stored = editor.stored
        saving = true
        val result = runCatching { withContext(Dispatchers.IO) { repository.saveJournalEntry(dayKey, stored) } }
        saving = false
        val isNew = result.getOrElse {
            navigator.showMessage(strings.string("journalSaveError"))
            return false
        }
        recordSaved(container, isNew, firstThisVisit = !countedReview)
        countedReview = true
        savedSnapshot = stored
        return true
    }

    fun canAutosave() = loaded && !cleared && !saving && !saved && !editor.isBlank

    // Keep the draft for recreation, and autosave once typing pauses.
    LaunchedEffect(editor.stored, loaded) {
        if (loaded) draft = editor.stored
        if (!canAutosave()) return@LaunchedEffect
        delay(AUTOSAVE_DELAY_MILLIS)
        if (canAutosave()) persist()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (canAutosave()) scope.launch { persist() }
    }
    val leaving by rememberUpdatedState { canAutosave() }
    DisposableEffect(Unit) {
        onDispose {
            // Rotation keeps the draft instead; leaving saves it.
            if (activity?.isChangingConfigurations != true && leaving()) {
                val stored = editor.stored
                container.scope.launch { autosave(container, repository, dayKey, stored, !countedReview) }
            }
        }
    }

    fun save() {
        if (editor.isBlank) {
            navigator.showMessage(strings.string("journalNothingToSaveMessage"))
            return
        }
        scope.launch { if (persist()) completing = true }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = navigator::back) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = l10n("backAction"))
                    }
                },
                actions = {
                    if (hasEntry) {
                        IconButton(onClick = { confirmingClear = true }, enabled = !saving) {
                            Icon(painterResource(R.drawable.ic_delete), contentDescription = l10n("journalClearDayAction"))
                        }
                    }
                    TextButton(onClick = ::save, enabled = !saving && !saved) {
                        Text(l10n("journalSaveAction"), fontWeight = FontWeight.SemiBold)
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
                .imePadding(),
        ) {
            Row(
                Modifier.padding(horizontal = screenMargin()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_calendar),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(dates.fullDateWithWeekday(date), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        when {
                            saving -> l10n("journalSavingStatus")
                            saved -> l10n("journalSavedStatus")
                            else -> l10n("journalUnsavedStatus")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            HorizontalDivider(Modifier.padding(start = screenMargin(), end = screenMargin(), top = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Editor(editor, Modifier.weight(1f).fillMaxWidth())
            FormatBar(editor)
        }
    }

    if (confirmingClear) {
        ClearDayDialog(
            date = date,
            onDismiss = { confirmingClear = false },
            onCleared = { message ->
                confirmingClear = false
                cleared = true
                navigator.back()
                navigator.showMessage(message)
            },
        )
    }
    if (completing) {
        QuietCompletionSheet(CompletionKind.Journal, onDone = {
            completing = false
            navigator.returnToToday()
        })
    }
}

/** The text field, styled from the theme; its own scrolling keeps the caret in view. */
@Composable
private fun Editor(state: RichEditorState, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val label = l10n("journalEditorLabel")
    val hint = l10n("journalEditorHint")
    val placeholder = l10n("journalStartWritingPlaceholder")
    AndroidView(
        factory = { context ->
            RichEditText(context, state).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                setPadding((20 * resources.displayMetrics.density).toInt(), (18 * resources.displayMetrics.density).toInt(),
                    (20 * resources.displayMetrics.density).toInt(), (18 * resources.displayMetrics.density).toInt())
                autoFocus = true
            }
        },
        update = { view ->
            view.setTextColor(colors.onSurface.toArgb())
            view.setHintTextColor(colors.onSurfaceVariant.copy(alpha = 0.6f).toArgb())
            view.highlightColor = colors.primary.copy(alpha = 0.3f).toArgb()
            view.hint = placeholder
            view.accessibilityLabel = "$label. $hint"
        },
        modifier = modifier,
    )
}

/** `JournalFormatToolbar`: bold, italic and bullets, with Flutter's hint beside them. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun FormatBar(state: RichEditorState) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
                verticalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(Modifier.padding(4.dp)) {
                        FormatToggle(l10n("formatBold"), state.isBold, state::toggleBold) {
                            Text("B", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        }
                        FormatToggle(l10n("formatItalic"), state.isItalic, state::toggleItalic) {
                            Text("I", fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        }
                        FormatToggle(l10n("formatBulletedList"), state.isBullet, state::toggleBullet) {
                            Icon(painterResource(R.drawable.ic_list), contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Text(
                    l10n("journalFormatSelectionHint"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun FormatToggle(label: String, active: Boolean, onToggle: () -> Unit, content: @Composable () -> Unit) {
    IconToggleButton(
        checked = active,
        onCheckedChange = { onToggle() },
        colors = IconButtonDefaults.iconToggleButtonColors(
            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.semantics { contentDescription = label },
    ) { content() }
}

/** The save counters, as Flutter's `saveEntry` and `ReviewPromptService.recordJournalSaved`. */
private fun recordSaved(container: AppContainer, isNew: Boolean, firstThisVisit: Boolean) {
    if (isNew) {
        container.preferences.recordMeaningfulAction(MeaningfulAction.Journal)
        container.events.logFirstJournalEntryCreated()
    }
    // Once per visit to the editor, so autosaves don't inflate the review prompt's count.
    if (firstThisVisit) container.preferences.recordReviewJournalSaved()
}

/** A save that finishes after the screen has gone. */
private suspend fun autosave(
    container: AppContainer,
    repository: PatternsRepository,
    dayKey: String,
    stored: String,
    firstThisVisit: Boolean,
) {
    val isNew = runCatching { withContext(Dispatchers.IO) { repository.saveJournalEntry(dayKey, stored) } }.getOrNull() ?: return
    recordSaved(container, isNew, firstThisVisit)
}
