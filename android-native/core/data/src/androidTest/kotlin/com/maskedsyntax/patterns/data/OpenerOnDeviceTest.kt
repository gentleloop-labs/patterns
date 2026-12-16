package com.maskedsyntax.patterns.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest

/** Runs the opener on a real Android SQLite, against the Flutter fixture files. */
@RunWith(AndroidJUnit4::class)
class OpenerOnDeviceTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val opener = PatternsDatabaseOpener(context)

    @Test fun opensEveryFlutterVersionAndKeepsRows() {
        for (name in listOf("v1", "v4", "v9", "v10")) {
            val file = fixtureCopy(name)
            val result = opener.open(file)
            assertTrue("$name: $result", result is DatabaseOpenResult.Ready)
            val ready = result as DatabaseOpenResult.Ready
            val expected = JSONObject(context.assets.open("$name.expected.json").bufferedReader().readText())
            assertEquals(expected.getJSONArray("journal").length().toLong(), ready.database.journalQueries.count().executeAsOne())
            assertEquals(expected.getJSONArray("ocd").length().toLong(), ready.database.ocdQueries.count().executeAsOne())
            assertEquals(expected.getJSONArray("exposure_materials").length().toLong(), ready.database.exposureMaterialsQueries.count().executeAsOne())
            assertEquals(expected.getJSONArray("ybocs_assessments").length().toLong(), ready.database.ybocsAssessmentsQueries.count().executeAsOne())
            ready.driver.close()
            assertEquals("$name user_version", 10, versionOf(file))
            assertEquals("$name journal mode", "delete", journalMode(file))
        }
    }

    @Test fun newerFileIsRefusedAndLeftUntouched() {
        val file = fixtureCopy("v10")
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS)
            .use { it.version = 11 }
        val before = sha256(file)
        val result = opener.open(file)
        assertEquals(DatabaseOpenResult.NewerThanSupported(11), result)
        assertArrayEquals(before, sha256(file))
    }

    @Test fun unreadableFileIsNeverDeleted() {
        val file = File(context.filesDir, "corrupt-${System.nanoTime()}.db")
        file.writeBytes("SQLite format 3\u0000".toByteArray() + ByteArray(4096) { 0x5A })
        val before = sha256(file)
        val result = opener.open(file)
        if (result is DatabaseOpenResult.Ready) {
            runCatching { result.database.journalQueries.count().executeAsOne() }
            result.driver.close()
        }
        assertTrue("file must still exist", file.exists())
        assertArrayEquals(before, sha256(file))
    }

    @Test fun freshInstallCreatesVersion10() {
        val file = File(context.filesDir, "fresh-${System.nanoTime()}.db")
        val result = opener.open(file) as DatabaseOpenResult.Ready
        assertEquals(0L, result.database.journalQueries.count().executeAsOne())
        result.driver.close()
        assertEquals(10, versionOf(file))
    }

    private fun fixtureCopy(name: String): File {
        val out = File(context.filesDir, "$name-${System.nanoTime()}.db")
        context.assets.open("$name.db").use { input -> out.outputStream().use { input.copyTo(it) } }
        return out
    }

    private fun versionOf(file: File): Int =
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { it.version }

    private fun journalMode(file: File): String =
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("PRAGMA journal_mode", null).use { it.moveToFirst(); it.getString(0) }
        }

    private fun sha256(file: File): ByteArray = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
}
