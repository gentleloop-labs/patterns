package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.DelaySession
import com.maskedsyntax.patterns.data.records.JournalEntry
import com.maskedsyntax.patterns.data.records.OcdEntry
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.YbocsAssessment
import com.maskedsyntax.patterns.data.records.stored
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Same cases as the iOS `RecoveryInsightsTests`, which match Flutter's `AnalyticsService`. */
class RecoveryInsightsTest {
    private val now = LocalDateTime.of(2026, 11, 9, 15, 0)

    private fun daysAgo(n: Int, hour: Int = 10) =
        DartTimestamp.of(now.toLocalDate().minusDays(n.toLong()).atTime(hour, 0))

    private fun delay(n: Int, before: Long = 7, after: Long = 4) = DelaySession(
        compulsion = "check", plannedSeconds = 300, actualSeconds = 300, completed = 1,
        urgeBefore = before, urgeAfter = after, outcome = 0, createdAt = daysAgo(n),
    )

    private fun ocd(n: Int, distress: Long, content: String = "x", response: String = "") = OcdEntry(
        type = OcdType.Obsession.stored, datetime = daysAgo(n), content = content,
        distressLevel = distress, response = response, createdAt = daysAgo(n),
    )

    private fun journal(n: Int): JournalEntry {
        val t = daysAgo(n)
        return JournalEntry(date = t.raw.take(10), content = "x", createdAt = t, updatedAt = t)
    }

    private fun ybocs(n: Int, total: Long) =
        YbocsAssessment(datetime = daysAgo(n), totalScore = total, createdAt = daysAgo(n))

    @Test fun `next step ladder never hands a free user a Pro step`() {
        assertEquals(RecoveryStep.SelfCheck, RecoveryInsights.nextStep(true, false, false, false))
        assertEquals(RecoveryStep.BuildHierarchy, RecoveryInsights.nextStep(true, true, false, false))
        assertEquals(RecoveryStep.DailyPractice, RecoveryInsights.nextStep(false, true, false, false))
        assertEquals(RecoveryStep.Reflect, RecoveryInsights.nextStep(true, true, true, true))
        assertEquals(RecoveryStep.Journal, RecoveryInsights.nextStep(false, true, true, true))
    }

    @Test fun `a score needs three activities over two days`() {
        val sameDay = ActivitySnapshot(ocds = List(3) { ocd(0, 5) })
        assertFalse(RecoveryInsights.hasEnoughForProgress(sameDay))
        assertTrue(RecoveryInsights.hasEnoughForProgress(sameDay.copy(journals = listOf(journal(1)))))
    }

    @Test fun `streak counts back from today, or from yesterday before practising today`() {
        val s = ActivitySnapshot(delaySessions = listOf(delay(0), delay(1), delay(2), delay(4)))
        assertEquals(3, RecoveryInsights.metrics(s, now).practiceStreakDays)
        val fromYesterday = ActivitySnapshot(delaySessions = listOf(delay(1), delay(2)))
        val m = RecoveryInsights.metrics(fromYesterday, now)
        assertEquals(2, m.practiceStreakDays)
        assertEquals(listOf(false, false, false, false, true, true, false), m.weeklyActivity)
        assertEquals(3.0, m.avgUrgeReduction, 1e-9)
    }

    @Test fun `empty data scores 13, as Dart rounds 12_5 up`() {
        val d = RecoveryInsights.dashboard(ActivitySnapshot(), now = now)
        assertEquals(13, d.recoveryScore)
        assertEquals(0.0, d.scoreDelta.value, 1e-9)
        assertFalse(d.hasAnyData)
    }

    @Test fun `score formula and delta match Flutter`() {
        // consistency round(1/30*100)=3, erp 0, urge (10-4)*10=60, journal 3.33
        // 0.9 + 0 + 15 + 0.5 = 16.4 -> 16; the empty previous period is 13.
        val d = RecoveryInsights.dashboard(ActivitySnapshot(journals = listOf(journal(0)), ocds = listOf(ocd(0, 4))), now = now)
        assertEquals(16, d.recoveryScore)
        assertEquals(3.0, d.scoreDelta.value, 1e-9)
        assertTrue(d.hasAnyData)
        assertEquals(1, d.activeDays)
    }

