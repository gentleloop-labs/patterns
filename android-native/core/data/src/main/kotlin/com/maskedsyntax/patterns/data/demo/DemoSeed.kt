package com.maskedsyntax.patterns.data.demo

import com.maskedsyntax.patterns.data.PatternsRepository
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.DelayOutcome
import com.maskedsyntax.patterns.data.records.DelaySession
import com.maskedsyntax.patterns.data.records.ErpExercisePlan
import com.maskedsyntax.patterns.data.records.ErpExerciseSession
import com.maskedsyntax.patterns.data.records.ExposureHierarchy
import com.maskedsyntax.patterns.data.records.ExposureStep
import com.maskedsyntax.patterns.data.records.ExposureStepStatus
import com.maskedsyntax.patterns.data.records.JournalEntry
import com.maskedsyntax.patterns.data.records.OcdEntry
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.ResponseOutcome
import com.maskedsyntax.patterns.data.records.ResponsePreventionLog
import com.maskedsyntax.patterns.data.records.UrgeSurfSession
import com.maskedsyntax.patterns.data.records.dayKey
import com.maskedsyntax.patterns.data.records.stored
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime

/**
 * Port of `lib/services/demo_seed_service.dart`: sixty days of sample data so the
 * dashboards have something to show on a fresh emulator. The caller runs it only in debug
 * builds and only when `debugSeedEnabled` is on; it never writes over existing data.
 *
 * One difference: days are counted on the calendar (Dart subtracts 24-hour durations, so
 * across a DST change its times shift by an hour).
 */
class DemoSeed(private val repository: PatternsRepository, private val now: () -> LocalDateTime = LocalDateTime::now) {

    /** Returns true when it wrote the sample data. */
    suspend fun seedIfEmpty(): Boolean {
        val hasData = repository.journalEntries().first().isNotEmpty() ||
            repository.ocdEntries().first().isNotEmpty() ||
            repository.delaySessions().first().isNotEmpty() ||
            repository.erpSessions().first().isNotEmpty() ||
            repository.exposureSteps().first().isNotEmpty() ||
            repository.responsePreventionLogs().first().isNotEmpty() ||
            repository.urgeSurfSessions().first().isNotEmpty()
        if (hasData) return false

        val today = now().toLocalDate().atTime(9, 0)

        for (i in 59 downTo 0) if (i in JOURNAL_DAYS) repository.upsertJournalEntry(journal(today, i))
        for (i in 58 downTo 0 step 2) repository.insertOcdEntry(ocd(today, i))
        for (day in listOf(27, 24, 21, 18, 15, 12, 9, 6, 4, 2, 1)) repository.insertDelaySession(delay(today, day))

        val checkingPlanId = repository.insertErpPlan(
            plan(
                today,
                exerciseId = "delay_checking",
                title = "Delay checking",
                exposure = "Leave the apartment after checking the door once.",
                commitment = "No rechecking for the planned window.",
            ),
        ).id!!
        val contaminationPlanId = repository.insertErpPlan(
            plan(
                today,
                exerciseId = "contamination_response_prevention",
                title = "Sit with contamination doubt",
                exposure = "Touch a shared surface and wait before washing.",
                commitment = "Let uncertainty be present without resetting.",
            ),
        ).id!!
        for (day in listOf(25, 22, 19, 16, 13, 10, 7, 5, 3, 0)) {
            repository.insertErpSession(erp(today, day, checkingPlanId, "Delay checking"))
        }
        for (day in listOf(26, 20, 14, 8, 2)) {
            repository.insertErpSession(erp(today, day, contaminationPlanId, "Sit with contamination doubt", contamination = true))
        }

        repository.insertExposureHierarchy(
            ExposureHierarchy(
                title = "Checking ladder",
                theme = "Checking",
                archived = false.stored,
                createdAt = stamp(today.minusDays(35)),
                updatedAt = stamp(today),
            ),
            listOf(
                exposureStep(today, 0, "Check the front door once", 3, 4, 24),
                exposureStep(today, 1, "Leave home without a photo", 5, 6, 17),
                exposureStep(today, 2, "Go to bed without one last recheck", 6, 7, 9),
                exposureStep(today, 3, "Let a lock doubt pass for one hour", 8, 8, 1),
            ),
        )

        for (day in listOf(23, 18, 11, 6, 3, 1)) repository.insertResponsePreventionLog(response(today, day))
        for (day in listOf(28, 21, 15, 10, 4, 0)) repository.insertUrgeSurfSession(surf(today, day))
        return true
    }

