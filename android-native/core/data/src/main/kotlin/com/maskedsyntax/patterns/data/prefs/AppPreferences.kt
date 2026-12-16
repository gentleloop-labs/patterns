package com.maskedsyntax.patterns.data.prefs

/**
 * Every setting the Flutter app stores, by its exact name, with Flutter's types and defaults.
 * Sources: `lib/app_preferences.dart`, `lib/services/review_prompt.dart`,
 * `lib/services/telemetry.dart`, `lib/services/usage_analytics.dart`,
 * `lib/widgets/section_intro.dart`, `lib/mobile/first_run.dart`. Mirrors the Swift
 * `PreferenceKey`.
 */
object PreferenceKey {
    // app_preferences.dart
    const val APP_LOCK_ENABLED = "appLockEnabled"
    const val MOBILE_SELECTED_TAB = "mobileSelectedTab"
    const val DESKTOP_SELECTED_TAB = "desktopSelectedTab"
    const val REMINDER_ENABLED = "reminderEnabled"
    const val REMINDER_HOUR = "reminderHour"
    const val REMINDER_MINUTE = "reminderMinute"
    const val PRO_UNLOCKED = "proUnlocked"
    const val LAST_SEEN_RELEASE_ID = "lastSeenReleaseId"
    const val RELEASE_ANNOUNCEMENT_SCHEDULED_ID = "releaseAnnouncementScheduledId"
    const val HAS_STARTED = "hasStarted"
    const val APPEARANCE = "appearance"
    const val APPEARANCE_MIGRATION_V1 = "appearanceMigrationV1"
    const val APP_LANGUAGE = "appLanguage"
    const val CALM_INSIGHTS_ENABLED = "calmInsightsEnabled"
    const val ANALYTICS_CONSENT_DECISION = "analyticsConsentDecision"
    const val MEANINGFUL_ACTION_COUNT = "meaningfulActionCount"
    const val LAST_MEANINGFUL_ACTION = "lastMeaningfulAction"
    const val PRO_CARD_DISMISSED_UNTIL = "proCardDismissedUntil"
    const val TAB_TOUR_SEEN = "sectionSeen_tabTour"
    const val FIRST_RUN_PATH = "firstRunPath"
    const val FIRST_ACTIVITY_DONE = "firstActivityDone"
    const val DEBUG_SEED_ENABLED = "debugSeedEnabled"
    const val USAGE_ANALYTICS_ENABLED = "usageAnalyticsEnabled"

    /** `SectionIntro` one-time intro flags. */
    fun sectionSeen(id: String) = "sectionSeen_$id"

    // review_prompt.dart (the last four are legacy keys, still read)
    const val RATING_FIRST_SEEN = "rating_first_seen_ts"
    const val RATING_JOURNAL_COUNT = "rating_journal_count"
    const val RATING_OCD_COUNT = "rating_ocd_count"
    const val RATING_MEANINGFUL_ACTION_COUNT = "rating_meaningful_action_count"
    const val RATING_DISTINCT_DAYS = "rating_distinct_days"
    const val RATING_LAST_DAY_KEY = "rating_last_day_key"
    const val RATING_ATTEMPT_HISTORY = "rating_request_attempt_timestamps"
    const val RATING_LAST_FAILURE_TS = "rating_last_failure_ts"
    const val RATING_LAST_PROMPT_TS = "rating_last_prompt_ts"
    const val RATING_LAST_DECLINE_TS = "rating_last_decline_ts"
    const val RATING_OPTED_OUT = "rating_opted_out"
    const val RATING_COMPLETED = "rating_completed"

    // telemetry.dart; it also writes `tel_count_<event>` and `tel_once_<event>` keys.
    const val TELEMETRY_LOG = "tel_log"
    const val TELEMETRY_INSTALL_DAY = "tel_install_day"
    const val TELEMETRY_RETURNED_DAYS = "tel_returned_days"
    fun telemetryCount(event: String) = "tel_count_$event"
    fun telemetryOnce(event: String) = "tel_once_$event"

    // usage_analytics.dart
    const val USAGE_ANALYTICS_QUEUE = "usageAnalyticsQueueV1"
    const val USAGE_ANALYTICS_INSTALL_ID = "usageAnalyticsInstallIdV1"
}

/** Stored as the Dart enum's `name`. */
enum class AppAppearance(val stored: String) { System("system"), Light("light"), Dark("dark") }

enum class AnalyticsConsentDecision(val stored: String) { Undecided("undecided"), Granted("granted"), Declined("declined") }

enum class MeaningfulAction(val stored: String) {
    Journal("journal"), CompulsionDelay("compulsionDelay"), GuidedErp("guidedErp"), SelfCheck("selfCheck")
}

enum class FirstRunPath(val stored: String) {
    Urge("urge"), Journal("journal"), Erp("erp"), SelfCheck("selfcheck"), Explore("explore")
}

/** The mobile tabs, stored by name in `mobileSelectedTab`. */
enum class MobileTab(val stored: String) { Home("home"), Journal("journal"), Track("track"), Erp("erp"), Insights("insights") }

