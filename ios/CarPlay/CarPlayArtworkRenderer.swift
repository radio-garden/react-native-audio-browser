#if canImport(UIKit)
  import UIKit

  actor CarPlayArtworkRenderer {
    static let shared = CarPlayArtworkRenderer()
    private let bitmap: @Sendable (UIImage, UIColor) -> UIImage

    init(bitmap: @escaping @Sendable (UIImage, UIColor) -> UIImage = CarPlayArtworkRenderer.renderBitmap) {
      self.bitmap = bitmap
    }

    func tinted(_ image: UIImage) -> (light: UIImage, dark: UIImage) {
      (bitmap(image, .black), bitmap(image, .white))
    }

    func symbol(_ artwork: String, size: CGSize, scale: CGFloat) -> (light: UIImage, dark: UIImage)? {
      let (name, background, tint) = SFSymbolRenderer.parseArtwork(artwork)
      let lightTile = UIColor(white: 0.92, alpha: 1)
      let darkTile = UIColor(white: 0.15, alpha: 1)
      if let tint {
        guard let image = SFSymbolRenderer.image(
          name: name, canvasSize: size, scale: scale, tint: tint,
          background: background ?? (tint == .white ? darkTile : lightTile),
        ) else { return nil }
        return (image, image)
      }
      guard let light = SFSymbolRenderer.image(name: name, canvasSize: size, scale: scale, tint: .black, background: lightTile),
            let dark = SFSymbolRenderer.image(name: name, canvasSize: size, scale: scale, tint: .white, background: darkTile)
      else { return nil }
      return (light, dark)
    }

    nonisolated static func renderBitmap(_ image: UIImage, tint: UIColor) -> UIImage {
      let format = UIGraphicsImageRendererFormat()
      format.scale = image.scale
      return UIGraphicsImageRenderer(size: image.size, format: format).image { _ in
        tint.set()
        image.withRenderingMode(.alwaysTemplate).draw(in: CGRect(origin: .zero, size: image.size))
      }.withRenderingMode(.alwaysOriginal)
    }
  }
#endif
