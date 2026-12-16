import PatternsCore
import StoreKit
import SwiftUI

/// How the conversation ends, for the root to act on.
enum OnboardingExit: Equatable {
    /// "Go to my space".
    case home
    /// A toolkit card: open the tool (or, for a locked Pro tool, its paywall).
    case tool(PatternsTool)
    /// "Need immediate access to tools?": the activity-first choices.
    case immediateAccess
    /// "Import existing data".
    case importData
    /// The support link on the privacy step: the emergency toolkit, now.
    case support
}

/// The conversational onboarding (Android's `ConversationOnboarding`): a
/// welcome, five questions each followed by a response, why Patterns exists,
/// privacy, the Pro step when purchases work, and a toolkit that opens a real
/// tool. The screen and every answer are saved as they change, so closing the
/// app resumes here.
struct ConversationOnboarding: View {
    let onExit: (OnboardingExit) -> Void

    @Environment(AppModel.self) private var model
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @State private var answers: OnboardingAnswers = [:]
    @State private var skipped = false
    @State private var screen: OnboardingScreen = .welcome
    @State private var forward = true
    @State private var analytics = false
    @State private var loaded = false

    /// The Pro step shows only when purchases can be made and Pro isn't
    /// owned; decided once, so a purchase on that step doesn't reshape the path.
    @State private var paywallAvailable = false

    private var progress: OnboardingProgress { OnboardingProgress(model.prefs) }
    private var health: HealthProfileStore { HealthProfileStore(model.prefs) }
    private var path: OnboardingPath {
        OnboardingPath(answers: answers, skippedPersonalisation: skipped, paywallAvailable: paywallAvailable)
    }

    private var questionsLeft: Bool {
        guard !skipped else { return false }
        switch screen {
        case .question, .response: return true
        default: return false
        }
    }

