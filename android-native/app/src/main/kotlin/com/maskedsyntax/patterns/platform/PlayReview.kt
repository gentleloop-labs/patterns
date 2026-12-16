package com.maskedsyntax.patterns.platform

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory
import com.maskedsyntax.patterns.data.analytics.AppEvents
import com.maskedsyntax.patterns.data.analytics.ReviewSessions
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import kotlinx.coroutines.delay

/**
 * `ReviewPromptService.maybeRequestReview`: asks Google Play for its review sheet at a calm
 * moment, only when [ReviewSessions.ineligibility] allows it. Play decides whether the sheet
 * actually shows; an attempt is counted either way, as in Flutter.
 */
class PlayReview(private val sessions: ReviewSessions, private val events: AppEvents) {
    @Volatile private var inFlight = false

    suspend fun maybeRequest(activity: Activity, trigger: String) {
        if (inFlight) return
        val reason = sessions.ineligibility()
        if (reason != null) {
            events.logReviewRequestSkipped(trigger, reason.wire)
            return
        }
        events.logReviewEligible(trigger)
        inFlight = true
        try {
            delay(600)
            val manager = ReviewManagerFactory.create(activity)
            val info = runCatching { manager.requestReview() }.getOrElse {
                sessions.recordFailure()
                events.logReviewRequestUnavailable(trigger)
                return
            }
            runCatching { manager.launchReview(activity, info) }
                .onSuccess {
                    sessions.recordAttempt()
                    events.logReviewRequestAttempted(trigger)
                }
                .onFailure {
                    sessions.recordFailure()
                    events.logReviewRequestFailed(trigger)
                }
        } finally {
            inFlight = false
        }
    }

    companion object {
        /** Flutter's `ReviewTrigger.analyticsLinger`: 20 seconds on Insights. */
        const val ANALYTICS_LINGER = "analyticsLinger"
    }
}
