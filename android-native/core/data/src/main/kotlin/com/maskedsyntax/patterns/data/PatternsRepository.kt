package com.maskedsyntax.patterns.data

import app.cash.sqldelight.Query
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.db.PatternsDatabase
import com.maskedsyntax.patterns.data.records.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.coroutines.CoroutineContext

/**
 * Reads and writes ported from `lib/database/db_helper.dart` (and the Riverpod notifiers
 * that wrap it), with the same SQL, ordering and column rules, so rows look the same
 * whichever app wrote them. Mirrors `apple/.../Storage/Repositories.swift`.
 *
 * Lists are Flows that re-emit when their table changes. Writes block; call them off the
 * main thread.
 */
class PatternsRepository(
    private val db: PatternsDatabase,
    private val now: () -> DartTimestamp = DartTimestamp::now,
    private val context: CoroutineContext = Dispatchers.IO,
) {
    private fun <T : Any, R> Query<T>.list(map: (T) -> R): Flow<List<R>> =
        asFlow().mapToList(context).map { rows -> rows.map(map) }

    // Journal ----------------------------------------------------------------------------

    /** `getJournalEntries`: oldest day first. */
    fun journalEntries() = db.journalQueries.entries().list { it.toRecord() }

    fun journalEntry(date: String): JournalEntry? =
        db.journalQueries.byDate(date).executeAsOneOrNull()?.toRecord()

    /**
     * `upsertJournalEntry`: one entry per day. Updating keeps the row's id and `created_at`
     * and rewrites `date`, `content` and `updated_at`. Returns true when a new day was written.
     */
    fun saveJournalEntry(date: String, content: String): Boolean = db.transactionWithResult {
        val stamp = now()
        val existing = db.journalQueries.byDate(date).executeAsOneOrNull()
        if (existing != null) {
            db.journalQueries.updateContent(date = date, content = content, updatedAt = stamp.raw, id = existing.id)
            false
        } else {
            db.journalQueries.insertRecord(JournalEntry(date = date, content = content, createdAt = stamp, updatedAt = stamp))
            true
        }
    }

    /**
     * `upsertJournalEntry` with the entry's own timestamps (the demo seed and imports):
     * an existing day keeps its id and `created_at` and takes the rest from [entry].
     */
    fun upsertJournalEntry(entry: JournalEntry) = db.transaction {
        val date = requireNotNull(entry.date) { "A journal entry needs its day" }
        val existing = db.journalQueries.byDate(date).executeAsOneOrNull()
        if (existing != null) {
            db.journalQueries.updateContent(date = date, content = entry.content, updatedAt = entry.updatedAt?.raw, id = existing.id)
        } else {
            db.journalQueries.insertRecord(entry.copy(id = null))
        }
    }

    /** `deleteJournalEntry`: frees the day so it can be written again. */
    fun deleteJournalEntry(date: String) = db.journalQueries.deleteByDate(date)

    // OCD tracker ------------------------------------------------------------------------

    /** `getOcdEntries`: newest moment first. */
    fun ocdEntries() = db.ocdQueries.entries().list { it.toRecord() }

    fun insertOcdEntry(entry: OcdEntry): OcdEntry = insert(entry, { db.ocdQueries.insertRecord(it) }) { e, id -> e.copy(id = id) }

    /** `updateOcdEntry`: rewrites every column except `id`. */
    fun updateOcdEntry(entry: OcdEntry) { db.ocdQueries.updateRecord(entry) }

    fun deleteOcdEntry(id: Long) { db.ocdQueries.deleteById(id) }

    // Compulsion delay -------------------------------------------------------------------

    /** `getDelaySessions`: newest first. */
    fun delaySessions() = db.delaySessionsQueries.sessions().list { it.toRecord() }

    fun insertDelaySession(session: DelaySession): DelaySession =
        insert(session, { db.delaySessionsQueries.insertRecord(it) }) { s, id -> s.copy(id = id) }

    // ERP exercises ----------------------------------------------------------------------

    /** `getActiveErpExercisePlans`: unarchived plans, most recently changed first. */
    fun activeErpPlans() = db.erpExercisePlansQueries.active().list { it.toRecord() }

    fun insertErpPlan(plan: ErpExercisePlan): ErpExercisePlan =
        insert(plan, { db.erpExercisePlansQueries.insertRecord(it) }) { p, id -> p.copy(id = id) }

    /** `updateErpExercisePlan`: rewrites every column except `id`. */
    fun updateErpPlan(plan: ErpExercisePlan) { db.erpExercisePlansQueries.updateRecord(plan) }

    /** `archiveErpExercisePlan`: hides the plan but keeps it and its practice history. */
    fun archiveErpPlan(id: Long) { db.erpExercisePlansQueries.archive(updatedAt = now().raw, id = id) }

    /** `getErpExerciseSessions`: newest first. */
    fun erpSessions() = db.erpExerciseSessionsQueries.sessions().list { it.toRecord() }

    fun insertErpSession(session: ErpExerciseSession): ErpExerciseSession =
        insert(session, { db.erpExerciseSessionsQueries.insertRecord(it) }) { s, id -> s.copy(id = id) }

    // Y-BOCS -----------------------------------------------------------------------------

    /** `getYbocsAssessments`: newest first. */
    fun ybocsAssessments() = db.ybocsAssessmentsQueries.assessments().list { it.toRecord() }

    fun insertYbocsAssessment(a: YbocsAssessment): YbocsAssessment =
        insert(a, { db.ybocsAssessmentsQueries.insertRecord(it) }) { x, id -> x.copy(id = id) }

    fun deleteYbocsAssessment(id: Long) { db.ybocsAssessmentsQueries.deleteById(id) }

    // Urge surfing -----------------------------------------------------------------------

    /** `getUrgeSurfSessions`: newest first. */
    fun urgeSurfSessions() = db.urgeSurfSessionsQueries.sessions().list { it.toRecord() }

    fun insertUrgeSurfSession(session: UrgeSurfSession): UrgeSurfSession =
        insert(session, { db.urgeSurfSessionsQueries.insertRecord(it) }) { s, id -> s.copy(id = id) }

    // Exposure ladders -------------------------------------------------------------------

    /** `getActiveExposureHierarchies`: unarchived, most recently changed first. */
    fun activeExposureHierarchies() = db.exposureHierarchiesQueries.active().list { it.toRecord() }

    /** `getExposureSteps`: grouped by ladder, in climbing order. */
    fun exposureSteps() = db.exposureStepsQueries.steps().list { it.toRecord() }

    /** One ladder's steps in climbing order. */
    fun exposureSteps(hierarchyId: Long) = db.exposureStepsQueries.forHierarchy(hierarchyId).list { it.toRecord() }

    /**
     * `insertExposureHierarchyWithSteps`: the ladder and its steps in one transaction, each
     * step stamped with the new ladder's id and its position. Returns the ladder's id.
     */
    fun insertExposureHierarchy(hierarchy: ExposureHierarchy, steps: List<ExposureStep>): Long =
        db.transactionWithResult {
            db.exposureHierarchiesQueries.insertRecord(hierarchy)
            val id = db.exposureHierarchiesQueries.lastInsertRowId().executeAsOne()
            steps.forEachIndexed { index, step ->
                db.exposureStepsQueries.insertRecord(step.copy(hierarchyId = id, orderIndex = index.toLong()))
            }
            id
        }

    /** `archiveExposureHierarchy`. */
    fun archiveExposureHierarchy(id: Long) { db.exposureHierarchiesQueries.archive(updatedAt = now().raw, id = id) }

    /** `updateExposureStep`: rewrites every column except `id`. */
    fun updateExposureStep(step: ExposureStep) { db.exposureStepsQueries.updateRecord(step) }

    // Exposure reflections ---------------------------------------------------------------

    /** `getExposureReflections`: newest first. */
    fun exposureReflections() = db.exposureReflectionsQueries.reflections().list { it.toRecord() }

    fun insertExposureReflection(r: ExposureReflection): ExposureReflection =
        insert(r, { db.exposureReflectionsQueries.insertRecord(it) }) { x, id -> x.copy(id = id) }

    fun deleteExposureReflection(id: Long) { db.exposureReflectionsQueries.deleteById(id) }

    // Response prevention ----------------------------------------------------------------

    /** `getResponsePreventionLogs`: newest first. */
    fun responsePreventionLogs() = db.responsePreventionLogsQueries.logs().list { it.toRecord() }

    fun insertResponsePreventionLog(log: ResponsePreventionLog): ResponsePreventionLog =
        insert(log, { db.responsePreventionLogsQueries.insertRecord(it) }) { x, id -> x.copy(id = id) }

    fun deleteResponsePreventionLog(id: Long) { db.responsePreventionLogsQueries.deleteById(id) }

    // Uncertainty ------------------------------------------------------------------------

    /** `getUncertaintyLogs`: newest first. */
    fun uncertaintyLogs() = db.uncertaintyLogQueries.logs().list { it.toRecord() }

    fun insertUncertaintyLog(log: UncertaintyLog): UncertaintyLog =
        insert(log, { db.uncertaintyLogQueries.insertRecord(it) }) { x, id -> x.copy(id = id) }

    // Action plans -----------------------------------------------------------------------

    /** `getActionPlans`: newest first. */
    fun actionPlans() = db.actionPlansQueries.plans().list { it.toRecord() }

    fun insertActionPlan(plan: ActionPlan): ActionPlan =
        insert(plan, { db.actionPlansQueries.insertRecord(it) }) { x, id -> x.copy(id = id) }

    /** `updateActionPlan`: rewrites every column except `id`. */
    fun updateActionPlan(plan: ActionPlan) { db.actionPlansQueries.updateRecord(plan) }

    /** `updateActionPlan` with only the completed flag changed. */
    fun setActionPlanCompleted(id: Long, completed: Boolean) {
        db.actionPlansQueries.setCompleted(completed = completed.stored, id = id)
    }

    fun deleteActionPlan(id: Long) { db.actionPlansQueries.deleteById(id) }

    // Implementation intentions ----------------------------------------------------------

    /** `getImplementationIntentions`: newest first. */
    fun implementationIntentions() = db.implementationIntentionsQueries.intentions().list { it.toRecord() }

    fun insertImplementationIntention(i: ImplementationIntention): ImplementationIntention =
        insert(i, { db.implementationIntentionsQueries.insertRecord(it) }) { x, id -> x.copy(id = id) }

    fun deleteImplementationIntention(id: Long) { db.implementationIntentionsQueries.deleteById(id) }

    // Behavioral experiments -------------------------------------------------------------

    /** `getBehavioralExperiments`: newest first. */
    fun behavioralExperiments() = db.behavioralExperimentsQueries.experiments().list { it.toRecord() }

    fun insertBehavioralExperiment(e: BehavioralExperiment): BehavioralExperiment =
        insert(e, { db.behavioralExperimentsQueries.insertRecord(it) }) { x, id -> x.copy(id = id) }

    /** `updateBehavioralExperiment`: rewrites every column except `id`. */
    fun updateBehavioralExperiment(e: BehavioralExperiment) { db.behavioralExperimentsQueries.updateRecord(e) }

    fun deleteBehavioralExperiment(id: Long) { db.behavioralExperimentsQueries.deleteById(id) }

    // Programs ---------------------------------------------------------------------------

    /** `getProgramEnrollments`: newest first. */
    fun programEnrollments() = db.programEnrollmentsQueries.enrollments().list { it.toRecord() }

    /** `ProgramEnrollmentNotifier.enroll`: the existing enrollment for the program, or a new one. */
    fun enroll(programId: String): Long = db.transactionWithResult {
        db.programEnrollmentsQueries.byProgram(programId).executeAsOneOrNull()?.id ?: run {
            db.programEnrollmentsQueries.insertRecord(ProgramEnrollment(programId = programId, createdAt = now()))
            db.programEnrollmentsQueries.lastInsertRowId().executeAsOne()
        }
    }

    /** `getProgramTaskProgress`: unordered in Flutter, so table order. */
    fun programTaskProgress() = db.programTaskProgressQueries.progress().list { it.toRecord() }

    /** `toggleTask`: a completed task is a progress row; undoing it deletes that row. */
    fun setProgramTask(enrollmentId: Long, weekIndex: Long, taskId: String, completed: Boolean) {
        if (completed) {
            db.programTaskProgressQueries.insertRecord(
                ProgramTaskProgress(enrollmentId = enrollmentId, weekIndex = weekIndex, taskId = taskId, completedAt = now()),
            )
        } else {
            db.programTaskProgressQueries.deleteTask(enrollmentId = enrollmentId, weekIndex = weekIndex, taskId = taskId)
        }
    }

    // Exposure materials -----------------------------------------------------------------

    /** `getExposureMaterials`: newest first. */
    fun exposureMaterials() = db.exposureMaterialsQueries.materials().list { it.toRecord() }

    fun insertExposureMaterial(m: ExposureMaterial): ExposureMaterial =
        insert(m, { db.exposureMaterialsQueries.insertRecord(it) }) { x, id -> x.copy(id = id) }

    fun deleteExposureMaterial(id: Long) { db.exposureMaterialsQueries.deleteById(id) }

    // Wipe -------------------------------------------------------------------------------

    /** `DbHelper.clearAll`: empties every data table in one transaction; schema and version stay. */
    fun clearAll() = db.transaction {
        // Same order as Flutter.
        db.journalQueries.deleteAll()
        db.ocdQueries.deleteAll()
        db.delaySessionsQueries.deleteAll()
        db.erpExercisePlansQueries.deleteAll()
        db.erpExerciseSessionsQueries.deleteAll()
        db.exposureHierarchiesQueries.deleteAll()
        db.exposureStepsQueries.deleteAll()
        db.responsePreventionLogsQueries.deleteAll()
        db.urgeSurfSessionsQueries.deleteAll()
        db.programEnrollmentsQueries.deleteAll()
        db.programTaskProgressQueries.deleteAll()
        db.behavioralExperimentsQueries.deleteAll()
        db.exposureReflectionsQueries.deleteAll()
        db.actionPlansQueries.deleteAll()
        db.implementationIntentionsQueries.deleteAll()
        db.uncertaintyLogQueries.deleteAll()
        db.exposureMaterialsQueries.deleteAll()
        db.ybocsAssessmentsQueries.deleteAll()
    }

    /** Inserts a new row (any id on [record] is ignored) and returns it with its new id. */
    private fun <R> insert(record: R, write: (R) -> Unit, withId: (R, Long) -> R): R = db.transactionWithResult {
        write(record)
        withId(record, db.journalQueries.lastInsertRowId().executeAsOne())
    }
}
