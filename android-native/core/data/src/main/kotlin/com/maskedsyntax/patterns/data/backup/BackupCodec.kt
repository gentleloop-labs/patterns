package com.maskedsyntax.patterns.data.backup

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.maskedsyntax.patterns.data.codec.DartJson
import com.maskedsyntax.patterns.data.db.PatternsDatabase
import com.maskedsyntax.patterns.data.files.MaterialFileStore
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** Row counts in a backup, shown before restoring. Mirrors Flutter's `BackupSummary`. */
data class BackupSummary(val counts: Map<String, Int>) {
    fun count(table: String) = counts[table] ?: 0
    val totalRows: Int get() = counts.values.sum()
}

/**
 * Full-data export and restore, compatible both ways with the Flutter app and the iOS app
 * (`DbHelper.exportAll` / `importAll` / `exportBundle` / `importBundle`, `BackupCodec.swift`).
 *
 * - `data.json`: `{"schema_version":10,"<table>":[rows],...}`, rows being the raw columns.
 * - Bundle: a zip with `data.json` plus `materials/<name>` for every referenced material file.
 */
class BackupCodec(
    private val db: PatternsDatabase,
    private val driver: SqlDriver,
    private val materials: MaterialFileStore,
) {

    // JSON --------------------------------------------------------------------------------

    /** `exportAll`: every table as `SELECT *` (table order), serialised like Dart's `jsonEncode`. */
    fun exportJson(): String {
        val root = LinkedHashMap<String, JsonElement>()
        root["schema_version"] = JsonPrimitive(PatternsTables.BACKUP_SCHEMA_VERSION)
        for (table in PatternsTables.DATA) root[table] = JsonArray(rows(table))
        return DartJson.encode(JsonObject(root))
    }

    private fun columns(table: String): List<String> =
        driver.executeQuery(null, "PRAGMA table_info(\"$table\")", { c ->
            QueryResult.Value(buildList { while (c.next().value) add(c.getString(1)!!) })
        }, 0).value

    private fun rows(table: String): List<JsonObject> {
        val cols = columns(table)
        // typeof() tells each value's storage class, which the cursor API does not.
        val select = cols.joinToString(", ") { "typeof(\"$it\"), \"$it\"" }
        return driver.executeQuery(null, "SELECT $select FROM \"$table\"", { c ->
            QueryResult.Value(buildList {
                while (c.next().value) {
                    val row = LinkedHashMap<String, JsonElement>()
                    cols.forEachIndexed { i, col ->
                        val v = 2 * i + 1
                        row[col] = when (c.getString(2 * i)) {
                            "integer" -> JsonPrimitive(c.getLong(v)!!)
                            "real" -> JsonPrimitive(c.getDouble(v)!!)
                            "text" -> JsonPrimitive(c.getString(v)!!)
                            // Dart's jsonEncode writes a Uint8List as a list of byte values.
                            "blob" -> JsonArray(c.getBytes(v)!!.map { JsonPrimitive(it.toInt() and 0xFF) })
                            else -> JsonNull
                        }
                    }
                    add(JsonObject(row))
                }
            })
        }, 0).value
    }

    fun preview(json: String): BackupSummary {
        val data = BackupValidator.decodeRoot(json)
        BackupValidator.validate(data)
        return BackupSummary(PatternsTables.DATA.associateWith { BackupValidator.list(data, it).size })
    }

    /** `importAll`: replaces all rows in one transaction. Nothing changes if anything fails. */
    fun importJson(json: String) {
        val data = BackupValidator.decodeRoot(json)
        BackupValidator.validate(data)
        db.transaction {
            val known = PatternsTables.DATA.associateWith { columns(it).toSet() }
            for (table in PatternsTables.DATA) driver.execute(null, "DELETE FROM \"$table\"", 0)
            for (table in PatternsTables.DATA) {
                for (item in BackupValidator.list(data, table)) insert(table, item, known.getValue(table))
            }
        }
        // Raw statements don't notify SQLDelight queries; tell open lists every table changed.
        driver.notifyListeners(*PatternsTables.DATA.toTypedArray())
    }

    private fun insert(table: String, item: JsonElement, known: Set<String>) {
        val row = item as? JsonObject ?: fail("Invalid $table row")
        if (row.isEmpty()) {
            driver.execute(null, "INSERT INTO \"$table\" DEFAULT VALUES", 0)
            return
        }
        // sqflite fails on an unknown column too; checking first keeps backup text out of the SQL.
        for (col in row.keys) if (col !in known) fail("Unknown column $col in $table")
        val cols = row.keys.toList()
        val sql = "INSERT INTO \"$table\" (${cols.joinToString { "\"$it\"" }}) VALUES (${cols.joinToString { "?" }})"
        driver.execute(null, sql, cols.size) {
            cols.forEachIndexed { i, col ->
                val v = row.getValue(col)
                when {
                    v == JsonNull -> bindString(i, null)
                    v is JsonPrimitive && v.isString -> bindString(i, v.content)
                    v is JsonPrimitive && v.content == "true" -> bindLong(i, 1)
                    v is JsonPrimitive && v.content == "false" -> bindLong(i, 0)
                    v is JsonPrimitive -> v.dartInt?.let { bindLong(i, it) } ?: bindDouble(i, v.content.toDouble())
                    else -> fail("Unsupported value for $col in $table")
                }
            }
        }
    }

    // Bundle (zip) ------------------------------------------------------------------------

    /** `exportBundle`: data.json plus only the material files the rows still reference. */
    fun exportBundle(out: OutputStream) {
        val json = exportJson().toByteArray(Charsets.UTF_8)
        val referenced = driver.executeQuery(null, "SELECT file_name FROM exposure_materials WHERE file_name IS NOT NULL", { c ->
            QueryResult.Value(buildList { while (c.next().value) add(c.getString(0)!!) })
        }, 0).value
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("data.json")); zip.write(json); zip.closeEntry()
            for (file in materials.filesNamed(referenced)) {
                zip.putNextEntry(ZipEntry("materials/${file.name}"))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    internal class Extracted(val json: String, val materials: Map<String, ByteArray>)

    /**
     * Reads and checks a bundle against [BackupLimits], as Flutter's `_readBundle` does.
     * Rejects the whole archive if a `materials/` entry is not a plain file name. Counts the
     * bytes actually inflated, so a zip that lies about its sizes cannot get past the limit.
     */
    internal fun extract(zipFile: File, includeMaterials: Boolean): Extracted {
        BackupLimits.checkFileLength(zipFile.length())
        val zip = try {
            ZipFile(zipFile)
        } catch (e: ZipException) {
            // Android 14+ also refuses entry names with "..", before we can give Flutter's message.
            fail("Backup is not a valid archive")
        } catch (e: java.io.IOException) {
            fail("Backup is not a valid archive")
        }
        zip.use {
            val entries = try { zip.entries().toList() } catch (e: Exception) { fail("Backup is not a valid archive") }
            if (entries.size > BackupLimits.MAX_ENTRIES) fail("Backup has too many entries")
            var declared = 0L
            for (e in entries) {
                declared += maxOf(e.size, 0)
                if (!e.isDirectory && e.name.startsWith("materials/")) {
                    val base = e.name.removePrefix("materials/")
                    if (base.isNotEmpty() && !MaterialFileStore.isSafeFileName(base)) fail("Invalid material file name in backup")
                }
            }
            BackupLimits.checkExpandedLength(declared)

            val dataEntry = entries.firstOrNull { it.name == "data.json" } ?: fail("Backup is missing data.json")
            BackupLimits.checkJsonLength(maxOf(dataEntry.size, 0))
            var total = 0L
            fun read(entry: ZipEntry, limit: Long, overLimit: String): ByteArray {
                val out = ByteArrayOutputStream()
                val buf = ByteArray(64 * 1024)
                zip.getInputStream(entry).use { input: InputStream ->
                    while (true) {
                        val n = try { input.read(buf) } catch (e: ZipException) { fail("Backup is not a valid archive") }
                        if (n < 0) break
                        total += n
                        if (out.size() + n > limit) fail(overLimit)
                        BackupLimits.checkExpandedLength(total)
                        out.write(buf, 0, n)
                    }
                }
                return out.toByteArray()
            }
            val jsonBytes = read(dataEntry, BackupLimits.MAX_JSON_BYTES, "Backup data is too large")
            val json = Charsets.UTF_8.newDecoder().runCatching { decode(java.nio.ByteBuffer.wrap(jsonBytes)).toString() }
                .getOrElse { fail("Backup data.json is not UTF-8") }

            val media = LinkedHashMap<String, ByteArray>()
            if (includeMaterials) {
                val data = BackupValidator.decodeRoot(json)
                BackupValidator.validate(data)
                val referenced = BackupValidator.list(data, "exposure_materials")
                    .mapNotNull { (it as? JsonObject)?.get("file_name")?.dartString }.toSet()
                for (e in entries) {
                    if (e.isDirectory || !e.name.startsWith("materials/")) continue
                    val base = e.name.removePrefix("materials/")
                    if (base !in referenced) continue
                    media[base] = read(e, BackupLimits.MAX_EXPANDED_BYTES, "Backup is too large")
                }
            }
            return Extracted(json, media)
        }
    }

    fun previewBundle(zipFile: File): BackupSummary = preview(extract(zipFile, includeMaterials = false).json)

    /**
     * `importBundle`: everything is validated first, the media is staged, the rows are replaced
     * in one transaction, and only then does the staged media replace the materials folder. A
     * failure at any step leaves the existing data as it was.
     */
    fun importBundle(zipFile: File) {
        val bundle = extract(zipFile, includeMaterials = true)
        restore(bundle.json, bundle.materials)
    }

    /** `restoreJsonBackup`: replaces every record, so the current media is removed too. */
    fun restoreJson(json: String) {
        BackupLimits.checkJsonLength(json.toByteArray(Charsets.UTF_8).size.toLong())
        restore(json, emptyMap())
    }

    private fun restore(json: String, media: Map<String, ByteArray>) {
        BackupValidator.validate(BackupValidator.decodeRoot(json))
        val staging = materials.beginStaging()
        try {
            for ((name, bytes) in media) materials.stageBytes(staging, name, bytes)
            importJson(json)
        } catch (e: Throwable) {
            materials.discardStaging(staging)
            throw e
        }
        materials.commitStaging(staging)
    }
}
