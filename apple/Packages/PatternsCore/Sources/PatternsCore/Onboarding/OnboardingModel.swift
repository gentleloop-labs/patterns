import Foundation

// The conversational onboarding, as data: questions, answers, the response
// each answer gets, and the order of screens. Nothing here draws UI or touches
// storage. It mirrors Android's `data/onboarding/OnboardingModel.kt` one to one,
// so both platforms ask the same questions and store the same ids. All copy is
// referenced by ARB select keys (`onboardingQuestionText`,
// `onboardingOptionText`, `onboardingResponseText`); the UI resolves them.

/// Every tool onboarding can name. `id` is the `recoveryToolTitle` select key where one exists.
public enum PatternsTool: String, CaseIterable, Sendable {
    case journal
    case ocdTracker
    case compulsionDelay
    case guidedErp
    case ybocsSelfCheck
    case copingLibrary
    case emergencyToolkit
    case practiceActivity = "recoveryMetrics"
    case exposureHierarchy
    case exposureMaterials
    case structuredPrograms
    case actionPlanner
    case implementationIntentions
    case urgeSurfing
    case responsePrevention
    case uncertaintyTraining
    case behavioralExperiments
    case reflectionJournal

    public var id: String { rawValue }

    public var isPro: Bool {
        switch self {
        case .journal, .ocdTracker, .compulsionDelay, .guidedErp, .ybocsSelfCheck, .copingLibrary, .emergencyToolkit:
            false
        default:
            true
        }
    }

    /// Everything Pro unlocks, in the order the paywall lists it.
    public static var proTools: [PatternsTool] { allCases.filter(\.isPro) }
}

/// Doodle poses onboarding uses; the UI maps them to its mascot poses.
public enum OnboardingPose: Sendable {
    case wave, neutral, think, rest, heart, journal, walk
}

/// Small static examples of real tools shown on some response screens.
public enum ToolPreview: CaseIterable, Sendable {
    case compulsionDelay, guidedErp, exposureHierarchy, responsePrevention
    case uncertaintyTraining, reflectionJournal, structuredPrograms, practiceActivity

    public var tool: PatternsTool {
        switch self {
        case .compulsionDelay: .compulsionDelay
        case .guidedErp: .guidedErp
        case .exposureHierarchy: .exposureHierarchy
        case .responsePrevention: .responsePrevention
        case .uncertaintyTraining: .uncertaintyTraining
        case .reflectionJournal: .reflectionJournal
        case .structuredPrograms: .structuredPrograms
        case .practiceActivity: .practiceActivity
        }
    }

    public static func of(_ tool: PatternsTool) -> ToolPreview? { allCases.first { $0.tool == tool } }
}

/// The questions, by their stored ids. Declared in the order they are asked.
public enum QuestionID: String, CaseIterable, Sendable {
    case bringsYou, erpFamiliarity, diagnosis, themes, values

    public var stored: String { rawValue }
}

/// One question. `options` are stored ids; `exclusive` options clear every
/// other selection (and are cleared by them). `optional` questions show Skip.
public struct OnboardingQuestion: Sendable, Equatable {
    public let id: QuestionID
    public let multi: Bool
    public let optional: Bool
    public let options: [String]
    public let exclusive: Set<String>

    init(_ id: QuestionID, multi: Bool, optional: Bool, options: [String], exclusive: Set<String> = []) {
        self.id = id; self.multi = multi; self.optional = optional; self.options = options; self.exclusive = exclusive
    }

    /// ARB keys: `onboardingQuestionText` title and hint, `onboardingOptionText` per option.
    public var titleKey: String { "\(id.stored)Title" }
    public var hintKey: String { "\(id.stored)Hint" }
    public func optionKey(_ option: String) -> String { "\(id.stored)_\(option)" }

    /// The selection after tapping `option`, applying single choice and exclusive options.
    public func toggle(_ current: [String], _ option: String) -> [String] {
        if !multi { return [option] }
        if current.contains(option) { return current.filter { $0 != option } }
        if exclusive.contains(option) { return [option] }
        return current.filter { !exclusive.contains($0) } + [option]
    }
}

