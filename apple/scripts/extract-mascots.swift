// Cuts the approved Doodle pose sheets into one transparent image per pose and
// writes them into the native app's asset catalog, light and dark together.
//
//   swift apple/scripts/extract-mascots.swift
//
// Sources (3x3 grids, reading order = Pose order below):
//   assets/mascot/doodle-pose-sheet-v1.png       charcoal Doodle, light surfaces
//   assets/mascot/doodle-pose-sheet-dark-v1.png  cream Doodle, dark surfaces
//
// The artwork is never redrawn, scaled or recoloured: each pose's pixels are
// copied byte for byte. Every image (all poses, both sheets) shares one
// canvas size, with the figure centred horizontally and its lowest point on
// the same baseline, so switching appearance or pose causes no movement.
// Only pixels outside a pose's own padded bounds are left out; in the sheets
// those are background specks at alpha 1 to 2, invisible on any surface.

import CoreGraphics
import Foundation
import ImageIO
import UniformTypeIdentifiers

let poses = ["neutral", "waving", "walking", "journaling", "waiting",
             "thinking", "holdingHeart", "celebrating", "resting"]
let padding = 16        // transparent margin around the tallest/widest pose
let solidAlpha: UInt8 = 128
let minPixelsPerLine = 3 // ignores lone specks when finding a pose's bounds

let root = URL(fileURLWithPath: CommandLine.arguments.first!)
    .deletingLastPathComponent().deletingLastPathComponent().deletingLastPathComponent()
let catalog = root.appendingPathComponent("apple/Patterns/Resources/Assets.xcassets/Mascot")

struct Sheet {
    let width: Int, height: Int, bytes: [UInt8] // RGBA, straight alpha, as stored

    init(_ path: String) {
        let url = root.appendingPathComponent(path)
        guard let source = CGImageSourceCreateWithURL(url as CFURL, nil),
              let image = CGImageSourceCreateImageAtIndex(source, 0, nil) else { fatalError("cannot read \(path)") }
        guard image.bitsPerPixel == 32, image.bitsPerComponent == 8, image.alphaInfo == .last else {
            fatalError("\(path): expected 8-bit RGBA with straight alpha")
        }
        let w = image.width, h = image.height, rowBytes = image.bytesPerRow
        let data = image.dataProvider!.data! as Data
        var out = [UInt8](repeating: 0, count: w * h * 4)
        data.withUnsafeBytes { raw in
            for y in 0..<h {
                for x in 0..<(w * 4) { out[y * w * 4 + x] = raw[y * rowBytes + x] }
            }
        }
        width = w
        height = h
        bytes = out
    }

    func alpha(_ x: Int, _ y: Int) -> UInt8 { bytes[(y * width + x) * 4 + 3] }

    /// Three bands of solid content along one axis, split at the gaps.
    func bands(vertical: Bool) -> [Range<Int>] {
        let length = vertical ? height : width, across = vertical ? width : height
        var runs: [Range<Int>] = []
        var start: Int?
        for i in 0...length {
            var count = 0
            if i < length {
                for j in 0..<across where (vertical ? alpha(j, i) : alpha(i, j)) >= solidAlpha { count += 1 }
            }
            if count >= minPixelsPerLine, start == nil { start = i }
            if count < minPixelsPerLine, let s = start { if i - s > 40 { runs.append(s..<i) }; start = nil }
        }
        guard runs.count == 3 else { fatalError("expected 3 bands, found \(runs)") }
        // Cells reach halfway into each gap.
        var cells: [Range<Int>] = []
        for (k, r) in runs.enumerated() {
            let lo = k == 0 ? 0 : (runs[k - 1].upperBound + r.lowerBound) / 2
            let hi = k == 2 ? length : (r.upperBound + runs[k + 1].lowerBound) / 2
            cells.append(lo..<hi)
        }
        return cells
    }

    /// Tight bounds of the figure inside one cell.
    func bounds(xs: Range<Int>, ys: Range<Int>) -> (x: Range<Int>, y: Range<Int>) {
        func solid(_ count: Int) -> Bool { count >= minPixelsPerLine }
        let cols = xs.filter { x in solid(ys.filter { alpha(x, $0) >= solidAlpha }.count) }
        let rows = ys.filter { y in solid(xs.filter { alpha($0, y) >= solidAlpha }.count) }
        return (cols.first!..<(cols.last! + 1), rows.first!..<(rows.last! + 1))
    }
}

