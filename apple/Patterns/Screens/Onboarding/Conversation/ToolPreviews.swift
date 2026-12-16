import PatternsCore
import SwiftUI

/// A miniature of a real tool with made-up content, marked "Example" and, for
/// Pro tools, "Pro" (Android's `ToolPreviewCard`). VoiceOver reads one
/// summary line instead of the fictional details.
struct ToolPreviewCard: View {
    let preview: ToolPreview
    @Environment(AppModel.self) private var model
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        let s = model.strings
        let name = preview.tool.name(s)
        let summary = s.onboardingPreviewLabel(tool: name) + (preview.tool.isPro ? ". " + s.ot("proTag") : "")
        VStack(alignment: .leading, spacing: 10) {
            let labels = HStack(spacing: 8) {
                Text(s.ot("exampleTag")).font(.caption2).foregroundStyle(AppColors.textSecondary)
                if preview.tool.isPro { AccessTag(pro: true) }
            }
            HStack(spacing: 8) {
                Image(systemName: preview.tool.systemImage).font(.subheadline).foregroundStyle(AppColors.accent)
                Text(name).font(.subheadline.weight(.semibold)).foregroundStyle(AppColors.textPrimary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if !typeSize.isAccessibilitySize { labels }
            }
            if typeSize.isAccessibilitySize { labels }
            inner(s)
        }
        .padding(14)
        .background(AppColors.card, in: .rect(cornerRadius: 18))
        .overlay { RoundedRectangle(cornerRadius: 18).strokeBorder(AppColors.border.opacity(0.7), lineWidth: 1) }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(summary)
    }

    @ViewBuilder
    private func inner(_ s: Strings) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            switch preview {
            case .compulsionDelay: delay(s)
            case .guidedErp:
                steps(s.op("erpPlan"), [s.op("erpStep1"), s.op("erpStep2"), s.op("erpStep3")], done: 1)
            case .exposureHierarchy: hierarchy(s)
            case .responsePrevention: prevention(s)
            case .uncertaintyTraining: uncertainty(s)
            case .reflectionJournal: reflection(s)
            case .structuredPrograms:
                steps("\(s.op("programWeek")) · \(s.op("programTitle"))",
                      [s.op("programItem1"), s.op("programItem2"), s.op("programItem3")], done: 1)
            case .practiceActivity: activity(s)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(12)
        .background(AppColors.surface, in: .rect(cornerRadius: 12))
    }

    private func small(_ text: String, strong: Bool = false) -> some View {
        Text(text)
            .font(strong ? .footnote.weight(.semibold) : .footnote)
            .foregroundStyle(strong ? AppColors.textPrimary : AppColors.textSecondary)
            .fixedSize(horizontal: false, vertical: true)
    }

    private func delay(_ s: Strings) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 12) {
                Text("5:00")
                    .font(.caption.weight(.semibold).monospacedDigit())
                    .foregroundStyle(AppColors.textPrimary)
                    .frame(width: 52, height: 52)
                    .overlay { Circle().strokeBorder(AppColors.accent, lineWidth: 4) }
                VStack(alignment: .leading, spacing: 2) {
                    small(s.op("delayTask"), strong: true)
                    small(s.op("delayTimer"))
                }
            }
            small(s.op("delayNote"))
        }
    }

    private func steps(_ title: String, _ items: [String], done: Int) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            small(title, strong: true)
            ForEach(Array(items.enumerated()), id: \.offset) { i, item in
                HStack(spacing: 10) {
                    Image(systemName: i < done ? "checkmark.circle.fill" : "circle")
                        .font(.footnote)
                        .foregroundStyle(i < done ? AppColors.accent : AppColors.border)
                    small(item)
                }
            }
        }
    }

    private func hierarchy(_ s: Strings) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            small(s.op("hierarchyTitle"), strong: true)
            // Easier at the bottom, as on a ladder; the numbers are expected distress out of 100.
            ForEach([("hierarchyStep3", 75), ("hierarchyStep2", 55), ("hierarchyStep1", 30)], id: \.0) { key, level in
                HStack(spacing: 10) {
                    Text("\(level)")
                        .font(.caption2.weight(.semibold).monospacedDigit())
                        .foregroundStyle(AppColors.accent)
                        .frame(width: 34)
                        .padding(.vertical, 3)
                        .background(AppColors.accent.opacity(0.16), in: .rect(cornerRadius: 8))
                    small(s.op(key))
                }
            }
        }
    }

    private func prevention(_ s: Strings) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            small(s.op("preventionUrge"), strong: true)
            small(s.op("preventionInstead"))
            Text(s.op("preventionChip"))
                .font(.caption2)
                .foregroundStyle(AppColors.positive)
                .padding(.horizontal, 10)
                .padding(.vertical, 3)
                .background(AppColors.positive.opacity(0.15), in: .capsule)
        }
    }

    private func uncertainty(_ s: Strings) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(s.op("uncertaintyPrompt")).font(.subheadline).foregroundStyle(AppColors.textPrimary)
                .fixedSize(horizontal: false, vertical: true)
            Text(s.op("uncertaintyAction"))
                .font(.caption.weight(.semibold))
                .foregroundStyle(AppColors.onAccent)
                .padding(.horizontal, 12)
                .padding(.vertical, 5)
                .background(AppColors.accent, in: .capsule)
        }
    }

    private func reflection(_ s: Strings) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            small(s.op("reflectionExpected"), strong: true)
            small(s.op("reflectionExpectedText"))
            small(s.op("reflectionHappened"), strong: true)
            small(s.op("reflectionHappenedText"))
        }
    }

    private func activity(_ s: Strings) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 16) {
                VStack(alignment: .leading) { Text("4").font(.title3.weight(.semibold)); small(s.op("activityDays")) }
                VStack(alignment: .leading) { Text("6").font(.title3.weight(.semibold)); small(s.op("activitySessions")) }
            }
            .foregroundStyle(AppColors.textPrimary)
            small(s.op("activityWeek"))
            HStack(alignment: .bottom, spacing: 6) {
                ForEach(Array([0.3, 0.0, 0.6, 0.45, 0.0, 0.8, 0.5].enumerated()), id: \.offset) { _, h in
                    RoundedRectangle(cornerRadius: 4)
                        .fill(h == 0 ? AppColors.input : AppColors.accent)
                        .frame(width: 14, height: 4 + 32 * h)
                }
            }
            .frame(height: 36, alignment: .bottom)
        }
    }
}
