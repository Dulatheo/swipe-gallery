import SwiftUI

/// 44 pt pill used for the album button and the "freed" chip.
struct SGPill<Content: View>: View {
    var fill: Color = SGColor.surface
    var borderColor: Color = SGColor.ink
    @ViewBuilder let content: Content

    var body: some View {
        HStack(spacing: SGSpacing.small) { content }
            .padding(.horizontal, SGSpacing.gap + 2)
            .frame(minHeight: SGSize.chipHeight)
            .sgSurface(Capsule(), fill: fill, border: SGBorder.chip, borderColor: borderColor)
    }
}