/// A response screen: localized title and body keys, Doodle's pose and optional previews.
public struct OnboardingResponse: Sendable, Equatable {
    public let key: String
    public let pose: OnboardingPose
    public let previews: [ToolPreview]

    init(_ key: String, _ pose: OnboardingPose, _ previews: [ToolPreview] = []) {
        self.key = key; self.pose = pose; self.previews = previews
    }

    public var titleKey: String { "\(key)Title" }
    public var bodyKey: String { "\(key)Body" }
}

/// Answers by question; an absent or empty list means unanswered or skipped.
public typealias OnboardingAnswers = [QuestionID: [String]]

public enum OnboardingQuestions {
    public static let bringsYou = OnboardingQuestion(
        .bringsYou, multi: false, optional: false,
        options: ["compulsions", "understand", "erp", "uncertainty", "track", "exploring"]
    )
    public static let erpFamiliarity = OnboardingQuestion(
        .erpFamiliarity, multi: false, optional: false,
        options: ["practise", "heard", "new", "unsure"]
    )
    public static let diagnosis = OnboardingQuestion(
        .diagnosis, multi: false, optional: true,
        options: ["diagnosed", "suspect", "unsure", "private"]
    )
    public static let themes = OnboardingQuestion(
        .themes, multi: true, optional: true,
        options: [
            "contamination", "checking", "intrusive", "rumination", "relationship",
            "harm", "symmetry", "moral", "other", "unsure", "private",
        ],
        exclusive: ["unsure", "private"]
    )
    /// Optional through its own "I'd rather skip this" answer, so it shows no Skip button.
    public static let values = OnboardingQuestion(
        .values, multi: true, optional: false,
        options: ["people", "hobbies", "present", "newExperiences", "work", "littleThings", "other", "skip"],
        exclusive: ["skip"]
    )

    /// In the order they are asked.
    public static let all = [bringsYou, erpFamiliarity, diagnosis, themes, values]

    public static func of(_ id: QuestionID) -> OnboardingQuestion { all.first { $0.id == id }! }

    static func index(of id: QuestionID) -> Int { all.firstIndex { $0.id == id }! }

    /// The response to `answers` for question `id`, or nil when it was skipped.
    public static func responseFor(_ id: QuestionID, _ answers: [String]?) -> OnboardingResponse? {
        let options = of(id).options
        let picked = (answers ?? []).filter { options.contains($0) }
        guard let first = picked.first else { return nil }
        switch id {
        case .bringsYou:
            switch first {
            case "compulsions": return OnboardingResponse("brings_compulsions", .think, [.compulsionDelay])
            case "erp": return OnboardingResponse("brings_erp", .think, [.guidedErp])
            case "uncertainty": return OnboardingResponse("brings_uncertainty", .think, [.uncertaintyTraining])
            case "exploring": return OnboardingResponse("brings_exploring", .wave)
            default: return OnboardingResponse("brings_\(first)", .think)
            }
        case .erpFamiliarity:
            // The free practice is the example; the text names what Pro adds.
            if ["practise", "heard", "new"].contains(first) {
                return OnboardingResponse("erp_\(first)", .neutral, [.guidedErp])
            }
            return OnboardingResponse("erp_\(first)", .neutral)
        case .diagnosis:
            return OnboardingResponse("diagnosis_\(first)", .rest)
        case .themes:
            if picked.contains("unsure") { return OnboardingResponse("themes_unsure", .neutral) }
            if picked.contains("private") { return OnboardingResponse("themes_private", .neutral) }
            return OnboardingResponse("themes_some", .neutral)
        case .values:
            if picked.contains("skip") { return OnboardingResponse("values_skipped", .walk) }
            return OnboardingResponse("values_chosen", .heart)
        }
    }
}

/// One screen of the flow. `step` is the logical step (a question and its response share one).
public enum OnboardingScreen: Hashable, Sendable {
    case welcome
    case question(QuestionID)
    case response(QuestionID)
    case why
    case privacy
    case paywall
    case toolkit

