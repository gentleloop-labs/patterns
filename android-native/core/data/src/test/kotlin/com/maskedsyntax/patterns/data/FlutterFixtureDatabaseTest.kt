package com.maskedsyntax.patterns.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.maskedsyntax.patterns.data.db.PatternsDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.util.Properties

/**
 * Opens databases written by the real Flutter code (apple/Fixtures/flutter, made by
 * test/native_fixtures_test.dart) and checks every row survives, at every schema version.
 */
class FlutterFixtureDatabaseTest {

    @get:Rule val temp = TemporaryFolder()

    private val fixtures = File(System.getProperty("fixturesDir"))

    @Test fun schemaVersionMatchesFlutter() {
        assertEquals(SchemaVersion.CURRENT, PatternsDatabase.Schema.version)
        assertTrue(SchemaVersion.canOpen(1))
        assertTrue(SchemaVersion.canOpen(10))
        assertTrue(!SchemaVersion.canOpen(11))
    }

    @Test fun v1() = checkFixture("v1")
    @Test fun v4() = checkFixture("v4")
    @Test fun v9() = checkFixture("v9")
    @Test fun v10() = checkFixture("v10")

    @Test fun freshInstallMatchesFlutterSchema() {
        val fresh = temp.newFile("fresh.db").also { it.delete() }
        openWithSqlDelight(fresh).close()
        val flutter = copyFixture("v10")
        assertEquals(schemaOf(flutter), schemaOf(fresh))
        assertEquals(10L, userVersion(fresh))
    }

    private fun checkFixture(name: String) {
        val file = copyFixture(name)
        val driver = openWithSqlDelight(file)
        val db = PatternsDatabase(driver)
        // Every generated query maps every row without error.
        val counts = mapOf(
            "journal" to db.journalQueries.selectAll().executeAsList().size,
            "ocd" to db.ocdQueries.selectAll().executeAsList().size,
            "delay_sessions" to db.delaySessionsQueries.selectAll().executeAsList().size,
            "erp_exercise_plans" to db.erpExercisePlansQueries.selectAll().executeAsList().size,
            "erp_exercise_sessions" to db.erpExerciseSessionsQueries.selectAll().executeAsList().size,
            "exposure_hierarchies" to db.exposureHierarchiesQueries.selectAll().executeAsList().size,
            "exposure_steps" to db.exposureStepsQueries.selectAll().executeAsList().size,
            "response_prevention_logs" to db.responsePreventionLogsQueries.selectAll().executeAsList().size,
            "urge_surf_sessions" to db.urgeSurfSessionsQueries.selectAll().executeAsList().size,
            "program_enrollments" to db.programEnrollmentsQueries.selectAll().executeAsList().size,
            "program_task_progress" to db.programTaskProgressQueries.selectAll().executeAsList().size,
            "behavioral_experiments" to db.behavioralExperimentsQueries.selectAll().executeAsList().size,
            "exposure_reflections" to db.exposureReflectionsQueries.selectAll().executeAsList().size,
            "action_plans" to db.actionPlansQueries.selectAll().executeAsList().size,
            "implementation_intentions" to db.implementationIntentionsQueries.selectAll().executeAsList().size,
            "uncertainty_log" to db.uncertaintyLogQueries.selectAll().executeAsList().size,
            "exposure_materials" to db.exposureMaterialsQueries.selectAll().executeAsList().size,
            "ybocs_assessments" to db.ybocsAssessmentsQueries.selectAll().executeAsList().size,
        )
        driver.close()

        val expected = Json.parseToJsonElement(File(fixtures, "$name.expected.json").readText()).jsonObject
        val tables = expected.keys - "schema_version"
        assertEquals(tables, counts.keys)
        assertEquals(10L, userVersion(file))
        assertEquals(schemaOf(copyFixture("v10")), schemaOf(file))

        // Every value in every row matches what Flutter's exportAll() produced.
        connect(file).use { conn ->
            for (table in tables) {
                val want = (expected[table] as JsonArray).map { (it as JsonObject).mapValues { (_, v) -> normalize(v) } }
                val got = rows(conn, table)
                assertEquals("$name: $table row count", want.size, counts[table])
                assertEquals("$name: $table rows", want, got)
            }
        }
    }

    private fun openWithSqlDelight(file: File) =
        JdbcSqliteDriver("jdbc:sqlite:${file.path}", Properties(), PatternsDatabase.Schema)

    private fun copyFixture(name: String): File =
        File(fixtures, "$name.db").copyTo(temp.newFile("$name-${System.nanoTime()}.db"), overwrite = true)

    private fun connect(file: File): Connection = DriverManager.getConnection("jdbc:sqlite:${file.path}")

    private fun userVersion(file: File): Long = connect(file).use { c ->
        c.createStatement().executeQuery("PRAGMA user_version").use { it.next(); it.getLong(1) }
    }

    private fun schemaOf(file: File): Map<String, List<String>> = connect(file).use { c ->
        val tables = c.createStatement()
            .executeQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name")
            .use { r -> buildList { while (r.next()) add(r.getString(1)) } }
        tables.associateWith { t ->
            c.createStatement().executeQuery("PRAGMA table_info('$t')").use { r ->
                buildList { while (r.next()) add("${r.getString(2)} ${r.getString(3)} nn=${r.getInt(4)} pk=${r.getInt(6)} d=${r.getString(5)}") }
            }
        }
    }

    private fun rows(conn: Connection, table: String): List<Map<String, Any?>> =
        conn.createStatement().executeQuery("SELECT * FROM $table ORDER BY id").use { r ->
            val meta = r.metaData
            buildList {
                while (r.next()) {
                    add((1..meta.columnCount).associate { i ->
                        meta.getColumnName(i) to when (val v = r.getObject(i)) {
                            is Int -> v.toLong()
                            else -> v
                        }
                    })
                }
            }
        }

    private fun normalize(v: kotlinx.serialization.json.JsonElement): Any? = when (v) {
        is JsonNull -> null
        is JsonPrimitive -> if (v.isString) v.content else v.longOrNull ?: v.content.toDouble()
        else -> v.toString()
    }
}
