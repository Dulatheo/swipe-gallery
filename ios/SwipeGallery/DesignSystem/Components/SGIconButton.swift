import SwiftUI

/// Round 44×44 icon button on the themed surface (✕, sound…).
struct SGIconButton: View {
    let icon: SGIcon
    let accessibilityLabel: String
    var fill: Color = SGColor.surface
    var foreground: Color = SGColor.text
    var borderColor: Color = SGColor.ink
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            icon.image
                .resizable()
                .frame(width: SGSize.icon, height: SGSize.icon)
                .foregroundStyle(foreground)
                .frame(width: SGSize.iconButton, height: SGSize.iconButton)
                .sgSurface(Circle(), fill: fill, border: SGBorder.chip, borderColor: borderColor)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(accessibilityLabel)
    }
}
