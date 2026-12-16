package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.JournalEntry
import com.maskedsyntax.patterns.data.records.OcdEntry
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** The iOS `reportFilter` case: report ranges keep what Flutter's `DateRangeFilter` keeps. */
class ReportDataTest {
    private val now = LocalDateTime.of(2026, 11, 9, 15, 0)
    private fun daysAgo(n: Int) = DartTimestamp.of(now.toLocalDate().minusDays(n.toLong()).atTime(10, 0))
    private fun journal(n: Int) = daysAgo(n).let { JournalEntry(date = it.raw.take(10), content = "x", createdAt = it, updatedAt = it) }
    private fun ocd(n: Int, distress: Long) = OcdEntry(type = 0, datetime = daysAgo(n), content = "x", distressLevel = distress, response = "", createdAt = daysAgo(n))

    private val snapshot = ActivitySnapshot(journals = listOf(journal(2), journal(40)), ocds = listOf(ocd(1, 6), ocd(10, 2)))

    @Test fun `a preset keeps the last N days`() {
        val week = ReportData(snapshot, ReportFilter(ReportRange.Seven, now = now))
        assertEquals(1, week.journals.size)
        assertEquals(listOf(6L), week.ocds.map { it.distressLevel })
    }

    @Test fun `all time keeps everything, oldest first`() {
        val all = ReportData(snapshot, ReportFilter(ReportRange.AllTime, now = now))
        assertEquals(2, all.journals.size)
        assertEquals(listOf(2L, 6L), all.ocds.map { it.distressLevel })
        assertEquals(4.0, all.averageDistress, 1e-9)
    }

    @Test fun `a custom range keeps whole days and names the file by them`() {
        val start = now.toLocalDate().minusDays(10)
        val custom = ReportData(snapshot, ReportFilter(ReportRange.Custom, start, start, now))
        assertEquals(listOf(2L), custom.ocds.map { it.distressLevel })
        assertEquals(
            "patterns_report_2026-10-30_to_2026-11-09.pdf",
            ReportFilter(ReportRange.Custom, start, now.toLocalDate(), now).suggestedFileName(),
        )
    }
}
