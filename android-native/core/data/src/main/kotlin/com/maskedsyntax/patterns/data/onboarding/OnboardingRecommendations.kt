package com.maskedsyntax.patterns.data.onboarding

/**
 * User-facing suggestions from onboarding answers: the toolkit at the end of onboarding and the
 * tools Today highlights. Support only, never commercial: the paywall does not use this.
 *
 * OCD themes and personal values are deliberately not read here, so no exposure is ever
 * suggested from a theme alone.
 */
object OnboardingRecommendations {
    private val defaults = listOf(
        PatternsTool.Journal, PatternsTool.CompulsionDelay, PatternsTool.GuidedErp, PatternsTool.CopingLibrary,
    )

    /** Every tool the answers point to, most specific first, without duplicates. */
    private fun candidates(answers: OnboardingAnswers): List<PatternsTool> = buildList {
        answers[QuestionId.Interests].orEmpty().mapNotNull(ProductInterest::fromStored).forEach { addAll(it.tools) }
        when (answers[QuestionId.BringsYou]?.firstOrNull()) {
            "compulsions" -> add(PatternsTool.CompulsionDelay)
            "understand" -> add(PatternsTool.OcdTracker)
            "erp" -> add(PatternsTool.GuidedErp)
            "uncertainty" -> add(PatternsTool.UncertaintyTraining)
            "track" -> add(PatternsTool.Journal)
        }
        when (answers[QuestionId.ErpFamiliarity]?.firstOrNull()) {
            "practise" -> add(PatternsTool.ExposureHierarchy)
            "heard", "new", "unsure" -> add(PatternsTool.GuidedErp)
        }
        when (answers[QuestionId.Diagnosis]?.firstOrNull()) {
            "suspect", "unsure" -> add(PatternsTool.YbocsSelfCheck)
        }
        addAll(defaults)
    }.distinct()

    /**
     * The toolkit's cards: up to [count] tools. Without Pro the first card is always free and at
     * most two Pro tools appear (they show the lock).
     */
    fun toolkit(answers: OnboardingAnswers, pro: Boolean, count: Int = 4): List<PatternsTool> {
        val all = candidates(answers)
        if (pro) return all.take(count)
        val free = all.filter { !it.pro }
        val paid = all.filter { it.pro }.take(2)
        val picked = all.filter { it in free || it in paid }.take(count).toMutableList()
        val firstFree = picked.first { !it.pro }
        picked.remove(firstFree)
        picked.add(0, firstFree)
        return picked
    }

    /** Today's main suggestion for a new user: always a free tool. */
    fun hero(answers: OnboardingAnswers): PatternsTool = toolkit(answers, pro = false).first()

    /** "Suggested for you" on Today: one or two tools after the hero. */
    fun suggestions(answers: OnboardingAnswers, pro: Boolean): List<PatternsTool> =
        if (answers.values.all { it.isEmpty() }) emptyList() else toolkit(answers, pro).drop(1).take(2)
}
