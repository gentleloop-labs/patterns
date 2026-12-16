package com.maskedsyntax.patterns.ui.practice

import androidx.annotation.DrawableRes
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.data.records.ErpExercisePlan

/**
 * `ErpExerciseTemplate`: the five built-in ERP exercises. [id] and [canonicalTitle] are
 * stored with plans and sessions (and in backups), so they never change; everything shown
 * is resolved from the ARB files through [key].
 */
enum class ErpTemplate(
    val id: String,
    val key: String,
    val canonicalTitle: String,
    val defaultSeconds: Int,
    @param:DrawableRes val icon: Int,
) {
    Checking("delay_checking", "delayChecking", "Delay Checking", 5 * 60, R.drawable.ic_clipboard),
    Reassurance("delay_reassurance", "delayReassurance", "Delay Reassurance Seeking", 10 * 60, R.drawable.ic_chat),
    Googling("delay_googling", "delayGoogling", "Delay Googling", 10 * 60, R.drawable.ic_search),
    Rumination("delay_rumination", "delayRumination", "Delay Rumination", 5 * 60, R.drawable.ic_replay),
    Washing("delay_washing", "delayWashing", "Delay Washing", 3 * 60, R.drawable.ic_drop);

    fun title(s: StringTable) = s.string("erpTemplateTitle", "template" to key)
    fun subtitle(s: StringTable) = s.string("erpTemplateSubtitle", "template" to key)
    fun why(s: StringTable) = s.string("erpTemplateWhy", "template" to key)
    fun prompt(s: StringTable, part: String) = s.string("erpTemplatePrompt", "key" to "$key$part")
    fun cues(s: StringTable) = (1..3).map { s.string("erpTemplateCue", "key" to "$key$it") }

    companion object {
        /** `_knownTemplateForId`. */
        fun known(id: String?): ErpTemplate? = entries.firstOrNull { it.id == id }

        /** `_templateForId`: unknown ids fall back to the first template. */
        fun of(id: String?): ErpTemplate = known(id) ?: Checking
    }
}

/** `_localizedExerciseTitle`: a built-in exercise's translated title, else what was stored. */
internal fun erpExerciseTitle(s: StringTable, exerciseId: String?, storedTitle: String?): String =
    ErpTemplate.known(exerciseId)?.title(s) ?: storedTitle.orEmpty()

/** The plan presets, as Flutter's `_DurationPicker._presets`. */
internal val erpDurationPresets = listOf(60, 300, 900)

/**
 * `_firstRunErpPlan`: a ready plan for first run's "practise responding differently", from
 * the gentlest template and two minutes, so a new user practises without writing a plan
 * first. Not saved; the session it produces has no plan id, as in Flutter.
 */
fun firstRunErpPlan(s: StringTable): ErpExercisePlan {
    val template = ErpTemplate.Reassurance
    val now = DartTimestamp.now()
    return ErpExercisePlan(
        exerciseId = template.id,
        exerciseTitle = template.canonicalTitle,
        triggerOrExposure = template.subtitle(s),
        fearPrediction = s.string("erpFirstRunPrediction"),
        preventionCommitment = template.cues(s).joinToString(" · "),
        defaultSeconds = 2L * 60,
        archived = 0,
        createdAt = now,
        updatedAt = now,
    )
}
