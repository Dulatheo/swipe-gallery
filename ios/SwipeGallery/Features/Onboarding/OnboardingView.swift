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
            extra: { points }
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
            card.rotationEffect(.degrees(-8)).offset(x: -18)
            card.rotationEffect(.degrees(6)).offset(x: 14)
        }
        .frame(height: 170)
        .accessibilityHidden(true)
    }

    private var card: some View {
        VStack(alignment: .leading, spacing: SGSpacing.medium) {
            HStack(spacing: SGSpacing.small) {
                tag(icon: .arrowLeft, fill: SGColor.delete)
                tag(icon: .arrowRight, fill: SGColor.keep)
            }
            Spacer()
            Capsule().fill(SGColor.ink).frame(width: 72, height: SGBorder.circleButton)
            Capsule().fill(SGColor.ink).frame(width: 48, height: SGBorder.circleButton)
        }
        .padding(SGSpacing.gap)
        .frame(width: 118, height: 140, alignment: .topLeading)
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
            .frame(width: 16, height: 16)
            .foregroundStyle(SGColor.onAccent)
            .frame(width: 30, height: 30)
            .sgSurface(
                RoundedRectangle(cornerRadius: SGRadius.progress + 3, style: .continuous),
                fill: fill,
                border: SGBorder.chip,
                borderColor: SGColor.onAccent
            )
    }
}
