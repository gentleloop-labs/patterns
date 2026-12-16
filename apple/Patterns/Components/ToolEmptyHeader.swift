import SwiftUI

/// A tool's empty state: Doodle beside the title and message, as Android's
/// `ToolEmpty`. At accessibility text sizes Doodle sits above the words so
/// they keep the row's full width. The caller adds the button below.
struct ToolEmptyHeader: View {
    let pose: MascotPose
    let title: String
    let message: String
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        if typeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: 6) {
                // The figure, not its transparent canvas, starts on the text's edge.
                MascotView(pose, height: 80).padding(.leading, -pose.sideInset(height: 80))
                words
            }
        } else {
            HStack(alignment: .top, spacing: 16) {
                words.frame(maxWidth: .infinity, alignment: .leading)
                MascotView(pose, height: 88).padding(.trailing, -pose.sideInset(height: 88))
            }
        }
    }

    private var words: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title).font(.headline).accessibilityAddTraits(.isHeader)
            Text(message).font(.subheadline).foregroundStyle(AppColors.textSecondary)
        }
        // Beside Doodle, a list row can under-measure the words and cut
        // them to one line; let them take the height they need.
        .fixedSize(horizontal: false, vertical: true)
    }
}
