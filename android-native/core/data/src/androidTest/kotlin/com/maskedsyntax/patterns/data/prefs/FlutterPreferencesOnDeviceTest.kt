package com.maskedsyntax.patterns.data.prefs

import android.content.Context
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.ObjectOutputStream

/** The real Android SharedPreferences, loaded from a file Flutter wrote. */
@RunWith(AndroidJUnit4::class)
class FlutterPreferencesOnDeviceTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun fromFlutterFixture(): Pair<String, FlutterPreferences> {
        val name = "FlutterFixture${System.nanoTime()}"
        val dir = File(context.applicationInfo.dataDir, "shared_prefs").apply { mkdirs() }
        context.assets.open("flutter-prefs/flutter-1.10.4-android17.xml").use { input ->
            File(dir, "$name.xml").outputStream().use { input.copyTo(it) }
        }
        return name to FlutterPreferences.open(context, name)
    }

    @Test fun readsTheFlutterFile() {
        val (_, prefs) = fromFlutterFixture()
        assertEquals(true, prefs.getBoolean("hasStarted"))
        assertEquals(1796408941170L, prefs.getLong("rating_first_seen_ts"))
        assertEquals("system", prefs.getString("appLanguage"))
        assertEquals(listOf("1"), prefs.getStringList("tel_returned_days"))
        assertEquals(7, prefs.getStringList("tel_log")?.size)
        assertNull("wrong type reads as null", prefs.getLong("appLanguage"))
        assertEquals(26, prefs.all().size)
    }

    @Test fun writesInFlutterFormat() {
        val (name, prefs) = fromFlutterFixture()
        prefs.edit {
            putBoolean("appLockEnabled", true)
            putLong("reminderHour", 21)
            putString("appLanguage", "de")
            putStringList("rating_request_attempt_timestamps", listOf("1700000000000", "a \"b\""))
            putDouble("someDouble", 0.25)
        }
        val raw = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        assertEquals(true, raw.getBoolean("flutter.appLockEnabled", false))
        assertEquals(21L, raw.getLong("flutter.reminderHour", 0))
        assertEquals("de", raw.getString("flutter.appLanguage", null))
        assertEquals(
            "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGxpc3Qu![\"1700000000000\",\"a \\\"b\\\"\"]",
            raw.getString("flutter.rating_request_attempt_timestamps", null),
        )
        assertEquals("VGhpcyBpcyB0aGUgcHJlZml4IGZvciBEb3VibGUu0.25", raw.getString("flutter.someDouble", null))
    }

    @Test fun readsOldSerializedListsWrittenWithAndroidBase64() {
        val name = "OldLists${System.nanoTime()}"
        val bytes = ByteArrayOutputStream().also { out ->
            ObjectOutputStream(out).use { it.writeObject(arrayListOf("2026-01-01", "2026-01-02")) }
        }.toByteArray()
        context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            .putString("flutter.days", FlutterPreferenceCodec.LIST_PREFIX + Base64.encodeToString(bytes, 0))
            .commit()
        assertEquals(listOf("2026-01-01", "2026-01-02"), FlutterPreferences.open(context, name).getStringList("days"))
    }
}