let light = Sheet("assets/mascot/doodle-pose-sheet-v1.png")
let dark = Sheet("assets/mascot/doodle-pose-sheet-dark-v1.png")

typealias Cut = (sheet: Sheet, cell: (x: Range<Int>, y: Range<Int>), box: (x: Range<Int>, y: Range<Int>))
func cuts(_ sheet: Sheet) -> [Cut] {
    let cols = sheet.bands(vertical: false), rows = sheet.bands(vertical: true)
    return rows.flatMap { ry in cols.map { cx in (sheet, (cx, ry), sheet.bounds(xs: cx, ys: ry)) } }
}
let lightCuts = cuts(light), darkCuts = cuts(dark)
let all = lightCuts + darkCuts
let canvasW = all.map { $0.box.x.count }.max()! + 2 * padding
let canvasH = all.map { $0.box.y.count }.max()! + 2 * padding

func render(_ cut: Cut) -> CGImage {
    var out = [UInt8](repeating: 0, count: canvasW * canvasH * 4)
    // Figure's bottom-centre goes to (canvasW / 2, canvasH - padding).
    let dx = canvasW / 2 - (cut.box.x.lowerBound + cut.box.x.count / 2)
    let dy = (canvasH - padding) - cut.box.y.upperBound
    let xs = max(cut.box.x.lowerBound - padding, cut.cell.x.lowerBound)..<min(cut.box.x.upperBound + padding, cut.cell.x.upperBound)
    let ys = max(cut.box.y.lowerBound - padding, cut.cell.y.lowerBound)..<min(cut.box.y.upperBound + padding, cut.cell.y.upperBound)
    for y in ys {
        for x in xs {
            let tx = x + dx, ty = y + dy
            guard tx >= 0, tx < canvasW, ty >= 0, ty < canvasH else { continue }
            let s = (y * cut.sheet.width + x) * 4, t = (ty * canvasW + tx) * 4
            for c in 0..<4 { out[t + c] = cut.sheet.bytes[s + c] }
        }
    }
    let provider = CGDataProvider(data: Data(out) as CFData)!
    return CGImage(width: canvasW, height: canvasH, bitsPerComponent: 8, bitsPerPixel: 32,
                   bytesPerRow: canvasW * 4, space: CGColorSpace(name: CGColorSpace.sRGB)!,
                   bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.last.rawValue),
                   provider: provider, decode: nil, shouldInterpolate: false, intent: .defaultIntent)!
}

func writePNG(_ image: CGImage, to url: URL) {
    let dest = CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil)!
    CGImageDestinationAddImage(dest, image, nil)
    guard CGImageDestinationFinalize(dest) else { fatalError("cannot write \(url.path)") }
}

let fm = FileManager.default
try? fm.removeItem(at: catalog)
try! fm.createDirectory(at: catalog, withIntermediateDirectories: true)
try! #"{"info":{"author":"xcode","version":1}}"#.appending("\n")
    .write(to: catalog.appendingPathComponent("Contents.json"), atomically: true, encoding: .utf8)

for (i, pose) in poses.enumerated() {
    let name = "Mascot" + pose.prefix(1).uppercased() + pose.dropFirst()
    let set = catalog.appendingPathComponent("\(name).imageset")
    try! fm.createDirectory(at: set, withIntermediateDirectories: true)
    writePNG(render(lightCuts[i]), to: set.appendingPathComponent("\(name).png"))
    writePNG(render(darkCuts[i]), to: set.appendingPathComponent("\(name)-dark.png"))
    // Any = charcoal art for light surfaces, Dark = cream art. Original
    // colours: rendered as an original image, never a template.
    let contents = """
    {
      "images" : [
        { "filename" : "\(name).png", "idiom" : "universal" },
        { "appearances" : [ { "appearance" : "luminosity", "value" : "dark" } ],
          "filename" : "\(name)-dark.png", "idiom" : "universal" }
      ],
      "info" : { "author" : "xcode", "version" : 1 },
      "properties" : { "preserves-vector-representation" : false, "template-rendering-intent" : "original" }
    }

    """
    try! contents.write(to: set.appendingPathComponent("Contents.json"), atomically: true, encoding: .utf8)
    print("\(name): light box \(lightCuts[i].box.x.count)x\(lightCuts[i].box.y.count), dark box \(darkCuts[i].box.x.count)x\(darkCuts[i].box.y.count)")
}
print("canvas \(canvasW)x\(canvasH) px for every pose, light and dark")
