package com.maskedsyntax.patterns.data.onboarding.paywall

import com.maskedsyntax.patterns.data.onboarding.PatternsTool

/**
 * What the onboarding paywall shows. It is the same for everyone: nothing from onboarding is an
 * input, so no answer can shape a purchase screen. `OnboardingStoresTest` checks that this
 * package never reads the onboarding answers.
 *
 * Price, product and entitlement come from the purchase layer.
 */
object OnboardingPaywallContent {
    /** The three Pro tools shown first, with previews. */
    val highlighted: List<PatternsTool> = listOf(
        PatternsTool.ExposureHierarchy, PatternsTool.UncertaintyTraining, PatternsTool.ReflectionJournal,
    )

    /** Everything Pro includes, the highlighted ones first. */
    val allTools: List<PatternsTool> = highlighted + (PatternsTool.proTools - highlighted.toSet())

    /** ARB keys in `onboardingPaywallText`. */
    const val HEADLINE_KEY = "standardHeadline"
    const val BODY_KEY = "standardBody"
}
