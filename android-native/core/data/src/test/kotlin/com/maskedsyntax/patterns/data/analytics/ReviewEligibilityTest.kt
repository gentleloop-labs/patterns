package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.prefs.FlutterPreferences
import com.maskedsyntax.patterns.data.prefs.PreferenceKey
import com.maskedsyntax.patterns.data.testing.InMemorySharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ReviewEligibilityTest {
    private val prefs = FlutterPreferences(InMemorySharedPreferences())
    private val now = Instant.parse("2026-12-09T12:00:00Z")
    private val sessions = ReviewSessions(prefs, now = { now })

    private fun established() = prefs.edit {
        putLong(PreferenceKey.RATING_FIRST_SEEN, now.minus(Duration.ofDays(3)).toEpochMilli())
        putLong(PreferenceKey.RATING_MEANINGFUL_ACTION_COUNT, 2)
        putLong(PreferenceKey.RATING_DISTINCT_DAYS, 2)
    }

    @Test fun aNewInstallIsNotAsked() {
        assertEquals(ReviewIneligibility.MissingFirstSeen, sessions.ineligibility())
        prefs.edit { putLong(PreferenceKey.RATING_FIRST_SEEN, now.minus(Duration.ofHours(23)).toEpochMilli()) }
        assertEquals(ReviewIneligibility.TooRecentlyInstalled, sessions.ineligibility())
    }

    @Test fun itNeedsTwoMeaningfulActionsAndTwoDays() {
        established()
        prefs.edit { remove(PreferenceKey.RATING_MEANINGFUL_ACTION_COUNT); putLong(PreferenceKey.RATING_JOURNAL_COUNT, 1) }
        assertEquals(ReviewIneligibility.NotEnoughMeaningfulActions, sessions.ineligibility())
        // Flutter's fallback: journal plus OCD saves before the meaningful counter existed.
        prefs.edit { putLong(PreferenceKey.RATING_OCD_COUNT, 1) }
        assertNull(sessions.ineligibility())
        prefs.edit { putLong(PreferenceKey.RATING_DISTINCT_DAYS, 1) }
        assertEquals(ReviewIneligibility.NotEnoughDistinctDays, sessions.ineligibility())
    }

    @Test fun optOutAndCompletedComeFirst() {
        established()
        prefs.edit { putBoolean(PreferenceKey.RATING_COMPLETED, true) }
        assertEquals(ReviewIneligibility.Completed, sessions.ineligibility())
        prefs.edit { putBoolean(PreferenceKey.RATING_OPTED_OUT, true) }
        assertEquals(ReviewIneligibility.OptedOut, sessions.ineligibility())
    }

    @Test fun attemptsCoolDownForThirtyDaysAndStopAtThreeAYear() {
        established()
        sessions.recordAttempt(now.minus(Duration.ofDays(29)))
        assertEquals(ReviewIneligibility.PromptCooldown, sessions.ineligibility())

        prefs.edit { remove(PreferenceKey.RATING_ATTEMPT_HISTORY) }
        for (days in listOf(200L, 120L, 40L)) sessions.recordAttempt(now.minus(Duration.ofDays(days)))
        assertEquals(ReviewIneligibility.AnnualAttemptLimit, sessions.ineligibility())
    }

    @Test fun aFailureBacksOffForAWeekAndAnAttemptClearsIt() {
        established()
        sessions.recordFailure(now.minus(Duration.ofDays(6)))
        assertEquals(ReviewIneligibility.FailureBackoff, sessions.ineligibility())
        sessions.recordFailure(now.minus(Duration.ofDays(8)))
        assertNull(sessions.ineligibility())
        sessions.recordFailure(now)
        sessions.recordAttempt(now.minus(Duration.ofDays(31)))
        assertNull(prefs.getLong(PreferenceKey.RATING_LAST_FAILURE_TS))
    }
}
