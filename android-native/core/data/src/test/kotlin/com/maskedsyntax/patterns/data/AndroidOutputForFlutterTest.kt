package com.maskedsyntax.patterns.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.maskedsyntax.patterns.data.backup.BackupCodec
import com.maskedsyntax.patterns.data.backup.PatternsTables
import com.maskedsyntax.patterns.data.codec.DartDateTime
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.codec.DeltaOp
import com.maskedsyntax.patterns.data.codec.JournalContent
import com.maskedsyntax.patterns.data.codec.RichDocument
import com.maskedsyntax.patterns.data.codec.withAttribute
import com.maskedsyntax.patterns.data.db.PatternsDatabase
import com.maskedsyntax.patterns.data.files.MaterialFileStore
import com.maskedsyntax.patterns.data.records.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDateTime
import java.util.Properties

/**
 * The native half of the round trip (scripts/compat-check.sh): takes the database Flutter
 * wrote, reads it and edits it through the native repository the way the screens will, and
 * writes android.db, android.expected.json and android-backup.zip for
 * test/native_android_fixtures_test.dart to read back with Flutter's own code.
 */
class AndroidOutputForFlutterTest {

    @get:Rule val temp = TemporaryFolder()
    private val fixtures = File(System.getProperty("fixturesDir"))

    private class Edited(val db: File, val codec: BackupCodec, val driver: JdbcSqliteDriver)

    private val now = DartTimestamp(DartDateTime.format(LocalDateTime.of(2026, 12, 5, 9, 30, 15, 120_045_000)))
    private val later = DartTimestamp(DartDateTime.format(LocalDateTime.of(2026, 12, 5, 21, 0)))

