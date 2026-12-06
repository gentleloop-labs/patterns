package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.codec.DartDateTime
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.DelaySession
import com.maskedsyntax.patterns.data.records.ErpExerciseSession
import com.maskedsyntax.patterns.data.records.ExposureStep
import com.maskedsyntax.patterns.data.records.ExposureStepStatus
import com.maskedsyntax.patterns.data.records.JournalEntry
import com.maskedsyntax.patterns.data.records.OcdEntry
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.ResponsePreventionLog
import com.maskedsyntax.patterns.data.records.UrgeSurfSession
import com.maskedsyntax.patterns.data.records.YbocsAssessment
import com.maskedsyntax.patterns.data.records.ocdType
import com.maskedsyntax.patterns.data.records.stepStatus
import com.maskedsyntax.patterns.data.records.dayKey
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToLong

/** The rows Today and Insights summarise, read together. */
data class ActivitySnapshot(
    val journals: List<JournalEntry> = emptyList(),
    val ocds: List<OcdEntry> = emptyList(),
    val delaySessions: List<DelaySession> = emptyList(),
    val erpSessions: List<ErpExerciseSession> = emptyList(),
    val exposureSteps: List<ExposureStep> = emptyList(),
    val responsePreventionLogs: List<ResponsePreventionLog> = emptyList(),
    val urgeSurfSessions: List<UrgeSurfSession> = emptyList(),
    val ybocsAssessments: List<YbocsAssessment> = emptyList(),
) {
    /** Anything real done yet: Today switches from the first-run layout to the full one. */
    val hasActivity: Boolean
        get() = journals.isNotEmpty() || ocds.isNotEmpty() || delaySessions.isNotEmpty() || erpSessions.isNotEmpty()

    internal val completedSteps: List<Pair<ExposureStep, DartTimestamp>>
        get() = exposureSteps.mapNotNull { step ->
            val at = step.completedAt
            if (step.stepStatus == ExposureStepStatus.Completed && at != null) step to at else null
        }
}

/** `RecoveryStep`: the ERP-journey stage the "Your next step" card points at. */
enum class RecoveryStep { SelfCheck, BuildHierarchy, DailyPractice, Reflect, Journal }

/** `CalmInsightsSummary`: factual counts, with no score or streak. */
data class CalmInsightsSummary(
    val journalCount: Int,
    val trackedMomentCount: Int,
    val delayCount: Int,
    val erpPracticeCount: Int,
    val exposureCount: Int,
) {
    val totalCount: Int get() = journalCount + trackedMomentCount + delayCount + erpPracticeCount + exposureCount
    val hasAnyData: Boolean get() = totalCount > 0
}

/** `RecoveryMetrics`. */
data class RecoveryMetrics(
    val practiceStreakDays: Int,
    val exposuresCompleted: Int,
    val sessionsPracticed: Int,
    val avgUrgeReduction: Double,
    /** Seven days, oldest first, ending today. */
    val weeklyActivity: List<Boolean>,
    val hasAnyData: Boolean,
)

/** `InsightDelta`: a change between two periods. */
data class InsightDelta(val value: Double, val lowerIsBetter: Boolean = false) {
    enum class Tone { Positive, Neutral, Negative }

    val tone: Tone
        get() {
            if (abs(value) < 0.05) return Tone.Neutral
            val improved = if (lowerIsBetter) value < 0 else value > 0
            return if (improved) Tone.Positive else Tone.Negative
        }

    /**
     * The arrow follows the number; the tone follows the meaning. For a lower-is-better
     * measure they disagree on purpose: a falling urge score is a green down arrow.
     */
    val arrow: String
        get() = when {
            tone == Tone.Neutral -> "→"
            value > 0 -> "↑"
            else -> "↓"
        }
}

/** `DashboardPoint`. */
data class DashboardPoint(val date: LocalDateTime, val value: Double)

/** `ThemeInsight`. [label] is a theme id, or [RecoveryInsights.UNCATEGORIZED_THEME]; localized for display. */
data class ThemeInsight(val label: String, val percent: Double, val count: Int)

