import Foundation

/// User-facing suggestions from onboarding answers: the toolkit at the end of
/// onboarding and the tools Today highlights. Support only, never commercial:
/// the paywall does not use this.
///
/// OCD themes and personal values are deliberately not read here, so no
/// exposure is ever suggested from a theme alone.
public enum OnboardingRecommendations {
    private static let defaults: [PatternsTool] = [.journal, .compulsionDelay, .guidedErp, .copingLibrary]

    /// Every tool the answers point to, most specific first, without duplicates.
    private static func candidates(_ answers: OnboardingAnswers) -> [PatternsTool] {
        var list: [PatternsTool] = []
        switch answers[.bringsYou]?.first {
        case "compulsions": list.append(.compulsionDelay)
        case "understand": list.append(.ocdTracker)
        case "erp": list.append(.guidedErp)
        case "uncertainty": list.append(.uncertaintyTraining)
        case "track": list.append(.journal)
        default: break
        }
        switch answers[.erpFamiliarity]?.first {
        case "practise": list.append(.exposureHierarchy)
        case "heard", "new", "unsure": list.append(.guidedErp)
        default: break
        }
        switch answers[.diagnosis]?.first {
        case "suspect", "unsure": list.append(.ybocsSelfCheck)
        default: break
        }
        list += defaults
        var seen = Set<PatternsTool>()
        return list.filter { seen.insert($0).inserted }
    }

    /// The toolkit's cards: up to `count` tools. Without Pro the first card is
    /// always free and at most two Pro tools appear (they show the lock).
    public static func toolkit(_ answers: OnboardingAnswers, pro: Bool, count: Int = 4) -> [PatternsTool] {
        let all = candidates(answers)
        if pro { return Array(all.prefix(count)) }
        let paid = Set(all.filter(\.isPro).prefix(2))
        var picked = Array(all.filter { !$0.isPro || paid.contains($0) }.prefix(count))
        if let i = picked.firstIndex(where: { !$0.isPro }) {
            let firstFree = picked.remove(at: i)
            picked.insert(firstFree, at: 0)
        }
        return picked
    }

    /// Today's main suggestion for a new user: always a free tool.
    public static func hero(_ answers: OnboardingAnswers) -> PatternsTool { toolkit(answers, pro: false)[0] }

    /// "Suggested for you" on Today: one or two tools after the hero.
    public static func suggestions(_ answers: OnboardingAnswers, pro: Bool) -> [PatternsTool] {
        if answers.values.allSatisfy(\.isEmpty) { return [] }
        return Array(toolkit(answers, pro: pro).dropFirst().prefix(2))
    }
}