/** `AppLanguage.preferenceValue` from `lib/l10n/app_language.dart`; [tag] is the locale override. */
enum class AppLanguage(val stored: String, val tag: String?) {
    System("system", null),
    English("en", "en"),
    PortugueseBrazil("pt-BR", "pt-BR"),
    German("de", "de"),
    Japanese("ja", "ja"),
    Spanish("es", "es"),
    French("fr", "fr"),
}

private inline fun <reified E : Enum<E>> fromStored(value: String?, stored: (E) -> String): E? =
    enumValues<E>().firstOrNull { stored(it) == value }

data class ReminderSettings(val enabled: Boolean, val hour: Int, val minute: Int)

/**
 * Typed settings over [FlutterPreferences], with the reads, defaults and writes of Flutter's
 * Riverpod notifiers. A value stored with an unexpected type reads as the default.
 */
class AppPreferences(val raw: FlutterPreferences, private val analyticsDefault: Boolean = false) {
    private fun bool(key: String, default: Boolean) = raw.getBoolean(key) ?: default
    private fun int(key: String, default: Int) = raw.getLong(key)?.toInt() ?: default
    private fun set(block: FlutterPreferences.Editor.() -> Unit) = raw.edit(block)

    var appLockEnabled: Boolean
        get() = bool(PreferenceKey.APP_LOCK_ENABLED, false)
        set(v) = set { putBoolean(PreferenceKey.APP_LOCK_ENABLED, v) }

    var reminder: ReminderSettings
        get() = ReminderSettings(
            enabled = bool(PreferenceKey.REMINDER_ENABLED, false),
            hour = int(PreferenceKey.REMINDER_HOUR, 20),
            minute = int(PreferenceKey.REMINDER_MINUTE, 0),
        )
        set(v) = set {
            putBoolean(PreferenceKey.REMINDER_ENABLED, v.enabled)
            putLong(PreferenceKey.REMINDER_HOUR, v.hour.toLong())
            putLong(PreferenceKey.REMINDER_MINUTE, v.minute.toLong())
        }

    var usageAnalyticsEnabled: Boolean
        get() = bool(PreferenceKey.USAGE_ANALYTICS_ENABLED, analyticsDefault)
        set(v) = set { putBoolean(PreferenceKey.USAGE_ANALYTICS_ENABLED, v) }

    var appearance: AppAppearance
        get() = fromStored<AppAppearance>(raw.getString(PreferenceKey.APPEARANCE)) { it.stored } ?: AppAppearance.System
        set(v) = set { putString(PreferenceKey.APPEARANCE, v.stored) }

    var language: AppLanguage
        get() = fromStored<AppLanguage>(raw.getString(PreferenceKey.APP_LANGUAGE)) { it.stored } ?: AppLanguage.English
        set(v) = set { putString(PreferenceKey.APP_LANGUAGE, v.stored) }

    var calmInsightsEnabled: Boolean
        get() = bool(PreferenceKey.CALM_INSIGHTS_ENABLED, false)
        set(v) = set { putBoolean(PreferenceKey.CALM_INSIGHTS_ENABLED, v) }

    var analyticsConsent: AnalyticsConsentDecision
        get() = fromStored<AnalyticsConsentDecision>(raw.getString(PreferenceKey.ANALYTICS_CONSENT_DECISION)) { it.stored }
            ?: AnalyticsConsentDecision.Undecided
        set(v) = set { putString(PreferenceKey.ANALYTICS_CONSENT_DECISION, v.stored) }

    var proUnlocked: Boolean
        get() = bool(PreferenceKey.PRO_UNLOCKED, false)
        set(v) = set { putBoolean(PreferenceKey.PRO_UNLOCKED, v) }

    var hasStarted: Boolean
        get() = bool(PreferenceKey.HAS_STARTED, false)
        set(v) = set { putBoolean(PreferenceKey.HAS_STARTED, v) }

    var lastSeenReleaseId: String?
        get() = raw.getString(PreferenceKey.LAST_SEEN_RELEASE_ID)
        set(v) = set { if (v == null) remove(PreferenceKey.LAST_SEEN_RELEASE_ID) else putString(PreferenceKey.LAST_SEEN_RELEASE_ID, v) }

    var releaseAnnouncementScheduledId: String?
        get() = raw.getString(PreferenceKey.RELEASE_ANNOUNCEMENT_SCHEDULED_ID)
        set(v) = set {
            if (v == null) remove(PreferenceKey.RELEASE_ANNOUNCEMENT_SCHEDULED_ID)
            else putString(PreferenceKey.RELEASE_ANNOUNCEMENT_SCHEDULED_ID, v)
        }

    /** The saved tab, or null when none (or an unknown one) is stored. */
    var selectedTab: MobileTab?
        get() = fromStored<MobileTab>(raw.getString(PreferenceKey.MOBILE_SELECTED_TAB)) { it.stored }
        set(v) = set { if (v == null) remove(PreferenceKey.MOBILE_SELECTED_TAB) else putString(PreferenceKey.MOBILE_SELECTED_TAB, v.stored) }

