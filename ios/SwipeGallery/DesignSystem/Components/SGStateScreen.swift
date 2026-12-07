import SwiftUI

/// Shared layout for full-screen states: onboarding, no access, empty album.
/// A badge on top, a title, a body, optional extra content and up to two buttons.
struct SGStateScreen<Badge: View, Extra: View>: View {
    struct Action {
        let title: String
        var kind: SGButton.Kind = .primary
        var icon: SGIcon?
        var iconPlacement: SGButton.IconPlacement = .trailing
        let perform: () -> Void
    }

    let title: String
    let message: String?
    var primary: Action?
    var secondary: Action?
    @ViewBuilder let badge: Badge
    @ViewBuilder let extra: Extra

    var body: some View {
        SGScreen {
            VStack(spacing: SGSpacing.gap) {
                // Scrolls at large Dynamic Type sizes; the actions stay pinned at the bottom.
                GeometryReader { proxy in
                    ScrollView {
                        content.frame(minHeight: proxy.size.height)
                    }
                }
                buttons
            }
        }
    }

    private var content: some View {
        VStack(spacing: SGSpacing.gap) {
            badge
            VStack(spacing: SGSpacing.small) {
                Text(title)
                    .sgFont(SGTextStyle.title)
                    .multilineTextAlignment(.center)
                    .accessibilityAddTraits(.isHeader)
                    .dynamicTypeSize(...SGTypeScale.displayCap)
                if let message {
                    Text(message)
                        .sgFont(SGTextStyle.body)
                        .foregroundStyle(SGColor.textSecondary)
                        .multilineTextAlignment(.center)
                }
            }
            .fixedSize(horizontal: false, vertical: true)
            extra
        }
        .padding(.vertical, SGSpacing.gap)
    }

    private var buttons: some View {
        VStack(spacing: SGSpacing.medium) {
            ForEach([primary, secondary].compactMap { $0 }, id: \.title) { action in
                SGButton(
                    title: action.title,
                    kind: action.kind,
                    icon: action.icon,
                    iconPlacement: action.iconPlacement,
                    action: action.perform
                )
            }
        }
        .padding(.trailing, SGShadow.medium.x)
    }
}

/// The round "sticker" badge used on state screens.
struct SGBadgeCircle: View {
    let icon: SGIcon
    var fill: Color = SGColor.lime
    /// Icon and border; `SGColor.ink` on the theme surface.
    var foreground: Color = SGColor.onAccent

    var body: some View {
        icon.image
            .resizable()
            .frame(width: SGSize.badgeIcon, height: SGSize.badgeIcon)
            .foregroundStyle(foreground)
            .frame(width: SGSize.doneCircle, height: SGSize.doneCircle)
            .sgSurface(
                Circle(),
                fill: fill,
                border: SGBorder.circleButton,
                borderColor: foreground,
                shadow: SGShadow.circle
            )
            .accessibilityHidden(true)
    }
}