    private fun journal(today: LocalDateTime, daysAgo: Int): JournalEntry {
        val date = today.minusDays(daysAgo.toLong())
        val theme = THEMES[daysAgo % THEMES.size]
        val content = if (daysAgo < 30) {
            "I noticed the $theme thought show up today and practiced letting uncertainty be there. The urge was real, but I delayed the compulsion and came back to what mattered. Checking felt less sticky after a few minutes."
        } else {
            "The $theme fear felt loud today. I kept looking for certainty and noticed how reassurance only helped for a moment. I want to practise response prevention next time instead of trying to solve the doubt."
        }
        return JournalEntry(
            date = JournalEntry.dayKey(date.toLocalDate()),
            content = content,
            createdAt = stamp(date),
            updatedAt = stamp(date.plusMinutes(12)),
        )
    }

    private fun ocd(today: LocalDateTime, daysAgo: Int): OcdEntry {
        val date = today.minusDays(daysAgo.toLong()).plusHours(2)
        val recent = daysAgo < 30
        val theme = THEMES[daysAgo % THEMES.size]
        val distress = if (recent) listOf(5, 4, 6, 3, 4, 5)[daysAgo % 6] else listOf(8, 7, 9, 8, 6, 7)[daysAgo % 6]
        val type = if (daysAgo % 3 == 0) OcdType.Compulsion else OcdType.Obsession
        return OcdEntry(
            type = type.stored,
            datetime = stamp(date),
            content = when (theme) {
                "contamination" -> "What if my hands are contaminated with germs?"
                "checking" -> "What if the door lock or stove is not safe?"
                "harm" -> "What if I somehow harm someone by being careless?"
                "health" -> "What if this symptom means a serious health problem?"
                "uncertainty" -> "What if I never get certainty and stay stuck?"
                else -> "What if this relationship doubt means something important?"
            },
            distressLevel = distress.toLong(),
            response = if (recent) {
                "Labeled it as OCD, allowed the doubt, and returned to the day."
            } else {
                "Asked for reassurance and mentally reviewed it for a while."
            },
            actionTaken = if (type == OcdType.Compulsion) {
                if (recent) "Delayed checking for 15 minutes" else "Checked repeatedly"
            } else {
                null
            },
            createdAt = stamp(date),
        )
    }

    private fun delay(today: LocalDateTime, daysAgo: Int): DelaySession {
        val date = today.minusDays(daysAgo.toLong()).plusHours(5)
        val before = listOf(7, 8, 6, 7, 5)[daysAgo % 5]
        val after = (before - listOf(2, 3, 2, 4, 1)[daysAgo % 5]).coerceIn(1, 9)
        val shortened = daysAgo % 4 == 0
        return DelaySession(
            compulsion = if (daysAgo % 2 == 0) "Checking the lock" else "Seeking reassurance",
            plannedSeconds = 900,
            actualSeconds = if (shortened) 720 else 900,
            completed = (!shortened).stored,
            urgeBefore = before.toLong(),
            urgeAfter = after.toLong(),
            outcome = (if (shortened) DelayOutcome.Delayed else DelayOutcome.Resisted).stored,
            note = "The urge rose, peaked, and softened when I stopped feeding it.",
            createdAt = stamp(date),
        )
    }

