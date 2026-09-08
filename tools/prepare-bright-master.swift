import AppKit
// Production framing: select two 3:2 panels without stretching, then normalize pixels.
guard (3...4).contains(CommandLine.arguments.count),
      let ns = NSImage(contentsOfFile: CommandLine.arguments[1]),
      let source = ns.cgImage(forProposedRect: nil, context: nil, hints: nil) else {
    fatalError("usage: prepare-bright-master.swift <generated-master> <1920x2560-master> [seam-y]")
}
// Some generated diptychs place the visual seam off center. An explicit seam
// excludes two blended rows on each side before fitting each panel separately.
let explicitSeam = CommandLine.arguments.count == 4
guard let seam = explicitSeam ? Int(CommandLine.arguments[3]) : source.height / 2 else { fatalError("Invalid seam number") }
let gutter = explicitSeam ? 2 : 0
guard seam > gutter + 2, seam < source.height - gutter - 2 else { fatalError("Invalid seam") }
let color = CGColorSpace(name: CGColorSpace.sRGB)!
let ctx = CGContext(data: nil, width: 1920, height: 2560, bitsPerComponent: 8, bytesPerRow: 1920 * 4, space: color, bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)!
ctx.setFillColor(CGColor(red: 0.99, green: 0.98, blue: 0.94, alpha: 1))
ctx.fill(CGRect(x: 0, y: 0, width: 1920, height: 2560))
ctx.interpolationQuality = .high
for panel in 0..<2 {
    let start = panel == 0 ? 0 : seam + gutter
    let panelHeight = panel == 0 ? seam - gutter : source.height - start
    let units = min(source.width / 3, panelHeight / 2)
    let width = units * 3, height = units * 2
    let region = CGRect(x: (source.width - width) / 2, y: start + (panelHeight - height) / 2, width: width, height: height)
    guard let cropped = source.cropping(to: region) else { fatalError("Cannot crop panel") }
    ctx.draw(cropped, in: CGRect(x: 0, y: panel == 0 ? 1280 : 0, width: 1920, height: 1280))
    print("panel \(panel): source crop \(region) -> 1920x1280, no aspect distortion")
}
let result = NSBitmapImageRep(cgImage: ctx.makeImage()!)
try result.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: CommandLine.arguments[2]), options: .atomic)