/** `RecoveryDashboardSummary`. */
data class RecoveryDashboard(
    val rangeDays: Int,
    val recoveryScore: Int,
    val scoreDelta: InsightDelta,
    val averageUrge: Double,
    val urgeDelta: InsightDelta,
    val erpPracticeCount: Int,
    val erpDelta: InsightDelta,
    val consistencyPercent: Int,
    val activeDays: Int,
    /** Up to the last 30 days of the range, oldest first. */
    val consistencyHeatmap: List<Boolean>,
    val scoreTrend: List<DashboardPoint>,
    val moodTrend: List<DashboardPoint>,
    val urgeTrend: List<DashboardPoint>,
    val erpTrend: List<DashboardPoint>,
    val topThemes: List<ThemeInsight>,
    val thoughts: Int,
    val compulsions: Int,
    val hasAnyData: Boolean,
    /** Self-check totals in the range, oldest first. */
    val ybocsTrend: List<DashboardPoint>,
    val latestYbocs: YbocsAssessment?,
    /** First to latest self-check in the range; a fall is an improvement. */
    val ybocsDelta: InsightDelta,
) {
    /** Two points is the least that says anything about direction. */
    val hasYbocsTrend: Boolean get() = ybocsTrend.size >= 2
}

/**
 * `AnalyticsService` from `lib/services/analytics_service.dart`, by way of the iOS port
 * (`RecoveryInsights.swift`). The formulas match Flutter exactly, so the score someone
 * sees does not change with the update.
 *
 * Times are compared as local wall-clock time in [zone], as Dart compares its local
 * `DateTime`s; a day key is the stored text's own date, as Dart's `_dateKey` reads it.
 * Days are calendar days (Dart subtracts 24-hour durations, which differs only across a
 * daylight-saving change). Rows with a missing timestamp are left out, where Dart would fail.
 */
object RecoveryInsights {
    /** `uncategorizedThemeId`: shown as "Other". */
    const val UNCATEGORIZED_THEME = "uncategorized"

    /** `AnalyticsDateRange` presets. */
    enum class Range(val days: Int) { Seven(7), Thirty(30), Ninety(90), Year(365) }

    /**
     * `chooseNextStep`: Assess, Plan, Practice, Review. A free user is never handed a
     * Pro-only step: Plan is skipped and Review falls back to a journal entry.
     */
    fun nextStep(isPro: Boolean, hasYbocs: Boolean, hasHierarchy: Boolean, practicedToday: Boolean): RecoveryStep = when {
        !hasYbocs -> RecoveryStep.SelfCheck
        isPro && !hasHierarchy -> RecoveryStep.BuildHierarchy
        !practicedToday -> RecoveryStep.DailyPractice
        isPro -> RecoveryStep.Reflect
        else -> RecoveryStep.Journal
    }

    /** Whether an ERP session or a compulsion delay was logged today. */
    fun practicedToday(snapshot: ActivitySnapshot, now: LocalDateTime = LocalDateTime.now(), zone: ZoneId = ZoneId.systemDefault()): Boolean {
        val today = now.toLocalDate()
        fun isToday(t: DartTimestamp?) = t?.local(zone)?.toLocalDate() == today
        return snapshot.erpSessions.any { isToday(it.createdAt) } || snapshot.delaySessions.any { isToday(it.createdAt) }
    }

    /** `hasEnoughForProgress`: at least three activities over at least two days before any score shows. */
    fun hasEnoughForProgress(snapshot: ActivitySnapshot, minActivities: Int = 3, minDistinctDays: Int = 2): Boolean {
        var count = 0
        val days = HashSet<String>()
        fun add(t: DartTimestamp?) { count++; t?.let { days += dayKey(it) } }
        snapshot.journals.forEach { add(it.createdAt) }
        snapshot.ocds.forEach { add(it.datetime) }
        snapshot.delaySessions.forEach { add(it.createdAt) }
        snapshot.erpSessions.forEach { add(it.createdAt) }
        return count >= minActivities && days.size >= minDistinctDays
    }

