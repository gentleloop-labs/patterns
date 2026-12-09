package com.maskedsyntax.patterns.ui.insights

import androidx.activity.compose.LocalActivity
import com.maskedsyntax.patterns.platform.PlayReview
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import com.maskedsyntax.patterns.ui.report.ExportReportSheet
import com.maskedsyntax.patterns.data.analytics.ReportRange
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.analytics.ActivitySnapshot
import com.maskedsyntax.patterns.data.analytics.ProEntryPoint
import com.maskedsyntax.patterns.ui.components.showPaywall
import com.maskedsyntax.patterns.data.analytics.CalmInsightsSummary
import com.maskedsyntax.patterns.data.analytics.InsightDelta
import com.maskedsyntax.patterns.data.analytics.RecoveryDashboard
import com.maskedsyntax.patterns.data.analytics.RecoveryInsights
import com.maskedsyntax.patterns.data.analytics.activitySnapshot
import com.maskedsyntax.patterns.data.records.YbocsSeverity
import com.maskedsyntax.patterns.data.records.severityBand
import com.maskedsyntax.patterns.ui.Numbers
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.rememberDates
import com.maskedsyntax.patterns.ui.rememberNumbers
import com.maskedsyntax.patterns.ui.tracker.SegmentLabel
import com.maskedsyntax.patterns.ui.tracker.segmentColors
import com.maskedsyntax.patterns.ui.components.DoodleMascot
import com.maskedsyntax.patterns.ui.components.DoodlePose
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.math.roundToInt
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.components.TabTitle
import com.maskedsyntax.patterns.ui.components.CollapsedTabBar
import com.maskedsyntax.patterns.ui.components.titleScrolledAway
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import com.maskedsyntax.patterns.ui.components.SlidingSegments
import com.maskedsyntax.patterns.ui.theme.rememberRevealWindow
import com.maskedsyntax.patterns.ui.theme.entrance
import com.maskedsyntax.patterns.ui.theme.LocalReveal
import androidx.compose.runtime.CompositionLocalProvider

private enum class InsightTab(val key: String) {
    Overview("insightsOverviewTab"),
    Obsessions("insightsObsessionsTab"),
    Compulsions("insightsCompulsionsTab"),
    Erp("insightsErpTab"),
}

private sealed interface Snapshot {
    data object Loading : Snapshot
    data object Failed : Snapshot
    data class Loaded(val data: ActivitySnapshot) : Snapshot
}

/** What the cards read: the range's dashboard, and the settings that shape it. */
private class InsightsModel(
    val data: ActivitySnapshot,
    val summary: RecoveryDashboard,
    val calm: Boolean,
    val pro: Boolean,
    val numbers: Numbers,
    /** Opens the paywall from the practice activity teaser. */
    val unlock: () -> Unit,
)

/**
 * `AnalyticsScreen` (`lib/mobile/screens/analytics_screen.dart`): the Insights tab. Four views
 * of one date range: overview, obsessions, compulsions and ERP. With calm insights on it drops
 * the score, the changes against the previous period and consistency, and keeps plain counts.
 * One column on a phone; two on a wide screen.
 */