    private fun editFlutterDatabase(dir: File): Edited {
        val dbFile = File(dir, "android.db")
        File(fixtures, "v10.db").copyTo(dbFile, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.path}", Properties(), PatternsDatabase.Schema)
        val db = PatternsDatabase(driver)
        val repo = PatternsRepository(db, now = { now }, context = Dispatchers.Unconfined)
        val store = MaterialFileStore(File(dir, "support"), temp.newFolder(), clockMicros = { 1_796_463_015_120_045 })
        fun <T> list(flow: kotlinx.coroutines.flow.Flow<List<T>>) = runBlocking { flow.first() }

        // Journal: edit a Flutter entry in the editor model (bold its first line, keep the rest),
        // add a rich entry and a plain one.
        val flutterEntry = list(repo.journalEntries()).first { it.body is JournalContent.Delta }
        val doc = RichDocument.fromStored(flutterEntry.content!!)
        val first = doc.lines[0]
        val edited = RichDocument.of(
            listOf(first.copy(segments = first.segments.map { it.copy(attributes = it.attributes.withAttribute("bold", JsonPrimitive(true))) })) +
                doc.lines.drop(1),
        )
        repo.saveJournalEntry(flutterEntry.date!!, edited.stored)
        val rich = JournalContent.Delta(listOf(
            DeltaOp("Written on "),
            DeltaOp("Android", JsonObject(mapOf("bold" to JsonPrimitive(true)))),
            DeltaOp(" ✓ 日本語 \"quotes\"\n"),
            DeltaOp("A step"), DeltaOp("\n", JsonObject(mapOf("list" to JsonPrimitive("bullet")))),
        ))
        repo.saveJournalEntry("2026-12-05", rich.stored)
        repo.saveJournalEntry("2026-12-04", JournalContent.Plain("plain").stored)

        // OCD: update one Flutter row, delete another, add new ones.
        val ocd = list(repo.ocdEntries())
        repo.updateOcdEntry(ocd[0].copy(distressLevel = 2, response = "Edited on Android"))
        repo.deleteOcdEntry(ocd.last().id!!)
        repo.insertOcdEntry(OcdEntry(type = OcdType.Obsession.stored, datetime = now, content = "Thought", distressLevel = 6, response = "Let it be", createdAt = now))
        repo.insertOcdEntry(OcdEntry(type = OcdType.Compulsion.stored, datetime = later, content = "Urge", distressLevel = 9, response = "Delayed", actionTaken = "Checked once", createdAt = later))

        // ERP: archive a Flutter plan, add a plan and a session for it.
        repo.archiveErpPlan(list(repo.activeErpPlans()).first().id!!)
        val plan = repo.insertErpPlan(ErpExercisePlan(exerciseId = "custom", exerciseTitle = "Plan", triggerOrExposure = "t", fearPrediction = "f", preventionCommitment = "p", defaultSeconds = 300, archived = false.stored, createdAt = now, updatedAt = now))
        repo.insertErpSession(ErpExerciseSession(planId = plan.id, exerciseId = "custom", exerciseTitle = "Plan", triggerOrExposure = "t", fearPrediction = "f", preventionCommitment = "p", plannedSeconds = 300, actualSeconds = 200, completed = false.stored, anxietyBefore = 7, anxietyAfter = 4, outcome = DelayOutcome.Delayed.stored, whatHappened = "w", learning = "l", createdAt = now))
        repo.insertDelaySession(DelaySession(compulsion = "Checking", plannedSeconds = 600, actualSeconds = 600, completed = true.stored, urgeBefore = 8, urgeAfter = 3, outcome = DelayOutcome.Resisted.stored, createdAt = now))

        // Exposure: a new ladder with steps, one step completed, linked logs and a material file.
        val ladder = repo.insertExposureHierarchy(
            ExposureHierarchy(title = "Ladder", theme = "checking", archived = 0, createdAt = now, updatedAt = now),
            listOf("Look", "Touch", "Hold").map { ExposureStep(description = it, difficulty = 4, anxietyRating = 5, status = ExposureStepStatus.NotStarted.stored) },
        )
        val step = list(repo.exposureSteps(ladder)).first()
        repo.updateExposureStep(step.copy(status = ExposureStepStatus.Completed.stored, completedAt = later))
        repo.insertResponsePreventionLog(ResponsePreventionLog(datetime = now, situation = "s", outcome = ResponseOutcome.Partial.stored, anxietyLevel = 5, linkedStepId = step.id, createdAt = now))
        repo.insertExposureReflection(ExposureReflection(datetime = now, whatHappened = "a", ocdPredicted = "b", actuallyHappened = "c", whatILearned = "d", doDifferently = "e", createdAt = now))
        val tape = store.save(temp.newFile("rec_1.m4a").apply { writeBytes(ByteArray(512) { (it % 251).toByte() }) }, "m4a")
        repo.insertExposureMaterial(ExposureMaterial(type = MaterialType.LoopTape.stored, title = "Tape", fileName = tape, linkedHierarchyId = ladder, createdAt = now))

        // Everything else.
        repo.insertUrgeSurfSession(UrgeSurfSession(datetime = now, trigger = "t", initialUrge = 6, peakUrge = 8, finalUrge = 2, durationSeconds = 300, createdAt = now))
        val enrollment = repo.enroll("erp_foundations")
        repo.setProgramTask(enrollment, 0, "w1", completed = true)
        repo.insertBehavioralExperiment(BehavioralExperiment(datetime = now, fearPrediction = "f", confidence = 70, experiment = "e", outcome = "", learning = "", status = ExperimentStatus.Planned.stored, createdAt = now))
        val action = repo.insertActionPlan(ActionPlan(situation = "s", plannedAction = "a", date = "2026-12-06", completed = false.stored, createdAt = now))
        repo.setActionPlanCompleted(action.id!!, true)
        repo.insertImplementationIntention(ImplementationIntention(trigger = "If", response = "Then", createdAt = now))
        repo.insertUncertaintyLog(UncertaintyLog(datetime = now, exerciseId = "maybe", willingness = 5, createdAt = now))
        repo.insertYbocsAssessment(YbocsAssessment(datetime = now, obsessionScore = 10, compulsionScore = 9, totalScore = 19, severity = YbocsSeverity.forScore(19).stored, itemScores = listOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 1).toStoredList(), themes = listOf("checking").toStoredList(), symptoms = listOf("check_locks").toStoredList(), createdAt = now))

        return Edited(dbFile, BackupCodec(db, driver, store), driver)
    }

    @Test fun nativeEditsPassFlutterValidationAndTouchEveryTable() {
        val out = editFlutterDatabase(temp.newFolder())
        val summary = out.codec.preview(out.codec.exportJson())
        assertTrue(PatternsTables.DATA.all { summary.count(it) > 0 })
        out.driver.close()
    }

    @Test fun writeAndroidOut() {
        assumeTrue("run scripts/compat-check.sh", System.getProperty("writeAndroidOut") == "true")
        val dir = File(System.getProperty("androidOutDir")).apply { deleteRecursively(); mkdirs() }
        val out = editFlutterDatabase(dir)
        File(dir, "android.expected.json").writeText(out.codec.exportJson())
        File(dir, "android-backup.zip").outputStream().use(out.codec::exportBundle)
        out.driver.close()
        assertEquals(10L, java.sql.DriverManager.getConnection("jdbc:sqlite:${out.db.path}").use { c ->
            c.createStatement().executeQuery("PRAGMA user_version").use { it.next(); it.getLong(1) }
        })
    }
}
