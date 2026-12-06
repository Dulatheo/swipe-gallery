import SwiftUI

/// Temporary main screen for stage 1: shows the layout skeleton with design components.
/// Replaced by the real swipe screen in stage 2.
struct MainPlaceholderView: View {
    var body: some View {
        SGScreen {
            VStack(spacing: SGSpacing.gap) {
                HStack {
                    SGPill {
                        Text(L10n.Album.all).sgFont(SGTextStyle.albumName).lineLimit(1)
                        SGIcon.chevronDown.image.resizable().frame(width: SGSize.iconSmall, height: SGSize.iconSmall)
                    }
                    Spacer()
                    SGPill(fill: SGColor.lime, borderColor: SGColor.onAccent) {
                        Text("0 \(L10n.Units.mb)").sgFont(SGTextStyle.chipNumber)
                        Text(L10n.Main.freedLabel).sgFont(SGTextStyle.caption)
                    }
                    .foregroundStyle(SGColor.onAccent)
                }
                RoundedRectangle(cornerRadius: SGRadius.mediaCard, style: .continuous)
                    .fill(SGColor.surface)
                    .sgSurface(
                        RoundedRectangle(cornerRadius: SGRadius.mediaCard, style: .continuous),
                        fill: SGColor.surface,
                        border: SGBorder.card,
                        shadow: SGShadow.large
                    )
                    .padding(.trailing, SGShadow.large.x)
                HStack(spacing: SGSpacing.gap) {
                    SGButton(title: L10n.Main.delete, kind: .delete, icon: .arrowLeft) {}
                    SGButton(title: L10n.Main.keep, kind: .keep, icon: .arrowRight, iconPlacement: .trailing) {}
                }
                .padding(.trailing, SGShadow.medium.x)
            }
            .padding(.top, SGSpacing.gap)
        }
    }
}
