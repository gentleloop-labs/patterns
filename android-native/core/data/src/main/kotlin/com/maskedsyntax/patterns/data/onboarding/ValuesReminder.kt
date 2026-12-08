package com.maskedsyntax.patterns.data.onboarding

import com.maskedsyntax.patterns.data.analytics.ActivitySnapshot
import com.maskedsyntax.patterns.data.analytics.local
import java.time.LocalDate
import java.time.ZoneId

/**
 * When a value from "What would you like more room for?" is shown back, gently: on Today's
 * greeting about one day in three, and before an exercise starts. Never during an exercise,
 * never on a day with a high-distress entry, and never when the reminder is turned off.
 */
object ValuesReminder {
    /** Distress at or above this (0 to 10), logged today, keeps values out of sight for the day. */
    const val HIGH_DISTRESS = 7

    /** Whether [date] has an OCD entry at high distress: values stay out of sight that day. */
    fun highDistressOn(data: ActivitySnapshot, date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Boolean =
        data.ocds.any { (it.distressLevel ?: 0) >= HIGH_DISTRESS && it.datetime?.local(zone)?.toLocalDate() == date }

    private fun pick(values: List<String>, index: Long): String? =
        if (values.isEmpty()) null else values[Math.floorMod(index, values.size.toLong()).toInt()]

    /** The value for Today's greeting line, or null on most days. */
    fun forToday(values: List<String>, enabled: Boolean, date: LocalDate, highDistressToday: Boolean): String? {
        if (!enabled || highDistressToday) return null
        val day = date.toEpochDay()
        if (Math.floorMod(day, 3L) != 0L) return null
        return pick(values, day / 3)
    }

    /** The value for the line before an exercise starts, or null. */
    fun beforeExercise(values: List<String>, enabled: Boolean, date: LocalDate, highDistressToday: Boolean): String? =
        if (!enabled || highDistressToday) null else pick(values, date.toEpochDay())
}
