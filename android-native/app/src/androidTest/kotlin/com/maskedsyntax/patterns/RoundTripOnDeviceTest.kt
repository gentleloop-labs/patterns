package com.maskedsyntax.patterns

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.maskedsyntax.patterns.data.DatabaseOpenResult
import com.maskedsyntax.patterns.data.PatternsDatabaseOpener
import com.maskedsyntax.patterns.data.PatternsRepository
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.codec.DeltaOp
import com.maskedsyntax.patterns.data.codec.JournalContent
import com.maskedsyntax.patterns.data.prefs.AppAppearance
import com.maskedsyntax.patterns.data.prefs.AppLanguage
import com.maskedsyntax.patterns.data.prefs.AppPreferences
import com.maskedsyntax.patterns.data.prefs.FlutterPreferences
import com.maskedsyntax.patterns.data.prefs.ReminderSettings
import com.maskedsyntax.patterns.data.records.JournalEntry
import com.maskedsyntax.patterns.data.records.OcdEntry
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.dayKey
import com.maskedsyntax.patterns.data.records.stored
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Device round trip, run by hand over a real Flutter install (see android-migration.md):
 * native edits the app's own database and settings in place, then a Flutter build is
 * installed back on top and must show the edits. Skipped unless `-e roundTrip true`, because
 * it changes the installed app's data.
 */
@RunWith(AndroidJUnit4::class)
class RoundTripOnDeviceTest {

    @Test fun nativeEditsFlutterDataInPlace() {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("roundTrip") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val ready = PatternsDatabaseOpener(context).open() as DatabaseOpenResult.Ready
        val repo = PatternsRepository(ready.database)
        val today = JournalEntry.dayKey(LocalDate.now())
        repo.saveJournalEntry(
            today,
            JournalContent.Delta(listOf(
                DeltaOp("Edited on "),
                DeltaOp("native Android", JsonObject(mapOf("bold" to JsonPrimitive(true)))),
                DeltaOp(" ✓\n"),
            )).stored,
        )
        repo.insertOcdEntry(OcdEntry(type = OcdType.Compulsion.stored, datetime = DartTimestamp.now(), content = "Logged by native Android", distressLevel = 4, response = "Waited it out", createdAt = DartTimestamp.now()))
        ready.driver.close()

        val prefs = AppPreferences(FlutterPreferences.open(context))
        prefs.language = AppLanguage.German
        prefs.appearance = AppAppearance.Light
        prefs.calmInsightsEnabled = false
        prefs.reminder = ReminderSettings(enabled = true, hour = 7, minute = 45)
        // apply() is asynchronous; make sure it reached disk before Flutter is installed.
        context.getSharedPreferences("FlutterSharedPreferences", 0).edit().commit()
        Log.i("RoundTrip", "native wrote journal $today, one OCD entry, German, light, reminder 07:45")
    }
}
