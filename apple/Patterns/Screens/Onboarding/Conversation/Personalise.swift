import PatternsCore
import SwiftUI

extension AppNavigation {
    /// Opens a tool by its onboarding identity; a locked Pro tool opens its paywall.
    func open(_ tool: PatternsTool, proUnlocked: Bool) {
        if let entry = tool.proEntryPoint, !requirePro(proUnlocked, entry) { return }
        if tool == .guidedErp { events?.erpOpened() }
        push(tool.route)
    }
}

/// "Make Patterns yours": the five questions and their responses, without
/// the welcome, the Pro step or the toolkit, for people who started with
/// immediate access or before this onboarding existed. Answers save as they
/// are given; the last response returns to Today.
struct PersonaliseScreen: View {
    @Environment(AppModel.self) private var model
    @Environment(AppNavigation.self) private var navigation
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var answers: OnboardingAnswers = [:]
    @State private var screen: OnboardingScreen = .question(.bringsYou)
    @State private var loaded = false

    private var screens: [OnboardingScreen] {
        OnboardingPath(answers: answers, skippedPersonalisation: false, paywallAvailable: false).screens.filter {
            switch $0 {
            case .question, .response: true
            default: false
            }
        }
    }

    private var step: Int {
        switch screen {
        case let .question(id), let .response(id): (OnboardingQuestions.all.firstIndex { $0.id == id } ?? 0) + 1
        default: 1
        }
    }

    var body: some View {
        VStack(spacing: 0) {
            OnboardingTopBar(step: step, total: OnboardingQuestions.all.count,
                             onBack: { back() }, onSkipAll: { navigation.pop() })
            page
                .id(screen)
                .transition(reduceMotion ? .opacity : .opacity.combined(with: .move(edge: .trailing)))
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .background(AppColors.surface.ignoresSafeArea())
        .toolbar(.hidden, for: .navigationBar)
        .toolbar(.hidden, for: .tabBar)
        .onAppear {
            guard !loaded else { return }
            loaded = true
            answers = HealthProfileStore(model.prefs).answers()
        }
    }

    @ViewBuilder
    private var page: some View {
        switch screen {
        case let .question(id):
            let question = OnboardingQuestions.of(id)
            QuestionPage(question: question, initial: answers[id] ?? [],
                         onContinue: { answer(id, $0) },
                         onSkip: question.optional ? { answer(id, []) } : nil)
        case let .response(id):
            if let response = OnboardingQuestions.responseFor(id, answers[id]) {
                ResponsePage(response: response, onContinue: { go(after: screen, in: screens) })
            }
        default:
            EmptyView()
        }
    }

    private func answer(_ id: QuestionID, _ values: [String]) {
        HealthProfileStore(model.prefs).set(id, values)
        answers[id] = values
        go(after: .question(id), in: screens)
    }

    private func go(after current: OnboardingScreen, in list: [OnboardingScreen]) {
        guard let i = list.firstIndex(of: current), i + 1 < list.count else {
            navigation.pop()
            return
        }
        withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.3)) { screen = list[i + 1] }
    }

    private func back() {
        guard let i = screens.firstIndex(of: screen), i > 0 else {
            navigation.pop()
            return
        }
        withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.3)) { screen = screens[i - 1] }
    }
}

/// Settings › Your preferences: every onboarding answer, each editable, the
/// values reminder switch, and a reset that deletes the answers. Nothing here
/// changes what anyone can use or what any purchase screen shows.
struct YourPreferencesScreen: View {
    @Environment(AppModel.self) private var model
    @Environment(AppNavigation.self) private var navigation
    @State private var answers: OnboardingAnswers = [:]
    @State private var reminders = true
    @State private var confirmingReset = false

    var body: some View {
        let s = model.strings
        Form {
            Section {
                ForEach(OnboardingQuestions.all, id: \.id) { question in
                    let picked = (answers[question.id] ?? []).filter { question.options.contains($0) }
                    let summary = picked.isEmpty ? s.ot("notAnswered") : picked.map { s.oo(question.optionKey($0)) }.joined(separator: ", ")
                    NavigationLink(value: Route.editPreference(question.id)) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(s.oq(question.titleKey)).foregroundStyle(AppColors.textPrimary)
                            Text(summary).font(.subheadline).foregroundStyle(AppColors.textSecondary)
                        }
                        .padding(.vertical, 2)
                    }
                }
            } header: {
                Text(s.ot("preferencesIntro"))
                    .font(.subheadline)
                    .foregroundStyle(AppColors.textSecondary)
                    .textCase(nil)
                    .padding(.leading, -4)
                    .padding(.bottom, 8)
            }
            .listRowBackground(AppColors.card)

