import Foundation

/// Onboarding state, local to the device, in the same `flutter.`-prefixed
/// preferences as every other setting (Android uses the same keys):
///
/// - `HealthProfileStore`: what someone shared about themselves. Used only for
///   support (Today, the toolkit), never for commerce or analytics; the
///   onboarding paywall has no input.
/// - `OnboardingProgress`: where the flow is, so it resumes after the app is closed.
public enum OnboardingKeys {
    public static let version = "onb_version"
    public static let screen = "onb_screen"
    public static let completed = "onb_completed"
    public static let skippedPersonalisation = "onb_skippedPersonalisation"
    public static let inviteDismissed = "onb_inviteDismissed"
    public static let valuesReminders = "onb_profile_valuesReminders"
    public static func profile(_ id: QuestionID) -> String { "onb_profile_\(id.stored)" }

    /// The onboarding this build shows; bump when the questions change meaningfully.
    public static let currentVersion = 1
}

public final class HealthProfileStore: @unchecked Sendable {
    private let prefs: FlutterPreferences

    public init(_ prefs: FlutterPreferences) { self.prefs = prefs }

    public func answers() -> OnboardingAnswers {
        Dictionary(uniqueKeysWithValues: QuestionID.allCases.map { ($0, prefs.stringList(OnboardingKeys.profile($0)) ?? []) })
    }

    public func set(_ id: QuestionID, _ values: [String]) {
        prefs.set(values, for: OnboardingKeys.profile(id))
    }

    /// Whether values may appear on Today and before exercises. On until turned off.
    public var valuesRemindersEnabled: Bool {
        get { prefs.bool(OnboardingKeys.valuesReminders) ?? true }
        set { prefs.set(newValue, for: OnboardingKeys.valuesReminders) }
    }

    /// The chosen values, without "something else" or "skip", which can't be shown back.
    public func shownValues() -> [String] {
        (answers()[.values] ?? []).filter { $0 != "other" && $0 != "skip" }
    }

    public var isEmpty: Bool { answers().values.allSatisfy(\.isEmpty) }

    public func clear() {
        for id in QuestionID.allCases { prefs.remove(OnboardingKeys.profile(id)) }
        prefs.remove(OnboardingKeys.valuesReminders)
    }
}

public final class OnboardingProgress: @unchecked Sendable {
    private let prefs: FlutterPreferences

    public init(_ prefs: FlutterPreferences) { self.prefs = prefs }

    public var screen: OnboardingScreen? {
        get { OnboardingScreen.fromStored(prefs.string(OnboardingKeys.screen)) }
        set {
            if let newValue { prefs.set(newValue.stored, for: OnboardingKeys.screen) } else { prefs.remove(OnboardingKeys.screen) }
        }
    }

    public var completed: Bool {
        get { prefs.bool(OnboardingKeys.completed) ?? false }
        set { prefs.set(newValue, for: OnboardingKeys.completed) }
    }

    public var skippedPersonalisation: Bool {
        get { prefs.bool(OnboardingKeys.skippedPersonalisation) ?? false }
        set { prefs.set(newValue, for: OnboardingKeys.skippedPersonalisation) }
    }

    /// The "Make Patterns yours" card on Today was dismissed; it never comes back.
    public var inviteDismissed: Bool {
        get { prefs.bool(OnboardingKeys.inviteDismissed) ?? false }
        set { prefs.set(newValue, for: OnboardingKeys.inviteDismissed) }
    }

    /// Runs at every launch before the root decides what to show. The first
    /// time it runs, an install that already finished first run (`hasStarted`)
    /// is marked complete, so existing users never see the new onboarding.
    public func applyLaunchMigration(hasStarted: Bool) {
        if prefs.int(OnboardingKeys.version) != nil { return }
        prefs.set(OnboardingKeys.currentVersion, for: OnboardingKeys.version)
        if hasStarted { prefs.set(true, for: OnboardingKeys.completed) }
    }

    /// Start again from the welcome (Settings › Show welcome); answers are kept.
    public func restart() {
        prefs.remove(OnboardingKeys.screen)
        prefs.remove(OnboardingKeys.skippedPersonalisation)
        prefs.set(false, for: OnboardingKeys.completed)
    }
}