    var body: some View {
        VStack(spacing: 0) {
            if screen != .welcome {
                let skip: (() -> Void)? = questionsLeft ? { skipAll() } : nil
                OnboardingTopBar(step: path.stepOf(screen), total: path.totalSteps,
                                 onBack: { back() }, onSkipAll: skip)
            }
            page(screen)
                .id(screen)
                .transition(transition)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .background(AppColors.surface.ignoresSafeArea())
        .onAppear(perform: load)
        .onChange(of: screen) { model.events.onboardingStepViewed(path.stepOf(screen)) }
    }

    private var transition: AnyTransition {
        if reduceMotion { return .opacity }
        return .asymmetric(
            insertion: .move(edge: forward ? .trailing : .leading).combined(with: .opacity),
            removal: .move(edge: forward ? .leading : .trailing).combined(with: .opacity)
        )
    }

    @ViewBuilder
    private func page(_ current: OnboardingScreen) -> some View {
        switch current {
        case .welcome:
            WelcomePage(onStart: { next() },
                        onImmediate: { finish(.immediateAccess) },
                        onImport: { finish(.importData) })
        case let .question(id):
            let question = OnboardingQuestions.of(id)
            QuestionPage(question: question, initial: answers[id] ?? [],
                         onContinue: { next(saveAnswer(id, $0)) },
                         onSkip: question.optional ? { next(saveAnswer(id, [])) } : nil)
        case let .response(id):
            if let response = OnboardingQuestions.responseFor(id, answers[id]) {
                ResponsePage(response: response, onContinue: { next() })
            }
        case .why:
            WhyPage(onContinue: { next() })
        case .privacy:
            PrivacyPage(analytics: $analytics,
                        onSupport: { saveConsent(); finish(.support) },
                        onContinue: { saveConsent(); next() })
        case .paywall:
            OnboardingPaywallPage(onDone: { next() })
        case .toolkit:
            ToolkitPage(tools: OnboardingRecommendations.toolkit(skipped ? [:] : answers, pro: model.proUnlocked),
                        personalised: !skipped,
                        pro: model.proUnlocked,
                        onTool: { finish(.tool($0)) },
                        onHome: { finish(.home) })
        }
    }

    // MARK: State

    private func load() {
        guard !loaded else { return }
        loaded = true
        answers = health.answers()
        skipped = progress.skippedPersonalisation
        paywallAvailable = AppStore.canMakePayments && !model.proUnlocked
        // Settings › Tester (TestFlight and Xcode builds only) can ask for the
        // Pro step even when Pro is owned, so it can be checked.
        #if TESTER_TOOLS
        if model.prefs.bool(TesterKeys.showProStep) == true { paywallAvailable = true }
        #endif
        #if DEBUG
        // UI tests can't make payments; this shows the step (in its
        // "purchases aren't available" state) so it can be checked.
        if ProcessInfo.processInfo.arguments.contains("-forceOnboardingPaywall") { paywallAvailable = true }
        #endif
        analytics = model.prefs.string(PreferenceKey.analyticsConsentDecision) == "granted"
        screen = path.resume(progress.screen)
        model.events.onboardingStarted()
        // A resumed screen is a change from the welcome, which `onChange`
        // logs as viewed; the welcome itself is logged here.
        if screen != .welcome { model.events.onboardingResumed(atStep: path.stepOf(screen)) }
        else { model.events.onboardingStepViewed(1) }
    }

    private func go(_ to: OnboardingScreen, in updated: OnboardingPath? = nil) {
        let p = updated ?? path
        let fromStep = p.stepOf(screen)
        if p.stepOf(to) > fromStep { model.events.onboardingStepCompleted(fromStep) }
        forward = (p.screens.firstIndex(of: to) ?? 0) >= (p.screens.firstIndex(of: screen) ?? 0)
        progress.screen = to
        withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.3)) { screen = to }
    }

    private func next(_ updated: OnboardingPath? = nil) {
        let p = updated ?? path
        if let to = p.next(screen) { go(to, in: p) }
    }

    private func back() {
        if let previous = path.previous(screen) { go(previous) }
    }

    private func saveAnswer(_ id: QuestionID, _ values: [String]) -> OnboardingPath {
        health.set(id, values)
        answers[id] = values
        return OnboardingPath(answers: answers, skippedPersonalisation: skipped, paywallAvailable: paywallAvailable)
    }

    private func skipAll() {
        model.events.onboardingSkipped(atStep: path.stepOf(screen))
        skipped = true
        progress.skippedPersonalisation = true
        let updated = OnboardingPath(answers: answers, skippedPersonalisation: true, paywallAvailable: paywallAvailable)
        go(.why, in: updated)
    }

    private func saveConsent() {
        model.setUsageAnalyticsFromOnboarding(analytics, skippedPersonalisation: skipped)
    }

    private func finish(_ exit: OnboardingExit) {
        switch exit {
        case .home, .tool:
            model.events.onboardingStepCompleted(path.totalSteps)
            model.events.onboardingCompletedInConversation()
            if case .tool = exit { model.events.firstToolLaunched() }
        case .immediateAccess:
            model.events.onboardingImmediateAccess()
        case .importData, .support:
            break
        }
        // Immediate access completes only once a choice is made there; Back returns here.
        if exit != .immediateAccess {
            progress.completed = true
            #if TESTER_TOOLS
            model.prefs.remove(TesterKeys.showProStep)
            #endif
        }
        progress.screen = nil
        onExit(exit)
    }
}

// MARK: - Pages

private struct WelcomePage: View {
    let onStart: () -> Void
    let onImmediate: () -> Void
    let onImport: () -> Void
    @Environment(AppModel.self) private var model