@Composable
fun InsightsScreen(container: AppContainer, modifier: Modifier = Modifier) {
    val repository = LocalRepository.current
    val navigator = LocalNavigator.current
    val state by remember(repository) {
        repository.activitySnapshot()
            .map<ActivitySnapshot, Snapshot> { Snapshot.Loaded(it) }
            .catch { emit(Snapshot.Failed) }
    }.collectAsStateWithLifecycle(Snapshot.Loading)

    var range by rememberSaveable { mutableStateOf(RecoveryInsights.Range.Thirty) }
    var tab by rememberSaveable { mutableStateOf(InsightTab.Overview) }
    val numbers = rememberNumbers()
    // Read on each pass: both are changed elsewhere (Settings, the Pro purchase).
    val calm = container.preferences.calmInsightsEnabled
    val pro = container.proUnlocked

    // Flutter's 20-second linger: a calm moment to ask Google Play for its review sheet,
    // within ReviewSessions' rules. Leaving Insights sooner cancels it.
    val activity = LocalActivity.current
    LaunchedEffect(Unit) {
        delay(20_000)
        activity?.let { container.review.maybeRequest(it, PlayReview.ANALYTICS_LINGER) }
    }

    val loaded = state as? Snapshot.Loaded
    val model = remember(loaded, range, calm, pro, numbers) {
        loaded?.let {
            InsightsModel(it.data, RecoveryInsights.dashboard(it.data, range.days), calm, pro, numbers) {
                showPaywall(container, navigator, ProEntryPoint.RecoveryMetrics)
            }
        }
    }

    var exporting by rememberSaveable { mutableStateOf(false) }
    val grid = rememberLazyStaggeredGridState()
    val reveal = rememberRevealWindow(if (model != null) "insights" else null)
    val haze = rememberHazeState()
    BoxWithConstraints(modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 840.dp) 2 else 1
        CompositionLocalProvider(LocalReveal provides reveal) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(columns),
            state = grid,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalItemSpacing = 16.dp,
            modifier = Modifier.fillMaxSize().hazeSource(haze),
        ) {
            item(key = "header", span = StaggeredGridItemSpan.FullLine) {
                Header(range, onRange = { range = it }, tab, onTab = { tab = it }, onExport = { exporting = true })
            }
            when (state) {
                Snapshot.Loading -> item(key = "loading", span = StaggeredGridItemSpan.FullLine) {
                    val label = l10n("insightsLoading")
                    Box(
                        Modifier.fillMaxWidth().padding(top = 48.dp).semantics {
                            contentDescription = label
                            liveRegion = LiveRegionMode.Polite
                        },
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                }
                Snapshot.Failed -> item(key = "failed", span = StaggeredGridItemSpan.FullLine) {
                    Text(
                        l10n("insightsLoadError"),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                is Snapshot.Loaded -> if (model != null) {
                    cards(tab, model).forEachIndexed { index, (key, card) ->
                        item(key = "$tab-$key") { Box(Modifier.animateItem().entrance(reveal, index)) { card() } }
                    }
                }
            }
        }
        }
        CollapsedTabBar(visible = grid.titleScrolledAway(), title = l10n("insightsTitle"), haze = haze) { ExportAction { exporting = true } }
    }
    if (exporting) {
        val initial = when (range) {
            RecoveryInsights.Range.Seven -> ReportRange.Seven
            RecoveryInsights.Range.Thirty -> ReportRange.Thirty
            RecoveryInsights.Range.Ninety -> ReportRange.Ninety
            RecoveryInsights.Range.Year -> ReportRange.Year
        }
        ExportReportSheet(initial, onDismiss = { exporting = false })
    }
}

/** The cards of a view, in Flutter's order. */
private fun cards(tab: InsightTab, m: InsightsModel): List<Pair<String, @Composable () -> Unit>> = buildList {
    val s = m.summary
    when (tab) {
        InsightTab.Overview -> {
            if (m.calm) {
                add("calm" to { CalmActivityCard(RecoveryInsights.calmInsights(m.data)) })
            } else {
                add("score" to { ScoreCard(m, RecoveryInsights.hasEnoughForProgress(m.data)) })
            }
            add("mood" to { MoodCard(m) })
            add("ybocs" to { YbocsCard(m) })
            add("practice" to { PracticeTiles(m) })
            if (!m.calm) add("consistency" to { ConsistencyCard(m) })
            add("themes" to { ThemesCard(m) })
            add("metrics" to { RecoveryMetricsCard(m) })
        }
        InsightTab.Obsessions -> {
            add("kpis" to {
                KpiTiles(
                    Kpi(l10n("insightsObsessionsLogged"), m.numbers.integer(s.thoughts)),
                    Kpi(l10n("insightsThemesFound"), m.numbers.integer(s.topThemes.size)),
                )
            })
            add("ybocs" to { YbocsCard(m) })
            add("themes" to { ThemesCard(m) })
            add("mood" to { MoodCard(m) })
        }
        InsightTab.Compulsions -> {
            add("kpis" to {
                KpiTiles(
                    Kpi(l10n("insightsCompulsions"), m.numbers.integer(s.compulsions)),
                    Kpi(
                        l10n("insightsAverageIntensityShort"),
                        "${m.numbers.oneDecimal(s.averageUrge)} ${l10n("insightsOutOfTenShort")}",
                    ),
                )
            })
            add("urge" to { UrgeCard(m, wide = true) })
            if (!m.calm) add("consistency" to { ConsistencyCard(m) })
        }
        InsightTab.Erp -> {
            add("erp" to { ErpCard(m, wide = true) })
            if (!m.calm) add("consistency" to { ConsistencyCard(m) })
            add("metrics" to { RecoveryMetricsCard(m) })
        }
    }
}

