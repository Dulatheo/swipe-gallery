import SwiftUI

/// "Keep all N?" card over a dark scrim.
struct KeepAllAlert: View {
    let count: Int
    let onConfirm: () -> Void
    let onCancel: () -> Void

    var body: some View {
        ZStack {
            SGColor.alertScrim
                .ignoresSafeArea()
                .onTapGesture(perform: onCancel)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: SGSpacing.sheetGap) {
                SGIcon.undo.image.resizable()
                    .frame(width: SGSize.icon, height: SGSize.icon)
                    .foregroundStyle(SGColor.onAccent)
                    .frame(width: SGSize.alertIcon, height: SGSize.alertIcon)
                    .sgSurface(Circle(), fill: SGColor.keep, border: SGBorder.card, borderColor: SGColor.onAccent)
                    .accessibilityHidden(true)
                Text(L10n.KeepAlert.title(n: Formatters.count(count)))
                    .sgFont(SGTextStyle.alertTitle)
                    .foregroundStyle(SGColor.text)
                    .accessibilityAddTraits(.isHeader)
                Text(L10n.KeepAlert.body)
                    .sgFont(SGTextStyle.alertBody)
                    .foregroundStyle(SGColor.textSecondary)
                    .fixedSize(horizontal: false, vertical: true)
                VStack(spacing: SGSpacing.medium) {
                    SGButton(
                        title: L10n.KeepAlert.confirm,
                        kind: .keep,
                        height: SGSize.alertButtonHeight,
                        radius: SGRadius.alertButton,
                        action: onConfirm
                    )
                    SGButton(
                        title: L10n.KeepAlert.cancel,
                        kind: .outline,
                        height: SGSize.alertButtonHeight,
                        radius: SGRadius.alertButton,
                        action: onCancel
                    )
                }
                .padding(.trailing, SGShadow.medium.x)
                .padding(.top, SGSpacing.xsmall)
            }
            .padding(SGSpacing.alertPadding)
            .frame(maxWidth: SGSize.alertMaxWidth)
            .sgSurface(
                RoundedRectangle(cornerRadius: SGRadius.alert, style: .continuous),
                fill: SGColor.surface,
                border: SGBorder.card,
                shadow: SGShadow.large
            )
            .padding(SGSpacing.screenSide)
            .accessibilityElement(children: .contain)
            .accessibilityAddTraits(.isModal)
            .accessibilityAction(.escape, onCancel)
        }
    }
}