    /** `buildCalmInsights`: counts over the last [days] calendar days. */
    fun calmInsights(
        snapshot: ActivitySnapshot,
        now: LocalDateTime = LocalDateTime.now(),
        days: Int = 7,
        zone: ZoneId = ZoneId.systemDefault(),
    ): CalmInsightsSummary {
        val today = now.toLocalDate().atStartOfDay()
        val start = today.minusDays((days - 1).toLong())
        val endExclusive = today.plusDays(1)
        fun isRecent(t: DartTimestamp?): Boolean {
            val d = t?.local(zone) ?: return false
            return d >= start && d < endExclusive
        }
        return CalmInsightsSummary(
            journalCount = snapshot.journals.count { isRecent(it.createdAt) },
            trackedMomentCount = snapshot.ocds.count { isRecent(it.datetime) },
            delayCount = snapshot.delaySessions.count { isRecent(it.createdAt) },
            erpPracticeCount = snapshot.erpSessions.count { isRecent(it.createdAt) },
            exposureCount = snapshot.completedSteps.count { isRecent(it.second) },
        )
    }

    /** `buildRecoveryMetrics`: effort across every ERP tool. */
    fun metrics(snapshot: ActivitySnapshot, now: LocalDateTime = LocalDateTime.now()): RecoveryMetrics {
        val active = HashSet<String>()
        snapshot.delaySessions.forEach { s -> s.createdAt?.let { active += dayKey(it) } }
        snapshot.erpSessions.forEach { s -> s.createdAt?.let { active += dayKey(it) } }
        snapshot.completedSteps.forEach { active += dayKey(it.second) }
        snapshot.responsePreventionLogs.forEach { s -> s.createdAt?.let { active += dayKey(it) } }
        snapshot.urgeSurfSessions.forEach { s -> s.createdAt?.let { active += dayKey(it) } }

        // Anchored to today, or yesterday if nothing is logged yet today, so a streak
        // is not lost mid-day.
        val today = now.toLocalDate()
        var streak = 0
        var cursor = if (dayKey(today) in active) today else today.minusDays(1)
        while (dayKey(cursor) in active) {
            streak++
            cursor = cursor.minusDays(1)
        }

        val drops = snapshot.delaySessions.map { it.urgeBefore.int - it.urgeAfter.int } +
            snapshot.urgeSurfSessions.map { it.initialUrge.int - it.finalUrge.int }
        return RecoveryMetrics(
            practiceStreakDays = streak,
            exposuresCompleted = snapshot.exposureSteps.count { it.stepStatus == ExposureStepStatus.Completed },
            sessionsPracticed = snapshot.delaySessions.size + snapshot.erpSessions.size + snapshot.urgeSurfSessions.size,
            avgUrgeReduction = if (drops.isEmpty()) 0.0 else drops.sum().toDouble() / drops.size,
            weeklyActivity = (6 downTo 0).map { dayKey(today.minusDays(it.toLong())) in active },
            hasAnyData = active.isNotEmpty(),
        )
    }

