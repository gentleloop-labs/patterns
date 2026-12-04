// Generated once from the CREATE TABLE statements in src/main/sqldelight (schema v10, frozen).
// Row types mirror lib/models/models.dart and apple/.../Records/Records.swift.
//
// Rules that keep native and Flutter rows interchangeable:
// - Every column is nullable, as in the schema, so an unusual row never breaks a list.
// - Date columns are DartTimestamp, which keeps the stored text exactly.
// - Flags and enums keep the stored number; typed accessors are in RecordTypes.kt.
// - id is null for a row that has not been inserted yet.
@file:Suppress("ktlint")

package com.maskedsyntax.patterns.data.records

import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.db.*

/** A row in `action_plans`. */
data class ActionPlan(
    val id: Long? = null,
    val situation: String? = null,
    val plannedAction: String? = null,
    val date: String? = null,
    val notes: String? = null,
    val completed: Long? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Action_plans.toRecord() = ActionPlan(
    id = id,
    situation = situation,
    plannedAction = planned_action,
    date = date,
    notes = notes,
    completed = completed,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun ActionPlansQueries.insertRecord(r: ActionPlan) = insert(
    situation = r.situation,
    planned_action = r.plannedAction,
    date = r.date,
    notes = r.notes,
    completed = r.completed,
    created_at = r.createdAt?.raw,
)

internal fun ActionPlansQueries.updateRecord(r: ActionPlan) = update(
    situation = r.situation,
    planned_action = r.plannedAction,
    date = r.date,
    notes = r.notes,
    completed = r.completed,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in action_plans without an id" },
)

/** A row in `behavioral_experiments`. */
data class BehavioralExperiment(
    val id: Long? = null,
    val datetime: DartTimestamp? = null,
    val fearPrediction: String? = null,
    val confidence: Long? = null,
    val experiment: String? = null,
    val outcome: String? = null,
    val learning: String? = null,
    val status: Long? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Behavioral_experiments.toRecord() = BehavioralExperiment(
    id = id,
    datetime = datetime?.let(::DartTimestamp),
    fearPrediction = fear_prediction,
    confidence = confidence,
    experiment = experiment,
    outcome = outcome,
    learning = learning,
    status = status,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun BehavioralExperimentsQueries.insertRecord(r: BehavioralExperiment) = insert(
    datetime = r.datetime?.raw,
    fear_prediction = r.fearPrediction,
    confidence = r.confidence,
    experiment = r.experiment,
    outcome = r.outcome,
    learning = r.learning,
    status = r.status,
    created_at = r.createdAt?.raw,
)

internal fun BehavioralExperimentsQueries.updateRecord(r: BehavioralExperiment) = update(
    datetime = r.datetime?.raw,
    fear_prediction = r.fearPrediction,
    confidence = r.confidence,
    experiment = r.experiment,
    outcome = r.outcome,
    learning = r.learning,
    status = r.status,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in behavioral_experiments without an id" },
)

/** A row in `delay_sessions`. */
data class DelaySession(
    val id: Long? = null,
    val compulsion: String? = null,
    val plannedSeconds: Long? = null,
    val actualSeconds: Long? = null,
    val completed: Long? = null,
    val urgeBefore: Long? = null,
    val urgeAfter: Long? = null,
    val outcome: Long? = null,
    val note: String? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Delay_sessions.toRecord() = DelaySession(
    id = id,
    compulsion = compulsion,
    plannedSeconds = planned_seconds,
    actualSeconds = actual_seconds,
    completed = completed,
    urgeBefore = urge_before,
    urgeAfter = urge_after,
    outcome = outcome,
    note = note,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun DelaySessionsQueries.insertRecord(r: DelaySession) = insert(
    compulsion = r.compulsion,
    planned_seconds = r.plannedSeconds,
    actual_seconds = r.actualSeconds,
    completed = r.completed,
    urge_before = r.urgeBefore,
    urge_after = r.urgeAfter,
    outcome = r.outcome,
    note = r.note,
    created_at = r.createdAt?.raw,
)

internal fun DelaySessionsQueries.updateRecord(r: DelaySession) = update(
    compulsion = r.compulsion,
    planned_seconds = r.plannedSeconds,
    actual_seconds = r.actualSeconds,
    completed = r.completed,
    urge_before = r.urgeBefore,
    urge_after = r.urgeAfter,
    outcome = r.outcome,
    note = r.note,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in delay_sessions without an id" },
)

/** A row in `erp_exercise_plans`. */
data class ErpExercisePlan(
    val id: Long? = null,
    val exerciseId: String? = null,
    val exerciseTitle: String? = null,
    val triggerOrExposure: String? = null,
    val fearPrediction: String? = null,
    val preventionCommitment: String? = null,
    val defaultSeconds: Long? = null,
    val archived: Long? = null,
    val createdAt: DartTimestamp? = null,
    val updatedAt: DartTimestamp? = null,
)

internal fun Erp_exercise_plans.toRecord() = ErpExercisePlan(
    id = id,
    exerciseId = exercise_id,
    exerciseTitle = exercise_title,
    triggerOrExposure = trigger_or_exposure,
    fearPrediction = fear_prediction,
    preventionCommitment = prevention_commitment,
    defaultSeconds = default_seconds,
    archived = archived,
    createdAt = created_at?.let(::DartTimestamp),
    updatedAt = updated_at?.let(::DartTimestamp),
)

internal fun ErpExercisePlansQueries.insertRecord(r: ErpExercisePlan) = insert(
    exercise_id = r.exerciseId,
    exercise_title = r.exerciseTitle,
    trigger_or_exposure = r.triggerOrExposure,
    fear_prediction = r.fearPrediction,
    prevention_commitment = r.preventionCommitment,
    default_seconds = r.defaultSeconds,
    archived = r.archived,
    created_at = r.createdAt?.raw,
    updated_at = r.updatedAt?.raw,
)

internal fun ErpExercisePlansQueries.updateRecord(r: ErpExercisePlan) = update(
    exercise_id = r.exerciseId,
    exercise_title = r.exerciseTitle,
    trigger_or_exposure = r.triggerOrExposure,
    fear_prediction = r.fearPrediction,
    prevention_commitment = r.preventionCommitment,
    default_seconds = r.defaultSeconds,
    archived = r.archived,
    created_at = r.createdAt?.raw,
    updated_at = r.updatedAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in erp_exercise_plans without an id" },
)

/** A row in `erp_exercise_sessions`. */
data class ErpExerciseSession(
    val id: Long? = null,
    val planId: Long? = null,
    val exerciseId: String? = null,
    val exerciseTitle: String? = null,
    val triggerOrExposure: String? = null,
    val fearPrediction: String? = null,
    val preventionCommitment: String? = null,
    val plannedSeconds: Long? = null,
    val actualSeconds: Long? = null,
    val completed: Long? = null,
    val anxietyBefore: Long? = null,
    val anxietyAfter: Long? = null,
    val outcome: Long? = null,
    val whatHappened: String? = null,
    val learning: String? = null,
    val note: String? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Erp_exercise_sessions.toRecord() = ErpExerciseSession(
    id = id,
    planId = plan_id,
    exerciseId = exercise_id,
    exerciseTitle = exercise_title,
    triggerOrExposure = trigger_or_exposure,
    fearPrediction = fear_prediction,
    preventionCommitment = prevention_commitment,
    plannedSeconds = planned_seconds,
    actualSeconds = actual_seconds,
    completed = completed,
    anxietyBefore = anxiety_before,
    anxietyAfter = anxiety_after,
    outcome = outcome,
    whatHappened = what_happened,
    learning = learning,
    note = note,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun ErpExerciseSessionsQueries.insertRecord(r: ErpExerciseSession) = insert(
    plan_id = r.planId,
    exercise_id = r.exerciseId,
    exercise_title = r.exerciseTitle,
    trigger_or_exposure = r.triggerOrExposure,
    fear_prediction = r.fearPrediction,
    prevention_commitment = r.preventionCommitment,
    planned_seconds = r.plannedSeconds,
    actual_seconds = r.actualSeconds,
    completed = r.completed,
    anxiety_before = r.anxietyBefore,
    anxiety_after = r.anxietyAfter,
    outcome = r.outcome,
    what_happened = r.whatHappened,
    learning = r.learning,
    note = r.note,
    created_at = r.createdAt?.raw,
)

internal fun ErpExerciseSessionsQueries.updateRecord(r: ErpExerciseSession) = update(
    plan_id = r.planId,
    exercise_id = r.exerciseId,
    exercise_title = r.exerciseTitle,
    trigger_or_exposure = r.triggerOrExposure,
    fear_prediction = r.fearPrediction,
    prevention_commitment = r.preventionCommitment,
    planned_seconds = r.plannedSeconds,
    actual_seconds = r.actualSeconds,
    completed = r.completed,
    anxiety_before = r.anxietyBefore,
    anxiety_after = r.anxietyAfter,
    outcome = r.outcome,
    what_happened = r.whatHappened,
    learning = r.learning,
    note = r.note,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in erp_exercise_sessions without an id" },
)

/** A row in `exposure_hierarchies`. */
data class ExposureHierarchy(
    val id: Long? = null,
    val title: String? = null,
    val theme: String? = null,
    val archived: Long? = null,
    val createdAt: DartTimestamp? = null,
    val updatedAt: DartTimestamp? = null,
)

internal fun Exposure_hierarchies.toRecord() = ExposureHierarchy(
    id = id,
    title = title,
    theme = theme,
    archived = archived,
    createdAt = created_at?.let(::DartTimestamp),
    updatedAt = updated_at?.let(::DartTimestamp),
)

internal fun ExposureHierarchiesQueries.insertRecord(r: ExposureHierarchy) = insert(
    title = r.title,
    theme = r.theme,
    archived = r.archived,
    created_at = r.createdAt?.raw,
    updated_at = r.updatedAt?.raw,
)

internal fun ExposureHierarchiesQueries.updateRecord(r: ExposureHierarchy) = update(
    title = r.title,
    theme = r.theme,
    archived = r.archived,
    created_at = r.createdAt?.raw,
    updated_at = r.updatedAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in exposure_hierarchies without an id" },
)

/** A row in `exposure_materials`. */
data class ExposureMaterial(
    val id: Long? = null,
    val type: Long? = null,
    val title: String? = null,
    val text: String? = null,
    val url: String? = null,
    val fileName: String? = null,
    val linkedHierarchyId: Long? = null,
    val linkedStepId: Long? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Exposure_materials.toRecord() = ExposureMaterial(
    id = id,
    type = type,
    title = title,
    text = text,
    url = url,
    fileName = file_name,
    linkedHierarchyId = linked_hierarchy_id,
    linkedStepId = linked_step_id,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun ExposureMaterialsQueries.insertRecord(r: ExposureMaterial) = insert(
    type = r.type,
    title = r.title,
    text = r.text,
    url = r.url,
    file_name = r.fileName,
    linked_hierarchy_id = r.linkedHierarchyId,
    linked_step_id = r.linkedStepId,
    created_at = r.createdAt?.raw,
)

internal fun ExposureMaterialsQueries.updateRecord(r: ExposureMaterial) = update(
    type = r.type,
    title = r.title,
    text = r.text,
    url = r.url,
    file_name = r.fileName,
    linked_hierarchy_id = r.linkedHierarchyId,
    linked_step_id = r.linkedStepId,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in exposure_materials without an id" },
)

/** A row in `exposure_reflections`. */
data class ExposureReflection(
    val id: Long? = null,
    val datetime: DartTimestamp? = null,
    val whatHappened: String? = null,
    val ocdPredicted: String? = null,
    val actuallyHappened: String? = null,
    val whatILearned: String? = null,
    val doDifferently: String? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Exposure_reflections.toRecord() = ExposureReflection(
    id = id,
    datetime = datetime?.let(::DartTimestamp),
    whatHappened = what_happened,
    ocdPredicted = ocd_predicted,
    actuallyHappened = actually_happened,
    whatILearned = what_i_learned,
    doDifferently = do_differently,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun ExposureReflectionsQueries.insertRecord(r: ExposureReflection) = insert(
    datetime = r.datetime?.raw,
    what_happened = r.whatHappened,
    ocd_predicted = r.ocdPredicted,
    actually_happened = r.actuallyHappened,
    what_i_learned = r.whatILearned,
    do_differently = r.doDifferently,
    created_at = r.createdAt?.raw,
)

internal fun ExposureReflectionsQueries.updateRecord(r: ExposureReflection) = update(
    datetime = r.datetime?.raw,
    what_happened = r.whatHappened,
    ocd_predicted = r.ocdPredicted,
    actually_happened = r.actuallyHappened,
    what_i_learned = r.whatILearned,
    do_differently = r.doDifferently,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in exposure_reflections without an id" },
)

/** A row in `exposure_steps`. */
data class ExposureStep(
    val id: Long? = null,
    val hierarchyId: Long? = null,
    val orderIndex: Long? = null,
    val description: String? = null,
    val difficulty: Long? = null,
    val anxietyRating: Long? = null,
    val status: Long? = null,
    val completedAt: DartTimestamp? = null,
)

internal fun Exposure_steps.toRecord() = ExposureStep(
    id = id,
    hierarchyId = hierarchy_id,
    orderIndex = order_index,
    description = description,
    difficulty = difficulty,
    anxietyRating = anxiety_rating,
    status = status,
    completedAt = completed_at?.let(::DartTimestamp),
)

internal fun ExposureStepsQueries.insertRecord(r: ExposureStep) = insert(
    hierarchy_id = r.hierarchyId,
    order_index = r.orderIndex,
    description = r.description,
    difficulty = r.difficulty,
    anxiety_rating = r.anxietyRating,
    status = r.status,
    completed_at = r.completedAt?.raw,
)

internal fun ExposureStepsQueries.updateRecord(r: ExposureStep) = update(
    hierarchy_id = r.hierarchyId,
    order_index = r.orderIndex,
    description = r.description,
    difficulty = r.difficulty,
    anxiety_rating = r.anxietyRating,
    status = r.status,
    completed_at = r.completedAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in exposure_steps without an id" },
)

/** A row in `implementation_intentions`. */
data class ImplementationIntention(
    val id: Long? = null,
    val trigger: String? = null,
    val response: String? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Implementation_intentions.toRecord() = ImplementationIntention(
    id = id,
    trigger = trigger,
    response = response,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun ImplementationIntentionsQueries.insertRecord(r: ImplementationIntention) = insert(
    trigger = r.trigger,
    response = r.response,
    created_at = r.createdAt?.raw,
)

internal fun ImplementationIntentionsQueries.updateRecord(r: ImplementationIntention) = update(
    trigger = r.trigger,
    response = r.response,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in implementation_intentions without an id" },
)

/** A row in `journal`. */
data class JournalEntry(
    val id: Long? = null,
    val date: String? = null,
    val content: String? = null,
    val createdAt: DartTimestamp? = null,
    val updatedAt: DartTimestamp? = null,
) {
    companion object
}

internal fun Journal.toRecord() = JournalEntry(
    id = id,
    date = date,
    content = content,
    createdAt = created_at?.let(::DartTimestamp),
    updatedAt = updated_at?.let(::DartTimestamp),
)

internal fun JournalQueries.insertRecord(r: JournalEntry) = insert(
    date = r.date,
    content = r.content,
    created_at = r.createdAt?.raw,
    updated_at = r.updatedAt?.raw,
)

internal fun JournalQueries.updateRecord(r: JournalEntry) = update(
    date = r.date,
    content = r.content,
    created_at = r.createdAt?.raw,
    updated_at = r.updatedAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in journal without an id" },
)

/** A row in `ocd`. */
data class OcdEntry(
    val id: Long? = null,
    val type: Long? = null,
    val datetime: DartTimestamp? = null,
    val content: String? = null,
    val distressLevel: Long? = null,
    val response: String? = null,
    val actionTaken: String? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Ocd.toRecord() = OcdEntry(
    id = id,
    type = type,
    datetime = datetime?.let(::DartTimestamp),
    content = content,
    distressLevel = distress_level,
    response = response,
    actionTaken = action_taken,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun OcdQueries.insertRecord(r: OcdEntry) = insert(
    type = r.type,
    datetime = r.datetime?.raw,
    content = r.content,
    distress_level = r.distressLevel,
    response = r.response,
    action_taken = r.actionTaken,
    created_at = r.createdAt?.raw,
)

internal fun OcdQueries.updateRecord(r: OcdEntry) = update(
    type = r.type,
    datetime = r.datetime?.raw,
    content = r.content,
    distress_level = r.distressLevel,
    response = r.response,
    action_taken = r.actionTaken,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in ocd without an id" },
)

/** A row in `program_enrollments`. */
data class ProgramEnrollment(
    val id: Long? = null,
    val programId: String? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Program_enrollments.toRecord() = ProgramEnrollment(
    id = id,
    programId = program_id,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun ProgramEnrollmentsQueries.insertRecord(r: ProgramEnrollment) = insert(
    program_id = r.programId,
    created_at = r.createdAt?.raw,
)

internal fun ProgramEnrollmentsQueries.updateRecord(r: ProgramEnrollment) = update(
    program_id = r.programId,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in program_enrollments without an id" },
)

/** A row in `program_task_progress`. */
data class ProgramTaskProgress(
    val id: Long? = null,
    val enrollmentId: Long? = null,
    val weekIndex: Long? = null,
    val taskId: String? = null,
    val completedAt: DartTimestamp? = null,
)

internal fun Program_task_progress.toRecord() = ProgramTaskProgress(
    id = id,
    enrollmentId = enrollment_id,
    weekIndex = week_index,
    taskId = task_id,
    completedAt = completed_at?.let(::DartTimestamp),
)

internal fun ProgramTaskProgressQueries.insertRecord(r: ProgramTaskProgress) = insert(
    enrollment_id = r.enrollmentId,
    week_index = r.weekIndex,
    task_id = r.taskId,
    completed_at = r.completedAt?.raw,
)

internal fun ProgramTaskProgressQueries.updateRecord(r: ProgramTaskProgress) = update(
    enrollment_id = r.enrollmentId,
    week_index = r.weekIndex,
    task_id = r.taskId,
    completed_at = r.completedAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in program_task_progress without an id" },
)

/** A row in `response_prevention_logs`. */
data class ResponsePreventionLog(
    val id: Long? = null,
    val datetime: DartTimestamp? = null,
    val situation: String? = null,
    val outcome: Long? = null,
    val anxietyLevel: Long? = null,
    val note: String? = null,
    val linkedStepId: Long? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Response_prevention_logs.toRecord() = ResponsePreventionLog(
    id = id,
    datetime = datetime?.let(::DartTimestamp),
    situation = situation,
    outcome = outcome,
    anxietyLevel = anxiety_level,
    note = note,
    linkedStepId = linked_step_id,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun ResponsePreventionLogsQueries.insertRecord(r: ResponsePreventionLog) = insert(
    datetime = r.datetime?.raw,
    situation = r.situation,
    outcome = r.outcome,
    anxiety_level = r.anxietyLevel,
    note = r.note,
    linked_step_id = r.linkedStepId,
    created_at = r.createdAt?.raw,
)

internal fun ResponsePreventionLogsQueries.updateRecord(r: ResponsePreventionLog) = update(
    datetime = r.datetime?.raw,
    situation = r.situation,
    outcome = r.outcome,
    anxiety_level = r.anxietyLevel,
    note = r.note,
    linked_step_id = r.linkedStepId,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in response_prevention_logs without an id" },
)

/** A row in `uncertainty_log`. */
data class UncertaintyLog(
    val id: Long? = null,
    val datetime: DartTimestamp? = null,
    val exerciseId: String? = null,
    val willingness: Long? = null,
    val note: String? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Uncertainty_log.toRecord() = UncertaintyLog(
    id = id,
    datetime = datetime?.let(::DartTimestamp),
    exerciseId = exercise_id,
    willingness = willingness,
    note = note,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun UncertaintyLogQueries.insertRecord(r: UncertaintyLog) = insert(
    datetime = r.datetime?.raw,
    exercise_id = r.exerciseId,
    willingness = r.willingness,
    note = r.note,
    created_at = r.createdAt?.raw,
)

internal fun UncertaintyLogQueries.updateRecord(r: UncertaintyLog) = update(
    datetime = r.datetime?.raw,
    exercise_id = r.exerciseId,
    willingness = r.willingness,
    note = r.note,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in uncertainty_log without an id" },
)

/** A row in `urge_surf_sessions`. */
data class UrgeSurfSession(
    val id: Long? = null,
    val datetime: DartTimestamp? = null,
    val trigger: String? = null,
    val initialUrge: Long? = null,
    val peakUrge: Long? = null,
    val finalUrge: Long? = null,
    val durationSeconds: Long? = null,
    val note: String? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Urge_surf_sessions.toRecord() = UrgeSurfSession(
    id = id,
    datetime = datetime?.let(::DartTimestamp),
    trigger = trigger,
    initialUrge = initial_urge,
    peakUrge = peak_urge,
    finalUrge = final_urge,
    durationSeconds = duration_seconds,
    note = note,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun UrgeSurfSessionsQueries.insertRecord(r: UrgeSurfSession) = insert(
    datetime = r.datetime?.raw,
    trigger = r.trigger,
    initial_urge = r.initialUrge,
    peak_urge = r.peakUrge,
    final_urge = r.finalUrge,
    duration_seconds = r.durationSeconds,
    note = r.note,
    created_at = r.createdAt?.raw,
)

internal fun UrgeSurfSessionsQueries.updateRecord(r: UrgeSurfSession) = update(
    datetime = r.datetime?.raw,
    trigger = r.trigger,
    initial_urge = r.initialUrge,
    peak_urge = r.peakUrge,
    final_urge = r.finalUrge,
    duration_seconds = r.durationSeconds,
    note = r.note,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in urge_surf_sessions without an id" },
)

/** A row in `ybocs_assessments`. */
data class YbocsAssessment(
    val id: Long? = null,
    val datetime: DartTimestamp? = null,
    val obsessionScore: Long? = null,
    val compulsionScore: Long? = null,
    val totalScore: Long? = null,
    val severity: Long? = null,
    val itemScores: String? = null,
    val themes: String? = null,
    val symptoms: String? = null,
    val createdAt: DartTimestamp? = null,
)

internal fun Ybocs_assessments.toRecord() = YbocsAssessment(
    id = id,
    datetime = datetime?.let(::DartTimestamp),
    obsessionScore = obsession_score,
    compulsionScore = compulsion_score,
    totalScore = total_score,
    severity = severity,
    itemScores = item_scores,
    themes = themes,
    symptoms = symptoms,
    createdAt = created_at?.let(::DartTimestamp),
)

internal fun YbocsAssessmentsQueries.insertRecord(r: YbocsAssessment) = insert(
    datetime = r.datetime?.raw,
    obsession_score = r.obsessionScore,
    compulsion_score = r.compulsionScore,
    total_score = r.totalScore,
    severity = r.severity,
    item_scores = r.itemScores,
    themes = r.themes,
    symptoms = r.symptoms,
    created_at = r.createdAt?.raw,
)

internal fun YbocsAssessmentsQueries.updateRecord(r: YbocsAssessment) = update(
    datetime = r.datetime?.raw,
    obsession_score = r.obsessionScore,
    compulsion_score = r.compulsionScore,
    total_score = r.totalScore,
    severity = r.severity,
    item_scores = r.itemScores,
    themes = r.themes,
    symptoms = r.symptoms,
    created_at = r.createdAt?.raw,
    id = requireNotNull(r.id) { "Cannot update a row in ybocs_assessments without an id" },
)
