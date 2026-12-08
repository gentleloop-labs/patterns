package com.maskedsyntax.patterns.data.onboarding.paywall

import com.maskedsyntax.patterns.data.onboarding.PatternsTool
import com.maskedsyntax.patterns.data.onboarding.ProductInterest

/**
 * What the onboarding paywall highlights. Its only input is the explicit tool interests from
 * "Which tools are you most interested in exploring?": this package must never read the health
 * profile (diagnosis, themes, values, ERP experience), and `OnboardingPaywallContentTest`
 * checks that no file here imports it.
 *
 * Price, product and entitlement come from the purchase layer and are the same for everyone.
 */
enum class OnboardingPaywallVariant(val key: String) {
    Exposure("exposure"), Uncertainty("uncertainty"), Reflection("reflection"), Standard("standard"),
}

data class OnboardingPaywallContent(
    val variant: OnboardingPaywallVariant,
    /** The three Pro tools shown first, with previews. */
    val highlighted: List<PatternsTool>,
    /** Everything Pro includes, highlighted ones first. */
    val allTools: List<PatternsTool>,
) {
    /** ARB keys in `onboardingPaywallText`. */
    val headlineKey get() = "${variant.key}Headline"
    val bodyKey get() = "${variant.key}Body"

    companion object {
        private val groups = mapOf(
            OnboardingPaywallVariant.Exposure to setOf(
                ProductInterest.ExposurePractice, ProductInterest.CompulsionManagement, ProductInterest.GuidedExercises,
            ),
            OnboardingPaywallVariant.Uncertainty to setOf(
                ProductInterest.UncertaintyExercises, ProductInterest.BeliefExperiments,
            ),
            OnboardingPaywallVariant.Reflection to setOf(
                ProductInterest.JournalingReflection, ProductInterest.TrackingProgress, ProductInterest.Programs,
            ),
        )

        private val fixed = mapOf(
            OnboardingPaywallVariant.Exposure to listOf(
                PatternsTool.ExposureHierarchy, PatternsTool.ResponsePrevention, PatternsTool.PracticeActivity,
            ),
            OnboardingPaywallVariant.Reflection to listOf(
                PatternsTool.ReflectionJournal, PatternsTool.PracticeActivity, PatternsTool.StructuredPrograms,
            ),
            OnboardingPaywallVariant.Standard to listOf(
                PatternsTool.ExposureHierarchy, PatternsTool.UncertaintyTraining, PatternsTool.ReflectionJournal,
            ),
        )

        fun from(interests: Set<ProductInterest>): OnboardingPaywallContent {
            // The group with the most chosen interests wins; ties go to the earlier group.
            val variant = groups
                .map { (variant, members) -> variant to interests.count { it in members } }
                .filter { it.second > 0 }
                .maxByOrNull { it.second }
                ?.first ?: OnboardingPaywallVariant.Standard
            val highlighted = when (variant) {
                OnboardingPaywallVariant.Uncertainty -> {
                    // Uncertainty Training and Behavioral Experiments, then another explicitly chosen Pro tool.
                    val base = listOf(PatternsTool.UncertaintyTraining, PatternsTool.BehavioralExperiments)
                    val third = ProductInterest.entries.filter { it in interests }.flatMap { it.tools }
                        .firstOrNull { it.pro && it !in base } ?: PatternsTool.ExposureHierarchy
                    base + third
                }
                else -> fixed.getValue(variant)
            }
            return OnboardingPaywallContent(variant, highlighted, highlighted + (PatternsTool.proTools - highlighted.toSet()))
        }
    }
}
