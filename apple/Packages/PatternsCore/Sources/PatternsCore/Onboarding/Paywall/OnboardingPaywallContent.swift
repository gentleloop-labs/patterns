import Foundation

/// What the onboarding paywall shows. It is the same for everyone: nothing from
/// onboarding is an input, so no answer can shape a purchase screen.
/// `OnboardingStoreTests` checks that this folder never reads the answers.
///
/// Price, product and entitlement come from the purchase layer.
public enum OnboardingPaywallContent {
    /// The three Pro tools shown first, with previews.
    public static let highlighted: [PatternsTool] = [.exposureHierarchy, .uncertaintyTraining, .reflectionJournal]

    /// Everything Pro includes, the highlighted ones first.
    public static var allTools: [PatternsTool] { highlighted + PatternsTool.proTools.filter { !highlighted.contains($0) } }

    /// ARB keys in `onboardingPaywallText`.
    public static let headlineKey = "standardHeadline"
    public static let bodyKey = "standardBody"
}
