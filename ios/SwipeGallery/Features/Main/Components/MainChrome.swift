import SwiftUI

/// Album button, "freed" chip and the confirm (trash) button.
struct MainTopBar: View {
    let albumTitle: String
    let freedBytes: Int64
    let pendingCount: Int
    var hint: HintFrame?
    let onAlbumTap: () -> Void
    let onConfirm: () -> Void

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
            .layoutPriority(1)
            Spacer(minLength: 0)
            HStack(spacing: SGSpacing.small) {
                SGPill(fill: SGColor.lime, borderColor: SGColor.onAccent) {
                    Text(Formatters.size(freedBytes)).sgFont(SGTextStyle.chipNumber).fixedSize()
                    Text(L10n.Main.freedLabel).sgFont(SGTextStyle.caption).lineLimit(1)
                }
                .foregroundStyle(SGColor.onAccent)
                .accessibilityElement(children: .combine)
                .accessibilityIdentifier("freedChip")
                ConfirmButton(count: pendingCount, hint: hint, action: onConfirm)
            }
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

/// Delete, undo and Keep.
struct MainBottomBar: View {
    let enabled: Bool
    let canUndo: Bool
    let onDelete: () -> Void
    let onUndo: () -> Void
    let onKeep: () -> Void

    var body: some View {
        HStack(spacing: SGSpacing.gap) {
            SGButton(title: L10n.Main.delete, kind: .delete, icon: .arrowLeft, action: onDelete)
                .disabled(!enabled)
                .accessibilityIdentifier("deleteButton")
            UndoButton(action: onUndo)
                .disabled(!canUndo)
            SGButton(title: L10n.Main.keep, kind: .keep, icon: .arrowRight, iconPlacement: .trailing, action: onKeep)
                .disabled(!enabled)
                .accessibilityIdentifier("keepButton")
        }
        .padding(.trailing, SGShadow.medium.x)
        .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
    }
}

/// Round button that brings back the previous card.
struct UndoButton: View {
    let action: () -> Void
    @Environment(\.isEnabled) private var isEnabled

    var body: some View {
        Button(action: action) {
            SGIcon.undo.image
                .resizable()
                .frame(width: SGSize.iconLarge, height: SGSize.iconLarge)
                .foregroundStyle(SGColor.text)
                .frame(width: SGSize.confirmButton, height: SGSize.confirmButton)
                .sgSurface(Circle(), fill: SGColor.surface, border: SGBorder.circleButton, shadow: SGShadow.medium)
                .opacity(isEnabled ? 1 : SGMotion.disabledOpacity)
        }
        .buttonStyle(SGPressStyle())
        .accessibilityLabel(L10n.A11y.undo)
        .accessibilityIdentifier("undoButton")
    }
}

/// Small red trash button that opens the review sheet; shows the number of marked items.
struct ConfirmButton: View {
    let count: Int
    /// The hint pulses the button and sends a glow ring out of it.
    var hint: HintFrame?
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            SGIcon.trash.image
                .resizable()
                .frame(width: SGSize.icon, height: SGSize.icon)
                .foregroundStyle(SGColor.onAccent)
                .frame(width: SGSize.iconButton, height: SGSize.iconButton)
                .sgSurface(Circle(), fill: SGColor.delete, border: SGBorder.chip, borderColor: SGColor.onAccent)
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
                .padding(.horizontal, SGSpacing.xsmall)
                .frame(minWidth: SGSize.badge * 0.8, minHeight: SGSize.badge * 0.8)
                .sgSurface(Capsule(), fill: SGColor.lime, border: SGBorder.chip, borderColor: SGColor.onAccent)
                .offset(x: SGSpacing.small, y: -SGSpacing.small)
                .dynamicTypeSize(...DynamicTypeSize.large)
        }
    }
}
