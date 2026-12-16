package com.maskedsyntax.patterns.data.backup

import com.maskedsyntax.patterns.data.codec.DartDateTime
import com.maskedsyntax.patterns.data.codec.DartJson
import com.maskedsyntax.patterns.data.files.MaterialFileStore
import com.maskedsyntax.patterns.data.records.DelayOutcome
import com.maskedsyntax.patterns.data.records.ExperimentStatus
import com.maskedsyntax.patterns.data.records.ExposureStepStatus
import com.maskedsyntax.patterns.data.records.MaterialType
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.ResponseOutcome
import com.maskedsyntax.patterns.data.records.YbocsSeverity
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** A backup the app refuses. Messages match Flutter's `FormatException`s in `db_helper.dart`. */
class BackupFormatException(message: String) : Exception(message)

/** Same bounds as Flutter's `BackupLimits`, so a huge or hostile file is refused early. */
object BackupLimits {
    const val MAX_FILE_BYTES = 300L * 1024 * 1024
    const val MAX_EXPANDED_BYTES = 500L * 1024 * 1024
    const val MAX_JSON_BYTES = 50L * 1024 * 1024
    const val MAX_ENTRIES = 5000
    const val MAX_ROWS = 200_000

    fun checkFileLength(bytes: Long) { if (bytes > MAX_FILE_BYTES) fail("Backup is too large") }
    fun checkExpandedLength(bytes: Long) { if (bytes > MAX_EXPANDED_BYTES) fail("Backup is too large") }
    fun checkJsonLength(bytes: Long) { if (bytes > MAX_JSON_BYTES) fail("Backup data is too large") }
}

internal fun fail(message: String): Nothing = throw BackupFormatException(message)

/** The 18 data tables, in Flutter's export and restore order. */
object PatternsTables {
    val DATA = listOf(
        "journal", "ocd", "delay_sessions", "erp_exercise_plans", "erp_exercise_sessions",
        "exposure_hierarchies", "exposure_steps", "response_prevention_logs", "urge_surf_sessions",
        "program_enrollments", "program_task_progress", "behavioral_experiments", "exposure_reflections",
        "action_plans", "implementation_intentions", "uncertainty_log", "exposure_materials", "ybocs_assessments",
    )
    const val BACKUP_SCHEMA_VERSION = 10L
}

/** A JSON number Dart's `jsonDecode` reads as `int` (no fraction or exponent). */
internal val JsonElement.dartInt: Long?
    get() {
        val p = this as? JsonPrimitive ?: return null
        if (p.isString || this is JsonNull) return null
        val c = p.content
        if (c == "true" || c == "false" || c.any { it == '.' || it == 'e' || it == 'E' }) return null
        return c.toLongOrNull()
    }

internal val JsonElement.dartString: String?
    get() = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

/**
 * Port of `DbHelper._validateBackup`: accepts and rejects exactly what Flutter does, with the
 * same messages, so a restore behaves the same on every platform.
 */
object BackupValidator {

    fun decodeRoot(text: String): JsonObject {
        val value = try { DartJson.parse(text) } catch (e: Exception) { fail("Backup is not valid JSON") }
        return value as? JsonObject ?: fail("Backup root must be an object")
    }

    fun list(data: JsonObject, key: String): List<JsonElement> = when (val v = data[key]) {
        null, JsonNull -> emptyList()
        is JsonArray -> v
        else -> fail("Expected $key to be a list")
    }

    fun validate(data: JsonObject) {
        val rows = data.values.sumOf { (it as? JsonArray)?.size ?: 0 }
        if (rows > BackupLimits.MAX_ROWS) fail("Backup has too many records")
        val version = data["schema_version"]
        if (version != null && version != JsonNull) {
            // Older backups restore; only newer ones (or a non-int) are refused.
            val v = version.dartInt
            if (v == null || v > PatternsTables.BACKUP_SCHEMA_VERSION) fail("Unsupported backup version")
        }
        // Dart reads every list first, then validates items table by table.
        val lists = PatternsTables.DATA.map { it to list(data, it) }
        for ((table, items) in lists) {
            val rule = RULES.getValue(table)
            for (raw in items) rule(Item(raw))
        }
    }

    private class Item(val raw: JsonElement) {
        val obj = raw as? JsonObject
        operator fun get(key: String): JsonElement? = obj?.get(key)?.takeIf { it != JsonNull }
        fun string(key: String): String = this[key]?.dartString ?: fail("Expected $key to be a string")
        fun int(key: String): Long = this[key]?.dartInt ?: fail("Expected $key to be an integer")
        fun optString(key: String, message: String) { if (this[key] != null && this[key]?.dartString == null) fail(message) }
        fun optInt(key: String, message: String) { if (this[key] != null && this[key]?.dartInt == null) fail(message) }
        /** Dart's `DateTime.parse(item[key] as String)`. */
        fun date(key: String) { if (DartDateTime.parse(this[key]!!.dartString!!) == null) fail("Invalid date format") }
        fun requireObject(message: String) { if (obj == null) fail(message) }
    }

