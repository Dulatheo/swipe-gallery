import SwiftUI

/// "Done!" after a deletion: freed space, counts, the all-time total and a note about Recently Deleted.
struct DoneView: View {
    let summary: DeletionSummary
    let note: String
    let onClose: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var appeared = false

    var body: some View {
        ZStack {
            SGColor.background.ignoresSafeArea()
            if !reduceMotion { ConfettiView().ignoresSafeArea().accessibilityHidden(true) }
            VStack(spacing: SGSpacing.doneGap) {
                HStack {
                    Spacer()
                    SGIconButton(icon: .close, accessibilityLabel: L10n.A11y.close, action: onClose)
                }
                ScrollView {
                    VStack(spacing: SGSpacing.doneGap) {
                        // Rebuilt when Reduce Motion changes, so a running rotation stops.
                        DoneBadge(animate: !reduceMotion).id(reduceMotion)
                        titles.rise(appeared || reduceMotion, step: 1)
                        freedCard.rise(appeared || reduceMotion, step: 2)
                        stats.rise(appeared || reduceMotion, step: 3)
                    }
                    .padding(.vertical, SGSpacing.gap)
                    .frame(maxWidth: .infinity)
                }
                .scrollBounceBehaviorIfAvailable()
                Text(note)
                    .sgFont(SGTextStyle.small)
                    .foregroundStyle(SGColor.textSecondary)
                    .multilineTextAlignment(.center)
                SGButton(title: L10n.Done.cta, kind: .keep, icon: .arrowRight, iconPlacement: .trailing, action: onClose)
                    .padding(.trailing, SGShadow.medium.x)
            }
            .padding(.horizontal, SGSpacing.screenSide)
            .padding(.bottom, SGSpacing.screenBottom)
            .padding(.top, SGSpacing.gap)
        }
        .onAppear { appeared = true }
        .accessibilityAction(.escape, onClose)
    }

    private var titles: some View {
        VStack(spacing: SGSpacing.small) {
            Text(L10n.Done.title)
                .sgFont(SGTextStyle.title)
                .foregroundStyle(SGColor.text)
                .accessibilityAddTraits(.isHeader)
            Text(L10n.Done.subtitle)
                .sgFont(SGTextStyle.body)
                .foregroundStyle(SGColor.textSecondary)
        }
        .multilineTextAlignment(.center)
    }

    private var freedCard: some View {
        VStack(spacing: SGSpacing.tiny) {
            Text(Formatters.size(summary.freedBytes))
                .sgFont(SGTextStyle.bigNumber)
                .lineLimit(1)
                .minimumScaleFactor(0.5)
            Text(L10n.Done.freedLabel).sgFont(SGTextStyle.alertBody)
        }
        .foregroundStyle(SGColor.onAccent)
        .frame(maxWidth: .infinity)
        .padding(.vertical, SGSpacing.doneGap)
        .padding(.horizontal, SGSpacing.screenSide)
        .sgSurface(
            RoundedRectangle(cornerRadius: SGRadius.bigCard, style: .continuous),
            fill: SGColor.lime,
            border: SGBorder.card,
            borderColor: SGColor.onAccent,
            shadow: SGShadow.large
        )
        .padding(.trailing, SGShadow.large.x)
        .accessibilityElement(children: .combine)
    }

    private var stats: some View {
        HStack(spacing: SGSpacing.gap) {
            StatCard(value: Formatters.count(summary.deletedCount), label: deletedLabel)
            StatCard(value: Formatters.size(summary.totalFreedBytes), label: L10n.Done.totalFreed)
        }
        .padding(.trailing, SGShadow.medium.x)
    }

    private var deletedLabel: String {
        switch (summary.photos, summary.videos) {
        case (_, 0): L10n.Done.deletedSingle(items: L10n.Count.photos(summary.photos))
        case (0, _): L10n.Done.deletedSingle(items: L10n.Count.videos(summary.videos))
        default: L10n.Done.deleted(photos: L10n.Count.photos(summary.photos), videos: L10n.Count.videos(summary.videos))
        }
    }
}

