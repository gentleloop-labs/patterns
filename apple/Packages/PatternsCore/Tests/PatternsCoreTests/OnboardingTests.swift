import Foundation
import Testing
@testable import PatternsCore

/// Mirrors Android's `OnboardingModelTest`, `OnboardingStoresTest` and
/// `ValuesReminderTest`, so both apps' onboarding behaves the same.
@Suite("Onboarding model")
struct OnboardingModelTests {
    func path(_ answers: OnboardingAnswers = [:], skipped: Bool = false, paywall: Bool = true) -> OnboardingPath {
        OnboardingPath(answers: answers, skippedPersonalisation: skipped, paywallAvailable: paywall)
    }

    @Test("every option of every question has a response")
    func everyOptionHasAResponse() {
        for q in OnboardingQuestions.all {
            for option in q.options {
                #expect(OnboardingQuestions.responseFor(q.id, [option]) != nil, "\(q.id) / \(option)")
            }
        }
    }

    @Test("unanswered questions have no response")
    func unanswered() {
        for q in OnboardingQuestions.all {
            #expect(OnboardingQuestions.responseFor(q.id, nil) == nil)
            #expect(OnboardingQuestions.responseFor(q.id, []) == nil)
            #expect(OnboardingQuestions.responseFor(q.id, ["not-an-option"]) == nil)
        }
    }

    @Test("responses depend on the answer")
    func responsesDependOnTheAnswer() {
        func key(_ id: QuestionID, _ a: String...) -> String? { OnboardingQuestions.responseFor(id, a)?.key }
        #expect(key(.bringsYou, "compulsions") == "brings_compulsions")
        #expect(key(.bringsYou, "exploring") == "brings_exploring")
        #expect(key(.erpFamiliarity, "practise") == "erp_practise")
        #expect(key(.diagnosis, "suspect") == "diagnosis_suspect")
        #expect(key(.themes, "checking", "harm") == "themes_some")
        #expect(key(.themes, "unsure") == "themes_unsure")
        #expect(key(.themes, "private") == "themes_private")
        #expect(key(.values, "people") == "values_chosen")
        #expect(key(.values, "skip") == "values_skipped")
    }

    @Test("ERP responses show the free Guided ERP")
    func erpPreviewsAreFree() {
        for answer in ["practise", "heard", "new"] {
            #expect(OnboardingQuestions.responseFor(.erpFamiliarity, [answer])?.previews == [.guidedErp])
        }
        let compulsions = OnboardingQuestions.responseFor(.bringsYou, ["compulsions"])
        #expect(compulsions?.previews.count == 1)
        #expect(compulsions?.previews.first?.tool.isPro == false)
    }

    @Test("exclusive options replace and are replaced")
    func exclusiveOptions() {
        let themes = OnboardingQuestions.themes
        var s = themes.toggle([], "checking")
        s = themes.toggle(s, "harm")
        #expect(s == ["checking", "harm"])
        s = themes.toggle(s, "unsure")
        #expect(s == ["unsure"])
        s = themes.toggle(s, "private")
        #expect(s == ["private"])
        s = themes.toggle(s, "checking")
        #expect(s == ["checking"])
        s = themes.toggle(s, "checking")
        #expect(s.isEmpty)
    }

    @Test("single choice replaces")
    func singleChoice() {
        #expect(OnboardingQuestions.bringsYou.toggle(["compulsions"], "erp") == ["erp"])
    }

