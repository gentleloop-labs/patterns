package com.maskedsyntax.patterns.ui.practice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.local
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.YbocsAssessment
import com.maskedsyntax.patterns.data.records.YbocsSeverity
import com.maskedsyntax.patterns.data.records.severityBand
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.ui.insights.color
import com.maskedsyntax.patterns.ui.insights.labelKey
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.rememberDates
import com.maskedsyntax.patterns.ui.rememberNumbers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.theme.screenMargin

private enum class YbocsStage { Intro, Checklist, Severity, Results }

private const val UNANSWERED = -1

/** Keeps a list in saved state across rotation and process death. */
internal fun <T : Any> listStateSaver() = listSaver<MutableState<List<T>>, T>(save = { it.value }, restore = { mutableStateOf(it) })

/** Room for "Wiederholen" in a third of a phone's width. */
private val TightButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

/**
 * `YbocsScreen`: a Y-BOCS-based self-check. Pick what fits from the symptom checklist,
 * answer ten severity questions, see the result and choose whether to keep it. In first
 * run ([onFirstRunDone]) closing after a save goes on to the first-run result.
 */
@Composable
fun YbocsScreen(onFirstRunDone: (() -> Unit)? = null, onBack: (() -> Unit)? = null) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    fun t(key: String) = strings.string("ybocsText", "key" to key)

    var stage by rememberSaveable { mutableStateOf(YbocsStage.Intro) }
    var selected by rememberSaveable(saver = listStateSaver()) { mutableStateOf(emptyList<String>()) }
    var answers by rememberSaveable(saver = listStateSaver()) { mutableStateOf(List(ybocsQuestions.size) { UNANSWERED }) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var saved by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    fun score(dimension: YbocsDimension) =
        ybocsQuestions.indices.filter { ybocsQuestions[it].dimension == dimension }.sumOf { answers[it].coerceAtLeast(0) }
    val obsessions = score(YbocsDimension.Obsessions)
    val compulsions = score(YbocsDimension.Compulsions)
    val total = obsessions + compulsions
    val categories = ybocsCategories.filter { c -> c.items.any { it in selected } }

    fun close() {
        if (onFirstRunDone != null && saved) onFirstRunDone() else (onBack ?: navigator::back)()
    }

    fun restart() {
        stage = YbocsStage.Checklist
        selected = emptyList()
        answers = List(ybocsQuestions.size) { UNANSWERED }
        index = 0
        saved = false
        saving = false
    }

    fun save() {
        if (saving) return
        saving = true
        scope.launch {
            val now = DartTimestamp.now()
            val assessment = YbocsAssessment(
                datetime = now,
                obsessionScore = obsessions.toLong(),
                compulsionScore = compulsions.toLong(),
                totalScore = total.toLong(),
                severity = YbocsSeverity.forScore(total).ordinal.toLong(),
                itemScores = answers.joinToString(",") { it.coerceAtLeast(0).toString() },
                themes = categories.joinToString(",") { it.id },
                symptoms = selected.joinToString(","),
                createdAt = now,
            )
            val stored = runCatching { withContext(Dispatchers.IO) { repository.insertYbocsAssessment(assessment) } }.isSuccess
            saved = stored
            saving = false
            navigator.showMessage(t(if (stored) "saveSuccess" else "saveError"))
        }
    }

    fun stepBack() {
        when (stage) {
            YbocsStage.Intro -> close()
            YbocsStage.Checklist -> stage = YbocsStage.Intro
            YbocsStage.Severity -> if (index == 0) stage = YbocsStage.Checklist else index--
            YbocsStage.Results -> close()
        }
    }
    BackHandler(onBack = ::stepBack)

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (stage) {
                YbocsStage.Intro -> Intro(onBegin = { stage = YbocsStage.Checklist }, onClose = ::stepBack)
                YbocsStage.Checklist -> Paged(
                    title = t("checklistTitle"),
                    onBack = ::stepBack,
                    bottom = {
                        Button(onClick = { stage = YbocsStage.Severity }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(strings.string("ybocsSelectedCount", "count" to selected.size), fontWeight = FontWeight.Bold)
                        }
                    },
                ) {
                    Text(t("checklistBody"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    for (dimension in YbocsDimension.entries) {
                        val key = if (dimension == YbocsDimension.Obsessions) "obsessions" else "compulsions"
                        Column {
                            Text(t(key), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                            Spacer(Modifier.height(4.dp))
                            Text(t("${key}Description"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        for (category in ybocsCategories.filter { it.kind == dimension }) {
                            CategoryBlock(category, selected) { id ->
                                selected = if (id in selected) selected - id else selected + id
                            }
                        }
                    }
                }
                YbocsStage.Severity -> {
                    val question = ybocsQuestions[index]
                    val answer = answers[index]
                    val last = index == ybocsQuestions.lastIndex
                    val progress = strings.string("ybocsQuestionProgress", "current" to index + 1, "total" to ybocsQuestions.size)
                    Paged(
                        title = progress,
                        subtitle = t(if (question.dimension == YbocsDimension.Obsessions) "obsessions" else "compulsions"),
                        progress = (index + 1f) / ybocsQuestions.size,
                        onBack = ::stepBack,
                        bottom = {
                            Button(
                                onClick = { if (last) stage = YbocsStage.Results else index++ },
                                enabled = answer != UNANSWERED,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            ) { Text(t(if (last) "seeResults" else "next"), fontWeight = FontWeight.Bold) }
                        },
                    ) {
                        Text(
                            strings.string("ybocsQuestionPrompt", "question" to question.id),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (score in 0..4) {
                                OptionRow(strings.string("ybocsQuestionOption", "option" to "${question.id}_$score"), answer == score) {
                                    answers = answers.toMutableList().also { it[index] = score }
                                }
                            }
                        }
                    }
                }
                YbocsStage.Results -> Paged(
                    title = t("resultsTitle"),
                    onBack = ::stepBack,
                    bottom = {
                        // `_ResultsView`'s bar: Save gets two thirds of the row; they stack at large text.
                        val retake = @Composable { m: Modifier ->
                            OutlinedButton(onClick = ::restart, enabled = !saving, contentPadding = TightButtonPadding, modifier = m.heightIn(min = 52.dp)) { Text(t("retake"), textAlign = TextAlign.Center) }
                        }
                        val keep = @Composable { m: Modifier ->
                            Button(onClick = ::save, enabled = !saved && !saving, contentPadding = TightButtonPadding, modifier = m.heightIn(min = 52.dp)) {
                                Text(t(if (saving) "saving" else if (saved) "saved" else "saveHistory"), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            }
                        }
                        BoxWithConstraints {
                            if (LocalDensity.current.fontScale >= 1.5f || maxWidth < 330.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    keep(Modifier.fillMaxWidth())
                                    retake(Modifier.fillMaxWidth())
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    retake(Modifier.weight(1f))
                                    keep(Modifier.weight(2f))
                                }
                            }
                        }
                    },
                ) {
                    val hasObsessions = categories.any { it.kind == YbocsDimension.Obsessions } || obsessions > 0
                    val hasCompulsions = categories.any { it.kind == YbocsDimension.Compulsions } || compulsions > 0
                    SeverityCard(YbocsSeverity.forScore(total), total)
                    SoftCard {
                        CardTitle(t("breakdownTitle"))
                        ScoreBar(t("obsessions"), obsessions)
                        ScoreBar(t("compulsions"), compulsions)
                    }
                    SoftCard {
                        CardTitle(t("typesTitle"))
                        val types = listOfNotNull(t("obsessions").takeIf { hasObsessions }, t("compulsions").takeIf { hasCompulsions })
                        if (types.isNotEmpty()) Chips(types)
                        val text = when {
                            hasObsessions && hasCompulsions -> "typesBoth"
                            hasObsessions -> "typesObsessions"
                            hasCompulsions -> "typesCompulsions"
                            else -> "typesNone"
                        }
                        Text(t(text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (categories.isNotEmpty()) {
                        SoftCard {
                            CardTitle(t("themesTitle"))
                            Text(t("themesBody"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Chips(categories.map { strings.string("ybocsCategoryTitle", "category" to it.id) })
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(R.drawable.ic_heart), contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(10.dp))
                                CardTitle(t("nextStepsTitle"))
                            }
                            Text(t("nextStepsBody"), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

/** A step with a header, scrolling content and a fixed action bar (`_BottomBar`). */
@Composable
private fun Paged(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    progress: Float? = null,
    bottom: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        PracticeHeader(title, onBack)
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 60.dp, end = 20.dp),
            )
        }
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth().padding(horizontal = screenMargin(), vertical = 12.dp).height(6.dp).clearAndSetSemantics {},
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = screenMargin(), vertical = 16.dp),
                verticalArrangement = FormSpacing,
            ) { content() }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = screenMargin(), vertical = 12.dp)) { bottom() }
        }
    }
}

/** `_IntroView`: what the check is, past results, and Begin. */
@Composable
private fun Intro(onBegin: () -> Unit, onClose: () -> Unit) {
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val navigator = LocalNavigator.current
    fun t(key: String) = strings.string("ybocsText", "key" to key)
    val history by remember(repository) { repository.ybocsAssessments().loadable() }.collectAsStateWithLifecycle(Loadable.Loading)
    val items = (history as? Loadable.Ready)?.items.orEmpty()
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }

    FormPage(t("title"), onBack = onClose) {
        Text(t("introBody"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(t("disclaimer"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
        }
        SoftCard {
            IntroPoint(R.drawable.ic_clipboard, t("spotTitle"), t("spotBody"))
            IntroPoint(R.drawable.ic_chart, t("impactTitle"), t("impactBody"))
            IntroPoint(R.drawable.ic_insights, t("resultIntroTitle"), t("resultIntroBody"))
        }
        if (items.isNotEmpty()) {
            SoftCard {
                CardTitle(t("historyTitle"))
                Text(t("historyBody"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                items.take(5).forEach { HistoryRow(it, onDelete = { deleting = it.id }) }
            }
        }
        Button(onClick = onBegin, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(t(if (items.isEmpty()) "begin" else "retakeAction"), fontWeight = FontWeight.Bold)
        }
        Text(
            t("privacyDuration"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    val id = deleting
    if (id != null) {
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(t("deleteTitle")) },
            text = { Text(t("deleteBody")) },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(t("cancel")) } },
            confirmButton = {
                Button(
                    onClick = {
                        deleting = null
                        scope.launch {
                            val ok = runCatching { withContext(Dispatchers.IO) { repository.deleteYbocsAssessment(id) } }.isSuccess
                            navigator.showMessage(t(if (ok) "deleteSuccess" else "deleteError"))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text(t("deleteAction")) }
            },
        )
    }
}

@Composable
private fun IntroPoint(icon: Int, title: String, body: String) {
    Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** `_HistoryRow`: severity, score and date, with delete. */
@Composable
private fun HistoryRow(assessment: YbocsAssessment, onDelete: () -> Unit) {
    val strings = LocalStrings.current
    val dates = rememberDates()
    val total = (assessment.totalScore ?: 0L).toInt()
    val severity = assessment.severityBand ?: YbocsSeverity.forScore(total)
    val label = strings.string(severity.labelKey)
    val date = assessment.datetime?.local(ZoneId.systemDefault())?.let { dates.fullDate(it.toLocalDate()) }.orEmpty()
    val summary = strings.string("ybocsHistorySummary", "severity" to label, "score" to total, "date" to date)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clearAndSetSemantics { contentDescription = summary }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(severity.color, CircleShape))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("$label · $total/40", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                painterResource(R.drawable.ic_delete),
                contentDescription = strings.string("ybocsText", "key" to "deleteTooltip"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** `_CategoryBlock`: one category's symptoms as checkboxes, with a count once any is ticked. */
@Composable
private fun CategoryBlock(category: YbocsCategory, selected: List<String>, onToggle: (String) -> Unit) {
    val strings = LocalStrings.current
    val numbers = rememberNumbers()
    val count = category.items.count { it in selected }
    SoftCard(spacing = 2.dp) {
        Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.string("ybocsCategoryTitle", "category" to category.id),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (count > 0) {
                Text(
                    numbers.integer(count),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .clearAndSetSemantics { contentDescription = strings.string("ybocsCategorySelectedCount", "count" to count) },
                )
            }
        }
        for (item in category.items) {
            val checked = item in selected
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle(item) }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = checked, onCheckedChange = null)
                Spacer(Modifier.width(12.dp))
                Text(
                    strings.string("ybocsSymptomLabel", "symptom" to item),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                )
            }
        }
    }
}

/** `_OptionRow`: one answer as a radio card. */
@Composable
private fun OptionRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    val shape = MaterialTheme.shapes.large
    val primary = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .background(if (selected) primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface, shape)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outlineVariant, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(8.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) FontWeight.SemiBold else null, modifier = Modifier.weight(1f))
    }
}

/** `_SeverityCard`: the total, its band and what the band means. */
@Composable
private fun SeverityCard(severity: YbocsSeverity, total: Int) {
    val strings = LocalStrings.current
    val label = strings.string(severity.labelKey)
    val blurb = strings.string("ybocsSeverityBlurb", "severity" to severity.name.lowercase())
    val summary = strings.string(
        "ybocsSeveritySummary",
        "severity" to label,
        "score" to strings.string("ybocsScoreOutOf", "score" to total, "maximum" to 40),
        "description" to blurb,
    )
    val color = severity.color
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = summary },
    ) {
        Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.Bottom) {
                Text("$total", fontSize = 56.sp, fontWeight = FontWeight.Bold, color = color, lineHeight = 56.sp)
                Text(" / 40", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.padding(bottom = 8.dp)
                        .background(color.copy(alpha = 0.18f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
            Text(blurb, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** `_ScoreBar`: a subtotal out of 20. */
@Composable
private fun ScoreBar(label: String, score: Int) {
    val strings = LocalStrings.current
    val summary = strings.string("ybocsSubtotalSummary", "label" to label, "score" to strings.string("ybocsScoreOutOf", "score" to score, "maximum" to 20))
    Column(Modifier.clearAndSetSemantics { contentDescription = summary }) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("$score/20", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { score / 20f },
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.fillMaxWidth().height(8.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(labels: List<String>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (label in labels) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun CardTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
}

/** `_CockpitCard`. */
@Composable
private fun SoftCard(spacing: androidx.compose.ui.unit.Dp = 14.dp, content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(spacing)) { content() }
    }
}

