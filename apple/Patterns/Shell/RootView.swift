import PatternsCore
import SwiftUI

/// Mirrors `MobileShell`: welcome and first-run for new installs, otherwise
/// the main tabs. Everything sits behind the privacy gate.
struct RootView: View {
    @Environment(AppModel.self) private var model
    @Environment(AppNavigation.self) private var navigation
    @Environment(\.scenePhase) private var scenePhase
    @State private var immediateAccess = false

    var body: some View {
        @Bindable var navigation = navigation
        PrivacyGate {
            Group {
                if model.hasStarted && !model.hasSeenCurrentRelease {
                    WhatsNewScreen(onShowHome: { model.markReleaseSeen(showHome: true) },
                                   onContinue: { model.markReleaseSeen(showHome: false) })
                } else if model.hasStarted {
                    MainShell()
                } else if immediateAccess {
                    ImmediateAccessScreen(
                        onBack: { immediateAccess = false },
                        onChoose: { path in
                            model.completeOnboarding(path: path)
                            model.events.onboardingCompleted(path: path)
                            navigation.pendingFirstRun = path
                        }
                    )
                } else {
                    ConversationOnboarding(onExit: finishOnboarding)
                }
            }
            .background(AppColors.surface.ignoresSafeArea())
            .overlay(alignment: .top) { ToastHost() }
            .modifier(AppDialogAlert())
            .sheet(item: $navigation.paywall) { entry in PaywallSheet(entryPoint: entry) }
            .sheet(item: $navigation.completion.identified) { item in
                CompletionSheet(kind: item.kind) {
                    navigation.completion = nil
                    navigation.returnToNeutralHome()
                }
            }
        }
        // The brand gold tints every system control, as an app accent colour.
        .tint(AppColors.accent)
        .onReceive(NotificationCenter.default.publisher(for: NSLocale.currentLocaleDidChangeNotification)) { _ in
            model.refreshSystemLanguage()
        }
        .onChange(of: scenePhase) { _, phase in
            // `_ProLifecycleObserver`: re-check the Pro entitlement on resume.
            if phase == .active { Task { await model.store.reconcile() } }
            // Upload queued analytics as the app leaves the screen.
            if phase == .background { Task { await model.events.flush() } }
        }
    }
}

extension RootView {
    /// Where each way out of the conversational onboarding leads.
    private func finishOnboarding(_ exit: OnboardingExit) {
        switch exit {
        case .home:
            model.completeOnboarding(path: .explore)
            model.events.onboardingCompleted(path: .explore)
        case .immediateAccess:
            immediateAccess = true
        case .importData:
            // Returning users with a backup land on a normal home and go
            // straight to Settings to import.
            model.completeOnboarding(path: .explore)
            navigation.push(.settings)
        case .support:
            navigation.pendingTool = .emergencyToolkit
            model.completeOnboarding(path: .explore)
        case let .tool(tool):
            // The four first-run tools keep their result screen and gentle reminder.
            if let path = tool.firstRunPath {
                navigation.pendingFirstRun = path
                model.completeOnboarding(path: path)
                model.events.onboardingCompleted(path: path)
            } else {
                navigation.pendingTool = tool
                model.completeOnboarding(path: .explore)
                model.events.onboardingCompleted(path: .explore)
            }
        }
    }
}

private struct IdentifiedCompletion: Identifiable {
    let kind: CompletionKind
    var id: String { String(describing: kind) }
}

private extension Optional where Wrapped == CompletionKind {
    var identified: IdentifiedCompletion? {
        get { map(IdentifiedCompletion.init) }
        set { self = newValue?.kind }
    }
}

/// `MobileHome`: the five tabs in a system tab bar, each with its own
/// navigation stack.
struct MainShell: View {
    @Environment(AppModel.self) private var model
    @Environment(AppNavigation.self) private var navigation
    @State private var didAppear = false
    @State private var askingAnalytics = false
    @State private var touring = false