    @Test("the path has responses only for answered questions")
    func fullPath() {
        let p = path([.bringsYou: ["erp"], .values: ["skip"]])
        #expect(p.screens == [
            .welcome,
            .question(.bringsYou), .response(.bringsYou),
            .question(.erpFamiliarity),
            .question(.diagnosis),
            .question(.themes),
            .question(.values), .response(.values),
            .why, .privacy, .paywall, .toolkit,
        ])
    }

    @Test("steps count logical steps, not screens")
    func steps() {
        let p = path([.bringsYou: ["erp"]])
        #expect(p.stepOf(.welcome) == 1)
        #expect(p.stepOf(.question(.bringsYou)) == 2)
        #expect(p.stepOf(.response(.bringsYou)) == 2)
        #expect(p.stepOf(.question(.values)) == 6)
        #expect(p.stepOf(.why) == 7)
        #expect(p.stepOf(.privacy) == 8)
        #expect(p.stepOf(.paywall) == 9)
        #expect(p.stepOf(.toolkit) == 10)
        #expect(p.totalSteps == 10)
    }

    @Test("without purchases the paywall is skipped and steps adjust")
    func noPaywall() {
        let p = path(paywall: false)
        #expect(!p.screens.contains(.paywall))
        #expect(p.totalSteps == 9)
        #expect(p.stepOf(.toolkit) == 9)
        #expect(p.next(.privacy) == .toolkit)
    }

    @Test("skipping personalisation goes straight to Why")
    func skipping() {
        let p = path(skipped: true)
        #expect(p.screens == [.welcome, .why, .privacy, .paywall, .toolkit])
        #expect(p.resume(.question(.themes)) == .why)
    }

    @Test("changing an answer recalculates its response")
    func changedAnswer() {
        #expect(OnboardingQuestions.responseFor(.bringsYou, ["erp"])?.key != OnboardingQuestions.responseFor(.bringsYou, ["track"])?.key)
    }

    @Test("resume falls back sensibly")
    func resume() {
        let p = path([.bringsYou: ["erp"]])
        #expect(p.resume(nil) == .welcome)
        #expect(p.resume(.response(.bringsYou)) == .response(.bringsYou))
        // The answer is gone: back to its question.
        #expect(p.resume(.response(.diagnosis)) == .question(.diagnosis))
        #expect(path(paywall: false).resume(.paywall) == .toolkit)
    }

    @Test("screens round-trip through storage")
    func storedRoundTrip() {
        let answers = Dictionary(uniqueKeysWithValues: OnboardingQuestions.all.map { ($0.id, [$0.options[0]]) })
        for s in path(answers).screens { #expect(OnboardingScreen.fromStored(s.stored) == s) }
        #expect(OnboardingScreen.fromStored("q:nope") == nil)
    }

    @Test("the toolkit starts with a free tool and caps Pro")
    func toolkit() {
        let answers: OnboardingAnswers = [.bringsYou: ["uncertainty"], .erpFamiliarity: ["practise"]]
        let free = OnboardingRecommendations.toolkit(answers, pro: false)
        #expect(free.first?.isPro == false)
        #expect(free.filter { $0.isPro }.count <= 2)
        #expect(free.count == 4)
        #expect(OnboardingRecommendations.toolkit(answers, pro: true).first == .uncertaintyTraining)
    }

    @Test("recommendations follow answers and ignore themes and values")
    func recommendations() {
        #expect(OnboardingRecommendations.toolkit([.diagnosis: ["suspect"]], pro: false).contains(.ybocsSelfCheck))
        #expect(OnboardingRecommendations.hero([.erpFamiliarity: ["new"]]) == .guidedErp)
        let onlyThemes: OnboardingAnswers = [.themes: ["contamination"], .values: ["people"]]
        #expect(OnboardingRecommendations.toolkit([:], pro: false) == OnboardingRecommendations.toolkit(onlyThemes, pro: false))
    }

    @Test("no answers means no Today suggestions")
    func noSuggestions() {
        #expect(OnboardingRecommendations.suggestions([:], pro: false).isEmpty)
    }

    @Test("Pro tools match the app's Pro gates")
    func proTools() {
        #expect(PatternsTool.proTools.count == 11)
        #expect(PatternsTool.practiceActivity.id == "recoveryMetrics")
    }

    /// Every key the model names exists in the English copy, so no screen shows a raw key.
    @Test("every key the model names is in app_en.arb")
    func keysExist() throws {
        let url = Fixtures.appleDir.deletingLastPathComponent().appendingPathComponent("lib/l10n/app_en.arb")
        let arb = try #require(JSONSerialization.jsonObject(with: Data(contentsOf: url)) as? [String: Any])
        func has(_ message: String, _ key: String) -> Bool {
            ((arb[message] as? String) ?? "").contains("\(key){")
        }
        for q in OnboardingQuestions.all {
            #expect(has("onboardingQuestionText", q.titleKey), "\(q.titleKey)")
            for option in q.options { #expect(has("onboardingOptionText", q.optionKey(option)), "\(q.optionKey(option))") }
            for option in q.options {
                let r = try #require(OnboardingQuestions.responseFor(q.id, [option]))
                #expect(has("onboardingResponseText", r.titleKey), "\(r.titleKey)")
                #expect(has("onboardingResponseText", r.bodyKey), "\(r.bodyKey)")
            }
        }
        #expect(has("onboardingPaywallText", OnboardingPaywallContent.headlineKey))
        #expect(has("onboardingPaywallText", OnboardingPaywallContent.bodyKey))
    }
}

@Suite("Onboarding stores")
struct OnboardingStoreTests {
    final class Defaults {
        let name = "patterns-onboarding-\(UUID().uuidString)"
        let defaults: UserDefaults
        init() { defaults = UserDefaults(suiteName: name)! }
        deinit { defaults.removePersistentDomain(forName: name) }
        var prefs: FlutterPreferences { FlutterPreferences(defaults: defaults) }
        var keys: [String] { Array(defaults.persistentDomain(forName: name)?.keys ?? [:].keys) }
    }

    @Test("existing users are marked complete once")
    func migration() {
        let store = Defaults()
        let progress = OnboardingProgress(store.prefs)
        progress.applyLaunchMigration(hasStarted: true)
        #expect(progress.completed)
        // A later "Show welcome" restart isn't undone by the next launch.
        progress.restart()
        progress.applyLaunchMigration(hasStarted: true)
        #expect(!progress.completed)
    }

    @Test("new installs are not complete")
    func newInstall() {
        let store = Defaults()
        let progress = OnboardingProgress(store.prefs)
        progress.applyLaunchMigration(hasStarted: false)
        #expect(!progress.completed)
        #expect(store.prefs.int("onb_version") == 1)
    }

    @Test("progress resumes at the saved screen")
    func resume() {
        let store = Defaults()
        let progress = OnboardingProgress(store.prefs)
        progress.screen = .response(.themes)
        #expect(OnboardingProgress(store.prefs).screen == .response(.themes))
        progress.screen = nil
        #expect(progress.screen == nil)
    }

    @Test("answers are stored under profile keys, readable by Flutter's types")
    func answersStored() {
        let store = Defaults()
        HealthProfileStore(store.prefs).set(.themes, ["checking", "harm"])
        #expect(HealthProfileStore(store.prefs).answers()[.themes] == ["checking", "harm"])
        #expect(store.keys.contains("flutter.onb_profile_themes"))
    }

    @Test("reset deletes all personalisation")
    func reset() {
        let store = Defaults()
        let health = HealthProfileStore(store.prefs)
        health.set(.diagnosis, ["suspect"])
        health.set(.values, ["people"])
        health.valuesRemindersEnabled = false
        health.clear()
        #expect(!store.keys.contains { $0.hasPrefix("flutter.onb_profile_") })
        #expect(health.valuesRemindersEnabled)
        #expect(health.isEmpty)
    }

    @Test("shown values leave out other and skip")
    func shownValues() {
        let store = Defaults()
        let health = HealthProfileStore(store.prefs)
        health.set(.values, ["people", "other"])
        #expect(health.shownValues() == ["people"])
    }

    @Test("the paywall is the same for everyone")
    func paywallContent() {
        #expect(Set(OnboardingPaywallContent.allTools) == Set(PatternsTool.proTools))
        #expect(OnboardingPaywallContent.allTools.count == PatternsTool.proTools.count)
        #expect(Array(OnboardingPaywallContent.allTools.prefix(3)) == OnboardingPaywallContent.highlighted)
        #expect(OnboardingPaywallContent.highlighted.allSatisfy { $0.isPro })
    }

    @Test("the paywall folder never reads the health profile")
    func paywallNeverReadsAnswers() throws {
        let dir = Fixtures.appleDir.appendingPathComponent("Packages/PatternsCore/Sources/PatternsCore/Onboarding/Paywall")
        let files = try FileManager.default.contentsOfDirectory(at: dir, includingPropertiesForKeys: nil)
            .filter { $0.pathExtension == "swift" }
        #expect(!files.isEmpty)
        let forbidden = ["HealthProfileStore", "QuestionID", "OnboardingAnswers", "OnboardingRecommendations", "OnboardingQuestions"]
        for file in files {
            let text = try String(contentsOf: file, encoding: .utf8)
            for name in forbidden { #expect(!text.contains(name), "\(file.lastPathComponent) mentions \(name)") }
        }
    }
}

@Suite("Values reminder")
struct ValuesReminderTests {
    let values = ["people", "hobbies"]
    /// 2026-12-01, as Android's test.
    let start = 20_788

    @Test("epoch days match Android's LocalDate.toEpochDay")
    func epochDay() {
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(identifier: "UTC")!
        let date = utc.date(from: DateComponents(year: 2026, month: 12, day: 1, hour: 23))!
        #expect(ValuesReminder.epochDay(date, timeZone: TimeZone(identifier: "UTC")!) == start)
        // Late evening in Kolkata is still the same local day.
        let ist = TimeZone(identifier: "Asia/Kolkata")!
        var local = Calendar(identifier: .gregorian)
        local.timeZone = ist
        let evening = local.date(from: DateComponents(year: 2026, month: 12, day: 1, hour: 23, minute: 30))!
        #expect(ValuesReminder.epochDay(evening, timeZone: ist) == start)
    }

    @Test("shows on about one day in three")
    func oneInThree() {
        let shown = (0..<30).filter { ValuesReminder.forToday(values, enabled: true, epochDay: start + $0, highDistressToday: false) != nil }
        #expect(shown.count == 10)
    }

    @Test("rotates through the values")
    func rotates() {
        let shown = Set((0..<30).compactMap { ValuesReminder.forToday(values, enabled: true, epochDay: start + $0, highDistressToday: false) })
        #expect(shown == Set(values))
    }

    @Test("never when off, without values or on a high-distress day")
    func never() {
        for d in 0..<9 {
            let day = start + d
            #expect(ValuesReminder.forToday(values, enabled: false, epochDay: day, highDistressToday: false) == nil)
            #expect(ValuesReminder.forToday([], enabled: true, epochDay: day, highDistressToday: false) == nil)
            #expect(ValuesReminder.forToday(values, enabled: true, epochDay: day, highDistressToday: true) == nil)
            #expect(ValuesReminder.beforeExercise(values, enabled: false, epochDay: day, highDistressToday: false) == nil)
            #expect(ValuesReminder.beforeExercise(values, enabled: true, epochDay: day, highDistressToday: true) == nil)
        }
    }

    @Test("before an exercise it shows every day when allowed")
    func beforeExercise() {
        #expect((0..<7).allSatisfy { values.contains(ValuesReminder.beforeExercise(values, enabled: true, epochDay: start + $0, highDistressToday: false) ?? "") })
    }

    @Test("high distress counts only today and from seven")
    func highDistress() {
        let utc = TimeZone(identifier: "UTC")!
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = utc
        let day = cal.date(from: DateComponents(year: 2026, month: 12, day: 1, hour: 10))!
        func entry(_ date: Date, _ distress: Int) -> OcdEntry {
            OcdEntry(type: .obsession, datetime: DartTimestamp(date, timeZone: utc), content: "", distressLevel: distress,
                     response: "", createdAt: DartTimestamp(date, timeZone: utc))
        }
        #expect(ValuesReminder.highDistressOn(ActivitySnapshot(ocds: [entry(day, 7)]), date: day, timeZone: utc))
        #expect(!ValuesReminder.highDistressOn(ActivitySnapshot(ocds: [entry(day, 6)]), date: day, timeZone: utc))
        #expect(!ValuesReminder.highDistressOn(ActivitySnapshot(ocds: [entry(day.addingTimeInterval(-86_400), 9)]), date: day, timeZone: utc))
    }
}