private struct StatCard: View {
    let value: String
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: SGSpacing.tiny) {
            Text(value).sgFont(SGTextStyle.statNumber).foregroundStyle(SGColor.text).lineLimit(1).minimumScaleFactor(0.6)
            Text(label).sgFont(SGTextStyle.small).foregroundStyle(SGColor.textSecondary)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .padding(.vertical, SGSpacing.gap)
        .padding(.horizontal, SGSpacing.inner)
        .sgSurface(
            RoundedRectangle(cornerRadius: SGRadius.statCard, style: .continuous),
            fill: SGColor.surface,
            border: SGBorder.chip,
            shadow: SGShadow.medium
        )
        .accessibilityElement(children: .combine)
    }
}

/// Lime circle with a check that pops in, over slowly turning rays.
private struct DoneBadge: View {
    let animate: Bool
    @State private var scale: CGFloat = 0
    @State private var angle: Double = 0

    var body: some View {
        ZStack {
            Rays()
                .stroke(SGColor.ink, style: StrokeStyle(lineWidth: SGBorder.circleButton, lineCap: .round))
                .rotationEffect(.degrees(angle))
            SGIcon.check.image.resizable()
                .frame(width: SGSize.doneCircle / 2, height: SGSize.doneCircle / 2)
                .foregroundStyle(SGColor.onAccent)
                .frame(width: SGSize.doneCircle, height: SGSize.doneCircle)
                .sgSurface(
                    Circle(),
                    fill: SGColor.lime,
                    border: SGBorder.circleButton,
                    borderColor: SGColor.onAccent,
                    shadow: SGShadow.circle
                )
                .scaleEffect(scale)
        }
        .frame(width: SGSize.doneRays, height: SGSize.doneRays)
        .accessibilityHidden(true)
        .onAppear(perform: start)
    }

    private func start() {
        guard animate else {
            scale = 1
            return
        }
        // 0 → 1.2 → 0.94 → 1 (SGMotion.doneCheckPop), spread over donePopSeconds.
        let pop = SGMotion.doneCheckPop
        let step = Double(SGMotion.donePopSeconds) / Double(pop.count - 1)
        for (index, value) in pop.enumerated().dropFirst() {
            withAnimation(.easeOut(duration: step).delay(step * Double(index - 1))) { scale = value }
        }
        withAnimation(.linear(duration: Double(SGMotion.doneRaysRotationSeconds)).repeatForever(autoreverses: false)) {
            angle = 360
        }
    }
}

/// Eight short rays around the circle.
private struct Rays: Shape {
    func path(in rect: CGRect) -> Path {
        let center = CGPoint(x: rect.midX, y: rect.midY)
        let outer = min(rect.width, rect.height) / 2
        let length = outer * 0.18
        var path = Path()
        for index in 0..<8 {
            let angle = Double(index) * .pi / 4
            let direction = CGPoint(x: cos(angle), y: sin(angle))
            path.move(to: CGPoint(x: center.x + direction.x * (outer - length), y: center.y + direction.y * (outer - length)))
            path.addLine(to: CGPoint(x: center.x + direction.x * outer, y: center.y + direction.y * outer))
        }
        return path
    }
}

private extension View {
    /// Fades and slides up, one block after another.
    func rise(_ visible: Bool, step: Int) -> some View {
        opacity(visible ? 1 : 0)
            .offset(y: visible ? 0 : SGSpacing.screenSide)
            .animation(.easeOut(duration: 0.4).delay(Double(SGMotion.donePopSeconds) * Double(step) / 2), value: visible)
    }

    @ViewBuilder func scrollBounceBehaviorIfAvailable() -> some View {
        if #available(iOS 16.4, *) {
            scrollBounceBehavior(.basedOnSize)
        } else {
            self
        }
    }
}