    /** `buildRecoveryDashboard`: this period against the one before it. */
    fun dashboard(
        snapshot: ActivitySnapshot,
        rangeDays: Int = 30,
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): RecoveryDashboard {
        val days = rangeDays.coerceIn(7, 365)
        val today = now.toLocalDate()
        val currentStart = today.minusDays((days - 1).toLong()).atStartOfDay()
        val currentEnd = endOfDay(today)
        val previousStart = currentStart.minusDays(days.toLong())
        val previousEnd = endOfDay(currentStart.toLocalDate().minusDays(1))

        val current = PeriodData(snapshot, currentStart, currentEnd, days, zone)
        val previous = PeriodData(snapshot, previousStart, previousEnd, days, zone)

        // `consistencyHeatmap`: the last min(days, 30) days, oldest first.
        val heatmapDays = minOf(days, 30)
        val heatmap = (heatmapDays - 1 downTo 0).map { dayKey(today.minusDays(it.toLong())) in current.activeDays }

        // Up to seven buckets across the range, each scored on its own.
        val bucketCount = if (days <= 7) days else 7
        val scoreTrend = ArrayList<DashboardPoint>()
        val moodTrend = ArrayList<DashboardPoint>()
        val urgeTrend = ArrayList<DashboardPoint>()
        val erpTrend = ArrayList<DashboardPoint>()
        for (bucket in 0 until bucketCount) {
            val startOffset = floor(days.toDouble() * bucket / bucketCount).toLong()
            val endOffset = floor(days.toDouble() * (bucket + 1) / bucketCount).toLong() - 1
            val bucketStart = currentStart.toLocalDate().plusDays(startOffset)
            val bucketEndDay = currentStart.toLocalDate().plusDays(endOffset)
            val bucketEnd = endOfDay(bucketEndDay)
            val bucketDays = ChronoUnit.DAYS.between(bucketStart, bucketEndDay).toInt() + 1
            val data = PeriodData(snapshot, bucketStart.atStartOfDay(), bucketEnd, bucketDays, zone)
            scoreTrend += DashboardPoint(bucketEnd, data.recoveryScore.toDouble())
            moodTrend += DashboardPoint(bucketEnd, data.mood)
            urgeTrend += DashboardPoint(bucketEnd, data.averageUrge)
            erpTrend += DashboardPoint(bucketEnd, data.erpPracticeCount.toDouble())
        }

        val ybocs = snapshot.ybocsAssessments
            .mapNotNull { a -> a.datetime?.local(zone)?.let { a to it } }
            .filter { it.second >= currentStart && it.second <= currentEnd }
            .sortedBy { it.second }

        return RecoveryDashboard(
            rangeDays = days,
            recoveryScore = current.recoveryScore,
            scoreDelta = InsightDelta((current.recoveryScore - previous.recoveryScore).toDouble()),
            averageUrge = current.averageUrge,
            urgeDelta = InsightDelta(current.averageUrge - previous.averageUrge, lowerIsBetter = true),
            erpPracticeCount = current.erpPracticeCount,
            erpDelta = InsightDelta((current.erpPracticeCount - previous.erpPracticeCount).toDouble()),
            consistencyPercent = current.consistencyPercent,
            activeDays = current.activeDays.size,
            consistencyHeatmap = heatmap,
            scoreTrend = scoreTrend,
            moodTrend = moodTrend,
            urgeTrend = urgeTrend,
            erpTrend = erpTrend,
            topThemes = topThemes(current.journals, current.ocds),
            thoughts = current.ocds.count { it.ocdType == OcdType.Obsession },
            compulsions = current.ocds.count { it.ocdType == OcdType.Compulsion },
            hasAnyData = current.hasAnyData,
            ybocsTrend = ybocs.map { DashboardPoint(it.second, it.first.totalScore.int.toDouble()) },
            latestYbocs = ybocs.lastOrNull()?.first,
            ybocsDelta = InsightDelta(
                if (ybocs.size < 2) 0.0 else (ybocs.last().first.totalScore.int - ybocs.first().first.totalScore.int).toDouble(),
                lowerIsBetter = true,
            ),
        )
    }

