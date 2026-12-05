package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.prefs.FlutterPreferences
import com.maskedsyntax.patterns.data.prefs.PreferenceKey
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * The launch half of `ReviewPromptService` (`recordSessionStart`): keeps the first-seen time,
 * the count of distinct days the app was opened, and the review attempt history in
 * Flutter's keys, so review timing carries across the update. The prompt itself is Phase 3.
 */
class ReviewSessions(
    private val prefs: FlutterPreferences,
    private val now: () -> Instant = Instant::now,
    private val today: () -> LocalDate = LocalDate::now,
) {
    fun recordSessionStart() {
        val instant = now()
        val attempts = attemptHistory(instant)
        val dayKey = today().toString() // yyyy-MM-dd, as Dart's _dayKey for years 0000-9999
        prefs.edit {
            putStringList(PreferenceKey.RATING_ATTEMPT_HISTORY, attempts.map { it.toEpochMilli().toString() })
            if (!prefs.contains(PreferenceKey.RATING_FIRST_SEEN)) putLong(PreferenceKey.RATING_FIRST_SEEN, instant.toEpochMilli())
            if (prefs.getString(PreferenceKey.RATING_LAST_DAY_KEY) != dayKey) {
                putLong(PreferenceKey.RATING_DISTINCT_DAYS, (prefs.getLong(PreferenceKey.RATING_DISTINCT_DAYS) ?: 0L) + 1)
                putString(PreferenceKey.RATING_LAST_DAY_KEY, dayKey)
            }
        }
    }

    /** Attempts in the last year, oldest first; reads the pre-list `rating_last_prompt_ts` once. */
    fun attemptHistory(now: Instant = now()): List<Instant> {
        val raw = prefs.getStringList(PreferenceKey.RATING_ATTEMPT_HISTORY)
        val values = raw?.mapNotNull { it.toLongOrNull()?.let(Instant::ofEpochMilli) }
            ?: listOfNotNull(prefs.getLong(PreferenceKey.RATING_LAST_PROMPT_TS)?.let(Instant::ofEpochMilli))
        return values.filter {
            val age = Duration.between(it, now)
            !age.isNegative && age < Duration.ofDays(ATTEMPT_WINDOW_DAYS)
        }.sorted()
    }

    companion object { const val ATTEMPT_WINDOW_DAYS = 365L }
}
