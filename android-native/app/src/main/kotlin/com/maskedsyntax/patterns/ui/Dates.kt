package com.maskedsyntax.patterns.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale

/**
 * Flutter's date helpers (`lib/l10n/l10n.dart`), in the app's language. Patterns come from
 * the platform's localized skeletons, so the order and punctuation suit each language.
 */
class Dates(val locale: Locale) {
    private val cache = HashMap<String, DateTimeFormatter>()

    private fun format(skeleton: String, value: TemporalAccessor): String =
        cache.getOrPut(skeleton) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale) }
            .format(value)

    /** `formatFullDate` (yMMMMd): "December 3, 2026". */
    fun fullDate(date: LocalDate) = format("yMMMMd", date)

    /** "Thursday, December 3, 2026". */
    fun fullDateWithWeekday(date: LocalDate) = format("yMMMMEEEEd", date)

    /** `DateFormat.yMMMd`: "Dec 3, 2026". */
    fun mediumDate(date: LocalDate) = format("yMMMd", date)

    /** `DateFormat.yMMMd().add_jm()`: "Dec 3, 2026, 8:15 PM". */
    fun mediumDateTime(dateTime: java.time.LocalDateTime) = format("yMMMdjm", dateTime)

    /** `formatMonthDay` (MMMd): "Dec 3". */
    fun monthDay(date: LocalDate) = format("MMMd", date)

    /** `formatShortWeekday` (E): "Thu". */
    fun shortWeekday(date: LocalDate) = format("EEE", date)

    /** The day of the month alone: "3". */
    fun dayOfMonth(date: LocalDate) = format("d", date)

    /** "December 2026". */
    fun monthYear(date: LocalDate) = format("yMMMM", date)

    /** `formatMonthDayTime` (MMMd + jm): "Dec 3, 8:15 PM", in the language's hour cycle. */
    fun monthDayTime(dateTime: java.time.LocalDateTime) = format("MMMdjm", dateTime)

    /** "Thursday, Dec 3", with the year when it isn't the current one. */
    fun weekdayMonthDay(date: LocalDate, today: LocalDate = LocalDate.now()) =
        format(if (date.year == today.year) "EEEEMMMd" else "yEEEEMMMd", date)
}

@Composable
fun rememberDates(): Dates {
    val tag = LocalStrings.current.locale
    return remember(tag) { Dates(Locale.forLanguageTag(tag)) }
}