    /** `_themeRules`: English keyword matching, in Flutter's order. Ids are localized for display. */
    val themeRules: List<Pair<String, List<String>>> = listOf(
        "Contamination" to listOf("contamination", "contaminated", "dirty", "germs", "germ", "wash", "clean", "hygiene", "infect"),
        "Harm" to listOf("harm", "hurt", "violent", "attack", "kill", "knife", "danger", "injure"),
        "Checking" to listOf("check", "checking", "lock", "stove", "door", "switch", "recheck"),
        "Reassurance" to listOf("reassurance", "reassure", "ask again", "asked", "confirm", "certainty"),
        "Health" to listOf("health", "illness", "symptom", "disease", "doctor", "cancer", "heart", "medical"),
        "Relationship" to listOf("relationship", "partner", "love", "break up", "cheat", "dating", "marriage"),
        "Symmetry" to listOf("symmetry", "even", "order", "arrange", "aligned", "just right", "perfect"),
        "Moral" to listOf("moral", "religious", "sin", "blasphemy", "guilt", "confess", "wrong person"),
        "Rumination" to listOf("ruminate", "rumination", "analyze", "mental review", "figure out", "replay", "solve"),
        "Uncertainty" to listOf("uncertain", "uncertainty", "what if", "doubt", "maybe", "not sure", "unknown"),
    )

    /**
     * `_topThemes`: the four most frequent themes. Journal text is matched as stored, as
     * Flutter does. Ties keep first-seen order (Dart's sort isn't stable), so the list
     * doesn't jump between renders.
     */
    fun topThemes(journals: List<JournalEntry>, ocds: List<OcdEntry>): List<ThemeInsight> {
        val counts = LinkedHashMap<String, Int>()
        var categorized = 0
        var uncategorized = 0
        fun classify(text: String) {
            val lower = text.lowercase()
            val matches = themeRules.filter { (_, keywords) -> keywords.any { lower.contains(it) } }.map { it.first }
            if (matches.isEmpty()) { uncategorized++; return }
            categorized++
            for (theme in matches) counts[theme] = (counts[theme] ?: 0) + 1
        }
        journals.forEach { classify(it.content.orEmpty()) }
        ocds.forEach { classify("${it.content.orEmpty()} ${it.response.orEmpty()} ${it.actionTaken.orEmpty()}") }

        if (counts.isEmpty() && uncategorized > 0) return listOf(ThemeInsight(UNCATEGORIZED_THEME, 1.0, uncategorized))
        val denominator = maxOf(categorized, 1).toDouble()
        return counts.entries
            .sortedByDescending { it.value } // stable: ties stay in first-seen order
            .take(4)
            .map { ThemeInsight(it.key, it.value / denominator, it.value) }
    }

    /** Dart's `_dateKey` for a stored timestamp: the text's own date part. */
    internal fun dayKey(t: DartTimestamp): String = t.raw.take(10)

    internal fun dayKey(date: LocalDate): String = JournalEntry.dayKey(date)

    internal fun endOfDay(date: LocalDate): LocalDateTime = date.atTime(LocalTime.of(23, 59, 59, 999_000_000))
}

/** `_DashboardPeriodData`: one window's activity and score. */
private class PeriodData(s: ActivitySnapshot, start: LocalDateTime, end: LocalDateTime, days: Int, zone: ZoneId) {
    val journals: List<JournalEntry>
    val ocds: List<OcdEntry>
    val activeDays: Set<String>
    val erpPracticeCount: Int
    val averageUrge: Double
    val consistencyPercent: Int
    val recoveryScore: Int

    val hasAnyData: Boolean get() = journals.isNotEmpty() || ocds.isNotEmpty() || erpPracticeCount > 0

    /** `mood`: steady when there is nothing to go on. */
    val mood: Double
        get() = if (ocds.isEmpty()) (if (journals.isEmpty()) 5.0 else 6.0) else (10 - averageUrge).coerceIn(0.0, 10.0)

