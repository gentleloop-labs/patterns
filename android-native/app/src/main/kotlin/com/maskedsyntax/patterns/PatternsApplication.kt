package com.maskedsyntax.patterns

import android.app.Application
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.ConfigurationCompat
import com.maskedsyntax.patterns.data.DatabaseOpenResult
import com.maskedsyntax.patterns.data.PatternsDatabaseOpener
import com.maskedsyntax.patterns.data.PatternsRepository
import com.maskedsyntax.patterns.data.backup.BackupCodec
import com.maskedsyntax.patterns.data.demo.DemoSeed
import com.maskedsyntax.patterns.data.analytics.AppEvents
import com.maskedsyntax.patterns.data.analytics.HttpAnalyticsTransport
import com.maskedsyntax.patterns.data.analytics.ReviewSessions
import com.maskedsyntax.patterns.data.analytics.Telemetry
import com.maskedsyntax.patterns.data.analytics.UsageAnalytics
import com.maskedsyntax.patterns.data.files.MaterialFileStore
import com.maskedsyntax.patterns.data.l10n.LocaleResolver
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.data.prefs.AnalyticsConsentDecision
import com.maskedsyntax.patterns.data.prefs.AppAppearance
import com.maskedsyntax.patterns.data.prefs.AppLanguage
import com.maskedsyntax.patterns.data.prefs.AppPreferences
import com.maskedsyntax.patterns.data.prefs.FlutterPreferences
import com.maskedsyntax.patterns.data.onboarding.HealthProfileStore
import com.maskedsyntax.patterns.data.onboarding.OnboardingProgress
import com.maskedsyntax.patterns.platform.PlayBillingGateway
import com.maskedsyntax.patterns.platform.PlayReview
import com.maskedsyntax.patterns.platform.PurchaseGateway
import com.maskedsyntax.patterns.platform.Reminders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap

class PatternsApplication : Application() {
    val container by lazy { AppContainer(this) }
}

/** `currentReleaseId` in lib/app_preferences.dart: the release the What's New screen describes. */
const val CURRENT_RELEASE_ID = "patterns_1_10"

/** Process-wide services. Everything persists in Flutter's files and keys. */
class AppContainer(private val app: Application) {
    val flutterPreferences = FlutterPreferences.open(app)
    // Flutter's initAppPreferences(), first thing in main(): the language and appearance
    // defaults must be settled before the activity picks its locale.
    val preferences = AppPreferences(flutterPreferences).apply { applyLaunchMigrations() }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val telemetry = Telemetry(flutterPreferences)

    /** Release builds only, as in Flutter; still sends nothing without the person's consent. */
    val usageAnalytics: UsageAnalytics? = BuildConfig.ANALYTICS_ENDPOINT.takeIf { it.startsWith("https://") }?.let {
        UsageAnalytics(
            prefs = flutterPreferences,
            transport = HttpAnalyticsTransport(it),
            appVersion = "${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}",
            hasConsent = { preferences.usageAnalyticsEnabled },
            scope = scope,
        )
    }
    val events = AppEvents(telemetry, usageAnalytics)
    val materials = MaterialFileStore.forContext(app)
    val reminders = Reminders(app)
    val settings = SettingsState(preferences)

    // Conversational onboarding. The answers are for support only; the onboarding paywall
    // is the same for everyone and never reads them.
    val healthProfile = HealthProfileStore(flutterPreferences)
    val onboarding = OnboardingProgress(flutterPreferences).apply { applyLaunchMigration(preferences.hasStarted) }

    private val proState = mutableStateOf(preferences.proUnlocked)

    /** Whether Pro is unlocked. Compose state, so open screens update when a purchase lands. */
    val proUnlocked: Boolean get() = proState.value

    /** Re-reads the flag after something rewrote preferences directly (wipe, import). */
    fun refreshPro() { proState.value = preferences.proUnlocked }

    val purchases: PurchaseGateway = PlayBillingGateway(app, preferences, scope) { proState.value = true }
    val review = PlayReview(ReviewSessions(flutterPreferences), events)

    /**
     * Whether Home may ask for analytics consent this launch, fixed the first time Home opens
     * (Flutter's `_offerAnalyticsConsentThisSession`): an action taken now counts next launch.
     */
    val consentPromptEligible: Boolean by lazy {
        preferences.analyticsConsent == AnalyticsConsentDecision.Undecided &&
            preferences.meaningfulActionCount > 0
    }

    /** The app lock, per process: rotation keeps it open, a new process starts locked. */
    var locked by mutableStateOf(preferences.appLockEnabled)