// region Header

@Composable
private fun Header(
    range: RecoveryInsights.Range,
    onRange: (RecoveryInsights.Range) -> Unit,
    tab: InsightTab,
    onTab: (InsightTab) -> Unit,
    onExport: () -> Unit,
) {
    Column {
        TabTitle(l10n("insightsTitle")) { ExportAction(onExport) }
        Spacer(Modifier.height(20.dp))
        RangePicker(range, onRange)
        Spacer(Modifier.height(16.dp))
        TabBar(tab, onTab)
    }
}

/** Flutter's export button: the report sheet, starting from the range shown here. */
@Composable
private fun ExportAction(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_report), contentDescription = l10n("insightsExportReport"))
    }
}

private val RecoveryInsights.Range.labelKey: String
    get() = when (this) {
        RecoveryInsights.Range.Seven -> "rangeLastSevenDays"
        RecoveryInsights.Range.Thirty -> "rangeLastThirtyDays"
        RecoveryInsights.Range.Ninety -> "rangeLastNinetyDays"
        RecoveryInsights.Range.Year -> "rangeLastYear"
    }

/** The concept's outlined dropdown, showing the current range. */
@Composable
private fun RangePicker(range: RecoveryInsights.Range, onRange: (RecoveryInsights.Range) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val current = l10n(range.labelKey)
    val action = l10n("insightsChangeRange")
    Box {
        OutlinedButton(
            onClick = { open = true },
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(start = 16.dp, end = 12.dp),
            modifier = Modifier.height(48.dp).semantics { contentDescription = "$action, $current" },
        ) {
            Text(current, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.width(16.dp))
            Icon(painterResource(R.drawable.ic_down), contentDescription = null, Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (option in RecoveryInsights.Range.entries) {
                DropdownMenuItem(
                    text = { Text(l10n(option.labelKey), fontWeight = if (option == range) FontWeight.Bold else null) },
                    onClick = {
                        open = false
                        onRange(option)
                    },
                    modifier = Modifier.semantics { selected = option == range },
                )
            }
        }
    }
}

/**
 * Four segments, as in the concept. When a label wouldn't fit its segment even at the
 * smallest size (long German labels, large text), chips that scroll instead.
 */
@Composable
private fun TabBar(selected: InsightTab, onChange: (InsightTab) -> Unit) {
    val labels = InsightTab.entries.map { l10n(it.key) }
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Each segment has its share of the row less 12dp of padding on each side.
        val segmentWidth = with(LocalDensity.current) { (maxWidth / labels.size - 24.dp).roundToPx() }
        val fits = LocalDensity.current.fontScale <= 1.3f &&
            labels.all { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width <= segmentWidth }
        if (!fits) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InsightTab.entries.forEachIndexed { index, tab ->
                    FilterChip(selected = selected == tab, onClick = { onChange(tab) }, label = { Text(labels[index]) })
                }
            }
        } else {
            SlidingSegments(InsightTab.entries.size, InsightTab.entries.indexOf(selected), Modifier.fillMaxWidth()) {
                InsightTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selected == tab,
                        onClick = { onChange(tab) },
                        shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                        icon = {},
                        colors = segmentColors(),
                    ) { SegmentLabel(labels[index], bold = selected == tab) }
                }
            }
        }
    }
}

