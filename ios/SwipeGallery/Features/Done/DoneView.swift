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
                        SGCelebrationBadge(animate: !reduceMotion).id(reduceMotion)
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
                    .dynamicTypeSize(...DynamicTypeSize.xxxLarge) // pinned above the button, the rest scrolls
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
                .dynamicTypeSize(...SGTypeScale.displayCap)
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
            SGStatCard(value: Formatters.count(summary.deletedCount), label: deletedLabel)
            SGStatCard(value: Formatters.size(summary.totalFreedBytes), label: L10n.Done.totalFreed)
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
