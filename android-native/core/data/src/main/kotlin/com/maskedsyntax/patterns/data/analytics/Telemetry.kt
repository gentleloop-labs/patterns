package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.codec.DartDateTime
import com.maskedsyntax.patterns.data.codec.DartJson
import com.maskedsyntax.patterns.data.prefs.FlutterPreferences
import com.maskedsyntax.patterns.data.prefs.PreferenceKey
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * On-device funnel log, a port of `lib/services/telemetry.dart`. Nothing leaves the device:
 * counters (`tel_count_*`), once-only markers (`tel_once_*`) and the last 250 events
 * (`tel_log`) live in Flutter's preferences, in Flutter's format, so the history carries
 * across the update and a rollback.
 *
 * Property values are Strings, Ints/Longs or Booleans, as in Dart.
 */
class Telemetry(
    private val prefs: FlutterPreferences,
    private val clock: () -> LocalDateTime = LocalDateTime::now,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    private val lock = Any()

    fun log(event: String, props: Map<String, Any>? = null) = synchronized(lock) {
        val counters = mutableListOf(event)
        props?.forEach { (key, value) -> if (isCategorical(value)) counters += "$event.$key:$value" }
        val line = DartJson.encode(JsonObject(buildMap {
            put("t", JsonPrimitive(DartDateTime.format(clock())))
            put("e", JsonPrimitive(event))
            if (!props.isNullOrEmpty()) put("p", JsonObject(props.mapValues { (_, v) -> primitive(v) }))
        }))
        val log = (prefs.getStringList(PreferenceKey.TELEMETRY_LOG) ?: emptyList()) + line
        prefs.edit {
            for (name in counters) {
                val key = PreferenceKey.telemetryCount(name)
                putLong(key, (prefs.getLong(key) ?: 0L) + 1)
            }
            putStringList(PreferenceKey.TELEMETRY_LOG, log.takeLast(MAX_LOG_ENTRIES))
        }
    }

    /** Logs [event] only the first time; returns whether it was logged. */
    fun logOnce(event: String, props: Map<String, Any>? = null): Boolean = synchronized(lock) {
        val key = PreferenceKey.telemetryOnce(event)
        if (prefs.getBoolean(key) == true) return false
        prefs.edit { putBoolean(key, true) }
        log(event, props)
        true
    }

    /** Anchors the install day on first launch and logs `session.start` / `retention.day`. */
    fun recordSessionStart() = synchronized(lock) {
        val today = dayNumber(clock().toLocalDate())
        val installDay = prefs.getLong(PreferenceKey.TELEMETRY_INSTALL_DAY)
        if (installDay == null) {
            prefs.edit { putLong(PreferenceKey.TELEMETRY_INSTALL_DAY, today) }
            log("session.start", mapOf("day" to 0))
            return
        }
        val dayN = today - installDay
        log("session.start", mapOf("day" to dayN.coerceIn(0, 60)))
        if (dayN > 0) {
            val returned = (prefs.getStringList(PreferenceKey.TELEMETRY_RETURNED_DAYS) ?: emptyList()).toCollection(LinkedHashSet())
            if (returned.add(dayN.toString())) {
                prefs.edit { putStringList(PreferenceKey.TELEMETRY_RETURNED_DAYS, returned.toList()) }
                log("retention.day", mapOf("n" to dayN.coerceIn(1, 60)))
            }
        }
    }

    // Debug funnel readout ---------------------------------------------------------------

    /** `counters()`: every event counter, keyed by event name (prefix stripped), sorted. */
    fun counters(): Map<String, Long> = synchronized(lock) {
        prefs.keys()
            .filter { it.startsWith(COUNT_PREFIX) }
            .associate { it.removePrefix(COUNT_PREFIX) to (prefs.getLong(it) ?: 0L) }
            .toSortedMap()
    }

    /** `recentEvents()`: the ring buffer, newest first. A line that isn't JSON shows as its event. */
    fun recentEvents(): List<RecentEvent> = synchronized(lock) {
        (prefs.getStringList(PreferenceKey.TELEMETRY_LOG) ?: emptyList()).asReversed().map(RecentEvent::parse)
    }

    /** `reset()`: clears counters, the log and the retention anchors. `tel_once_*` markers stay, as in Dart. */
    fun reset() = synchronized(lock) {
        val counterKeys = prefs.keys().filter { it.startsWith(COUNT_PREFIX) }
        prefs.edit {
            counterKeys.forEach(::remove)
            remove(PreferenceKey.TELEMETRY_LOG)
            remove(PreferenceKey.TELEMETRY_INSTALL_DAY)
            remove(PreferenceKey.TELEMETRY_RETURNED_DAYS)
        }
    }

    /** One `tel_log` line: the event, and its properties as JSON text (Dart's `'$props'` differs only in quoting). */
    data class RecentEvent(val event: String, val props: String?) {
        companion object {
            fun parse(line: String): RecentEvent = try {
                val json = Json.parseToJsonElement(line).jsonObject
                RecentEvent(
                    event = json["e"]?.jsonPrimitive?.content ?: line,
                    props = json["p"]?.takeIf { it !is JsonNull }?.toString(),
                )
            } catch (_: Exception) {
                RecentEvent(line, null)
            }
        }
    }

    /** Dart: local midnight's milliseconds since the epoch, integer-divided by a day. */
    private fun dayNumber(date: LocalDate): Long =
        date.atStartOfDay(zone()).toInstant().toEpochMilli() / 86_400_000L

    companion object {
        const val MAX_LOG_ENTRIES = 250
        private val COUNT_PREFIX = PreferenceKey.telemetryCount("")

        private fun isCategorical(value: Any): Boolean = when (value) {
            is Boolean -> true
            is String -> value.length <= 24
            is Int -> value in 0..60
            is Long -> value in 0..60
            else -> false
        }

        private fun primitive(value: Any): JsonPrimitive = when (value) {
            is Boolean -> JsonPrimitive(value)
            is Number -> JsonPrimitive(value)
            else -> JsonPrimitive(value.toString())
        }

        /** Dart `AppEvents._slug`: lower-case, `[a-z0-9_]` only, at most 24 characters. */
        fun slug(value: String): String {
            val cleaned = value.lowercase().replace(Regex("[^a-z0-9_]+"), "_").replace(Regex("^_+|_+$"), "")
            return if (cleaned.isEmpty()) "unknown" else cleaned.take(24)
        }
    }
}