            Section {
                Toggle(isOn: Binding(get: { reminders }, set: { value in
                    reminders = value
                    HealthProfileStore(model.prefs).valuesRemindersEnabled = value
                })) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(s.ot("valuesRemindersTitle"))
                        Text(s.ot("valuesRemindersBody")).font(.subheadline).foregroundStyle(AppColors.textSecondary)
                    }
                }
            }
            .listRowBackground(AppColors.card)

            Section {
                Button(role: .destructive) { confirmingReset = true } label: {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(s.ot("resetTitle"))
                        Text(s.ot("resetBody")).font(.subheadline).foregroundStyle(AppColors.textSecondary)
                    }
                }
            }
            .listRowBackground(AppColors.card)
        }
        .appListBackground()
        .navigationTitle(s.ot("preferencesTitle"))
        .onAppear(perform: reload)
        .confirmationDialog(s.ot("resetTitle"), isPresented: $confirmingReset, titleVisibility: .visible) {
            Button(s.ot("resetConfirm"), role: .destructive) {
                HealthProfileStore(model.prefs).clear()
                reload()
                navigation.showToast(s.ot("resetDone"))
            }
            Button(s.cancelAction, role: .cancel) {}
        } message: {
            Text(s.ot("resetBody"))
        }
    }

    private func reload() {
        let health = HealthProfileStore(model.prefs)
        answers = health.answers()
        reminders = health.valuesRemindersEnabled
    }
}

/// One answer from Your preferences, edited with the same question screen as onboarding.
struct EditPreferenceScreen: View {
    let id: QuestionID
    @Environment(AppModel.self) private var model
    @Environment(AppNavigation.self) private var navigation

    var body: some View {
        let question = OnboardingQuestions.of(id)
        QuestionPage(question: question,
                     initial: HealthProfileStore(model.prefs).answers()[id] ?? [],
                     onContinue: { save($0) },
                     onSkip: question.optional ? { save([]) } : nil,
                     continueTitle: model.strings.doneAction)
            .background(AppColors.surface.ignoresSafeArea())
            .navigationBarTitleDisplayMode(.inline)
    }

    private func save(_ values: [String]) {
        HealthProfileStore(model.prefs).set(id, values)
        navigation.pop()
    }
}

/// The optional line before an exercise starts ("You're making room for …").
/// Shown only on the setup step, never while a timer runs, never on a day
/// with a high-distress entry, and not when values reminders are off. Nil
/// on the days it stays out of sight.
@MainActor
func valuesBeforeExerciseLine(_ model: AppModel) async -> String? {
    let health = HealthProfileStore(model.prefs)
    let values = health.shownValues()
    guard health.valuesRemindersEnabled, !values.isEmpty else { return nil }
    // Without the day's entries, high distress can't be ruled out: show nothing.
    guard let data = try? await model.database.queue.read({ db in try ActivitySnapshot.fetch(db) }) else { return nil }
    let today = Date()
    let value = ValuesReminder.beforeExercise(
        values, enabled: true, epochDay: ValuesReminder.epochDay(today),
        highDistressToday: ValuesReminder.highDistressOn(data, date: today)
    )
    return value.map { model.strings.onboardingValuesLine(value: model.strings.onboardingValueShort(value: $0)) }
}

/// The values line as a quiet first row of a setup form.
struct ValuesLineSection: View {
    let line: String

    var body: some View {
        Section {
            Text(line)
                .font(.subheadline)
                .foregroundStyle(AppColors.textSecondary)
                .fixedSize(horizontal: false, vertical: true)
                .listRowBackground(Color.clear)
                .listRowInsets(EdgeInsets(top: 0, leading: 4, bottom: 0, trailing: 4))
        }
    }
}
