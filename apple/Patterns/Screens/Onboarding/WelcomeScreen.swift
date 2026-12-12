import PatternsCore
import SwiftUI

/// `WelcomeScreen` from `lib/mobile/screens/onboarding_screen.dart`: two
/// calm screens in a navigation stack. The first states the promise and
/// privacy; the second asks what would help right now and routes straight
/// into that activity.
struct WelcomeScreen: View {
    let onChoosePath: (FirstRunPath) -> Void
    let onImport: () -> Void

    @Environment(AppModel.self) private var model
    @State private var choosing = false

    var body: some View {
        NavigationStack {
            PromiseView(onGetStarted: { choosing = true }, onImport: onImport)
                .toolbar(.hidden, for: .navigationBar)
                .navigationDestination(isPresented: $choosing) {
                    ChoicesView(onChoose: onChoosePath)
                }
        }
    }
}

// MARK: - S1: promise and privacy

private struct PromiseView: View {
    let onGetStarted: () -> Void
    let onImport: () -> Void
    @Environment(AppModel.self) private var model

    var body: some View {
        let strings = model.strings
        ScrollView {
            VStack(spacing: 0) {
                // 405px art stays sharp up to about 135pt on @3x screens.
                MascotView(.waving, height: 120)
                    .padding(.top, 36)
                Text(strings.onboardingHeadline)
                    .font(.custom(AppFont.display, size: 34, relativeTo: .largeTitle).weight(.semibold))
                    .foregroundStyle(AppColors.textPrimary)
                    .multilineTextAlignment(.center)
                    .accessibilityAddTraits(.isHeader)
                    .padding(.top, 28)
                Text(strings.onboardingIntroduction)
                    .font(.body)
                    .foregroundStyle(AppColors.textSecondary)
                    .multilineTextAlignment(.center)
                    .padding(.top, 12)
                Label {
                    Text(strings.onboardingPrivacy)
                        .font(.subheadline)
                        .frame(maxWidth: .infinity, alignment: .leading)
                } icon: {
                    Image(systemName: "lock.fill").foregroundStyle(AppColors.accent)
                }
                .padding(16)
                .background(AppColors.card, in: .rect(cornerRadius: 14))
                .padding(.top, 28)
            }
            .padding(.horizontal, 28)
            .frame(maxWidth: 560)
            .frame(maxWidth: .infinity)
        }
        .scrollBounceBehavior(.basedOnSize)
        .safeAreaInset(edge: .bottom) {
            VStack(spacing: 6) {
                Button(action: onGetStarted) {
                    Text(strings.getStartedAction).frame(maxWidth: .infinity)
                }
                .buttonStyle(.accentProminent)
                .controlSize(.large)
                Button(strings.importExistingDataAction, action: onImport)
                    .padding(.vertical, 8)
                Text(strings.onboardingSafetyFootnote)
                    .font(.caption)
                    .foregroundStyle(AppColors.textSecondary)
                    .multilineTextAlignment(.center)
            }
            .padding(.horizontal, 28)
            .padding(.top, 12)
            .background(AppColors.surface)
        }
        .background(AppColors.surface.ignoresSafeArea())
    }
}

// MARK: - S2: what would help right now?

private struct ChoicesView: View {
    let onChoose: (FirstRunPath) -> Void
    @Environment(AppModel.self) private var model

    var body: some View {
        let strings = model.strings
        let choices: [(FirstRunPath, String, String, String)] = [
            (.urge, "hourglass", strings.onboardingUrgeTitle, strings.onboardingUrgeSubtitle),
            (.journal, "square.and.pencil", strings.onboardingJournalTitle, strings.onboardingJournalSubtitle),
            (.erp, "leaf", strings.onboardingErpTitle, strings.onboardingErpSubtitle),
            (.selfcheck, "list.clipboard", strings.onboardingSelfCheckTitle, strings.onboardingSelfCheckSubtitle),
            (.explore, "safari", strings.onboardingExploreTitle, strings.onboardingExploreSubtitle),
        ]
        List {
            Section {
                ForEach(choices, id: \.0) { path, icon, title, subtitle in
                    Button { onChoose(path) } label: {
                        HStack(spacing: 14) {
                            Image(systemName: icon)
                                .font(.title3)
                                .foregroundStyle(AppColors.accent)
                                .frame(width: 30)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(title).font(.body.weight(.semibold)).foregroundStyle(Color(.label))
                                Text(subtitle).font(.footnote).foregroundStyle(AppColors.textSecondary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            Image(systemName: "chevron.right")
                                .font(.footnote.weight(.semibold))
                                .foregroundStyle(Color(.tertiaryLabel))
                        }
                        .padding(.vertical, 6)
                        .contentShape(.rect)
                    }
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(title)
                    .accessibilityHint(subtitle)
                    .accessibilityAddTraits(.isButton)
                    .listRowBackground(AppColors.card)
                }
            } header: {
                Text(strings.onboardingPickOne)
                    .font(.subheadline)
                    .foregroundStyle(AppColors.textSecondary)
                    .textCase(nil)
                    .padding(.leading, -4)
            } footer: {
                Text(strings.onboardingSafetyFootnote)
                    .padding(.top, 8)
            }
        }
        .listStyle(.insetGrouped)
        .appListBackground()
        .navigationTitle(strings.onboardingQuestion)
    }
}
