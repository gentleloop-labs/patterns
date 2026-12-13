import SwiftUI

/// The concept's contour lines: five nested, slightly tilted soft loops, as
/// Android's `ContourArt`. Stroke it in the accent at the strength the place
/// needs; it is decorative, so hide it from VoiceOver.
struct ContourArt: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        for i in 0..<5 {
            let f = 1 - CGFloat(i) * 0.17
            let w = rect.width * f, h = rect.height * f
            let left = rect.minX + (rect.width - w) / 2
            let top = rect.minY + (rect.height - h) / 2 + CGFloat(i) * 1.5
            func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: left + w * x, y: top + h * y) }
            // A soft rounded triangle in the box (left, top, w, h).
            path.move(to: p(0.5, 0.02))
            path.addCurve(to: p(0.98, 0.78), control1: p(0.78, 0.02), control2: p(1.02, 0.5))
            path.addCurve(to: p(0.38, 0.98), control1: p(0.95, 0.98), control2: p(0.6, 1.0))
            path.addCurve(to: p(0.02, 0.66), control1: p(0.12, 0.96), control2: p(-0.02, 0.86))
            path.addCurve(to: p(0.5, 0.02), control1: p(0.07, 0.4), control2: p(0.25, 0.02))
            path.closeSubpath()
        }
        // Tilted -8 degrees about the centre, as on Android.
        let center = CGPoint(x: rect.midX, y: rect.midY)
        let turn = CGAffineTransform(translationX: center.x, y: center.y)
            .rotated(by: -8 * .pi / 180)
            .translatedBy(x: -center.x, y: -center.y)
        return path.applying(turn)
    }
}
