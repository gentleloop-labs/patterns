import SwiftUI
import UIKit
import XCTest
@testable import Patterns

/// Doodle must follow the resolved appearance, and a surface override must
/// win over it. The face is the clearest tell: cream in the charcoal (light)
/// artwork, near-black in the cream (dark) artwork.
@MainActor
final class MascotViewTests: XCTestCase {
    func testEveryPoseHasLightAndDarkArtworkOnOneCanvas() throws {
        for pose in MascotPose.allCases {
            let light = try XCTUnwrap(UIImage(named: pose.assetName, in: nil,
                                              compatibleWith: UITraitCollection(userInterfaceStyle: .light)), "\(pose)")
            let dark = try XCTUnwrap(UIImage(named: pose.assetName, in: nil,
                                             compatibleWith: UITraitCollection(userInterfaceStyle: .dark)), "\(pose)")
            XCTAssertEqual(light.size, dark.size, "\(pose)")
            XCTAssertEqual(light.size.width / light.size.height, MascotView.aspectRatio, accuracy: 0.001, "\(pose)")
            XCTAssertFalse(light.isEqual(dark), "\(pose) should have a separate dark variant")
        }
    }

    func testFollowsTheAppearance() throws {
        XCTAssertTrue(try faceIsLight(MascotView(.neutral), scheme: .light))
        XCTAssertFalse(try faceIsLight(MascotView(.neutral), scheme: .dark))
    }

    func testSurfaceOverrideWinsOverTheAppearance() throws {
        XCTAssertFalse(try faceIsLight(MascotView(.neutral, surface: .dark), scheme: .light))
        XCTAssertTrue(try faceIsLight(MascotView(.neutral, surface: .light), scheme: .dark))
    }

    /// Renders the mascot and samples the middle of its face.
    private func faceIsLight(_ view: MascotView, scheme: ColorScheme) throws -> Bool {
        let renderer = ImageRenderer(content: view.environment(\.colorScheme, scheme))
        renderer.scale = 1
        let image = try XCTUnwrap(renderer.cgImage)
        // The neutral pose's face sits at about 52% across and 40% down.
        let x = Int(Double(image.width) * 0.52), y = Int(Double(image.height) * 0.40)
        var pixel = [UInt8](repeating: 0, count: 4)
        let context = try XCTUnwrap(CGContext(data: &pixel, width: 1, height: 1, bitsPerComponent: 8, bytesPerRow: 4,
                                              space: CGColorSpace(name: CGColorSpace.sRGB)!,
                                              bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue))
        context.draw(image, in: CGRect(x: -x, y: -(image.height - 1 - y), width: image.width, height: image.height))
        XCTAssertGreaterThan(pixel[3], 200, "sampled a transparent pixel, not the face")
        let luminance = (Int(pixel[0]) + Int(pixel[1]) + Int(pixel[2])) / 3
        return luminance > 128
    }
}
