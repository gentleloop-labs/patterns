package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.prefs.FlutterPreferences
import com.maskedsyntax.patterns.data.prefs.PreferenceKey
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * The launch half of `ReviewPromptService` (`recordSessionStart`): keeps the first-seen time,
 * the count of distinct days the app was opened, and the review attempt history in
 * Flutter's keys, so review timing carries across the update. [ineligibility] holds
 * Flutter's rules for when the store's review sheet may be asked for.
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

    /** Why the automatic review request is not allowed now, or null when it is (`diagnostics`). */
    fun ineligibility(now: Instant = now()): ReviewIneligibility? {
        val firstSeen = prefs.getLong(PreferenceKey.RATING_FIRST_SEEN)?.let(Instant::ofEpochMilli)
        val journal = prefs.getLong(PreferenceKey.RATING_JOURNAL_COUNT) ?: 0L
        val ocd = prefs.getLong(PreferenceKey.RATING_OCD_COUNT) ?: 0L
        val meaningful = prefs.getLong(PreferenceKey.RATING_MEANINGFUL_ACTION_COUNT) ?: (journal + ocd)
        val distinctDays = prefs.getLong(PreferenceKey.RATING_DISTINCT_DAYS) ?: 0L
        val attempts = attemptHistory(now)
        val lastFailure = prefs.getLong(PreferenceKey.RATING_LAST_FAILURE_TS)?.let(Instant::ofEpochMilli)
        val lastDecline = prefs.getLong(PreferenceKey.RATING_LAST_DECLINE_TS)?.let(Instant::ofEpochMilli)
        fun within(time: Instant?, days: Long) = time != null && Duration.between(time, now) < Duration.ofDays(days)
        return when {
            prefs.getBoolean(PreferenceKey.RATING_OPTED_OUT) == true -> ReviewIneligibility.OptedOut
            prefs.getBoolean(PreferenceKey.RATING_COMPLETED) == true -> ReviewIneligibility.Completed
            firstSeen == null -> ReviewIneligibility.MissingFirstSeen
            Duration.between(firstSeen, now).toHours() < MIN_HOURS_INSTALLED -> ReviewIneligibility.TooRecentlyInstalled
            meaningful < MIN_MEANINGFUL_ACTIONS -> ReviewIneligibility.NotEnoughMeaningfulActions
            distinctDays < MIN_DISTINCT_DAYS -> ReviewIneligibility.NotEnoughDistinctDays
            within(lastFailure, FAILURE_BACKOFF_DAYS) -> ReviewIneligibility.FailureBackoff
            within(attempts.lastOrNull(), COOLDOWN_DAYS) -> ReviewIneligibility.PromptCooldown
            attempts.size >= MAX_ATTEMPTS -> ReviewIneligibility.AnnualAttemptLimit
            within(lastDecline, DECLINE_COOLDOWN_DAYS) -> ReviewIneligibility.DeclineCooldown
            else -> null
        }
    }

    /** The store sheet was asked for: counts toward the yearly limit and clears a failure. */
    fun recordAttempt(now: Instant = now()) {
        val attempts = attemptHistory(now) + now
        prefs.edit {
            putStringList(PreferenceKey.RATING_ATTEMPT_HISTORY, attempts.map { it.toEpochMilli().toString() })
            putLong(PreferenceKey.RATING_LAST_PROMPT_TS, now.toEpochMilli())
            remove(PreferenceKey.RATING_LAST_FAILURE_TS)
        }
    }

    fun recordFailure(now: Instant = now()) {
        prefs.edit { putLong(PreferenceKey.RATING_LAST_FAILURE_TS, now.toEpochMilli()) }
    }

    companion object {
        const val ATTEMPT_WINDOW_DAYS = 365L
        const val MIN_HOURS_INSTALLED = 24L
        const val MIN_MEANINGFUL_ACTIONS = 2L
        const val MIN_DISTINCT_DAYS = 2L
        const val COOLDOWN_DAYS = 30L
        const val FAILURE_BACKOFF_DAYS = 7L
        const val MAX_ATTEMPTS = 3
        const val DECLINE_COOLDOWN_DAYS = 14L
    }
}

/** Flutter's `RatingPromptIneligibility`; [wire] is the name its events carry. */
enum class ReviewIneligibility(val wire: String) {
    OptedOut("optedOut"),
    Completed("completed"),
    MissingFirstSeen("missingFirstSeen"),
    TooRecentlyInstalled("tooRecentlyInstalled"),
    NotEnoughMeaningfulActions("notEnoughMeaningfulActions"),
    NotEnoughDistinctDays("notEnoughDistinctDays"),
    PromptCooldown("promptCooldown"),
    AnnualAttemptLimit("annualAttemptLimit"),
    FailureBackoff("failureBackoff"),
    DeclineCooldown("declineCooldown"),
}