    /// The step after the welcome and one step per question.
    public static var afterQuestions: Int { 2 + OnboardingQuestions.all.count }

    public var stored: String {
        switch self {
        case .welcome: "welcome"
        case let .question(id): "q:\(id.stored)"
        case let .response(id): "r:\(id.stored)"
        case .why: "why"
        case .privacy: "privacy"
        case .paywall: "paywall"
        case .toolkit: "toolkit"
        }
    }

    public var step: Int {
        switch self {
        case .welcome: 1
        case let .question(id), let .response(id): 2 + OnboardingQuestions.index(of: id)
        case .why: Self.afterQuestions
        case .privacy: Self.afterQuestions + 1
        case .paywall: Self.afterQuestions + 2
        case .toolkit: Self.afterQuestions + 3
        }
    }

    public static func fromStored(_ value: String?) -> OnboardingScreen? {
        guard let value else { return nil }
        switch value {
        case "welcome": return .welcome
        case "why": return .why
        case "privacy": return .privacy
        case "paywall": return .paywall
        case "toolkit": return .toolkit
        default:
            if value.hasPrefix("q:") { return QuestionID(rawValue: String(value.dropFirst(2))).map(OnboardingScreen.question) }
            if value.hasPrefix("r:") { return QuestionID(rawValue: String(value.dropFirst(2))).map(OnboardingScreen.response) }
            return nil
        }
    }
}

/// The order of screens. Pure: the same inputs always give the same path, so
/// Back, resuming after the app was closed and changed answers all agree.
///
/// - A response appears only after an answered question.
/// - `skippedPersonalisation` jumps from any question to Why.
/// - The paywall appears only when `paywallAvailable` (purchases work and Pro isn't owned).
public struct OnboardingPath: Sendable {
    public let answers: OnboardingAnswers
    public let skippedPersonalisation: Bool
    public let paywallAvailable: Bool
    public let screens: [OnboardingScreen]

    public init(answers: OnboardingAnswers, skippedPersonalisation: Bool, paywallAvailable: Bool) {
        self.answers = answers
        self.skippedPersonalisation = skippedPersonalisation
        self.paywallAvailable = paywallAvailable
        var screens: [OnboardingScreen] = [.welcome]
        if !skippedPersonalisation {
            for q in OnboardingQuestions.all {
                screens.append(.question(q.id))
                if OnboardingQuestions.responseFor(q.id, answers[q.id]) != nil { screens.append(.response(q.id)) }
            }
        }
        screens += [.why, .privacy]
        if paywallAvailable { screens.append(.paywall) }
        screens.append(.toolkit)
        self.screens = screens
    }

    /// Logical steps in this path: 10, or 9 without the paywall.
    public var totalSteps: Int { OnboardingScreen.toolkit.step - (paywallAvailable ? 0 : 1) }

    /// The step shown for `screen`; the toolkit is the last step either way.
    public func stepOf(_ screen: OnboardingScreen) -> Int { screen == .toolkit ? totalSteps : screen.step }

    public func next(_ screen: OnboardingScreen) -> OnboardingScreen? {
        guard let i = screens.firstIndex(of: screen), i + 1 < screens.count else { return nil }
        return screens[i + 1]
    }

    public func previous(_ screen: OnboardingScreen) -> OnboardingScreen? {
        guard let i = screens.firstIndex(of: screen), i > 0 else { return nil }
        return screens[i - 1]
    }

    /// Where a saved `screen` resumes: itself when still on the path, else its
    /// question (a response whose answer is gone), else Why (questions
    /// skipped), else the welcome.
    public func resume(_ screen: OnboardingScreen?) -> OnboardingScreen {
        guard let screen else { return .welcome }
        if screens.contains(screen) { return screen }
        if case let .response(id) = screen, screens.contains(.question(id)) { return .question(id) }
        if screen == .paywall { return .toolkit }
        if skippedPersonalisation { return .why }
        return .welcome
    }
}
