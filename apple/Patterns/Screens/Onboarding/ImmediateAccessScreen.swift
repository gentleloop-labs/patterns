import PatternsCore
import SwiftUI

// The activity-first start from `lib/mobile/screens/onboarding_screen.dart`:
// "What would help right now?", routing straight into that activity. The
// conversational onboarding offers it as "Need immediate access to tools?".

struct ChoicesView: View {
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

/// "Need immediate access to tools?" from the conversational onboarding:
/// the activity-first choices, with Back to the welcome.
struct ImmediateAccessScreen: View {
    let onBack: () -> Void
    let onChoose: (FirstRunPath) -> Void
    @Environment(AppModel.self) private var model

    var body: some View {
        NavigationStack {
            ChoicesView(onChoose: onChoose)
                .navigationBarBackButtonHidden()
                .toolbar {
                    ToolbarItem(placement: .topBarLeading) {
                        Button(model.strings.backAction, systemImage: "chevron.backward", action: onBack)
                    }
                }
        }
    }
}
