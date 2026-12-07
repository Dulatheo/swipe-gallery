import SwiftUI

/// The big rounded action button (Delete, Keep, Continue…).
struct SGButton: View {
    enum Kind {
        case delete, keep, primary, outline

        var fill: Color {
            switch self {
            case .delete: SGColor.delete
            case .keep: SGColor.keep
            case .primary: SGColor.lime
            case .outline: .clear
            }
        }

        var foreground: Color { self == .outline ? SGColor.text : SGColor.onAccent }
        var borderColor: Color { self == .outline ? SGColor.ink : SGColor.onAccent }
        var hasShadow: Bool { self != .outline }
    }

    enum IconPlacement { case leading, trailing }

    let title: String
    var kind: Kind
    var icon: SGIcon?
    var iconPlacement: IconPlacement = .leading
    var height: CGFloat = SGSize.buttonHeight
    var radius: CGFloat = SGRadius.button
    let action: () -> Void

    @Environment(\.isEnabled) private var isEnabled

    var body: some View {
        Button(action: action) {
            HStack(spacing: SGSpacing.small) {
                if iconPlacement == .leading { iconView }
                Text(title)
                    .sgFont(SGTextStyle.button)
                    .lineLimit(1)
                    // Large text: shrink a little before truncating ("Оставить" in a third of the width).
                    .minimumScaleFactor(0.8)
                    .truncationMode(.tail)
                if iconPlacement == .trailing { iconView }
            }
            .foregroundStyle(kind.foreground)
            .padding(.horizontal, SGSpacing.medium)
            .frame(maxWidth: .infinity, minHeight: height)
            .sgSurface(
                RoundedRectangle(cornerRadius: radius, style: .continuous),
                fill: kind.fill,
                border: SGBorder.card,
                borderColor: kind.borderColor,
                shadow: kind.hasShadow ? SGShadow.medium : nil
            )
            .opacity(isEnabled ? 1 : SGMotion.disabledOpacity)
            // The outline kind has a clear fill, which takes no taps: the whole shape must.
            .contentShape(RoundedRectangle(cornerRadius: radius, style: .continuous))
        }
        .buttonStyle(SGPressStyle())
    }

    @ViewBuilder private var iconView: some View {
        if let icon {
            icon.image
                .resizable()
                .frame(width: SGSize.icon, height: SGSize.icon)
                .accessibilityHidden(true)
        }
    }
}

/// Press feedback: the sticker moves into its shadow.
struct SGPressStyle: ButtonStyle {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .offset(
                x: configuration.isPressed ? SGShadow.medium.x / 2 : 0,
                y: configuration.isPressed ? SGShadow.medium.y / 2 : 0
            )
            .animation(reduceMotion ? nil : .easeOut(duration: 0.08), value: configuration.isPressed)
    }
}
