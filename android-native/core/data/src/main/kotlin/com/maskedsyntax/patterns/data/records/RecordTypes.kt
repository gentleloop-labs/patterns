package com.maskedsyntax.patterns.data.records

import com.maskedsyntax.patterns.data.codec.DartDateTime
import com.maskedsyntax.patterns.data.codec.JournalContent

// Typed views of stored numbers, with Flutter's rules (lib/models/models.dart):
// - enums are stored as the Dart enum's index; an index this build doesn't know reads as null
// - flags are written as 1/0 and read as `== 1`

enum class OcdType { Obsession, Compulsion }
enum class DelayOutcome { Resisted, Delayed, Performed }
enum class ExposureStepStatus { NotStarted, InProgress, Completed }
enum class ResponseOutcome { Resisted, Delayed, Partial, Performed }
enum class ExperimentStatus { Planned, Completed }
enum class MaterialType { Script, LoopTape, Image, Link }
enum class YbocsSeverity {
    Subclinical, Mild, Moderate, Severe, Extreme;

    companion object {
        /** Standard Goodman et al. bands for a 0 to 40 total. */
        fun forScore(total: Int): YbocsSeverity = when {
            total <= 7 -> Subclinical
            total <= 15 -> Mild
            total <= 23 -> Moderate
            total <= 31 -> Severe
            else -> Extreme
        }
    }
}

/** The stored value for an enum: its index, as Dart's `.index`. */
val Enum<*>.stored: Long get() = ordinal.toLong()

/** The stored value for a flag, as Dart's `flag ? 1 : 0`. */
val Boolean.stored: Long get() = if (this) 1L else 0L

private inline fun <reified E : Enum<E>> Long?.asEnum(): E? =
    this?.let { i -> enumValues<E>().getOrNull(i.toInt()).takeIf { i in 0..Int.MAX_VALUE } }

private fun Long?.isSet(): Boolean = this == 1L

val JournalEntry.body: JournalContent get() = JournalContent.fromStored(content.orEmpty())

/** The `yyyy-MM-dd` day key Flutter writes, in local time. */
fun JournalEntry.Companion.dayKey(date: java.time.LocalDate): String = DartDateTime.format(date.atStartOfDay()).substring(0, 10)

val OcdEntry.ocdType: OcdType? get() = type.asEnum()

val DelaySession.isCompleted: Boolean get() = completed.isSet()
val DelaySession.delayOutcome: DelayOutcome? get() = outcome.asEnum()

val ErpExercisePlan.isArchived: Boolean get() = archived.isSet()

val ErpExerciseSession.isCompleted: Boolean get() = completed.isSet()
val ErpExerciseSession.delayOutcome: DelayOutcome? get() = outcome.asEnum()

val ExposureHierarchy.isArchived: Boolean get() = archived.isSet()

val ExposureStep.stepStatus: ExposureStepStatus? get() = status.asEnum()

val ResponsePreventionLog.responseOutcome: ResponseOutcome? get() = outcome.asEnum()

val BehavioralExperiment.experimentStatus: ExperimentStatus? get() = status.asEnum()

val ActionPlan.isCompleted: Boolean get() = completed.isSet()

val ExposureMaterial.materialType: MaterialType? get() = type.asEnum()

val YbocsAssessment.severityBand: YbocsSeverity? get() = severity.asEnum()

/** The ten 0 to 4 item scores, from the comma-separated column. */
val YbocsAssessment.itemScoreList: List<Int>
    get() = splitIds(itemScores).mapNotNull { it.trim().toIntOrNull() }

/** Symptom category ids. */
val YbocsAssessment.themeList: List<String> get() = splitIds(themes)

/** Symptom item ids. */
val YbocsAssessment.symptomList: List<String> get() = splitIds(symptoms)

/** Dart's `_splitIds`: trimmed, empty means none, otherwise split on commas as-is. */
private fun splitIds(raw: String?): List<String> {
    val s = raw?.trim().orEmpty()
    return if (s.isEmpty()) emptyList() else s.split(",")
}

/** Dart's `join(',')` for the Y-BOCS list columns. */
fun List<Any>.toStoredList(): String = joinToString(",")
