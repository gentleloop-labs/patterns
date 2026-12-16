package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.codec.DartDateTime
import com.maskedsyntax.patterns.data.records.JournalEntry
import com.maskedsyntax.patterns.data.records.OcdEntry
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.YbocsAssessment
import com.maskedsyntax.patterns.data.records.ocdType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** `AnalyticsDateRange` for the report: the Insights presets plus all time and a custom range. */
enum class ReportRange(val presetDays: Int?) { Seven(7), Thirty(30), Ninety(90), Year(365), AllTime(null), Custom(null) }

/**
 * `DateRangeFilter` (`lib/services/analytics_service.dart`): a preset keeps what falls after
 * "now minus N days"; a custom range keeps whole days from start to end; all time keeps all.
 */
class ReportFilter(
    val range: ReportRange,
    customStart: LocalDate? = null,
    customEnd: LocalDate? = null,
    private val now: LocalDateTime = LocalDateTime.now(),
) {
    private val cutoffExclusive: LocalDateTime? = range.presetDays?.let { now.minusDays(it.toLong()) }
    private val startInclusive: LocalDateTime? =
        if (range == ReportRange.Custom) (customStart ?: now.toLocalDate()).atStartOfDay() else null
    private val endInclusive: LocalDateTime? =
        if (range == ReportRange.Custom) RecoveryInsights.endOfDay(customEnd ?: now.toLocalDate()) else null

    /** `includesOcdDateTime`. */
    fun includes(time: LocalDateTime): Boolean {
        cutoffExclusive?.let { return time > it }
        val start = startInclusive ?: return true
        val end = endInclusive ?: return true
        return time >= start && time <= end
    }

    /** `includesJournalDate`: the stored day, read as local midnight. */
    fun includesJournalDay(day: String): Boolean {
        val value = DartDateTime.parse(day) as? DartDateTime.Value.Local ?: return false
        return includes(value.dateTime)
    }

    /** `displayBounds`: the days the report's header says it covers. */
    fun displayBounds(): Pair<LocalDate, LocalDate> = when {
        cutoffExclusive != null -> cutoffExclusive.toLocalDate() to now.toLocalDate()
        startInclusive != null && endInclusive != null -> startInclusive.toLocalDate() to endInclusive.toLocalDate()
        else -> LocalDate.of(2000, 1, 1) to now.toLocalDate()
    }

    /** `suggestedFilename`: `patterns_report_<start>_to_<end>.pdf`. */
    fun suggestedFileName(): String {
        val (start, end) = displayBounds()
        return "patterns_report_${start}_to_$end.pdf"
    }
}

/** What a report covers, filtered and oldest first. */
class ReportData(snapshot: ActivitySnapshot, filter: ReportFilter, zone: ZoneId = ZoneId.systemDefault()) {
    val journals: List<JournalEntry> = snapshot.journals
        .filter { entry -> entry.date?.let(filter::includesJournalDay) == true }
        .sortedBy { it.date }
    val ocds: List<OcdEntry> = snapshot.ocds
        .mapNotNull { entry -> entry.datetime?.local(zone)?.takeIf(filter::includes)?.let { entry to it } }
        .sortedBy { it.second }
        .map { it.first }
    val ybocs: List<YbocsAssessment> = snapshot.ybocsAssessments
        .mapNotNull { a -> a.datetime?.local(zone)?.takeIf(filter::includes)?.let { a to it } }
        .sortedBy { it.second }
        .map { it.first }

    /** `averageDistress` over the tracked moments. */
    val averageDistress: Double
        get() = if (ocds.isEmpty()) 0.0 else ocds.sumOf { it.distressLevel ?: 0L }.toDouble() / ocds.size

    val obsessions: Int get() = ocds.count { it.ocdType == OcdType.Obsession }
    val compulsions: Int get() = ocds.count { it.ocdType == OcdType.Compulsion }
}
