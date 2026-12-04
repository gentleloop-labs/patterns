package com.maskedsyntax.patterns.data.codec

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/**
 * Reads and writes timestamps exactly as the Flutter app does (port of
 * `apple/.../Codecs/DartDateTime.swift`, checked against the same fixture).
 *
 * Flutter stores every date column with Dart's `DateTime.toIso8601String()`: local
 * wall-clock time with no offset, milliseconds always present, microseconds only when
 * non-zero (`2026-11-09T14:03:05.120`, `2026-11-09T14:03:05.120045`). UTC values end in `Z`.
 * Parsing accepts everything Dart's `DateTime.parse` accepts.
 */
object DartDateTime {

    /** A parsed Dart timestamp: either local wall-clock time, or an exact instant (UTC/offset). */
    sealed interface Value {
        fun toInstant(zone: ZoneId = ZoneId.systemDefault()): Instant

        /** No offset in the text: device-local wall-clock time, as Dart treats it. */
        data class Local(val dateTime: LocalDateTime) : Value {
            override fun toInstant(zone: ZoneId): Instant = dateTime.atZone(zone).toInstant()
        }

        /** Text with `Z` or an offset. */
        data class Utc(val instant: Instant) : Value {
            override fun toInstant(zone: ZoneId): Instant = instant
        }
    }

    // Dart's DateTime.parse grammar, from the Dart SDK (same as the Swift port).
    private val pattern = Regex(
        """^([+-]?\d{4,6})-?(\d\d)-?(\d\d)(?:[ T](\d\d)(?::?(\d\d)(?::?(\d\d)(?:[.,](\d+))?)?)?( ?[zZ]| ?([-+])(\d\d)(?::?(\d\d))?)?)?$""",
    )

    fun parse(text: String): Value? {
        val m = pattern.matchEntire(text) ?: return null
        fun g(i: Int): String? = m.groups[i]?.value
        fun int(i: Int): Long = g(i)?.toLong() ?: 0L

        val year = g(1)?.toInt() ?: return null
        // First six fraction digits are milli + micro; Dart truncates the rest.
        val fraction = g(7).orEmpty()
        var micros = 0L
        for (i in 0 until 6) micros = micros * 10 + (fraction.getOrNull(i)?.digitToInt() ?: 0)

        // Dart normalises out-of-range fields (Feb 30 becomes Mar 2), so build by adding.
        val wallClock = LocalDateTime.of(year, 1, 1, 0, 0)
            .plusMonths(int(2) - 1)
            .plusDays(int(3) - 1)
            .plusHours(int(4))
            .plusMinutes(int(5))
            .plusSeconds(int(6))
            .plus(micros, ChronoUnit.MICROS)

        val designator = g(8) ?: return Value.Local(wallClock)
        if (designator.trim().equals("z", ignoreCase = true)) {
            return Value.Utc(wallClock.toInstant(ZoneOffset.UTC))
        }
        val sign = if (g(9) == "-") -1 else 1
        val offsetSeconds = sign * (int(10) * 3600 + int(11) * 60)
        return Value.Utc(wallClock.toEpochSecond(ZoneOffset.UTC).minus(offsetSeconds).let { secs ->
            Instant.ofEpochSecond(secs, wallClock.nano.toLong())
        })
    }

    /** Dart's `toIso8601String()` for a local DateTime. */
    fun format(local: LocalDateTime): String = formatFields(local, utc = false)

    /** Dart's `toIso8601String()` for a UTC DateTime. */
    fun formatUtc(instant: Instant): String =
        formatFields(LocalDateTime.ofInstant(instant, ZoneOffset.UTC), utc = true)

    /** Now, as Flutter would store it. */
    fun now(zone: ZoneId = ZoneId.systemDefault()): String =
        format(LocalDateTime.now(zone).truncatedTo(ChronoUnit.MICROS))

    private fun formatFields(t: LocalDateTime, utc: Boolean): String {
        val y = t.year
        val year = if (y in 0..9999) pad(y, 4) else (if (y < 0) "-" else "+") + pad(kotlin.math.abs(y), 6)
        val micros = t.nano / 1000
        val sb = StringBuilder()
            .append(year).append('-').append(pad(t.monthValue, 2)).append('-').append(pad(t.dayOfMonth, 2))
            .append('T').append(pad(t.hour, 2)).append(':').append(pad(t.minute, 2)).append(':').append(pad(t.second, 2))
            .append('.').append(pad(micros / 1000, 3))
        if (micros % 1000 != 0) sb.append(pad(micros % 1000, 3))
        if (utc) sb.append('Z')
        return sb.toString()
    }

    private fun pad(value: Int, width: Int): String = value.toString().padStart(width, '0')
}

/**
 * A timestamp column value that keeps the exact stored text, so rows the native app reads
 * but does not change are written back byte for byte. New values use [DartDateTime.format].
 */
@JvmInline
value class DartTimestamp(val raw: String) {
    val value: DartDateTime.Value? get() = DartDateTime.parse(raw)
    fun toInstant(zone: ZoneId = ZoneId.systemDefault()): Instant? = value?.toInstant(zone)

    companion object {
        fun of(local: LocalDateTime) = DartTimestamp(DartDateTime.format(local))
        fun now() = DartTimestamp(DartDateTime.now())
    }
}
