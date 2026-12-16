import PatternsCore
import SwiftUI

// Pieces shared by the conversational onboarding (Android's
// `ui/onboarding/conversation/OnboardingParts.kt`), in native iOS form.

/// Doodle at or under the pose images' sharp size (405 px art at @3x).
let onboardingDoodleHeight: CGFloat = 96

extension Strings {
    func ot(_ key: String) -> String { onboardingText(key: key) }
    func oq(_ key: String) -> String { onboardingQuestionText(key: key) }
    func oo(_ key: String) -> String { onboardingOptionText(key: key) }
    func orr(_ key: String) -> String { onboardingResponseText(key: key) }
    func op(_ key: String) -> String { onboardingPreviewText(key: key) }
}

extension OnboardingPose {
    var mascot: MascotPose {
        switch self {
        case .wave: .waving
        case .neutral: .neutral
        case .think: .thinking
        case .rest: .resting
        case .heart: .holdingHeart
        case .journal: .journaling
        case .walk: .walking
        }
    }
}

extension PatternsTool {
    /// The Practice tab's destination for this tool, when it has one.
    var destination: RecoveryDestination? { RecoveryDestination(rawValue: id) }

    var systemImage: String {
        switch self {
        case .journal: "book.closed"
        case .ocdTracker: "scope"
        default: destination?.systemImage ?? "circle"
        }
    }

    func name(_ s: Strings) -> String {
        switch self {
        case .journal, .ocdTracker: s.onboardingToolName(tool: id)
        default: s.recoveryToolTitle(tool: id)
        }
    }

    func line(_ s: Strings) -> String {
        switch self {
        case .journal: s.ot("journalLine")
        case .ocdTracker: s.ot("trackerLine")
        default: s.recoveryToolSubtitle(tool: id)
        }
    }

    /// Where the tool opens. The Journal opens today's entry; the tracker a new event.
    var route: Route {
        switch self {
        case .journal: .journalEntry(day: JournalEntry.dayKey(for: Date()))
        case .ocdTracker: .ocdEvent(entryID: nil, type: .obsession)
        default: destination?.route ?? .erpExercises
        }
    }

    var proEntryPoint: ProEntryPoint? { destination?.proEntryPoint }

    /// The first-run activity this tool already has, with its result screen
    /// and gentle reminder; those tools open through it.
    var firstRunPath: FirstRunPath? {
        switch self {
        case .compulsionDelay: .urge
        case .ocdTracker: .journal
        case .guidedErp: .erp
        case .ybocsSelfCheck: .selfcheck
        default: nil
        }
    }
}

/// "Free" or "Pro", a small capsule; Pro in gold.
struct AccessTag: View {
    let pro: Bool
    @Environment(AppModel.self) private var model

    var body: some View {
        Text(model.strings.ot(pro ? "proTag" : "freeTag"))
            .font(.caption2.weight(.semibold))
            .foregroundStyle(pro ? AppColors.accent : AppColors.textSecondary)
            .padding(.horizontal, 8)
            .padding(.vertical, 2)
            .background(pro ? AppColors.accent.opacity(0.16) : AppColors.input, in: .capsule)
    }
}

/// A round pale-gold badge with a tool's symbol.
struct IconBadge: View {
    let systemImage: String
    var size: CGFloat = 40

    var body: some View {
        Image(systemName: systemImage)
            .font(.system(size: size * 0.42, weight: .medium))
            .foregroundStyle(AppColors.accent)
            .frame(width: size, height: size)
            .background(AppColors.accent.opacity(0.14), in: .circle)
            .accessibilityHidden(true)
    }
}

/// Back, the step progress and "Skip the questions" while there are questions to skip.
struct OnboardingTopBar: View {
    let step: Int
    let total: Int
    let onBack: () -> Void
    let onSkipAll: (() -> Void)?
    @Environment(AppModel.self) private var model
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        let strings = model.strings
        VStack(spacing: 8) {
            HStack {
                Button(action: onBack) {
                    Image(systemName: "chevron.backward")
                        .font(.body.weight(.semibold))
                        .frame(width: 44, height: 44)
                        .contentShape(.rect)
                }
                .accessibilityLabel(strings.backAction)
                Spacer()
                if let onSkipAll {
                    Button(strings.ot("skipQuestions"), action: onSkipAll)
                        .font(.body.weight(.semibold))
                        .lineLimit(1)
                        .minimumScaleFactor(0.6)
                }
            }
            ProgressView(value: Double(step), total: Double(total))
                .tint(AppColors.accent)
                .animation(reduceMotion ? nil : .easeOut(duration: 0.3), value: step)
                .accessibilityLabel(strings.onboardingStepProgress(current: step, total: total))
                .accessibilityValue("")
        }
        .padding(.horizontal, 16)
        .padding(.top, 4)
    }
}

/// One onboarding page: scrolling content within a readable width, with its
/// buttons pinned to the bottom so Continue never scrolls out of sight. With
/// accessibility text sizes or little height (landscape) pinned buttons would
/// crowd out the words, so they follow the content instead, as on Android.
struct OnboardingPage<Content: View, Actions: View>: View {
    @ViewBuilder var content: Content
    @ViewBuilder var actions: Actions
    @Environment(\.dynamicTypeSize) private var typeSize
    @Environment(\.verticalSizeClass) private var verticalSizeClass