    var body: some View {
        let strings = model.strings
        TabView(selection: Binding(get: { navigation.selectedTab }, set: { navigation.select($0) })) {
            ForEach(AppTab.allCases) { tab in
                NavigationStack(path: Binding(get: { navigation.paths[tab] ?? [] },
                                              set: { navigation.paths[tab] = $0 })) {
                    page(tab)
                        .navigationDestination(for: Route.self) { route in
                            destination(route)
                        }
                }
                .tabItem { Label(tab.title(strings), systemImage: tab.systemImage) }
                .tag(tab)
            }
        }
        .modifier(MinimizingTabBar())
        .onAppear(perform: onFirstAppear)
        .onChange(of: navigation.tourRequest) { startTour() }
        .sheet(isPresented: $touring) {
            TourSheet(steps: tourSteps(strings),
                      onShow: { step in navigation.select(step.tab ?? .home) },
                      onFinish: finishTour)
        }
        .alert(strings.analyticsPromptTitle, isPresented: $askingAnalytics) {
            Button(strings.notNowAction, role: .cancel) { model.setUsageAnalytics(false) }
            Button(strings.shareAnonymousUsageAction) {
                let action = model.prefs.string(PreferenceKey.lastMeaningfulAction)
                    .flatMap(MeaningfulAction.init(rawValue:)) ?? .journal
                model.setUsageAnalytics(true, fromPromptAfter: action)
            }
        } message: {
            Text(strings.analyticsPromptBody)
        }
    }

    @ViewBuilder
    private func page(_ tab: AppTab) -> some View {
        switch tab {
        case .journal: JournalScreen()
        case .track: OcdTrackerScreen()
        case .home: TodayScreen()
        case .erp: RecoveryHubScreen()
        case .insights: InsightsScreen()
        }
    }

    @ViewBuilder
    private func destination(_ route: Route) -> some View {
        switch route {
        case let .journalEntry(day): JournalEntryEditor(day: day).id(day)
        case let .ocdEvent(entryID, type): OcdEventFlow(entryID: entryID, initialType: type)
        case .compulsionDelay: CompulsionDelayFlow()
        case let .erpPractice(planID): ErpPracticeLoader(planID: planID)
        case .settings: SettingsScreen()
        case .selfCheck: YbocsScreen()
        case .exposureHierarchy: ExposureHierarchyScreen()
        case let .exposureHierarchyDetail(id): ExposureHierarchyDetail(hierarchyID: id)
        case .erpExercises: ErpExercisesScreen()
        case .exposureReflection: ExposureReflectionScreen()
        case .emergencyToolkit: EmergencyToolkitScreen()
        case .breathing: BreathingScreen()
        case .copingLibrary: CopingLibraryScreen()
        case .urgeSurf: UrgeSurfScreen()
        case .responsePrevention: ResponsePreventionScreen()
        case .uncertaintyTraining: UncertaintyTrainingScreen()
        case .actionPlanner: ActionPlannerScreen()
        case .implementationIntentions: ImplementationIntentionsScreen()
        case .behavioralExperiments: BehavioralExperimentsScreen()
        case .structuredPrograms: StructuredProgramsScreen()
        case .recoveryMetrics: RecoveryMetricsScreen()
        case let .exposureMaterials(stepID, hierarchyID):
            ExposureMaterialsScreen(linkedStepID: stepID, linkedHierarchyID: hierarchyID)
        case let .programDetail(programID, enrollmentID): ProgramDetailScreen(programID: programID, enrollmentID: enrollmentID)
        case let .uncertaintyPractice(exercise): UncertaintyPracticeScreen(exercise: exercise)
        case let .urgeSurfFlow(record): UrgeSurfFlow(record: record)
        case let .recoveryTool(tool): PlaceholderScreen(title: tool.title(model.strings))
        case let .firstRunActivity(path): firstRunActivity(path)
        case let .firstRunResult(path): FirstRunResultScreen(kind: path)
        case .personalise: PersonaliseScreen()
        case .yourPreferences: YourPreferencesScreen()
        case let .editPreference(id): EditPreferenceScreen(id: id)
        }
    }

