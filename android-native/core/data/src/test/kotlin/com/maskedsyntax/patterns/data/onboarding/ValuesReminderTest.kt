package com.maskedsyntax.patterns.data.onboarding

import com.maskedsyntax.patterns.data.analytics.ActivitySnapshot
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.OcdEntry
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

class ValuesReminderTest {
    private val values = listOf("people", "hobbies")
    private val start = LocalDate.of(2026, 12, 1)

    @Test fun showsOnAboutOneDayInThree() {
        val shown = (0L until 30).count { ValuesReminder.forToday(values, true, start.plusDays(it), false) != null }
        assertEquals(10, shown)
    }

    @Test fun rotatesThroughTheValues() {
        val shown = (0L until 30).mapNotNull { ValuesReminder.forToday(values, true, start.plusDays(it), false) }.toSet()
        assertEquals(values.toSet(), shown)
    }

    @Test fun neverWhenOffNoValuesOrHighDistress() {
        for (d in 0L until 9) {
            val date = start.plusDays(d)
            assertNull(ValuesReminder.forToday(values, enabled = false, date = date, highDistressToday = false))
            assertNull(ValuesReminder.forToday(emptyList(), enabled = true, date = date, highDistressToday = false))
            assertNull(ValuesReminder.forToday(values, enabled = true, date = date, highDistressToday = true))
            assertNull(ValuesReminder.beforeExercise(values, enabled = false, date = date, highDistressToday = false))
            assertNull(ValuesReminder.beforeExercise(values, enabled = true, date = date, highDistressToday = true))
        }
    }

    @Test fun beforeExerciseShowsEveryDayWhenAllowed() {
        assertTrue((0L until 7).all { ValuesReminder.beforeExercise(values, true, start.plusDays(it), false) in values })
    }

    @Test fun highDistressCountsOnlyTodayAndFromSeven() {
        fun entry(day: LocalDate, distress: Long) =
            OcdEntry(type = 0, datetime = DartTimestamp.of(day.atTime(10, 0)), distressLevel = distress)
        val utc = ZoneOffset.UTC
        assertTrue(ValuesReminder.highDistressOn(ActivitySnapshot(ocds = listOf(entry(start, 7))), start, utc))
        assertTrue(!ValuesReminder.highDistressOn(ActivitySnapshot(ocds = listOf(entry(start, 6))), start, utc))
        assertTrue(!ValuesReminder.highDistressOn(ActivitySnapshot(ocds = listOf(entry(start.minusDays(1), 9))), start, utc))
    }
}