    /** The onboarding path; null for established users who never saw it. */
    var firstRunPath: FirstRunPath?
        get() = fromStored<FirstRunPath>(raw.getString(PreferenceKey.FIRST_RUN_PATH)) { it.stored }
        set(v) = set { if (v == null) remove(PreferenceKey.FIRST_RUN_PATH) else putString(PreferenceKey.FIRST_RUN_PATH, v.stored) }

    /** Debug builds only: seed demo data on the next launch (`DemoSeedService`). */
    var debugSeedEnabled: Boolean
        get() = bool(PreferenceKey.DEBUG_SEED_ENABLED, false)
        set(v) = set { putBoolean(PreferenceKey.DEBUG_SEED_ENABLED, v) }

    var firstActivityDone: Boolean
        get() = bool(PreferenceKey.FIRST_ACTIVITY_DONE, false)
        set(v) = set { putBoolean(PreferenceKey.FIRST_ACTIVITY_DONE, v) }

    /** Epoch milliseconds until which the Pro card stays hidden. */
    var proCardDismissedUntil: Long
        get() = raw.getLong(PreferenceKey.PRO_CARD_DISMISSED_UNTIL) ?: 0
        set(v) = set { putLong(PreferenceKey.PRO_CARD_DISMISSED_UNTIL, v) }

    fun sectionSeen(id: String): Boolean = bool(PreferenceKey.sectionSeen(id), false)
    fun markSectionSeen(id: String) = set { putBoolean(PreferenceKey.sectionSeen(id), true) }

    val meaningfulActionCount: Int get() = int(PreferenceKey.MEANINGFUL_ACTION_COUNT, 0)
    val lastMeaningfulAction: MeaningfulAction?
        get() = fromStored<MeaningfulAction>(raw.getString(PreferenceKey.LAST_MEANINGFUL_ACTION)) { it.stored }

    /** `MeaningfulActionNotifier.record`: drives the Pro card and the analytics consent prompt. */
    fun recordMeaningfulAction(action: MeaningfulAction) = set {
        putLong(PreferenceKey.MEANINGFUL_ACTION_COUNT, meaningfulActionCount + 1L)
        putString(PreferenceKey.LAST_MEANINGFUL_ACTION, action.stored)
    }

    // Review prompt counters (ReviewPromptService.record*). Deciding when to ask is ported
    // with the review prompt itself.
    fun recordReviewJournalSaved() = increment(PreferenceKey.RATING_JOURNAL_COUNT, PreferenceKey.RATING_MEANINGFUL_ACTION_COUNT)
    fun recordReviewOcdSaved() = increment(PreferenceKey.RATING_OCD_COUNT, PreferenceKey.RATING_MEANINGFUL_ACTION_COUNT)
    fun recordReviewPracticeCompleted() = increment(PreferenceKey.RATING_MEANINGFUL_ACTION_COUNT)

    private fun increment(vararg keys: String) = set {
        for (k in keys) putLong(k, (raw.getLong(k) ?: 0) + 1)
    }

    /**
     * Flutter's `initAppPreferences()`: launch-time defaults and migrations, in the same order
     * with the same "established install" rule. On an upgraded Flutter install it changes
     * nothing, because Flutter already wrote every key.
     */
    fun applyLaunchMigrations() {
        // Captured before any write: new installs follow the system, upgrades keep their choices.
        val established = raw.keys().isNotEmpty()
        set {
            if (fromStored<AppLanguage>(raw.getString(PreferenceKey.APP_LANGUAGE)) { it.stored } == null) {
                putString(PreferenceKey.APP_LANGUAGE, if (established) AppLanguage.English.stored else AppLanguage.System.stored)
            }
            if (raw.getBoolean(PreferenceKey.CALM_INSIGHTS_ENABLED) == null) {
                putBoolean(PreferenceKey.CALM_INSIGHTS_ENABLED, !established)
            }
            if (raw.getBoolean(PreferenceKey.APPEARANCE_MIGRATION_V1) != true) {
                putString(PreferenceKey.APPEARANCE, if (established) AppAppearance.Dark.stored else AppAppearance.System.stored)
                putBoolean(PreferenceKey.APPEARANCE_MIGRATION_V1, true)
            }
            if (!raw.contains(PreferenceKey.ANALYTICS_CONSENT_DECISION)) {
                val decision = when {
                    raw.getBoolean(PreferenceKey.USAGE_ANALYTICS_ENABLED) == true -> AnalyticsConsentDecision.Granted
                    established -> AnalyticsConsentDecision.Declined
                    else -> AnalyticsConsentDecision.Undecided
                }
                putString(PreferenceKey.ANALYTICS_CONSENT_DECISION, decision.stored)
            }
            if (!raw.contains(PreferenceKey.MEANINGFUL_ACTION_COUNT)) {
                putLong(PreferenceKey.MEANINGFUL_ACTION_COUNT, if (raw.getBoolean(PreferenceKey.FIRST_ACTIVITY_DONE) == true) 2 else 0)
            }
        }
    }
}
