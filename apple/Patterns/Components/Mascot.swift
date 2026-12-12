import SwiftUI

/// The nine Doodle poses, cut from the approved pose sheets by
/// `apple/scripts/extract-mascots.swift`.
enum MascotPose: String, CaseIterable, Sendable {
    case neutral, waving, walking, journaling, waiting, thinking, holdingHeart, celebrating, resting

    /// `Mascot<Pose>` in the asset catalog. Each image set holds the charcoal
    /// Doodle as Any and the cream Doodle as Dark.
    var assetName: String { "Mascot" + rawValue.prefix(1).uppercased() + rawValue.dropFirst() }

    /// Empty space on each side of the figure, as a share of the image width
    /// (the smaller of the light and dark versions; both sides match).
    var sideSpace: CGFloat {
        switch self {
        case .neutral: 0.119
        case .waving: 0.068
        case .walking: 0.099
        case .journaling: 0.105
        case .waiting: 0.102
        case .thinking: 0.107
        case .holdingHeart: 0.107
        case .celebrating: 0.042
        case .resting: 0.102
        }
    }

    /// How far the visible figure sits inside the image's edge at `height`.
    /// Pull an edge-aligned Doodle out by this so the figure meets the keyline.
    func sideInset(height: CGFloat) -> CGFloat { height * MascotView.aspectRatio * sideSpace }
}

/// The background a mascot sits on, when it differs from the app's
/// appearance: a dark card in a light app, for example.
enum MascotSurface: Sendable {
    case light, dark
}

/// Doodle in one pose, drawn in its original colours.
///
/// By default the artwork follows the resolved appearance, so it honours the
/// Appearance setting (system, light or dark) that `PatternsApp` applies with
/// `preferredColorScheme`, and switches live with it. Pass `surface` when the
/// mascot sits on a background of the other kind.
///
/// Every pose shares one canvas with the feet on the same baseline, so the
/// view reserves the same space whatever the pose or appearance. It is
/// decorative and hidden from VoiceOver unless `accessibilityLabel` is given.
struct MascotView: View {
    /// Width / height of every pose image.
    static let aspectRatio: CGFloat = 354.0 / 405.0

    let pose: MascotPose
    var surface: MascotSurface?
    var height: CGFloat
    var accessibilityLabel: String?

    init(_ pose: MascotPose, surface: MascotSurface? = nil, height: CGFloat = 120,
         accessibilityLabel: String? = nil) {
        self.pose = pose
        self.surface = surface
        self.height = height
        self.accessibilityLabel = accessibilityLabel
    }

    var body: some View {
        let image = Image(pose.assetName)
            .renderingMode(.original)
            .resizable()
            .interpolation(.high)
            .aspectRatio(Self.aspectRatio, contentMode: .fit)
            .frame(width: height * Self.aspectRatio, height: height)
        Group {
            if let surface {
                image.environment(\.colorScheme, surface == .dark ? .dark : .light)
            } else {
                image
            }
        }
        .modifier(MascotAccessibility(label: accessibilityLabel))
    }
}

private struct MascotAccessibility: ViewModifier {
    let label: String?

    func body(content: Content) -> some View {
        if let label {
            content
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(Text(label))
                .accessibilityAddTraits(.isImage)
        } else {
            content.accessibilityHidden(true)
        }
    }
}