    private val tables = ConcurrentHashMap<String, StringTable>()

    /** The locale the app shows: `appLanguage`, else the device's (or per-app) language. */
    fun effectiveLocale(configuration: Configuration = app.resources.configuration): String {
        val locales = ConfigurationCompat.getLocales(configuration)
        val preferred = (0 until locales.size()).map { locales[it]!!.toLanguageTag() }
        return LocaleResolver.effectiveLocale(preferences.language, preferred)
    }

    fun strings(locale: String = effectiveLocale()): StringTable = tables.getOrPut(locale) {
        StringTable.load(locale) { name -> app.assets.open("${StringTable.ASSET_DIR}/$name") }
    }

    /** Opened once, off the main thread; screens share the one connection. */
    val database: Deferred<DatabaseOpenResult> by lazy {
        scope.async { PatternsDatabaseOpener(app).open() }
    }

    /** The data, once the database is open; null when it can't be used (newer or unreadable). */
    val repository: Deferred<PatternsRepository?> by lazy {
        scope.async { (database.await() as? DatabaseOpenResult.Ready)?.let { PatternsRepository(it.database) } }
    }

    /** Full backup export and restore, over the same connection; null when the database can't be used. */
    val backup: Deferred<BackupCodec?> by lazy {
        scope.async { (database.await() as? DatabaseOpenResult.Ready)?.let { BackupCodec(it.database, it.driver, materials) } }
    }

    private var sessionStarted = false

    /**
     * The rest of Flutter's `main()` for mobile, in order: analytics, session
     * telemetry, scratch sweep, review counters, reminder re-arm and the release note.
     */
    fun startSession() {
        if (sessionStarted) return
        sessionStarted = true
        telemetry.recordSessionStart()
        events.logFirstOpen()
        scope.launch { materials.sweepRecordingScratch() }
        // Debug builds only, and only when switched on in the funnel screen (Flutter's
        // `_seedDemoData`). The lists are Flows, so open screens pick the rows up.
        if (BuildConfig.DEBUG && preferences.debugSeedEnabled) {
            scope.launch { repository.await()?.let { DemoSeed(it).seedIfEmpty() } }
        }
        ReviewSessions(flutterPreferences).recordSessionStart()
        // Flutter's ProService.init: honour a purchase or restore from an earlier session.
        scope.launch { purchases.reconcile(force = true) }

        val strings = strings()
        Reminders.ensureChannels(app, strings)
        reminders.cancelFlutterAlarms()
        val reminder = preferences.reminder
        // Flutter only schedules here; cancelling too clears an alarm left from a state
        // that changed outside the app (a restored backup, a Flutter build in between).
        if (reminder.enabled) reminders.scheduleDaily(reminder.hour, reminder.minute) else reminders.cancelDaily()
        if (preferences.hasStarted &&
            preferences.lastSeenReleaseId != CURRENT_RELEASE_ID &&
            preferences.releaseAnnouncementScheduledId != CURRENT_RELEASE_ID &&
            reminder.enabled // only people who already allowed notifications
        ) {
            reminders.scheduleUpdateAnnouncement(LocalDateTime.now().plusHours(6))
            preferences.releaseAnnouncementScheduledId = CURRENT_RELEASE_ID
        }

        usageAnalytics?.let { usage ->
            scope.launch {
                while (true) {
                    delay(UsageAnalytics.FLUSH_INTERVAL_MILLIS)
                    usage.flush()
                }
            }
        }
    }

    fun flushAnalytics() {
        usageAnalytics?.let { scope.launch { it.flush() } }
    }
}

/** Settings the whole UI reacts to, written through to Flutter's keys. */
class SettingsState(private val preferences: AppPreferences) {
    var appearance by mutableStateOf(preferences.appearance)
        private set
    var language by mutableStateOf(preferences.language)
        private set
    var appLockEnabled by mutableStateOf(preferences.appLockEnabled)
        private set

    fun updateAppearance(value: AppAppearance) { preferences.appearance = value; appearance = value }

    /** The caller recreates the activity so every resource and format follows. */
    fun updateLanguage(value: AppLanguage) { preferences.language = value; language = value }

    fun updateAppLock(enabled: Boolean) { preferences.appLockEnabled = enabled; appLockEnabled = enabled }

    /** Reads everything again, after a wipe cleared the stored values. */
    fun reload() {
        appearance = preferences.appearance
        language = preferences.language
        appLockEnabled = preferences.appLockEnabled
    }
}
