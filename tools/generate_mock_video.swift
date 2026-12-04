import AVFoundation
import AppKit

/// 使用仓库已有新闻图片生成 6 秒静音 H.264 演示片；不请求网络，也不覆盖已有文件。
/// 从仓库根目录运行：swift tools/generate_mock_video.swift [新的输出路径]
let project = URL(fileURLWithPath: FileManager.default.currentDirectoryPath)
let output = CommandLine.arguments.dropFirst().first.map { URL(fileURLWithPath: $0) }
    ?? project.appendingPathComponent("app/src/main/res/raw/mock_news_demo.mp4")
precondition(!FileManager.default.fileExists(atPath: output.path), "输出文件已存在，请指定新的输出路径")
try FileManager.default.createDirectory(at: output.deletingLastPathComponent(), withIntermediateDirectories: true)

/// 复用本地照片；片内明确标明演示，避免被误认为真实新闻视频。
let images = try ["mock_news_1.jpg", "mock_news_2.jpg"].map { name -> CGImage in
    let url = project.appendingPathComponent("app/src/main/res/drawable-nodpi/\(name)")
    guard let image = NSImage(contentsOf: url)?.cgImage(forProposedRect: nil, context: nil, hints: nil) else {
        throw NSError(domain: "DemoVideo", code: 1, userInfo: [NSLocalizedDescriptionKey: "无法读取 \(url.path)"])
    }
    return image
}

let width = 640
let height = 360
let fps: Int32 = 12
let frameCount = 72
let writer = try AVAssetWriter(outputURL: output, fileType: .mp4)
let compression: [String: Any] = [
    AVVideoAverageBitRateKey: 500_000,
    AVVideoProfileLevelKey: AVVideoProfileLevelH264BaselineAutoLevel,
    AVVideoMaxKeyFrameIntervalKey: fps
]
let input = AVAssetWriterInput(mediaType: .video, outputSettings: [
    AVVideoCodecKey: AVVideoCodecType.h264,
    AVVideoWidthKey: width,
    AVVideoHeightKey: height,
    AVVideoCompressionPropertiesKey: compression
])
let adaptor = AVAssetWriterInputPixelBufferAdaptor(assetWriterInput: input, sourcePixelBufferAttributes: [
    kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32ARGB,
    kCVPixelBufferWidthKey as String: width,
    kCVPixelBufferHeightKey as String: height,
    kCVPixelBufferCGImageCompatibilityKey as String: true,
    kCVPixelBufferCGBitmapContextCompatibilityKey as String: true
])
writer.add(input)
precondition(writer.startWriting(), writer.error?.localizedDescription ?? "无法开始编码")
writer.startSession(atSourceTime: .zero)

/// 每三秒切换一张照片；进度条让暂停、拖动与重播操作可见。
for frame in 0..<frameCount {
    while !input.isReadyForMoreMediaData {
        precondition(writer.status == .writing, writer.error?.localizedDescription ?? "编码中断")
        Thread.sleep(forTimeInterval: 0.005)
    }
    var pixelBuffer: CVPixelBuffer?
    precondition(CVPixelBufferPoolCreatePixelBuffer(nil, adaptor.pixelBufferPool!, &pixelBuffer) == kCVReturnSuccess)
    let buffer = pixelBuffer!
    CVPixelBufferLockBaseAddress(buffer, [])
    let context = CGContext(data: CVPixelBufferGetBaseAddress(buffer), width: width, height: height,
        bitsPerComponent: 8, bytesPerRow: CVPixelBufferGetBytesPerRow(buffer),
        space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGImageAlphaInfo.noneSkipFirst.rawValue)!
    let image = images[frame < frameCount / 2 ? 0 : 1]
    let scale = max(CGFloat(width) / CGFloat(image.width), CGFloat(height) / CGFloat(image.height))
    let imageWidth = CGFloat(image.width) * scale
    let imageHeight = CGFloat(image.height) * scale
    context.draw(image, in: CGRect(x: (CGFloat(width) - imageWidth) / 2,
        y: (CGFloat(height) - imageHeight) / 2, width: imageWidth, height: imageHeight))
    context.setFillColor(NSColor.black.withAlphaComponent(0.65).cgColor)
    context.fill(CGRect(x: 0, y: 0, width: width, height: 80))
    NSGraphicsContext.saveGraphicsState()
    NSGraphicsContext.current = NSGraphicsContext(cgContext: context, flipped: false)
    ("WhereRebirth · LOCAL VIDEO DEMO" as NSString).draw(at: NSPoint(x: 20, y: 43), withAttributes: [
        .font: NSFont.boldSystemFont(ofSize: 22), .foregroundColor: NSColor.white
    ])
    ("Bundled photos · No live news footage · 00:06" as NSString).draw(at: NSPoint(x: 20, y: 16), withAttributes: [
        .font: NSFont.systemFont(ofSize: 14), .foregroundColor: NSColor.white
    ])
    NSGraphicsContext.restoreGraphicsState()
    context.setFillColor(NSColor.systemBlue.cgColor)
    context.fill(CGRect(x: 0, y: 0, width: CGFloat(width) * CGFloat(frame + 1) / CGFloat(frameCount), height: 5))
    CVPixelBufferUnlockBaseAddress(buffer, [])
    precondition(adaptor.append(buffer, withPresentationTime: CMTime(value: Int64(frame), timescale: fps)),
        writer.error?.localizedDescription ?? "无法写入视频帧")
}
writer.endSession(atSourceTime: CMTime(value: Int64(frameCount), timescale: fps))
input.markAsFinished()
let completion = DispatchSemaphore(value: 0)
writer.finishWriting { completion.signal() }
completion.wait()
precondition(writer.status == .completed, writer.error?.localizedDescription ?? "无法完成编码")
print("Generated \(output.path) (H.264, 640×360, 6 seconds, silent)")