    var body: some View {
        let s = model.strings
        OnboardingPage {
            Text(s.appTitle)
                .font(.title3.weight(.semibold))
                .foregroundStyle(AppColors.accent)
                .frame(maxWidth: .infinity)
                .padding(.top, 28)
                .padding(.bottom, 20)
            MascotView(.waving, height: onboardingDoodleHeight)
                .frame(maxWidth: .infinity)
            Text(s.ot("welcomeHeadline"))
                .font(.custom(AppFont.display, size: 32, relativeTo: .largeTitle).weight(.semibold))
                .foregroundStyle(AppColors.textPrimary)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
                .padding(.top, 28)
            Text(s.ot("welcomeBody"))
                .font(.body)
                .foregroundStyle(AppColors.textSecondary)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.top, 12)
            Label {
                Text(s.ot("privacyLine")).font(.subheadline)
            } icon: {
                Image(systemName: "lock.fill").foregroundStyle(AppColors.accent)
            }
            .foregroundStyle(AppColors.textPrimary)
            .padding(.top, 20)
        } actions: {
            PrimaryAction(title: s.getStartedAction, action: onStart)
            SecondaryAction(title: s.ot("immediateAccess"), action: onImmediate)
            SecondaryAction(title: s.importExistingDataAction, action: onImport)
            Text(s.onboardingSafetyFootnote)
                .font(.caption)
                .foregroundStyle(AppColors.textSecondary)
                .multilineTextAlignment(.center)
                .padding(.top, 4)
        }
    }
}

/// A question: its options, Continue once something is chosen, and Skip when optional.
struct QuestionPage: View {
    let question: OnboardingQuestion
    let initial: [String]
    let onContinue: ([String]) -> Void
    let onSkip: (() -> Void)?
    var continueTitle: String?
    @Environment(AppModel.self) private var model
    @State private var selection: [String] = []
    @State private var started = false

    var body: some View {
        let s = model.strings
        OnboardingPage {
            PageTitle(text: s.oq(question.titleKey)).padding(.top, 16)
            PageBody(text: s.oq(question.hintKey)).padding(.top, 8)
            VStack(spacing: 10) {
                ForEach(question.options, id: \.self) { option in
                    OptionCard(title: s.oo(question.optionKey(option)),
                               selected: selection.contains(option),
                               multi: question.multi) {
                        selection = question.toggle(selection, option)
                    }
                }
            }
            .padding(.top, 20)
        } actions: {
            PrimaryAction(title: continueTitle ?? s.ot("continue"), enabled: !selection.isEmpty) { onContinue(selection) }
            if let onSkip { SecondaryAction(title: s.ot("skip"), action: onSkip) }
        }
        .onAppear {
            guard !started else { return }
            started = true
            selection = initial
        }
    }
}

/// What Patterns says back: Doodle, a title, a short body, and sometimes a preview.
struct ResponsePage: View {
    let response: OnboardingResponse
    let onContinue: () -> Void
    var continueTitle: String?
    @Environment(AppModel.self) private var model

    var body: some View {
        let s = model.strings
        OnboardingPage {
            MascotView(response.pose.mascot, height: onboardingDoodleHeight)
                .padding(.leading, -response.pose.mascot.sideInset(height: onboardingDoodleHeight))
                .padding(.top, 20)
            PageTitle(text: s.orr(response.titleKey)).padding(.top, 20)
            PageBody(text: s.orr(response.bodyKey)).padding(.top, 10)
            ForEach(response.previews, id: \.self) { preview in
                ToolPreviewCard(preview: preview).padding(.top, 16)
            }
        } actions: {
            PrimaryAction(title: continueTitle ?? s.ot("continue"), action: onContinue)
        }
    }
}

/// The founder's own words.
private struct WhyPage: View {
    let onContinue: () -> Void
    @Environment(AppModel.self) private var model

