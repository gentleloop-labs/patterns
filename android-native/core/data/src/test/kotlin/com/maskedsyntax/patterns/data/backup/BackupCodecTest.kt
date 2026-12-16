package com.maskedsyntax.patterns.data.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.maskedsyntax.patterns.data.PatternsRepository
import com.maskedsyntax.patterns.data.codec.DartJson
import com.maskedsyntax.patterns.data.db.PatternsDatabase
import com.maskedsyntax.patterns.data.files.MaterialFileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Backups against the files Flutter produced (apple/Fixtures/flutter), same checks as the Swift tests. */
class BackupCodecTest {

    @get:Rule val temp = TemporaryFolder()
    private val fixtures = File(System.getProperty("fixturesDir"))
    private val drivers = mutableListOf<JdbcSqliteDriver>()
    @After fun close() = drivers.forEach { it.close() }

    private class App(val db: PatternsDatabase, val codec: BackupCodec, val store: MaterialFileStore, val support: File)

    private fun app(): App {
        val support = temp.newFolder()
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), PatternsDatabase.Schema).also(drivers::add)
        val db = PatternsDatabase(driver)
        val store = MaterialFileStore(support, temp.newFolder())
        return App(db, BackupCodec(db, driver, store), store, support)
    }

    private fun text(name: String) = File(fixtures, name).readText()
    private fun result(body: () -> Unit): String = try {
        body(); "ok"
    } catch (e: BackupFormatException) {
        "format:${e.message}"
    }

    private fun JsonObject.with(key: String, value: JsonElement?): JsonObject =
        JsonObject(LinkedHashMap(this).apply { if (value == null) remove(key) else put(key, value) })

    @Test fun validationMatchesFlutterCaseForCase() {
        val fixture = DartJson.parse(text("validation-cases.json")).jsonObject
        val base = fixture.getValue("base").jsonObject
        val cases = fixture.getValue("cases").jsonArray.map { it.jsonObject }
        assertEquals(1435, cases.size)
        val codec = app().codec
        val mismatches = mutableListOf<String>()
        for (c in cases) {
            val remove = c["remove"]?.jsonPrimitive?.boolean == true
            val value = c["value"] ?: JsonNull
            val backup: JsonElement = when {
                "root" in c -> c.getValue("root")
                "top" in c -> base.with(c.getValue("top").jsonPrimitive.content, if (remove) null else value)
                else -> {
                    val table = c.getValue("table").jsonPrimitive.content
                    val column = c.getValue("column").jsonPrimitive.content
                    val rows = base.getValue(table).jsonArray.toMutableList()
                    rows[0] = rows[0].jsonObject.with(column, if (remove) null else value)
                    base.with(table, JsonArray(rows))
                }
            }
            val expected = c.getValue("result").jsonPrimitive.content
            val actual = result { codec.preview(DartJson.encode(backup)) }
            if (actual != expected) mismatches += "${c.getValue("name").jsonPrimitive.content}: Flutter $expected, native $actual"
        }
        assertTrue(mismatches.take(20).joinToString("\n"), mismatches.isEmpty())
    }

    @Test fun flutterJsonRestoresAndReExportsByteForByte() {
        val a = app()
        val json = text("v10-backup.json")
        val summary = a.codec.preview(json)
        assertEquals(4, summary.count("journal"))
        assertEquals(4, summary.count("exposure_materials"))
        a.codec.importJson(json)
        assertEquals(text("v10.expected.json"), a.codec.exportJson())
        a.codec.importJson(json) // restoring twice replaces, not duplicates
        assertEquals(text("v10.expected.json"), a.codec.exportJson())
    }

    @Test fun flutterBundleRestoresRowsAndMaterialFiles() {
        val a = app()
        val zip = File(fixtures, "v10-backup.zip")
        assertEquals(4, a.codec.previewBundle(zip).count("journal"))
        a.codec.importBundle(zip)
        assertEquals(text("v10.expected.json"), a.codec.exportJson())
        assertEquals(listOf("m_1772352904120045.m4a", "m_1772352904999999.jpg"), a.store.dir().list()!!.sorted())
        assertArrayEquals(ByteArray(4096) { ((it * 31) % 256).toByte() }, a.store.resolve("m_1772352904120045.m4a").readBytes())
        assertFalse(File(a.support, MaterialFileStore.STAGING_FOLDER).exists())
        assertFalse(File(a.support, MaterialFileStore.PREVIOUS_FOLDER).exists())
    }

    @Test fun nativeBundleRestoresIntoACleanInstall() {
        val source = app().apply { codec.importBundle(File(fixtures, "v10-backup.zip")) }
        source.store.writeBytes("unreferenced.jpg", byteArrayOf(1)) // never exported
        val zip = temp.newFile("native.zip").apply { outputStream().use(source.codec::exportBundle) }
        val target = app().apply { codec.importBundle(zip) }
        assertEquals(source.codec.exportJson(), target.codec.exportJson())
        assertEquals(listOf("m_1772352904120045.m4a", "m_1772352904999999.jpg"), target.store.dir().list()!!.sorted())
    }

    @Test fun restoreReplacesOldMediaAndJsonOnlyRestoreRemovesIt() {
        val a = app()
        a.store.writeBytes("old.m4a", byteArrayOf(9))
        a.codec.importBundle(File(fixtures, "v10-backup.zip"))
        assertFalse(a.store.resolve("old.m4a").exists())
        a.codec.restoreJson(text("v10-backup.json"))
        assertTrue(a.store.dir().list()!!.isEmpty())
    }

    @Test fun rejectedRestoreLeavesEverythingAsItWas() {
        val a = app()
        a.codec.importBundle(File(fixtures, "v10-backup.zip"))
        val before = a.codec.exportJson()
        val base = DartJson.parse(text("v10-backup.json")).jsonObject

        // Passes validation (ids are not checked) but fails on insert: duplicate primary key.
        val ocd = base.getValue("ocd").jsonArray
        val duplicate = DartJson.encode(base.with("ocd", JsonArray(ocd + ocd[0])))
        try { a.codec.restoreJson(duplicate); fail("expected a failure") } catch (_: Exception) {}
        assertEquals(before, a.codec.exportJson())
        assertEquals(2, a.store.dir().list()!!.size)

        val row = base.getValue("journal").jsonArray[0].jsonObject.with("extra; DROP TABLE ocd", JsonPrimitive(1))
        assertEquals("format:Unknown column extra; DROP TABLE ocd in journal",
            result { a.codec.importJson(DartJson.encode(base.with("journal", JsonArray(listOf(row))))) })
        assertEquals(before, a.codec.exportJson())
    }

    private fun zip(vararg entries: Pair<String, ByteArray>): File = temp.newFile("t${System.nanoTime()}.zip").apply {
        ZipOutputStream(outputStream()).use { z -> for ((n, b) in entries) { z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } }
    }

    @Test fun materialNamesThatEscapeTheFolderRejectTheBackup() {
        val a = app()
        val bad = zip(
            "data.json" to text("v10-backup.json").toByteArray(),
            "materials/../escaped.txt" to byteArrayOf(1),
            "materials/ok.m4a" to byteArrayOf(2),
        )
        assertEquals("format:Invalid material file name in backup", result { a.codec.importBundle(bad) })
        assertTrue(a.store.dir().list()!!.isEmpty())
        assertFalse(File(a.support, "escaped.txt").exists())
        assertEquals("format:Invalid material file name in backup",
            result { a.codec.importBundle(zip("data.json" to "{}".toByteArray(), "materials/a/b.m4a" to byteArrayOf(1))) })
    }

    @Test fun archiveProblemsUseFlutterMessages() {
        val a = app()
        assertEquals("format:Backup is missing data.json", result { a.codec.importBundle(zip("other.json" to byteArrayOf())) })
        assertEquals("format:Backup is not a valid archive", result { a.codec.importBundle(temp.newFile().apply { writeText("not a zip") }) })
        val tooMany = zip(*Array(BackupLimits.MAX_ENTRIES + 1) { "f$it" to byteArrayOf() })
        assertEquals("format:Backup has too many entries", result { a.codec.previewBundle(tooMany) })
    }

    @Test fun openListsRefreshAfterARestore() = runBlocking {
        val a = app()
        val repo = PatternsRepository(a.db, context = Dispatchers.Unconfined)
        val sizes = mutableListOf<Int>()
        val job = launch(Dispatchers.Unconfined) { repo.journalEntries().take(2).toList().forEach { sizes += it.size } }
        yield()
        a.codec.importJson(text("v10-backup.json"))
        job.join()
        assertEquals(listOf(0, 4), sizes)
        assertEquals(4, repo.journalEntries().first().size)
    }
}