    @Test fun `calm insights count the last seven calendar days`() {
        val s = ActivitySnapshot(
            journals = listOf(journal(0), journal(7)),
            ocds = listOf(ocd(6, 3)),
            delaySessions = listOf(delay(2), delay(9)),
        )
        assertEquals(CalmInsightsSummary(1, 1, 1, 0, 0), RecoveryInsights.calmInsights(s, now))
    }

    @Test fun `a falling lower-is-better measure is a green down arrow`() {
        InsightDelta(-1.5, lowerIsBetter = true).let { assertEquals(InsightDelta.Tone.Positive, it.tone); assertEquals("↓", it.arrow) }
        InsightDelta(2.0, lowerIsBetter = true).let { assertEquals(InsightDelta.Tone.Negative, it.tone); assertEquals("↑", it.arrow) }
        InsightDelta(4.0).let { assertEquals(InsightDelta.Tone.Positive, it.tone); assertEquals("↑", it.arrow) }
        InsightDelta(0.04).let { assertEquals(InsightDelta.Tone.Neutral, it.tone); assertEquals("→", it.arrow) }
    }

    @Test fun `themes count entries by keyword, top four, and fall back to Other`() {
        val themes = RecoveryInsights.topThemes(
            emptyList(),
            listOf(
                ocd(0, 5, "Did I lock the door?"),
                ocd(1, 5, "My hands feel dirty", response = "did not wash"),
                ocd(2, 5, "Checking if the stove is dirty"),
            ),
        )
        assertEquals(listOf("Checking", "Contamination"), themes.map { it.label })
        assertEquals(listOf(2, 2), themes.map { it.count })
        assertEquals(2.0 / 3.0, themes[0].percent, 1e-9)
        assertEquals(listOf(ThemeInsight(RecoveryInsights.UNCATEGORIZED_THEME, 1.0, 1)), RecoveryInsights.topThemes(emptyList(), listOf(ocd(0, 3))))
        assertTrue(RecoveryInsights.topThemes(emptyList(), emptyList()).isEmpty())
    }

    @Test fun `the dashboard buckets trends, maps the last 30 days and compares to the previous period`() {
        val s = ActivitySnapshot(ocds = listOf(ocd(0, 4), ocd(40, 8)), delaySessions = listOf(delay(0), delay(3)))
        val week = RecoveryInsights.dashboard(s, 7, now)
        assertEquals(7, week.scoreTrend.size)
        assertEquals(7, week.consistencyHeatmap.size)
        assertTrue(week.consistencyHeatmap.last())
        val quarter = RecoveryInsights.dashboard(s, 90, now)
        assertEquals(7, quarter.scoreTrend.size)
        assertEquals(30, quarter.consistencyHeatmap.size)
        val month = RecoveryInsights.dashboard(s, 30, now)
        // The 8/10 moment falls in the previous 30 days, so urges fell.
        assertTrue(month.urgeDelta.value < 0)
        assertEquals("↓", month.urgeDelta.arrow)
        assertEquals(1, month.thoughts)
    }

    @Test fun `self-check change runs from the first to the latest in range`() {
        val d = RecoveryInsights.dashboard(ActivitySnapshot(ybocsAssessments = listOf(ybocs(2, 18), ybocs(20, 24))), 30, now)
        assertEquals(listOf(24.0, 18.0), d.ybocsTrend.map { it.value })
        assertEquals(18L, d.latestYbocs?.totalScore)
        assertEquals(-6.0, d.ybocsDelta.value, 1e-9)
        assertEquals(InsightDelta.Tone.Positive, d.ybocsDelta.tone)
        assertTrue(d.hasYbocsTrend)
    }

    @Test fun `Dart rounding sends halves away from zero`() {
        assertEquals(13, dartRound(12.5))
        assertEquals(-13, dartRound(-12.5))
        assertEquals(16, dartRound(16.4))
    }

    @Test fun `rows with a missing timestamp are skipped, not fatal`() {
        val s = ActivitySnapshot(ocds = listOf(OcdEntry(type = 0, distressLevel = 9)), delaySessions = listOf(DelaySession()))
        RecoveryInsights.dashboard(s, now = now)
        RecoveryInsights.metrics(s, now)
        RecoveryInsights.calmInsights(s, now)
    }
}