    var body: some View {
        let s = model.strings
        OnboardingPage {
            MascotView(.resting, height: onboardingDoodleHeight)
                .padding(.leading, -MascotPose.resting.sideInset(height: onboardingDoodleHeight))
                .padding(.top, 20)
            PageTitle(text: s.ot("whyHeadline")).padding(.top, 20)
            VStack(alignment: .leading, spacing: 12) {
                ForEach(["whyBody1", "whyBody2", "whyBody3"], id: \.self) { PageBody(text: s.ot($0)) }
                Text(s.ot("whySignature"))
                    .font(.body.italic())
                    .foregroundStyle(AppColors.textPrimary)
            }
            .padding(.top, 14)
        } actions: {
            PrimaryAction(title: s.ot("continue"), action: onContinue)
        }
    }
}

/// What stays on the device, the analytics choice (off unless turned on), and safety.
private struct PrivacyPage: View {
    @Binding var analytics: Bool
    let onSupport: () -> Void
    let onContinue: () -> Void
    @Environment(AppModel.self) private var model

    var body: some View {
        let s = model.strings
        OnboardingPage {
            MascotView(.neutral, height: onboardingDoodleHeight)
                .padding(.leading, -MascotPose.neutral.sideInset(height: onboardingDoodleHeight))
                .padding(.top, 20)
            PageTitle(text: s.ot("privacyHeadline")).padding(.top, 20)
            VStack(alignment: .leading, spacing: 12) {
                ForEach(["privacyNoAccount", "privacyLocal", "privacyAnswers", "privacyNoSync", "privacyControl"], id: \.self) { key in
                    Label {
                        Text(s.ot(key)).foregroundStyle(AppColors.textPrimary).fixedSize(horizontal: false, vertical: true)
                    } icon: {
                        Image(systemName: "checkmark").font(.footnote.weight(.bold)).foregroundStyle(AppColors.accent)
                    }
                }
            }
            .padding(.top, 16)
            Toggle(isOn: $analytics) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(s.ot("analyticsTitle")).font(.body.weight(.semibold)).foregroundStyle(AppColors.textPrimary)
                    Text(s.ot("analyticsBody")).font(.subheadline).foregroundStyle(AppColors.textSecondary)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .tint(AppColors.accent)
            .padding(16)
            .background(AppColors.card, in: .rect(cornerRadius: 18))
            .padding(.top, 20)
            PageBody(text: s.ot("safetyBody")).font(.subheadline).padding(.top, 20)
            Button(s.ot("safetyAction"), action: onSupport)
                .font(.body.weight(.semibold))
                .foregroundStyle(AppColors.accent)
                .frame(minHeight: 44)
        } actions: {
            PrimaryAction(title: s.ot("continue"), action: onContinue)
        }
    }
}

/// A few real tools to start with, and the way home.
private struct ToolkitPage: View {
    let tools: [PatternsTool]
    let personalised: Bool
    let pro: Bool
    let onTool: (PatternsTool) -> Void
    let onHome: () -> Void
    @Environment(AppModel.self) private var model

    var body: some View {
        let s = model.strings
        OnboardingPage {
            MascotView(.walking, height: onboardingDoodleHeight)
                .padding(.leading, -MascotPose.walking.sideInset(height: onboardingDoodleHeight))
                .padding(.top, 20)
            PageTitle(text: s.ot("toolkitHeadline")).padding(.top, 20)
            PageBody(text: s.ot(personalised ? "toolkitBody" : "toolkitStandardBody")).padding(.top, 10)
            VStack(spacing: 10) {
                ForEach(tools, id: \.self) { tool in
                    OnboardingToolRow(tool: tool, showAccess: tool.isPro, locked: tool.isPro && !pro) { onTool(tool) }
                }
            }
            .padding(.top, 20)
        } actions: {
            PrimaryAction(title: s.ot("goToSpace"), action: onHome)
        }
    }
}

#if TESTER_TOOLS
/// Preferences behind Settings › Tester, which only builds compiled with
/// TESTER_TOOLS show (never the build sent to App Review).
enum TesterKeys {
    static let showProStep = "tester_showProStep"
}
#endif
