import UIKit
import XCTest
@testable import Patterns

/// The paywall's Doodle must ship with both artworks on the shared canvas.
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
}