    private fun plan(
        today: LocalDateTime,
        exerciseId: String,
        title: String,
        exposure: String,
        commitment: String,
    ) = ErpExercisePlan(
        exerciseId = exerciseId,
        exerciseTitle = title,
        triggerOrExposure = exposure,
        fearPrediction = "Anxiety will stay high unless I do the compulsion.",
        preventionCommitment = commitment,
        defaultSeconds = 900,
        archived = false.stored,
        createdAt = stamp(today.minusDays(40)),
        updatedAt = stamp(today),
    )

    private fun erp(
        today: LocalDateTime,
        daysAgo: Int,
        planId: Long,
        title: String,
        contamination: Boolean = false,
    ): ErpExerciseSession {
        val date = today.minusDays(daysAgo.toLong()).plusHours(7)
        return ErpExerciseSession(
            planId = planId,
            exerciseId = if (contamination) "contamination_response_prevention" else "delay_checking",
            exerciseTitle = title,
            triggerOrExposure = if (contamination) {
                "Touched a shared surface and waited before washing."
            } else {
                "Left after checking once and resisted rechecking."
            },
            fearPrediction = "I will feel unsafe until I neutralize the feeling.",
            preventionCommitment = "No reassurance, no extra checking, no reset.",
            plannedSeconds = 900,
            actualSeconds = 900,
            completed = true.stored,
            anxietyBefore = if (contamination) 7 else 6,
            anxietyAfter = if (daysAgo < 10) 3 else 4,
            outcome = DelayOutcome.Resisted.stored,
            whatHappened = "The anxiety moved around, then dropped without a ritual.",
            learning = "The feeling can change without certainty.",
            note = "Good practice session.",
            createdAt = stamp(date),
        )
    }

    private fun exposureStep(
        today: LocalDateTime,
        index: Int,
        description: String,
        difficulty: Int,
        anxiety: Int,
        completedDaysAgo: Int,
    ) = ExposureStep(
        orderIndex = index.toLong(),
        description = description,
        difficulty = difficulty.toLong(),
        anxietyRating = anxiety.toLong(),
        status = ExposureStepStatus.Completed.stored,
        completedAt = stamp(today.minusDays(completedDaysAgo.toLong())),
    )

    private fun response(today: LocalDateTime, daysAgo: Int): ResponsePreventionLog {
        val date = today.minusDays(daysAgo.toLong()).plusHours(4)
        return ResponsePreventionLog(
            datetime = stamp(date),
            situation = "Wanted reassurance about a checking doubt.",
            outcome = (if (daysAgo % 3 == 0) ResponseOutcome.Delayed else ResponseOutcome.Resisted).stored,
            anxietyLevel = listOf(5, 4, 6, 3)[daysAgo % 4].toLong(),
            note = "Let the uncertainty sit without trying to close the loop.",
            createdAt = stamp(date),
        )
    }

    private fun surf(today: LocalDateTime, daysAgo: Int): UrgeSurfSession {
        val date = today.minusDays(daysAgo.toLong()).plusHours(6)
        val initial = listOf(6, 7, 5, 8)[daysAgo % 4]
        return UrgeSurfSession(
            datetime = stamp(date),
            trigger = "Urge to check until it feels just right.",
            initialUrge = initial.toLong(),
            peakUrge = (initial + 1).coerceIn(0, 10).toLong(),
            finalUrge = (initial - 3).coerceIn(1, 9).toLong(),
            durationSeconds = 720,
            note = "The wave passed more quickly than expected.",
            createdAt = stamp(date),
        )
    }

    private fun stamp(at: LocalDateTime) = DartTimestamp.of(at)

    private companion object {
        val JOURNAL_DAYS = setOf(
            59, 57, 55, 52, 49, 46, 43, 40, 37, 34, 31, 29, 28, 27, 25, 24, 22,
            21, 20, 18, 17, 15, 14, 13, 11, 10, 8, 7, 6, 4, 3, 2, 1, 0,
        )
        val THEMES = listOf("checking", "contamination", "harm", "health", "uncertainty", "relationship")
    }
}
