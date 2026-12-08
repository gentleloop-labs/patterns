package com.maskedsyntax.patterns.data.onboarding

import com.maskedsyntax.patterns.data.prefs.FlutterPreferences

/**
 * Onboarding state, local to the device, in the same `flutter.`-prefixed preferences as every
 * other setting (iOS uses the same keys). Three stores, kept apart on purpose:
 *
 * - [HealthProfileStore]: what someone shared about themselves. Used only for support
 *   (Today, the toolkit), never for commerce or analytics.
 * - [ProductInterestStore]: the explicit tool interests. The only input of the onboarding paywall.
 * - [OnboardingProgress]: where the flow is, so it resumes after the app is closed.
 */
object OnboardingKeys {
    const val VERSION = "onb_version"
    const val SCREEN = "onb_screen"
    const val COMPLETED = "onb_completed"
    const val SKIPPED_PERSONALISATION = "onb_skippedPersonalisation"
    const val INVITE_DISMISSED = "onb_inviteDismissed"
    const val INTERESTS = "onb_interests"
    const val VALUES_REMINDERS = "onb_profile_valuesReminders"
    fun profile(id: QuestionId) = "onb_profile_${id.stored}"

    /** The onboarding this build shows; bump when the questions change meaningfully. */
    const val CURRENT_VERSION = 1L
}

class HealthProfileStore(private val raw: FlutterPreferences) {
    private val questions = QuestionId.entries.filter { it.health }

    fun answers(): OnboardingAnswers = questions.associateWith { raw.getStringList(OnboardingKeys.profile(it)).orEmpty() }

    fun set(id: QuestionId, values: List<String>) {
        require(id.health) { "$id is not a health question" }
        raw.edit { putStringList(OnboardingKeys.profile(id), values) }
    }

    /** Whether values may appear on Today and before exercises. On until turned off. */
    var valuesRemindersEnabled: Boolean
        get() = raw.getBoolean(OnboardingKeys.VALUES_REMINDERS) ?: true
        set(v) = raw.edit { putBoolean(OnboardingKeys.VALUES_REMINDERS, v) }

    /** The chosen values, without "something else" or "skip", which can't be shown back. */
    fun shownValues(): List<String> =
        answers()[QuestionId.Values].orEmpty().filter { it != "other" && it != "skip" }

    val isEmpty: Boolean get() = answers().values.all { it.isEmpty() }

    fun clear() = raw.edit {
        for (id in questions) remove(OnboardingKeys.profile(id))
        remove(OnboardingKeys.VALUES_REMINDERS)
    }
}

class ProductInterestStore(private val raw: FlutterPreferences) {
    var interests: List<ProductInterest>
        get() = raw.getStringList(OnboardingKeys.INTERESTS).orEmpty().mapNotNull(ProductInterest::fromStored)
        set(v) = raw.edit { putStringList(OnboardingKeys.INTERESTS, v.map { it.stored }) }

    /** As stored answers, for the question screen. */
    var answers: List<String>
        get() = interests.map { it.stored }
        set(v) { interests = v.mapNotNull(ProductInterest::fromStored) }

    fun clear() = raw.edit { remove(OnboardingKeys.INTERESTS) }
}

class OnboardingProgress(private val raw: FlutterPreferences) {
    var screen: OnboardingScreen?
        get() = OnboardingScreen.fromStored(raw.getString(OnboardingKeys.SCREEN))
        set(v) = raw.edit { if (v == null) remove(OnboardingKeys.SCREEN) else putString(OnboardingKeys.SCREEN, v.stored) }

    var completed: Boolean
        get() = raw.getBoolean(OnboardingKeys.COMPLETED) ?: false
        set(v) = raw.edit { putBoolean(OnboardingKeys.COMPLETED, v) }

    var skippedPersonalisation: Boolean
        get() = raw.getBoolean(OnboardingKeys.SKIPPED_PERSONALISATION) ?: false
        set(v) = raw.edit { putBoolean(OnboardingKeys.SKIPPED_PERSONALISATION, v) }

    /** The "Make Patterns yours" card on Today was dismissed; it never comes back. */
    var inviteDismissed: Boolean
        get() = raw.getBoolean(OnboardingKeys.INVITE_DISMISSED) ?: false
        set(v) = raw.edit { putBoolean(OnboardingKeys.INVITE_DISMISSED, v) }

    /**
     * Runs at every launch before the root decides what to show. The first time it runs, an
     * install that already finished first run ([hasStarted]) is marked complete, so existing
     * users never see the new onboarding.
     */
    fun applyLaunchMigration(hasStarted: Boolean) {
        if (raw.getLong(OnboardingKeys.VERSION) != null) return
        raw.edit {
            putLong(OnboardingKeys.VERSION, OnboardingKeys.CURRENT_VERSION)
            if (hasStarted) putBoolean(OnboardingKeys.COMPLETED, true)
        }
    }

    /** Start again from the welcome (Settings › Show welcome); answers are kept. */
    fun restart() = raw.edit {
        remove(OnboardingKeys.SCREEN)
        remove(OnboardingKeys.SKIPPED_PERSONALISATION)
        putBoolean(OnboardingKeys.COMPLETED, false)
    }
}