// endregion

// region Building blocks

@Composable
private fun InsightCard(
    title: String?,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: Color = MaterialTheme.colorScheme.onSurface,
    footer: String? = null,
    body: @Composable () -> Unit,
) {
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.extraLarge, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
            }
            body()
            if (footer != null) {
                Text(footer, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.75f))
            }
        }
    }
}

@Composable
private fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = mutedContentColor(), modifier = modifier)
}

@Composable
private fun mutedContentColor(): Color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.75f)

/** A big number with its unit, as the concept's tiles show it. */
@Composable
private fun BigNumber(value: String, unit: String? = null) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(value, style = MaterialTheme.typography.displaySmall)
        if (unit != null) {
            Spacer(Modifier.width(6.dp))
            Text(unit, style = MaterialTheme.typography.titleMedium, color = mutedContentColor(), modifier = Modifier.padding(bottom = 4.dp))
        }
    }
}

/** `_DeltaLabel`: the change against the previous period, coloured by meaning; the arrow follows the number. */
@Composable
private fun DeltaLabel(delta: InsightDelta, comparison: String, numbers: Numbers) {
    val value = numbers.oneDecimal(abs(delta.value))
    val text = when {
        delta.value > 0 -> l10n("insightsDeltaIncrease", "value" to value, "comparison" to comparison)
        delta.value < 0 -> l10n("insightsDeltaDecrease", "value" to value, "comparison" to comparison)
        else -> l10n("insightsDeltaUnchanged", "comparison" to comparison)
    }
    val color = when (delta.tone) {
        InsightDelta.Tone.Positive -> MaterialTheme.colorScheme.secondary
        InsightDelta.Tone.Negative -> MaterialTheme.colorScheme.error
        InsightDelta.Tone.Neutral -> mutedContentColor()
    }
    Text(text, style = MaterialTheme.typography.labelLarge, color = color)
}

@Composable
private fun comparedWithPrevious(days: Int) = l10n("insightsComparedPreviousDays", "count" to days)

private class Kpi(val label: String, val value: String)