    private var inline: Bool { typeSize.isAccessibilitySize || verticalSizeClass == .compact }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                content
                if inline {
                    VStack(spacing: 4) { actions }.padding(.top, 28)
                }
            }
            .padding(.horizontal, 24)
            .padding(.bottom, 16)
            .frame(maxWidth: 560, alignment: .leading)
            .frame(maxWidth: .infinity)
        }
        .scrollBounceBehavior(.basedOnSize)
        .safeAreaInset(edge: .bottom) {
            if !inline {
                VStack(spacing: 4) { actions }
                    .padding(.horizontal, 24)
                    .padding(.top, 8)
                    .padding(.bottom, 8)
                    .frame(maxWidth: 560)
                    .frame(maxWidth: .infinity)
                    .background(AppColors.surface)
            }
        }
    }
}

struct PageTitle: View {
    let text: String
    var body: some View {
        Text(text)
            .font(.custom(AppFont.display, size: 28, relativeTo: .title).weight(.semibold))
            .foregroundStyle(AppColors.textPrimary)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityAddTraits(.isHeader)
    }
}

struct PageBody: View {
    let text: String
    var body: some View {
        Text(text)
            .font(.body)
            .foregroundStyle(AppColors.textSecondary)
            .fixedSize(horizontal: false, vertical: true)
    }
}

struct PrimaryAction: View {
    let title: String
    var enabled = true
    let action: () -> Void
    var body: some View {
        Button(action: action) { Text(title).frame(maxWidth: .infinity) }
            .buttonStyle(.accentProminent)
            .controlSize(.large)
            .disabled(!enabled)
    }
}

struct SecondaryAction: View {
    let title: String
    let action: () -> Void
    var body: some View {
        Button(action: action) { Text(title).font(.body.weight(.semibold)).frame(maxWidth: .infinity, minHeight: 44) }
            .foregroundStyle(AppColors.accent)
    }
}

/// One answer: a card that reads as a radio button (single choice) or a
/// checkbox (multiple) to VoiceOver; the chosen card gets a gold outline and a check.
struct OptionCard: View {
    let title: String
    let selected: Bool
    let multi: Bool
    let action: () -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        Button(action: action) {
            HStack(spacing: 14) {
                Text(title)
                    .font(.body.weight(.medium))
                    .foregroundStyle(AppColors.textPrimary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .fixedSize(horizontal: false, vertical: true)
                Image(systemName: selected
                      ? (multi ? "checkmark.square.fill" : "checkmark.circle.fill")
                      : (multi ? "square" : "circle"))
                    .font(.title3)
                    .foregroundStyle(selected ? AppColors.accent : AppColors.border)
                    .accessibilityHidden(true)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 14)
            .frame(minHeight: 52)
            .background(selected ? AppColors.accent.opacity(0.10) : AppColors.card, in: .rect(cornerRadius: 18))
            .overlay {
                RoundedRectangle(cornerRadius: 18)
                    .strokeBorder(selected ? AppColors.accent : AppColors.border.opacity(0.6), lineWidth: selected ? 2 : 1)
            }
            .contentShape(.rect(cornerRadius: 18))
        }
        .buttonStyle(.plain)
        .sensoryFeedback(.selection, trigger: selected)
        .animation(reduceMotion ? nil : .easeOut(duration: 0.15), value: selected)
        .accessibilityAddTraits(selected ? [.isSelected] : [])
    }
}

/// A tool's symbol, name and one line, with its Pro label or lock.
struct OnboardingToolRow: View {
    let tool: PatternsTool
    let showAccess: Bool
    var locked = false
    let action: () -> Void
    @Environment(AppModel.self) private var model
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let strings = model.strings
        Button(action: action) {
            let words = VStack(alignment: .leading, spacing: 2) {
                Text(tool.name(strings)).font(.body.weight(.semibold)).foregroundStyle(AppColors.textPrimary)
                Text(tool.line(strings)).font(.subheadline).foregroundStyle(AppColors.textSecondary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .fixedSize(horizontal: false, vertical: true)
            let marks = HStack(spacing: 8) {
                if showAccess { AccessTag(pro: tool.isPro) }
                if locked { Image(systemName: "lock.fill").font(.footnote).foregroundStyle(AppColors.textSecondary) }
                Image(systemName: "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(AppColors.textSecondary)
            }
            Group {
                if typeSize.isAccessibilitySize {
                    VStack(alignment: .leading, spacing: 10) {
                        HStack { IconBadge(systemImage: tool.systemImage); Spacer(); marks }
                        words
                    }
                } else {
                    HStack(spacing: 14) { IconBadge(systemImage: tool.systemImage); words; marks }
                }
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 12)
            .background(AppColors.card, in: .rect(cornerRadius: 18))
            .contentShape(.rect(cornerRadius: 18))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(tool.name(strings) + (tool.isPro ? ", " + strings.ot("proTag") : ""))
        .accessibilityHint(tool.line(strings))
        .accessibilityAddTraits(.isButton)
    }
}
