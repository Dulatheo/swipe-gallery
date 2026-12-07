import SwiftUI

/// Where the album button is, so the menu opens right under it at any text size.
struct AlbumButtonAnchorKey: PreferenceKey {
    static let defaultValue: Anchor<CGRect>? = nil
    static func reduce(value: inout Anchor<CGRect>?, nextValue: () -> Anchor<CGRect>?) {
        value = value ?? nextValue()
    }
}

/// Dropdown of albums with a light scrim behind it; tapping the scrim closes it.
struct AlbumMenu: View {
    let albums: [Album]
    let selected: AlbumRef
    /// The album button's frame in this view's coordinates.
    let buttonFrame: CGRect
    let onSelect: (AlbumRef) -> Void
    let onClose: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var shown = false

    var body: some View {
        GeometryReader { proxy in
            ZStack(alignment: .topLeading) {
                Button(action: onClose) { SGColor.menuScrim }
                    .buttonStyle(.plain)
                    .ignoresSafeArea()
                    .accessibilityLabel(L10n.A11y.closeMenu)
                card
                    .frame(maxHeight: max(SGSize.menuItemHeight, proxy.size.height - top - SGSpacing.screenBottom), alignment: .top)
                    .offset(x: buttonFrame.minX, y: top)
                    .scaleEffect(shown || reduceMotion ? 1 : 0.92, anchor: .topLeading)
                    .opacity(shown ? 1 : 0)
            }
        }
        .onAppear {
            withAnimation(reduceMotion ? .linear(duration: 0.12) : .spring(response: 0.25, dampingFraction: 0.85)) { shown = true }
        }
        .accessibilityAction(.escape, onClose)
    }

    private var top: CGFloat { buttonFrame.maxY + SGSpacing.small }

    private var card: some View {
        ViewThatFits(in: .vertical) {
            rows
            ScrollView { rows }
        }
        .padding(SGSpacing.menuPadding)
        .frame(width: SGSize.menuWidth)
        .sgSurface(
            RoundedRectangle(cornerRadius: SGRadius.menu, style: .continuous),
            fill: SGColor.surface,
            border: SGBorder.card,
            shadow: SGShadow.large
        )
    }

    private var rows: some View {
        VStack(spacing: SGSpacing.tiny) {
            ForEach(albums) { album in
                AlbumRow(album: album, isSelected: album.ref == selected) { onSelect(album.ref) }
            }
            PrivacyPolicyLink()
                .frame(maxWidth: .infinity)
        }
    }
}

private struct AlbumRow: View {
    let album: Album
    let isSelected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: SGSpacing.medium) {
                Group {
                    if isSelected { SGIcon.check.image.resizable().frame(width: SGSize.icon, height: SGSize.icon) }
                }
                .frame(width: SGSize.iconMedium, height: SGSize.iconMedium)
                Text(album.ref.title)
                    .sgFont(SGTextStyle.albumName)
                    .lineLimit(1)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Text(Formatters.count(album.count))
                    .sgFont(SGTextStyle.caption)
                    .foregroundStyle(isSelected ? SGColor.onAccent : SGColor.textSecondary)
                    .fixedSize()
            }
            .foregroundStyle(isSelected ? SGColor.onAccent : SGColor.text)
            .padding(.vertical, SGSpacing.small)
            .padding(.leading, SGSpacing.smallPlus)
            .padding(.trailing, SGSpacing.medium)
            .frame(minHeight: SGSize.menuItemHeight)
            .background {
                if isSelected {
                    RoundedRectangle(cornerRadius: SGRadius.menuItem, style: .continuous)
                        .fill(SGColor.lime)
                        .overlay(
                            RoundedRectangle(cornerRadius: SGRadius.menuItem, style: .continuous)
                                .strokeBorder(SGColor.onAccent, lineWidth: SGBorder.chip)
                        )
                }
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(album.ref.title)
        .accessibilityValue(Formatters.count(album.count))
        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : .isButton)
    }
}