/** Two tiles side by side (the concept's "Practice activity" pair); stacked when there is no room. */
@Composable
private fun TilePair(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    BoxWithConstraints {
        if (maxWidth < 320.dp || LocalDensity.current.fontScale > 1.3f) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                first(Modifier)
                second(Modifier)
            }
        } else {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                first(Modifier.weight(1f).fillMaxHeight())
                second(Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun KpiTiles(first: Kpi, second: Kpi) {
    @Composable
    fun tile(kpi: Kpi, modifier: Modifier, container: Color) {
        InsightCard(null, modifier.semantics(mergeDescendants = true) {}, container = container) {
            Text(kpi.value, style = MaterialTheme.typography.displaySmall)
            Muted(kpi.label)
        }
    }
    TilePair(
        { tile(first, it, MaterialTheme.colorScheme.primaryContainer) },
        { tile(second, it, MaterialTheme.colorScheme.surfaceContainer) },
    )
}

// endregion

// region Cards

@Composable
private fun CalmActivityCard(summary: CalmInsightsSummary) {
    val facts = listOfNotNull(
        summary.journalCount.takeIf { it > 0 }?.let { l10n("calmJournalActivity", "count" to it) },
        summary.trackedMomentCount.takeIf { it > 0 }?.let { l10n("calmTrackedActivity", "count" to it) },
        summary.delayCount.takeIf { it > 0 }?.let { l10n("calmDelayActivity", "count" to it) },
        summary.erpPracticeCount.takeIf { it > 0 }?.let { l10n("calmErpActivity", "count" to it) },
        summary.exposureCount.takeIf { it > 0 }?.let { l10n("calmExposureActivity", "count" to it) },
    )
    InsightCard(l10n("calmRecentActivityTitle")) {
        Muted(if (facts.isEmpty()) l10n("calmNoRecentActivity") else facts.joinToString(", "))
    }
}

/** `_RecoveryScoreCard`: no number until there is enough activity to show a trend. */
@Composable
private fun ScoreCard(m: InsightsModel, enoughData: Boolean) {
    val s = m.summary
    val title = l10n("insightsPracticeProgress")
    InsightCard(
        title,
        container = MaterialTheme.colorScheme.primaryContainer,
        footer = if (enoughData) l10n("insightsPracticeProgressBoundary") else null,
    ) {
        if (enoughData) {
            BigNumber(m.numbers.wholePercent(s.recoveryScore))
            DeltaLabel(s.scoreDelta, comparedWithPrevious(s.rangeDays), m.numbers)
            TrendChart(title, s.scoreTrend, 0.0..100.0, m.numbers, height = 96.dp, showAxes = false)
        } else {
            Muted(l10n(if (s.hasAnyData) "insightsScoreNeedsMoreActivity" else "insightsScoreEmpty"))
        }
    }
}

/** The concept's green card. */
@Composable
private fun MoodCard(m: InsightsModel) {
    val title = l10n("insightsMoodOverTime")
    InsightCard(
        title,
        container = MaterialTheme.colorScheme.secondaryContainer,
        content = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        TrendChart(title, m.summary.moodTrend, 0.0..10.0, m.numbers, lineColor = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

/** `_YbocsCard`: one result invites a retake; two or more draw the line. */
@Composable
private fun YbocsCard(m: InsightsModel) {
    val s = m.summary
    val title = l10n("insightsYbocsOverTime")
    InsightCard(title, footer = l10n("insightsYbocsBoundary")) {
        val latest = s.latestYbocs
        if (latest == null) {
            Muted(l10n("insightsYbocsEmpty"))
            return@InsightCard
        }
        val total = (latest.totalScore ?: 0L).toInt()
        val severity = latest.severityBand ?: YbocsSeverity.forScore(total)
        val label = l10n(severity.labelKey)
        Row(verticalAlignment = Alignment.CenterVertically) {
            BigNumber(m.numbers.integer(total), l10n("insightsOutOfFortyShort"))
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(10.dp).background(severity.color, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(
                if (s.hasYbocsTrend) l10n("insightsYbocsSeverityRange", "severity" to label, "range" to severity.rangeText) else label,
                style = MaterialTheme.typography.titleSmall,
            )
        }
        if (s.hasYbocsTrend) {
            if (!m.calm) {
                DeltaLabel(s.ybocsDelta, l10n("insightsAcrossSelfChecks", "count" to s.ybocsTrend.size), m.numbers)
            }
            TrendChart(title, s.ybocsTrend, 0.0..40.0, m.numbers, lineColor = severity.color)
        } else {
            Muted(l10n("insightsYbocsSingleResult", "severity" to label))
        }
    }
}

/** Average urge and ERP sessions as the concept's pair of tiles, each with its small chart. */
@Composable
private fun PracticeTiles(m: InsightsModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            l10n("recoveryMetricsTitle"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() },
        )
        TilePair({ UrgeCard(m, wide = false, modifier = it) }, { ErpCard(m, wide = false, modifier = it) })
    }
}

@Composable
private fun UrgeCard(m: InsightsModel, wide: Boolean, modifier: Modifier = Modifier) {
    val s = m.summary
    val title = l10n("insightsAverageUrgeIntensity")
    InsightCard(if (wide) title else null, modifier, container = MaterialTheme.colorScheme.primaryContainer) {
        BigNumber(m.numbers.oneDecimal(s.averageUrge), l10n("insightsOutOfTenShort"))
        if (!wide) Muted(title)
        if (!m.calm) DeltaLabel(s.urgeDelta, comparedWithPrevious(s.rangeDays), m.numbers)
        TrendChart(title, s.urgeTrend, 0.0..10.0, m.numbers, height = if (wide) 160.dp else 72.dp, showAxes = wide)
    }
}

@Composable
private fun ErpCard(m: InsightsModel, wide: Boolean, modifier: Modifier = Modifier) {
    val s = m.summary
    val title = l10n("insightsErpPractice")
    InsightCard(if (wide) title else null, modifier, container = MaterialTheme.colorScheme.surfaceContainer) {
        BigNumber(m.numbers.integer(s.erpPracticeCount), l10n("insightsSessions", "count" to s.erpPracticeCount))
        if (!wide) Muted(title)
        if (!m.calm) DeltaLabel(s.erpDelta, comparedWithPrevious(s.rangeDays), m.numbers)
        BarChart(title, s.erpTrend, m.numbers, height = if (wide) 160.dp else 72.dp, showAxes = wide)
    }
}

/** `_ConsistencyCard`: active days, and a dot for each of the last (up to) 30 days. */
@Composable
private fun ConsistencyCard(m: InsightsModel) {
    val s = m.summary
    InsightCard(l10n("insightsConsistency")) {
        BigNumber(m.numbers.wholePercent(s.consistencyPercent))
        Muted(l10n("insightsActiveDays", "active" to s.activeDays, "total" to s.rangeDays))
        val mapLabel = l10n("insightsActivityMapSummary", "active" to s.activeDays, "total" to s.rangeDays)
        val on = MaterialTheme.colorScheme.primary
        val off = MaterialTheme.colorScheme.surfaceContainerHighest
        Column(
            Modifier.padding(top = 8.dp).widthIn(max = 420.dp).clearAndSetSemantics { contentDescription = mapLabel },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (week in s.consistencyHeatmap.chunked(10)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0 until 10) {
                        val active = week.getOrNull(i)
                        Box(
                            Modifier.weight(1f).aspectRatio(1f)
                                .then(if (active == null) Modifier else Modifier.background(if (active) on else off, CircleShape)),
                        )
                    }
                }
            }
        }
    }
}

/** `_themeColors`, with the concept's accent first. */
@Composable
private fun themeColors() = listOf(
    MaterialTheme.colorScheme.primary,
    Color(0xFFA13F3F),
    Color(0xFFFF9F43),
    Color(0xFF5CA7FF),
    Color(0xFF407A52),
)

@Composable
private fun ThemesCard(m: InsightsModel) {
    val themes = m.summary.topThemes
    val colors = themeColors()
    InsightCard(l10n("insightsTopThemes")) {
        if (themes.isEmpty()) {
            Muted(l10n("insightsThemesEmpty"))
            return@InsightCard
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            themes.forEachIndexed { index, theme ->
                val percent = (theme.percent * 100).roundToInt()
                val label = l10n(themeLabelKey(theme.label))
                val spoken = l10n("insightsThemeShare", "theme" to label, "percent" to percent)
                Column(
                    Modifier.clearAndSetSemantics { contentDescription = spoken },
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row {
                        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(m.numbers.wholePercent(percent), style = MaterialTheme.typography.labelLarge)
                    }
                    LinearProgressIndicator(
                        progress = { theme.percent.toFloat().coerceIn(0f, 1f) },
                        color = colors[index % colors.size],
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                    )
                }
            }
        }
    }
}

private fun themeLabelKey(id: String): String = when (id) {
    "Contamination", "Harm", "Checking", "Reassurance", "Health", "Relationship",
    "Symmetry", "Moral", "Rumination", "Uncertainty",
    -> "insightsTheme$id"
    else -> "insightsThemeOther"
}

/**
 * `RecoveryMetricsView` (`recovery_metrics_screen.dart`) for Pro: streak, counts, average urge
 * change and this week. Calm insights hides the streak and the week. Without Pro, a teaser.
 */
@Composable
private fun RecoveryMetricsCard(m: InsightsModel) {
    if (!m.pro) {
        InsightCard(l10n("recoveryMetricsTitle")) {
            Text(l10n("recoveryMetricsTeaserTitle"), style = MaterialTheme.typography.titleMedium)
            Muted(l10n(if (m.calm) "recoveryMetricsCalmTeaserBody" else "recoveryMetricsDetailedTeaserBody"))
            Spacer(Modifier.height(4.dp))
            Button(onClick = m.unlock) {
                Icon(painterResource(R.drawable.ic_lock), contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(l10n("recoveryMetricsUnlockPro"))
            }
        }
        return
    }
    RecoveryMetricsPanel(m.data, m.calm, m.numbers, l10n("recoveryMetricsTitle"))
}

/**
 * `RecoveryMetricsView`: effort across every ERP tool, for Pro. In the Insights card and on
 * its own screen from the Practice tab ([title] null there, the screen has one).
 */
@Composable
internal fun RecoveryMetricsPanel(data: ActivitySnapshot, calm: Boolean, numbers: Numbers, title: String?) {
    val metrics = remember(data) { RecoveryInsights.metrics(data) }
    val dates = rememberDates()
    InsightCard(title) {
        if (!metrics.hasAnyData) {
            // On its own screen (no card title) Doodle rests above the empty message.
            if (title == null) DoodleMascot(DoodlePose.Rest, height = 88.dp, modifier = Modifier.padding(bottom = 6.dp))
            Text(l10n("recoveryMetricsEmptyTitle"), style = MaterialTheme.typography.titleMedium)
            Muted(l10n(if (calm) "recoveryMetricsCalmEmptyBody" else "recoveryMetricsDetailedEmptyBody"))
            return@InsightCard
        }
        if (!calm) {
            Text(
                l10n("recoveryMetricsDayStreak", "days" to metrics.practiceStreakDays),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        MetricRow(l10n("recoveryMetricsExposuresDone"), numbers.integer(metrics.exposuresCompleted))
        MetricRow(l10n("recoveryMetricsSessionsPracticed"), numbers.integer(metrics.sessionsPracticed))
        MetricRow(l10n("recoveryMetricsAverageUrgeDrop"), numbers.oneDecimal(metrics.avgUrgeReduction))
        if (!calm) {
            Muted(l10n("recoveryMetricsThisWeek"), Modifier.padding(top = 8.dp))
            val today = java.time.LocalDate.now()
            Row(Modifier.fillMaxWidth()) {
                metrics.weeklyActivity.forEachIndexed { offset, active ->
                    val day = today.minusDays((6 - offset).toLong())
                    val name = dates.shortWeekday(day)
                    Column(
                        Modifier.weight(1f).semantics(mergeDescendants = true) { selected = active },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            Modifier.size(26.dp).background(
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                CircleShape,
                            ),
                        )
                        Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

// endregion

internal val YbocsSeverity.labelKey: String get() = "ybocsSeverity$name"

/** `YbocsSeverityDisplay.range`. */
internal val YbocsSeverity.rangeText: String
    get() = when (this) {
        YbocsSeverity.Subclinical -> "0–7"
        YbocsSeverity.Mild -> "8–15"
        YbocsSeverity.Moderate -> "16–23"
        YbocsSeverity.Severe -> "24–31"
        YbocsSeverity.Extreme -> "32–40"
    }

/** `YbocsSeverityDisplay.color`. */
internal val YbocsSeverity.color: Color
    get() = when (this) {
        YbocsSeverity.Subclinical -> Color(0xFF6FBF73)
        YbocsSeverity.Mild -> Color(0xFF9CCC65)
        YbocsSeverity.Moderate -> Color(0xFFF4C95D)
        YbocsSeverity.Severe -> Color(0xFFFFB74D)
        YbocsSeverity.Extreme -> Color(0xFFE57373)
    }
