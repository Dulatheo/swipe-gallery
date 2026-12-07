import SwiftUI

/// Album button and "freed" chip.
struct MainTopBar: View {
    let albumTitle: String
    let freedBytes: Int64
    let onAlbumTap: () -> Void

    var body: some View {
        HStack(spacing: SGSpacing.medium) {
            Button(action: onAlbumTap) {
                SGPill {
                    Text(albumTitle).sgFont(SGTextStyle.albumName).lineLimit(1)
                    SGIcon.chevronDown.image.resizable().frame(width: SGSize.iconSmall, height: SGSize.iconSmall)
                }
            }
            .buttonStyle(SGPressStyle())
            .anchorPreference(key: AlbumButtonAnchorKey.self, value: .bounds) { $0 }
            .accessibilityLabel(L10n.A11y.pickAlbum(album: albumTitle))
            .accessibilityIdentifier("albumButton")
            Spacer(minLength: 0)
            SGPill(fill: SGColor.lime, borderColor: SGColor.onAccent) {
                Text(Formatters.size(freedBytes)).sgFont(SGTextStyle.chipNumber).fixedSize()
                Text(L10n.Main.freedLabel).sgFont(SGTextStyle.caption).lineLimit(1)
            }
            .foregroundStyle(SGColor.onAccent)
            .accessibilityElement(children: .combine)
            .accessibilityIdentifier("freedChip")
        }
        .avoidingWindowControls()
        .dynamicTypeSize(...DynamicTypeSize.xxLarge)
    }
}

/// Progress bar with "Sorted X of Y".
struct MainProgress: View {
    let decided: Int
    let total: Int
    let progress: Double

    var body: some View {
        VStack(alignment: .leading, spacing: SGSpacing.small) {
            GeometryReader { proxy in
                Capsule()
                    .fill(SGColor.ink)
                    .frame(width: proxy.size.width * progress)
            }
            .frame(height: SGSize.progressHeight)
            .sgSurface(RoundedRectangle(cornerRadius: SGRadius.progress), fill: SGColor.surface, border: SGBorder.chip)
            .clipShape(RoundedRectangle(cornerRadius: SGRadius.progress))
            Text(L10n.Main.progress(done: Formatters.count(decided), total: Formatters.count(total)))
                .sgFont(SGTextStyle.small)
                .foregroundStyle(SGColor.textSecondary)
        }
        .accessibilityElement(children: .combine)
        .accessibilityIdentifier("progress")
    }
}

/// Delete, confirm (with pending counter) and Keep.
struct MainBottomBar: View {
    let pendingCount: Int
    let enabled: Bool
    var hint: HintFrame?
    let onDelete: () -> Void
    let onKeep: () -> Void
    let onConfirm: () -> Void

    var body: some View {
        HStack(spacing: SGSpacing.gap) {
            SGButton(title: L10n.Main.delete, kind: .delete, icon: .arrowLeft, action: onDelete)
                .disabled(!enabled)
                .accessibilityIdentifier("deleteButton")
            ConfirmButton(count: pendingCount, hint: hint, action: onConfirm)
            SGButton(title: L10n.Main.keep, kind: .keep, icon: .arrowRight, iconPlacement: .trailing, action: onKeep)
                .disabled(!enabled)
                .accessibilityIdentifier("keepButton")
        }
        .padding(.trailing, SGShadow.medium.x)
        .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
    }
}

/// Round lime button that opens the review sheet; shows the number of marked items.
struct ConfirmButton: View {
    let count: Int
    /// The hint pulses the button and sends a glow ring out of it.
    var hint: HintFrame?
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            SGIcon.check.image
                .resizable()
                .frame(width: SGSize.iconLarge, height: SGSize.iconLarge)
                .foregroundStyle(SGColor.onAccent)
                .frame(width: SGSize.confirmButton, height: SGSize.confirmButton)
                .sgSurface(
                    Circle(),
                    fill: SGColor.lime,
                    border: SGBorder.circleButton,
                    borderColor: SGColor.onAccent,
                    shadow: SGShadow.medium
                )
                .overlay(alignment: .topTrailing) { badge }
                .background { glow }
                .scaleEffect(hint?.buttonScale ?? 1)
        }
        .buttonStyle(SGPressStyle())
        .accessibilityLabel(hasPending ? L10n.A11y.confirmDeletion(n: Formatters.count(count)) : L10n.A11y.confirmDeletionEmpty)
        .accessibilityIdentifier("confirmButton")
    }

    private var hasPending: Bool { count >= 1 }

    @ViewBuilder private var glow: some View {
        if let hint, hint.glowOpacity > 0 {
            Circle()
                .strokeBorder(SGColor.ringGlow, lineWidth: SGBorder.glowRing)
                .padding(-SGBorder.glowRing)
                .scaleEffect(hint.glowScale)
                .opacity(hint.glowOpacity)
                .accessibilityHidden(true)
        }
    }

    @ViewBuilder private var badge: some View {
        if hasPending {
            Text(Formatters.count(count))
                .sgFont(SGTextStyle.badge)
                .foregroundStyle(SGColor.onAccent)
                .lineLimit(1)
                .fixedSize()
                .padding(.horizontal, SGSpacing.small)
                .frame(minWidth: SGSize.badge, minHeight: SGSize.badge)
                .sgSurface(Capsule(), fill: SGColor.delete, border: SGBorder.chip, borderColor: SGColor.onAccent)
                .offset(x: SGSpacing.medium, y: -SGSpacing.xsmall)
                .dynamicTypeSize(...DynamicTypeSize.large)
        }
    }
}
