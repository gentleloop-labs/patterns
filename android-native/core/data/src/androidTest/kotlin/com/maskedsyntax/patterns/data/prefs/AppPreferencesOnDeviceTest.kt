package com.maskedsyntax.patterns.data.prefs

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AppPreferencesOnDeviceTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun named(name: String) = name + System.nanoTime()
    private fun prefsFile(name: String) = File(context.applicationInfo.dataDir, "shared_prefs/$name.xml")

    private fun fromFlutterFixture(): Pair<String, AppPreferences> {
        val name = named("FlutterApp")
        prefsFile(name).apply { parentFile!!.mkdirs() }.outputStream().use { out ->
            context.assets.open("flutter-prefs/flutter-1.10.4-android17.xml").use { it.copyTo(out) }
        }
        return name to AppPreferences(FlutterPreferences.open(context, name))
    }

    private fun empty(): AppPreferences = AppPreferences(FlutterPreferences.open(context, named("Empty")))

    @Test fun readsWhatFlutterStored() {
        val (_, prefs) = fromFlutterFixture()
        assertTrue(prefs.hasStarted)
        assertTrue(prefs.calmInsightsEnabled)
        assertEquals(AppLanguage.System, prefs.language)
        assertEquals(AppAppearance.System, prefs.appearance)
        assertEquals(AnalyticsConsentDecision.Undecided, prefs.analyticsConsent)
        assertEquals("patterns_1_10", prefs.lastSeenReleaseId)
        assertEquals(0, prefs.meaningfulActionCount)
        assertEquals(ReminderSettings(enabled = false, hour = 20, minute = 0), prefs.reminder) // Flutter's defaults
        assertFalse(prefs.appLockEnabled)
    }

    @Test fun launchMigrationsLeaveAnUpgradedFlutterInstallAlone() {
        val (name, prefs) = fromFlutterFixture()
        val before = prefs.raw.all()
        prefs.applyLaunchMigrations()
        assertEquals(before, prefs.raw.all())
        assertEquals(before, FlutterPreferences.open(context, name).all())
    }

    @Test fun newInstallFollowsTheSystem() {
        val prefs = empty()
        prefs.applyLaunchMigrations()
        assertEquals(AppLanguage.System, prefs.language)
        assertEquals(AppAppearance.System, prefs.appearance)
        assertTrue(prefs.calmInsightsEnabled)
        assertEquals(AnalyticsConsentDecision.Undecided, prefs.analyticsConsent)
        assertEquals(0, prefs.meaningfulActionCount)
    }

    @Test fun olderInstallKeepsEnglishAndDarkAndDoesNotAskForConsentAgain() {
        val prefs = empty()
        prefs.raw.edit { putBoolean(PreferenceKey.HAS_STARTED, true); putBoolean(PreferenceKey.FIRST_ACTIVITY_DONE, true) }
        prefs.applyLaunchMigrations()
        assertEquals(AppLanguage.English, prefs.language)
        assertEquals(AppAppearance.Dark, prefs.appearance)
        assertFalse(prefs.calmInsightsEnabled)
        assertEquals(AnalyticsConsentDecision.Declined, prefs.analyticsConsent)
        assertEquals(2, prefs.meaningfulActionCount)

        val optedIn = empty()
        optedIn.raw.edit { putBoolean(PreferenceKey.USAGE_ANALYTICS_ENABLED, true) }
        optedIn.applyLaunchMigrations()
        assertEquals(AnalyticsConsentDecision.Granted, optedIn.analyticsConsent)
    }

    @Test fun writesUseFlutterTypesAndNames() {
        val name = named("Writes")
        val prefs = AppPreferences(FlutterPreferences.open(context, name))
        prefs.appLockEnabled = true
        prefs.reminder = ReminderSettings(true, 7, 45)
        prefs.language = AppLanguage.PortugueseBrazil
        prefs.selectedTab = MobileTab.Insights
        prefs.recordMeaningfulAction(MeaningfulAction.CompulsionDelay)
        prefs.recordReviewJournalSaved()
        val raw = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        assertEquals(true, raw.getBoolean("flutter.appLockEnabled", false))
        assertEquals(7L, raw.getLong("flutter.reminderHour", 0))
        assertEquals(45L, raw.getLong("flutter.reminderMinute", 0))
        assertEquals("pt-BR", raw.getString("flutter.appLanguage", null))
        assertEquals("insights", raw.getString("flutter.mobileSelectedTab", null))
        assertEquals(1L, raw.getLong("flutter.meaningfulActionCount", 0))
        assertEquals("compulsionDelay", raw.getString("flutter.lastMeaningfulAction", null))
        assertEquals(1L, raw.getLong("flutter.rating_journal_count", 0))
        assertEquals(1L, raw.getLong("flutter.rating_meaningful_action_count", 0))
    }

    @Test fun unknownOrWronglyTypedValuesFallBackToDefaults() {
        val prefs = empty()
        prefs.raw.edit {
            putString(PreferenceKey.APP_LANGUAGE, "klingon")
            putString(PreferenceKey.REMINDER_HOUR, "nine")
            putString(PreferenceKey.MOBILE_SELECTED_TAB, "settings")
        }
        assertEquals(AppLanguage.English, prefs.language)
        assertEquals(20, prefs.reminder.hour)
        assertNull(prefs.selectedTab)
    }
}
