#if canImport(UIKit)
  import Foundation
  import os
  import Testing
  import UIKit

  @testable import AudioBrowserTestable

  @Suite("Background artwork")
  @MainActor
  struct BackgroundArtworkTests {
    /// @canon spec-ios-artwork-and-persistence-yield-the-main-actor
    @Test func symbolDiskWorkYieldsAndCachesARealPNG() async throws {
      let directory = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
      defer { try? FileManager.default.removeItem(at: directory) }
      let gate = BackgroundGate()
      let accesses = OSAllocatedUnfairLock(initialState: 0)
      defer { gate.release() }
      let renderer = SFSymbolRenderer(scale: 2, cacheDirectory: directory) { url in
        #expect(!Thread.isMainThread)
        if accesses.withLock({ $0 += 1; return $0 == 1 }) { gate.hold() }
        try FileManager.default.createDirectory(at: url, withIntermediateDirectories: true)
      }
      #expect(!FileManager.default.fileExists(atPath: directory.path))
      let render = Task { await renderer.render("sf:heart.fill?bg=#fff&fg=#000", canvasSize: CGSize(width: 40, height: 30)) }
      try await gate.waitUntilStarted()
      gate.release()
      let uri = try #require(await render.value)
      let url = try #require(URL(string: uri))
      let image = try #require(UIImage(contentsOfFile: url.path))
      #expect(image.cgImage?.width == 80)
      #expect(image.cgImage?.height == 60)
      let count = accesses.withLock { $0 }
      #expect(await renderer.render("sf:heart.fill?bg=#fff&fg=#000", canvasSize: CGSize(width: 40, height: 30)) == uri)
      #expect(accesses.withLock { $0 } == count)
      try FileManager.default.removeItem(at: url)
      #expect(await renderer.render("sf:heart.fill?bg=#fff&fg=#000", canvasSize: CGSize(width: 40, height: 30)) == uri)
      #expect(FileManager.default.fileExists(atPath: url.path))
      #expect(await renderer.render("sf:no-such-symbol") == nil)
    }

    /// @canon spec-ios-artwork-and-persistence-yield-the-main-actor
    @Test func tintingYieldsAndKeepsPixelsScaleAndAdaptiveAppearance() async throws {
      let gate = BackgroundGate()
      defer { gate.release() }
      let first = OSAllocatedUnfairLock(initialState: true)
      let renderer = CarPlayArtworkRenderer { image, tint in
        #expect(!Thread.isMainThread)
        if first.withLock({ let hold = $0; $0 = false; return hold }) { gate.hold() }
        return CarPlayArtworkRenderer.renderBitmap(image, tint: tint)
      }
      let format = UIGraphicsImageRendererFormat()
      format.scale = 3
      let source = UIGraphicsImageRenderer(size: CGSize(width: 12, height: 8), format: format).image { _ in
        UIColor.red.setFill()
        UIRectFill(CGRect(x: 0, y: 0, width: 12, height: 8))
      }
      let render = Task { await renderer.tinted(source) }
      try await gate.waitUntilStarted()
      gate.release()
      let pair = await render.value
      for image in [pair.light, pair.dark] {
        #expect(image.size == source.size)
        #expect(image.scale == 3)
        #expect(image.renderingMode == .alwaysOriginal)
      }
      #expect(try pixel(pair.light) == [0, 0, 0, 255])
      #expect(try pixel(pair.dark) == [255, 255, 255, 255])
      let adaptive = UIImage.adaptive(light: pair.light, dark: pair.dark, for: traits(.light))
      #expect(try pixel(adaptive.imageAsset!.image(with: traits(.dark))) == [255, 255, 255, 255])
    }

    private func traits(_ style: UIUserInterfaceStyle) -> UITraitCollection {
      UITraitCollection(traitsFrom: [.init(userInterfaceStyle: style), .init(displayScale: 3)])
    }

    private func pixel(_ image: UIImage) throws -> [UInt8] {
      let cgImage = try #require(image.cgImage)
      var rgba = [UInt8](repeating: 0, count: 4)
      let context = try #require(CGContext(data: &rgba, width: 1, height: 1, bitsPerComponent: 8, bytesPerRow: 4,
                                           space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue))
      context.draw(cgImage, in: CGRect(x: 0, y: 0, width: 1, height: 1))
      return rgba
    }
  }
#endif
