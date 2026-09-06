import AppKit
// Packaging: combine unchanged upper-screen pixels and revised lower-screen pixels.
guard CommandLine.arguments.count == 4 else { fatalError("usage: compose-wallpaper.swift <upper.png> <lower.png> <master.png>") }
func read(_ path: String) -> CGImage {
    guard let image = NSImage(contentsOfFile: path),
          let cg = image.cgImage(forProposedRect: nil, context: nil, hints: nil),
          cg.width == 1920, cg.height == 1280 else { fatalError("expected 1920x1280 PNG") }
    return cg
}
let upper = read(CommandLine.arguments[1]), lower = read(CommandLine.arguments[2])
let color = CGColorSpace(name: CGColorSpace.sRGB)!
let ctx = CGContext(data: nil, width: 1920, height: 2560, bitsPerComponent: 8, bytesPerRow: 1920 * 4, space: color, bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)!
ctx.interpolationQuality = .none
ctx.draw(upper, in: CGRect(x: 0, y: 1280, width: 1920, height: 1280))
ctx.draw(lower, in: CGRect(x: 0, y: 0, width: 1920, height: 1280))
let result = NSBitmapImageRep(cgImage: ctx.makeImage()!)
try result.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: CommandLine.arguments[3]), options: .atomic)