    init {
        fun inRange(t: DartTimestamp?): Boolean {
            val d = t?.local(zone) ?: return false
            return d >= start && d <= end
        }
        // Journal days are stored as `yyyy-MM-dd` and parse to local midnight.
        journals = s.journals.filter { entry ->
            val d = entry.date?.let(DartDateTime::parse)?.localIn(zone) ?: return@filter false
            d >= start && d <= end
        }
        ocds = s.ocds.filter { inRange(it.datetime) }
        val delays = s.delaySessions.filter { inRange(it.createdAt) }
        val erp = s.erpSessions.filter { inRange(it.createdAt) }
        val steps = s.completedSteps.filter { inRange(it.second) }
        val responses = s.responsePreventionLogs.filter { inRange(it.createdAt) }
        val surfs = s.urgeSurfSessions.filter { inRange(it.createdAt) }

        val active = HashSet<String>()
        journals.forEach { j -> j.date?.let { active += it } }
        ocds.forEach { o -> o.datetime?.let { active += RecoveryInsights.dayKey(it) } }
        delays.forEach { x -> x.createdAt?.let { active += RecoveryInsights.dayKey(it) } }
        erp.forEach { x -> x.createdAt?.let { active += RecoveryInsights.dayKey(it) } }
        steps.forEach { active += RecoveryInsights.dayKey(it.second) }
        responses.forEach { x -> x.createdAt?.let { active += RecoveryInsights.dayKey(it) } }
        surfs.forEach { x -> x.createdAt?.let { active += RecoveryInsights.dayKey(it) } }
        activeDays = active

        erpPracticeCount = delays.size + erp.size + steps.size + responses.size + surfs.size
        val urges = ocds.map { it.distressLevel.int } + delays.map { it.urgeAfter.int } +
            erp.map { it.anxietyAfter.int } + responses.map { it.anxietyLevel.int } + surfs.map { it.finalUrge.int }
        averageUrge = if (urges.isEmpty()) 0.0 else urges.sum().toDouble() / urges.size
        consistencyPercent = dartRound(active.size.toDouble() / days * 100).coerceIn(0, 100)
        val journalScore = (journals.size.toDouble() / days * 100).coerceIn(0.0, 100.0)
        val erpWindow = ceil(days / 3.0)
        val erpScore = (erpPracticeCount / erpWindow * 100).coerceIn(0.0, 100.0)
        val urgeScore = if (urges.isEmpty()) 50.0 else ((10 - averageUrge) / 10 * 100).coerceIn(0.0, 100.0)
        val raw = consistencyPercent * 0.30 + erpScore * 0.30 + urgeScore * 0.25 + journalScore * 0.15
        recoveryScore = dartRound(raw).coerceIn(0, 100)
    }
}

/** Dart's `round()`: halves round away from zero. */
internal fun dartRound(value: Double): Int = (if (value < 0) -(-value + 0.5).let(::floor) else floor(value + 0.5)).roundToLong().toInt()

private val Long?.int: Int get() = (this ?: 0L).toInt()

/** The timestamp as local wall-clock time in [zone]. */
internal fun DartTimestamp.local(zone: ZoneId): LocalDateTime? = DartDateTime.parse(raw)?.localIn(zone)

private fun DartDateTime.Value.localIn(zone: ZoneId): LocalDateTime = when (this) {
    is DartDateTime.Value.Local -> dateTime
    is DartDateTime.Value.Utc -> LocalDateTime.ofInstant(instant, zone)
}

/** Every table Today and Insights summarise, re-read whenever any of them changes. */
fun com.maskedsyntax.patterns.data.PatternsRepository.activitySnapshot(): kotlinx.coroutines.flow.Flow<ActivitySnapshot> =
    kotlinx.coroutines.flow.combine(
        listOf(
            journalEntries(), ocdEntries(), delaySessions(), erpSessions(),
            exposureSteps(), responsePreventionLogs(), urgeSurfSessions(), ybocsAssessments(),
        ),
    ) { lists ->
        @Suppress("UNCHECKED_CAST")
        ActivitySnapshot(
            journals = lists[0] as List<JournalEntry>,
            ocds = lists[1] as List<OcdEntry>,
            delaySessions = lists[2] as List<DelaySession>,
            erpSessions = lists[3] as List<ErpExerciseSession>,
            exposureSteps = lists[4] as List<ExposureStep>,
            responsePreventionLogs = lists[5] as List<ResponsePreventionLog>,
            urgeSurfSessions = lists[6] as List<UrgeSurfSession>,
            ybocsAssessments = lists[7] as List<YbocsAssessment>,
        )
    }
