import SwiftUI

/// A hard shadow: a copy of the shape offset to the bottom-right, never blurred.
struct SGHardShadow: Sendable, Equatable {
    let x: CGFloat
    let y: CGFloat
}

extension View {
    /// Draws the design's "sticker" surface behind the content: fill, ink border
    /// and an optional hard shadow, all with the same shape.
    func sgSurface<S: InsettableShape>(
        _ shape: S,
        fill: Color,
        border: CGFloat,
        borderColor: Color = SGColor.ink,
        shadow: SGHardShadow? = nil,
        shadowColor: Color = SGColor.ink
    ) -> some View {
        background {
            ZStack {
                if let shadow {
                    shape.fill(shadowColor).offset(x: shadow.x, y: shadow.y)
                }
                shape.fill(fill)
                shape.strokeBorder(borderColor, lineWidth: border)
            }
        }
    }
}