    /// `_pushFirstRunFlow`. The delay, ERP and self-check flows arrive with
    /// the Pro tools port.
    @ViewBuilder
    private func firstRunActivity(_ path: FirstRunPath) -> some View {
        switch path {
        case .journal: OcdEventFlow(entryID: nil, initialType: .obsession, firstRun: true)
        case .urge: CompulsionDelayFlow(firstRun: true)
        case .erp: ErpPracticeFlow(plan: ErpTemplate.firstRunPlan(model.strings), firstRun: true)
        case .selfcheck: YbocsScreen(firstRun: true)
        case .explore: EmptyView()
        }
    }

    /// Runs once when the home first appears: the chosen first-run activity
    /// for a brand-new user, otherwise the analytics question when it is due.
    private func onFirstAppear() {
        guard !didAppear else { return }
        didAppear = true
        #if DEBUG
        if ScreenshotHook.open(navigation) { return }
        #endif
        if let path = navigation.pendingFirstRun {
            navigation.pendingFirstRun = nil
            if path != .explore {
                model.events.firstRunActivityStarted(path)
                navigation.push(.firstRunActivity(path))
            }
            return
        }
        if let tool = navigation.pendingTool {
            navigation.pendingTool = nil
            navigation.open(tool, proUnlocked: model.proUnlocked)
            return
        }
        // Eligibility is captured once per launch, so an action recorded
        // later in this session only makes the question due next time.
        let eligible = model.analyticsConsentUndecided
            && (model.prefs.int(PreferenceKey.meaningfulActionCount) ?? 0) > 0
        guard eligible else { return }
        Task {
            try? await Task.sleep(for: .milliseconds(450))
            if model.analyticsConsentUndecided { askingAnalytics = true }
        }
    }

    /// `_startTour(force: true)`: replayed from Settings once the pop has
    /// settled.
    private func startTour() {
        guard !touring else { return }
        navigation.paths[.home] = []
        navigation.select(.home)
        Task {
            try? await Task.sleep(for: .milliseconds(350))
            touring = true
        }
    }

    private func finishTour(runCta: Bool) {
        touring = false
        model.prefs.set(true, for: PreferenceKey.tabTourSeen)
        navigation.select(.home)
        if runCta { navigation.push(.selfCheck) }
    }

    /// `_buildTourSteps`: one step per tab, then a closing card that offers
    /// the self-check.
    private func tourSteps(_ strings: Strings) -> [TourStep] {
        [
            TourStep(tab: .home, title: strings.navToday, points: [strings.shellText(key: "sectionTodayBody")]),
            TourStep(tab: .journal, title: strings.navJournal, points: [strings.shellText(key: "sectionJournalBody")]),
            TourStep(tab: .track, title: strings.navTrack, points: [strings.shellText(key: "sectionTrackBody")]),
            TourStep(tab: .erp, title: strings.navRecovery, points: [strings.shellText(key: "sectionRecoveryBody")]),
            TourStep(tab: .insights, title: strings.navInsights, points: [strings.shellText(key: "sectionInsightsBody")]),
            TourStep(tab: nil, title: strings.shellText(key: "tourFinalTitle"),
                     points: [strings.shellText(key: "tourFinalBody")], cta: strings.shellText(key: "takeSelfCheck")),
        ]
    }

}

extension AppTab {
    func title(_ strings: Strings) -> String {
        switch self {
        case .home: strings.navToday
        case .journal: strings.navJournal
        case .track: strings.navTrack
        case .erp: strings.navRecovery
        case .insights: strings.navInsights
        }
    }

    /// Outline symbols; the tab bar fills the selected one.
    var systemImage: String {
        switch self {
        case .home: "house"
        case .journal: "book"
        case .track: "scope"
        case .erp: "figure.mind.and.body"
        case .insights: "chart.bar"
        }
    }
}

/// On iOS 26 the tab bar shrinks while scrolling down, as in Apple's apps.
private struct MinimizingTabBar: ViewModifier {
    func body(content: Content) -> some View {
        if #available(iOS 26, *) {
            content.tabBarMinimizeBehavior(.onScrollDown)
        } else {
            content
        }
    }
}

private struct PlaceholderScreen: View {
    let title: String

    var body: some View {
        // Screens not ported yet (Phase 3 and 4).
        ContentUnavailableView(title, systemImage: "hammer")
            .background(AppColors.surface)
            .navigationTitle(title)
    }
}

