import AppKit

guard CommandLine.arguments.count == 4,
      let image = NSImage(contentsOfFile: CommandLine.arguments[1]),
      let source = image.cgImage(forProposedRect: nil, context: nil, hints: nil) else {
    fatalError("usage: crop-wallpaper.swift <source> <upper-output> <lower-output>")
}

func writeCrop(y: Int, to path: String) throws {
    let rect = CGRect(x: 0, y: y, width: 1920, height: 1280)
    guard let cropped = source.cropping(to: rect) else { fatalError("crop failed") }
    let rep = NSBitmapImageRep(cgImage: cropped)
    guard let data = rep.representation(using: .png, properties: [:]) else { fatalError("encode failed") }
    try data.write(to: URL(fileURLWithPath: path), options: .atomic)
}

// NSImage-backed CGImage cropping uses the visual top half at y=0 here.
try writeCrop(y: 0, to: CommandLine.arguments[2])
try writeCrop(y: 1280, to: CommandLine.arguments[3])
