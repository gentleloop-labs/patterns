package com.maskedsyntax.patterns.platform

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class RemindersTest {
    private val zone = ZoneId.of("Europe/Berlin")

    @Test fun nextInstanceIsTodayUntilTheTimeHasPassed() {
        val morning = ZonedDateTime.of(2026, 12, 5, 7, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 12, 5, 7, 45, 0, 0, zone), Reminders.nextInstanceOf(7, 45, morning))
        // Exactly at the time counts as passed (Flutter: `!scheduled.isAfter(now)`).
        val exactly = ZonedDateTime.of(2026, 12, 5, 7, 45, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 12, 6, 7, 45, 0, 0, zone), Reminders.nextInstanceOf(7, 45, exactly))
    }

    @Test fun keepsWallClockTimeAcrossDaylightSaving() {
        // Berlin moves to summer time on 2027-03-28: the reminder stays at 20:00 local.
        val evening = ZonedDateTime.of(2027, 3, 27, 21, 0, 0, 0, zone)
        val next = Reminders.nextInstanceOf(20, 0, evening)
        assertEquals(20, next.hour)
        assertEquals(28, next.dayOfMonth)
        assertEquals(2, next.offset.totalSeconds / 3600)
    }
}
