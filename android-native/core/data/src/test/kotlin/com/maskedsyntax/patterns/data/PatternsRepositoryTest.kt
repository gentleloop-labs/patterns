package com.maskedsyntax.patterns.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.db.PatternsDatabase
import com.maskedsyntax.patterns.data.records.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.sql.DriverManager
import java.util.Properties

/** The repository against copies of databases the Flutter app wrote. */
class PatternsRepositoryTest {

    @get:Rule val temp = TemporaryFolder()
    private val fixtures = File(System.getProperty("fixturesDir"))
    private val drivers = mutableListOf<JdbcSqliteDriver>()
    private var clock = "2026-12-05T10:00:00.000"

    @After fun close() = drivers.forEach { it.close() }

    private fun open(fixture: String?): Pair<File, PatternsRepository> {
        val file = temp.newFile("$fixture-${System.nanoTime()}.db")
        if (fixture != null) File(fixtures, "$fixture.db").copyTo(file, overwrite = true) else file.delete()
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.path}", Properties(), PatternsDatabase.Schema).also(drivers::add)
        return file to PatternsRepository(PatternsDatabase(driver), now = { DartTimestamp(clock) }, context = Dispatchers.Unconfined)
    }

    private fun <T> list(flow: kotlinx.coroutines.flow.Flow<List<T>>): List<T> = runBlocking { flow.first() }

    private fun expectedCount(fixture: String, table: String): Int =
        (Json.parseToJsonElement(File(fixtures, "$fixture.expected.json").readText()).jsonObject[table] as? JsonArray)?.size ?: 0

    /** Raw rows straight from SQLite, to check what is stored, not what the repository reads. */
    private fun raw(file: File, sql: String): List<List<Any?>> =
        DriverManager.getConnection("jdbc:sqlite:${file.path}").use { c ->
            c.createStatement().executeQuery(sql).use { rs ->
                buildList { while (rs.next()) add((1..rs.metaData.columnCount).map(rs::getObject)) }
            }
        }

    @Test fun demoSeedFillsAnEmptyDatabaseOnce() = runBlocking {
        val (file, repo) = open(null)
        val seed = com.maskedsyntax.patterns.data.demo.DemoSeed(repo, now = { java.time.LocalDateTime.of(2026, 12, 6, 15, 30) })
        assertTrue(seed.seedIfEmpty())
        // The same row counts Flutter's DemoSeedService writes.
        assertEquals(34, list(repo.journalEntries()).size)
        assertEquals(30, list(repo.ocdEntries()).size)
        assertEquals(11, list(repo.delaySessions()).size)
        assertEquals(2, list(repo.activeErpPlans()).size)
        assertEquals(15, list(repo.erpSessions()).size)
        assertEquals(4, list(repo.exposureSteps()).size)
        assertEquals(6, list(repo.responsePreventionLogs()).size)
        assertEquals(6, list(repo.urgeSurfSessions()).size)
        assertEquals(
            listOf(listOf("2026-12-06", "2026-12-06T09:00:00.000", "2026-12-06T09:12:00.000")),
            raw(file, "SELECT date, created_at, updated_at FROM journal WHERE date = '2026-12-06'"),
        )
        assertFalse(seed.seedIfEmpty())
        assertEquals(34, list(repo.journalEntries()).size)
    }

    @Test fun readsEveryTableAtEveryVersionInFlutterOrder() {
        for (v in listOf("v1", "v4", "v9", "v10")) {
            val (_, repo) = open(v)
            val journal = list(repo.journalEntries())
            assertEquals(v, expectedCount(v, "journal"), journal.size)
            assertEquals(journal.map { it.date }.sortedBy { it }, journal.map { it.date })
            val ocd = list(repo.ocdEntries())
            assertEquals(v, expectedCount(v, "ocd"), ocd.size)
            assertEquals(ocd.map { it.datetime?.raw }.sortedByDescending { it }, ocd.map { it.datetime?.raw })
            val steps = list(repo.exposureSteps())
            assertEquals(steps.sortedWith(compareBy({ it.hierarchyId }, { it.orderIndex })), steps)
            // Everything else maps without error and returns every row.
            val sizes = mapOf(
                "delay_sessions" to list(repo.delaySessions()).size,
                "erp_exercise_sessions" to list(repo.erpSessions()).size,
                "ybocs_assessments" to list(repo.ybocsAssessments()).size,
                "urge_surf_sessions" to list(repo.urgeSurfSessions()).size,
                "exposure_reflections" to list(repo.exposureReflections()).size,
                "response_prevention_logs" to list(repo.responsePreventionLogs()).size,
                "uncertainty_log" to list(repo.uncertaintyLogs()).size,
                "action_plans" to list(repo.actionPlans()).size,
                "implementation_intentions" to list(repo.implementationIntentions()).size,
                "behavioral_experiments" to list(repo.behavioralExperiments()).size,
                "program_enrollments" to list(repo.programEnrollments()).size,
                "program_task_progress" to list(repo.programTaskProgress()).size,
                "exposure_materials" to list(repo.exposureMaterials()).size,
                "exposure_steps" to steps.size,
            )
            for ((table, size) in sizes) assertEquals("$v $table", expectedCount(v, table), size)
            list(repo.activeErpPlans()).forEach { assertFalse(it.isArchived) }
            list(repo.activeExposureHierarchies()).forEach { assertFalse(it.isArchived) }
        }
    }

    @Test fun journalSaveIsOneEntryPerDayAndKeepsCreatedAt() {
        val (file, repo) = open("v10")
        val existing = list(repo.journalEntries()).first()
        assertFalse(repo.saveJournalEntry(existing.date!!, """[{"insert":"edited\n"}]"""))
        val after = repo.journalEntry(existing.date!!)!!
        assertEquals(existing.id, after.id)
        assertEquals(existing.createdAt, after.createdAt)
        assertEquals(DartTimestamp(clock), after.updatedAt)
        assertEquals("edited", after.body.plainText)

        assertTrue(repo.saveJournalEntry("2030-01-01", "new"))
        val created = repo.journalEntry("2030-01-01")!!
        assertEquals(created.createdAt, created.updatedAt)
        repo.deleteJournalEntry("2030-01-01")
        assertNull(repo.journalEntry("2030-01-01"))
        assertTrue(repo.saveJournalEntry("2030-01-01", "again"))
        assertEquals(1, raw(file, "SELECT count(*) FROM journal WHERE date = '2030-01-01'")[0][0])
    }

    @Test fun rewritingAnUnchangedRowLeavesItByteForByte() {
        val (file, repo) = open("v10")
        val before = raw(file, "SELECT * FROM ocd ORDER BY id")
        list(repo.ocdEntries()).forEach(repo::updateOcdEntry)
        list(repo.activeErpPlans()).forEach(repo::updateErpPlan)
        list(repo.exposureSteps()).forEach(repo::updateExposureStep)
        list(repo.behavioralExperiments()).forEach(repo::updateBehavioralExperiment)
        list(repo.actionPlans()).forEach(repo::updateActionPlan)
        assertEquals(before, raw(file, "SELECT * FROM ocd ORDER BY id"))
        // A fresh copy of the same fixture is the reference for the other tables.
        val (reference, _) = open("v10")
        for (t in listOf("erp_exercise_plans", "exposure_steps", "behavioral_experiments", "action_plans")) {
            assertEquals(t, raw(reference, "SELECT * FROM $t ORDER BY id"), raw(file, "SELECT * FROM $t ORDER BY id"))
        }
    }

    @Test fun insertUpdateDelete() {
        val (file, repo) = open(null)
        val entry = repo.insertOcdEntry(
            OcdEntry(id = 999, type = OcdType.Compulsion.stored, datetime = DartTimestamp("2026-12-05T09:30:00.000"),
                content = "checked the stove", distressLevel = 7, createdAt = DartTimestamp(clock)),
        )
        assertEquals(1L, entry.id) // a passed-in id is ignored, as Flutter's toMap would not send one
        assertEquals(OcdType.Compulsion, entry.ocdType)
        repo.updateOcdEntry(entry.copy(distressLevel = 3))
        assertEquals(3L, list(repo.ocdEntries()).single().distressLevel)
        assertEquals(
            listOf(listOf(1, 1, "2026-12-05T09:30:00.000", "checked the stove", 3, null, null, clock)),
            raw(file, "SELECT * FROM ocd"),
        )
        repo.deleteOcdEntry(entry.id!!)
        assertTrue(list(repo.ocdEntries()).isEmpty())
    }

    @Test fun archivingHidesButKeeps() {
        val (file, repo) = open(null)
        val plan = repo.insertErpPlan(ErpExercisePlan(exerciseTitle = "Touch the doorknob", archived = false.stored,
            createdAt = DartTimestamp("2026-01-01T00:00:00.000"), updatedAt = DartTimestamp("2026-01-01T00:00:00.000")))
        repo.archiveErpPlan(plan.id!!)
        assertTrue(list(repo.activeErpPlans()).isEmpty())
        assertEquals(listOf(listOf<Any?>(1, clock)), raw(file, "SELECT archived, updated_at FROM erp_exercise_plans"))

        val ladder = repo.insertExposureHierarchy(ExposureHierarchy(title = "Contamination", archived = 0), emptyList())
        repo.archiveExposureHierarchy(ladder)
        assertTrue(list(repo.activeExposureHierarchies()).isEmpty())
    }

    @Test fun ladderStepsAreNumberedInOrder() {
        val (_, repo) = open(null)
        val steps = listOf("Look", "Touch", "Hold").map { ExposureStep(id = 50, hierarchyId = 77, orderIndex = 9, description = it) }
        val id = repo.insertExposureHierarchy(ExposureHierarchy(title = "Ladder", archived = 0), steps)
        val stored = list(repo.exposureSteps(id))
        assertEquals(listOf("Look", "Touch", "Hold"), stored.map { it.description })
        assertEquals(listOf(0L, 1L, 2L), stored.map { it.orderIndex })
        assertTrue(stored.all { it.hierarchyId == id })
    }

    @Test fun programsEnrollOnceAndToggleTasks() {
        val (_, repo) = open(null)
        val id = repo.enroll("stop-checking")
        assertEquals(id, repo.enroll("stop-checking"))
        assertEquals(1, list(repo.programEnrollments()).size)
        repo.setProgramTask(id, 0, "day1", completed = true)
        repo.setProgramTask(id, 0, "day2", completed = true)
        repo.setProgramTask(id, 0, "day1", completed = false)
        assertEquals(listOf("day2"), list(repo.programTaskProgress()).map { it.taskId })
    }

    @Test fun clearAllEmptiesEveryTableAndKeepsTheVersion() {
        val (file, repo) = open("v10")
        repo.clearAll()
        val tables = raw(file, "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name != 'android_metadata'")
        assertEquals(18, tables.size)
        for ((t) in tables) assertEquals(t.toString(), 0, raw(file, "SELECT count(*) FROM $t")[0][0])
        assertEquals(10, raw(file, "PRAGMA user_version")[0][0])
    }

    @Test fun typedValuesFollowFlutterRules() {
        assertNull(OcdEntry(type = 5).ocdType)
        assertNull(OcdEntry(type = -1).ocdType)
        assertFalse(ActionPlan(completed = 2).isCompleted) // Dart reads flags as == 1
        assertTrue(ActionPlan(completed = 1).isCompleted)
        val y = YbocsAssessment(itemScores = "1,2,3,4,0,1,2,3,4,0", themes = " contamination,checking ", symptoms = "")
        assertEquals(listOf(1, 2, 3, 4, 0, 1, 2, 3, 4, 0), y.itemScoreList)
        assertEquals(listOf("contamination", "checking"), y.themeList)
        assertEquals(emptyList<String>(), y.symptomList)
        assertEquals("a,b", listOf("a", "b").toStoredList())
        assertEquals(YbocsSeverity.Moderate, YbocsSeverity.forScore(16))
        assertEquals("2026-03-01", JournalEntry.dayKey(java.time.LocalDate.of(2026, 3, 1)))
    }

    @Test fun listsUpdateAfterWrites() = runBlocking {
        val (_, repo) = open(null)
        val seen = mutableListOf<Int>()
        val job = launch(Dispatchers.Unconfined) { repo.ocdEntries().take(2).toList().forEach { seen.add(it.size) } }
        yield()
        repo.insertOcdEntry(OcdEntry(content = "x", datetime = DartTimestamp(clock)))
        job.join()
        assertEquals(listOf(0, 1), seen)
        assertNotNull(list(repo.ocdEntries()).single().id)
    }
}
