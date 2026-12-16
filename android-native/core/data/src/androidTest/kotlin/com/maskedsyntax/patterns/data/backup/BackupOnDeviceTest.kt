package com.maskedsyntax.patterns.data.backup

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.maskedsyntax.patterns.data.DatabaseOpenResult
import com.maskedsyntax.patterns.data.PatternsDatabaseOpener
import com.maskedsyntax.patterns.data.files.MaterialFileStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Backups with Android's own SQLite and zip code, on a real file in a scratch folder. */
@RunWith(AndroidJUnit4::class)
class BackupOnDeviceTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val root = File(context.cacheDir, "backup-test-${System.nanoTime()}").apply { mkdirs() }

    private fun asset(name: String): File = File(root, name).also { f ->
        context.assets.open(name).use { i -> f.outputStream().use { i.copyTo(it) } }
    }

    private fun open(): Pair<BackupCodec, MaterialFileStore> {
        val ready = PatternsDatabaseOpener(context).open(File(root, "patterns-${System.nanoTime()}.db")) as DatabaseOpenResult.Ready
        val store = MaterialFileStore(File(root, "support-${System.nanoTime()}"), root)
        return BackupCodec(ready.database, ready.driver, store) to store
    }

    @Test fun flutterBundleRestoresAndReExportsByteForByte() {
        val (codec, store) = open()
        codec.importBundle(asset("v10-backup.zip"))
        assertEquals(asset("v10.expected.json").readText(), codec.exportJson())
        assertEquals(listOf("m_1772352904120045.m4a", "m_1772352904999999.jpg"), store.dir().list()!!.sorted())

        val out = File(root, "native.zip").apply { outputStream().use(codec::exportBundle) }
        val (target, targetStore) = open()
        target.importBundle(out)
        assertEquals(codec.exportJson(), target.exportJson())
        assertEquals(2, targetStore.dir().list()!!.size)
    }

    @Test fun escapingMaterialNamesAreRefused() {
        val (codec, store) = open()
        val bad = File(root, "bad.zip").apply {
            ZipOutputStream(outputStream()).use { z ->
                z.putNextEntry(ZipEntry("data.json")); z.write(asset("v10-backup.json").readBytes()); z.closeEntry()
                z.putNextEntry(ZipEntry("materials/../escaped.txt")); z.write(byteArrayOf(1)); z.closeEntry()
            }
        }
        val message = try { codec.importBundle(bad); "ok" } catch (e: BackupFormatException) { e.message }
        // Android 14+ refuses ".." entries while opening the zip, before Flutter's own check runs.
        assertTrue(message, message == "Invalid material file name in backup" || message == "Backup is not a valid archive")
        assertTrue(store.dir().list()!!.isEmpty())
        assertFalse(File(store.dir().parentFile, "escaped.txt").exists())
    }
}
