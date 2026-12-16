package com.maskedsyntax.patterns.ui.practice

/**
 * `ybocs_content.dart`: the self-check's questions and symptom checklist. The ids are what
 * assessments store (scores in question order, category and symptom ids), so they never
 * change; every label comes from the ARB files.
 */
internal enum class YbocsDimension { Obsessions, Compulsions }

internal data class YbocsQuestion(val id: String, val dimension: YbocsDimension)

internal data class YbocsCategory(val id: String, val kind: YbocsDimension, val items: List<String>)

internal val ybocsQuestions: List<YbocsQuestion> =
    listOf("o_time", "o_interfere", "o_distress", "o_resist", "o_control").map { YbocsQuestion(it, YbocsDimension.Obsessions) } +
        listOf("c_time", "c_interfere", "c_distress", "c_resist", "c_control").map { YbocsQuestion(it, YbocsDimension.Compulsions) }

internal val ybocsCategories: List<YbocsCategory> = listOf(
    YbocsCategory("aggressive", YbocsDimension.Obsessions, listOf("agg_harm_self", "agg_harm_others", "agg_violent", "agg_blurt", "agg_impulse", "agg_responsible")),
    YbocsCategory("contamination", YbocsDimension.Obsessions, listOf("con_dirt", "con_bodily", "con_chemicals", "con_ill", "con_spread", "con_sticky")),
    YbocsCategory("sexual", YbocsDimension.Obsessions, listOf("sex_forbidden", "sex_others", "sex_orientation", "sex_aggressive")),
    YbocsCategory("hoarding_obs", YbocsDimension.Obsessions, listOf("hoard_discard", "hoard_value")),
    YbocsCategory("religious", YbocsDimension.Obsessions, listOf("rel_sacrilege", "rel_rightwrong", "rel_punish")),
    YbocsCategory("symmetry_obs", YbocsDimension.Obsessions, listOf("sym_even", "sym_exact", "sym_incomplete")),
    YbocsCategory("somatic", YbocsDimension.Obsessions, listOf("som_illness", "som_body")),
    YbocsCategory("misc_obs", YbocsDimension.Obsessions, listOf("misc_know", "misc_saywrong", "misc_lucky", "misc_sounds", "misc_lose")),
    YbocsCategory("washing", YbocsDimension.Compulsions, listOf("wash_hands", "wash_shower", "wash_clean", "wash_avoid")),
    YbocsCategory("checking", YbocsDimension.Compulsions, listOf("chk_locks", "chk_harm", "chk_mistake", "chk_body")),
    YbocsCategory("repeating", YbocsDimension.Compulsions, listOf("rep_reread", "rep_routine", "rep_untilright")),
    YbocsCategory("counting", YbocsDimension.Compulsions, listOf("cnt_count", "cnt_numbers")),
    YbocsCategory("ordering", YbocsDimension.Compulsions, listOf("ord_arrange", "ord_align")),
    YbocsCategory("misc_comp", YbocsDimension.Compulsions, listOf("mc_mental", "mc_reassure", "mc_touch", "mc_lists", "mc_avoid")),
)