    private fun range(v: Long, min: Long, max: Long, message: String) { if (v < min || v > max) fail(message) }
    private fun index(v: Long, count: Int, message: String) { if (v < 0 || v >= count) fail(message) }
    private fun flag(v: Long, message: String) { if (v != 0L && v != 1L) fail(message) }

    private val RULES: Map<String, (Item) -> Unit> = mapOf(
        "journal" to { i ->
            i.requireObject("Invalid journal entry")
            i.string("date"); i.string("content"); i.string("created_at"); i.string("updated_at")
            i.date("created_at"); i.date("updated_at")
        },
        "ocd" to { i ->
            i.requireObject("Invalid OCD entry")
            i.int("type"); i.string("datetime"); i.string("content"); i.int("distress_level")
            i.string("response"); i.string("created_at")
            i.optString("action_taken", "Invalid action taken")
            index(i.int("type"), OcdType.entries.size, "Invalid OCD entry type")
            range(i.int("distress_level"), 0, 10, "Invalid distress level")
            i.date("datetime"); i.date("created_at")
        },
        "delay_sessions" to { i ->
            i.requireObject("Invalid delay session")
            i.string("compulsion"); i.int("planned_seconds"); i.int("actual_seconds"); i.int("completed")
            i.int("urge_before"); i.int("urge_after"); i.int("outcome"); i.string("created_at")
            i.optString("note", "Invalid delay session note")
            val b = i.int("urge_before"); val a = i.int("urge_after")
            if (b < 0 || b > 10 || a < 0 || a > 10) fail("Invalid urge level")
            index(i.int("outcome"), DelayOutcome.entries.size, "Invalid delay outcome")
            i.date("created_at")
        },
        "erp_exercise_plans" to { i ->
            i.requireObject("Invalid ERP exercise plan")
            i.string("exercise_id"); i.string("exercise_title"); i.string("trigger_or_exposure")
            i.string("fear_prediction"); i.string("prevention_commitment"); i.int("default_seconds")
            i.int("archived"); i.string("created_at"); i.string("updated_at")
            flag(i.int("archived"), "Invalid ERP exercise plan archive state")
            i.date("created_at"); i.date("updated_at")
        },
        "erp_exercise_sessions" to { i ->
            i.requireObject("Invalid ERP exercise session")
            i.optInt("plan_id", "Invalid ERP exercise plan id")
            i.string("exercise_id"); i.string("exercise_title"); i.string("trigger_or_exposure")
            i.string("fear_prediction"); i.string("prevention_commitment"); i.int("planned_seconds")
            i.int("actual_seconds"); i.int("completed"); i.int("anxiety_before"); i.int("anxiety_after")
            i.int("outcome"); i.string("what_happened"); i.string("learning"); i.string("created_at")
            i.optString("note", "Invalid ERP exercise session note")
            val b = i.int("anxiety_before"); val a = i.int("anxiety_after")
            if (b < 0 || b > 10 || a < 0 || a > 10) fail("Invalid anxiety level")
            index(i.int("outcome"), DelayOutcome.entries.size, "Invalid ERP exercise outcome")
            i.date("created_at")
        },
        "exposure_hierarchies" to { i ->
            i.requireObject("Invalid exposure hierarchy")
            i.string("title"); i.string("theme"); i.int("archived"); i.string("created_at"); i.string("updated_at")
            flag(i.int("archived"), "Invalid exposure hierarchy archive state")
            i.date("created_at"); i.date("updated_at")
        },
        "exposure_steps" to { i ->
            i.requireObject("Invalid exposure step")
            i.optInt("hierarchy_id", "Invalid exposure step hierarchy id")
            i.int("order_index"); i.string("description"); i.int("difficulty"); i.int("anxiety_rating"); i.int("status")
            i.optString("completed_at", "Invalid exposure step completed_at")
            val d = i.int("difficulty"); val a = i.int("anxiety_rating")
            if (d < 0 || d > 10 || a < 0 || a > 10) fail("Invalid exposure step rating")
            index(i.int("status"), ExposureStepStatus.entries.size, "Invalid exposure step status")
            if (i["completed_at"] != null) i.date("completed_at")
        },
        "response_prevention_logs" to { i ->
            i.requireObject("Invalid response prevention log")
            i.string("datetime"); i.string("situation"); i.int("outcome"); i.int("anxiety_level"); i.string("created_at")
            i.optString("note", "Invalid response prevention note")
            i.optInt("linked_step_id", "Invalid response prevention step id")
            index(i.int("outcome"), ResponseOutcome.entries.size, "Invalid response prevention outcome")
            range(i.int("anxiety_level"), 0, 10, "Invalid response prevention anxiety")
            i.date("datetime"); i.date("created_at")
        },
        "urge_surf_sessions" to { i ->
            i.requireObject("Invalid urge surf session")
            i.string("datetime"); i.string("trigger"); i.int("initial_urge"); i.int("peak_urge")
            i.int("final_urge"); i.int("duration_seconds"); i.string("created_at")
            i.optString("note", "Invalid urge surf note")
            for (k in listOf("initial_urge", "peak_urge", "final_urge")) range(i.int(k), 0, 10, "Invalid urge level")
            i.date("datetime"); i.date("created_at")
        },
        "program_enrollments" to { i ->
            i.requireObject("Invalid program enrollment")
            i.string("program_id"); i.string("created_at")
            i.date("created_at")
        },
        "program_task_progress" to { i ->
            i.requireObject("Invalid program task progress")
            i.int("enrollment_id"); i.int("week_index"); i.string("task_id"); i.string("completed_at")
            i.date("completed_at")
        },
        "behavioral_experiments" to { i ->
            i.requireObject("Invalid behavioral experiment")
            i.string("datetime"); i.string("fear_prediction"); i.int("confidence"); i.string("experiment")
            i.string("outcome"); i.string("learning"); i.int("status"); i.string("created_at")
            range(i.int("confidence"), 0, 100, "Invalid experiment confidence")
            index(i.int("status"), ExperimentStatus.entries.size, "Invalid experiment status")
            i.date("datetime"); i.date("created_at")
        },
        "exposure_reflections" to { i ->
            i.requireObject("Invalid exposure reflection")
            for (k in listOf("datetime", "what_happened", "ocd_predicted", "actually_happened", "what_i_learned", "do_differently", "created_at")) i.string(k)
            i.date("datetime"); i.date("created_at")
        },
        "action_plans" to { i ->
            i.requireObject("Invalid action plan")
            i.string("situation"); i.string("planned_action"); i.int("completed"); i.string("created_at")
            i.optString("date", "Invalid action plan date")
            i.optString("notes", "Invalid action plan notes")
            flag(i.int("completed"), "Invalid action plan completed state")
            i.date("created_at")
        },
        "implementation_intentions" to { i ->
            i.requireObject("Invalid implementation intention")
            i.string("trigger"); i.string("response"); i.string("created_at")
            i.date("created_at")
        },
        "uncertainty_log" to { i ->
            i.requireObject("Invalid uncertainty log")
            i.string("datetime"); i.string("exercise_id"); i.int("willingness"); i.string("created_at")
            i.optString("note", "Invalid uncertainty log note")
            range(i.int("willingness"), 0, 10, "Invalid uncertainty willingness")
            i.date("datetime"); i.date("created_at")
        },
        "exposure_materials" to { i ->
            i.requireObject("Invalid exposure material")
            i.int("type"); i.string("title"); i.string("created_at")
            for (k in listOf("text", "url", "file_name")) i.optString(k, "Invalid exposure material $k")
            val fileName = i["file_name"]?.dartString
            if (fileName != null && !MaterialFileStore.isSafeFileName(fileName)) fail("Invalid exposure material file_name")
            i.optInt("linked_hierarchy_id", "Invalid exposure material hierarchy id")
            i.optInt("linked_step_id", "Invalid exposure material step id")
            index(i.int("type"), MaterialType.entries.size, "Invalid exposure material type")
            i.date("created_at")
        },
        "ybocs_assessments" to { i ->
            i.requireObject("Invalid Y-BOCS assessment")
            i.string("datetime"); i.int("obsession_score"); i.int("compulsion_score"); i.int("total_score")
            i.int("severity"); i.string("item_scores"); i.string("created_at")
            for (k in listOf("themes", "symptoms")) i.optString(k, "Invalid Y-BOCS assessment $k")
            val o = i.int("obsession_score"); val c = i.int("compulsion_score")
            if (o < 0 || o > 20 || c < 0 || c > 20) fail("Invalid Y-BOCS subscore")
            range(i.int("total_score"), 0, 40, "Invalid Y-BOCS total score")
            index(i.int("severity"), YbocsSeverity.entries.size, "Invalid Y-BOCS severity")
            val scores = i.string("item_scores")
            if (DartJson.trim(scores).isNotEmpty()) {
                for (part in scores.split(",")) {
                    val s = DartJson.trim(part).toIntOrNull()
                    if (s == null || s < 0 || s > 4) fail("Invalid Y-BOCS item score")
                }
            }
            i.date("datetime"); i.date("created_at")
        },
    )
}
