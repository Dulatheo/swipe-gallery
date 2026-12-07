import SwiftUI

/// First launch: explains the idea and asks for photo access.
struct OnboardingView: View {
    let requestAccess: () -> Void

    var body: some View {
        SGStateScreen(
            title: L10n.Onboarding.title,
            message: nil,
            primary: .init(title: L10n.Onboarding.cta, icon: .arrowRight, perform: requestAccess),
            badge: { OnboardingIllustration() },
            extra: {
                VStack(spacing: SGSpacing.gap) {
                    points
                    PrivacyPolicyLink()
                }
            }
        )
    }

    private var points: some View {
        VStack(alignment: .leading, spacing: SGSpacing.gap) {
            OnboardingPoint(icon: .arrowLeft, fill: SGColor.delete, text: L10n.Onboarding.swipe)
            OnboardingPoint(icon: .undo, fill: SGColor.surface, text: L10n.Onboarding.undo)
            OnboardingPoint(icon: .check, fill: SGColor.lime, text: L10n.Onboarding.safe)
            OnboardingPoint(icon: .shield, fill: SGColor.keep, text: L10n.Onboarding.privacy)
        }
        .padding(.top, SGSpacing.medium)
    }
}

private struct OnboardingPoint: View {
    let icon: SGIcon
    let fill: Color
    let text: String

    var body: some View {
        HStack(spacing: SGSpacing.gap) {
            icon.image
                .resizable()
                .frame(width: SGSize.icon, height: SGSize.icon)
                .foregroundStyle(fill == SGColor.surface ? SGColor.text : SGColor.onAccent)
                .frame(width: SGSize.iconButton, height: SGSize.iconButton)
                .sgSurface(
                    Circle(),
                    fill: fill,
                    border: SGBorder.chip,
                    borderColor: fill == SGColor.surface ? SGColor.ink : SGColor.onAccent
                )
                .accessibilityHidden(true)
            Text(text)
                .sgFont(SGTextStyle.alertBody)
                .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: 0)
        }
        .accessibilityElement(children: .combine)
    }
}

/// A photo "sticker" with the two decision tags, as on the app icon idea.
private struct OnboardingIllustration: View {
    var body: some View {
        ZStack {
            card.rotationEffect(.degrees(SGMotion.stickerRotationBack)).offset(x: -SGSize.stickerOffsetBack)
            card.rotationEffect(.degrees(SGMotion.stickerRotationFront)).offset(x: SGSize.stickerOffsetFront)
        }
        .frame(height: SGSize.stickerStackHeight)
        .accessibilityHidden(true)
    }

    private var card: some View {
        VStack(alignment: .leading, spacing: SGSpacing.medium) {
            HStack(spacing: SGSpacing.small) {
                tag(icon: .arrowLeft, fill: SGColor.delete)
                tag(icon: .arrowRight, fill: SGColor.keep)
            }
            Spacer()
            Capsule().fill(SGColor.ink).frame(width: SGSize.stickerLineLong, height: SGBorder.circleButton)
            Capsule().fill(SGColor.ink).frame(width: SGSize.stickerLineShort, height: SGBorder.circleButton)
        }
        .padding(SGSpacing.gap)
        .frame(width: SGSize.stickerWidth, height: SGSize.stickerHeight, alignment: .topLeading)
        .sgSurface(
            RoundedRectangle(cornerRadius: SGRadius.infoPanel, style: .continuous),
            fill: SGColor.surface,
            border: SGBorder.card,
            shadow: SGShadow.large
        )
    }

    private func tag(icon: SGIcon, fill: Color) -> some View {
        icon.image
            .resizable()
            .frame(width: SGSize.stickerTagIcon, height: SGSize.stickerTagIcon)
            .foregroundStyle(SGColor.onAccent)
            .frame(width: SGSize.stickerTag, height: SGSize.stickerTag)
            .sgSurface(
                RoundedRectangle(cornerRadius: SGRadius.stickerTag, style: .continuous),
                fill: fill,
                border: SGBorder.chip,
                borderColor: SGColor.onAccent
            )
    }
}
