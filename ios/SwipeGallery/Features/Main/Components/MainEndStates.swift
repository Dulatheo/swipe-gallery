import SwiftUI

/// "All sorted": nothing left to sort in this album. Replaces the cards and the bottom buttons.
struct AllDoneContent: View {
    let albumTitle: String
    let totalFreedBytes: Int64
    let keptCount: Int
    let pendingCount: Int
    let onReview: () -> Void
    let onOtherAlbum: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        VStack(spacing: SGSpacing.gap) {
            GeometryReader { proxy in
                ScrollView {
                    VStack(spacing: SGSpacing.doneGap) {
                        SGCelebrationBadge(animate: !reduceMotion).id(reduceMotion)
                        EndStateTitles(
                            title: L10n.AllDone.title,
                            message: L10n.AllDone.body(album: albumTitle),
                            titleStyle: SGTextStyle.title
                        )
                        HStack(spacing: SGSpacing.gap) {
                            SGStatCard(value: Formatters.size(totalFreedBytes), label: L10n.Done.totalFreed)
                            SGStatCard(value: Formatters.count(keptCount), label: L10n.AllDone.kept)
                        }
                        .fixedSize(horizontal: false, vertical: true)
                        .padding(.trailing, SGShadow.medium.x)
                    }
                    .frame(maxWidth: .infinity, minHeight: proxy.size.height)
                }
            }
            VStack(spacing: SGSpacing.medium) {
                if pendingCount > 0 {
                    SGButton(title: L10n.AllDone.review(n: Formatters.count(pendingCount)), kind: .delete, icon: .trash, action: onReview)
                }
                SGButton(title: L10n.AllDone.otherAlbum, kind: .outline, action: onOtherAlbum)
            }
            .padding(.trailing, SGShadow.medium.x)
            .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
        }
    }
}

/// "Nothing here": a dashed empty card instead of media and one button to pick another album.
struct EmptyAlbumContent: View {
    let albumTitle: String
    let onOtherAlbum: () -> Void

    var body: some View {
        VStack(spacing: SGSpacing.gap) {
            GeometryReader { proxy in
                ScrollView {
                    VStack(spacing: SGSpacing.inner) {
                        SGBadgeCircle(icon: .photos, fill: SGColor.surface, foreground: SGColor.ink)
                        EndStateTitles(
                            title: L10n.EmptyAlbum.title,
                            message: L10n.EmptyAlbum.body(album: albumTitle),
                            titleStyle: SGTextStyle.sheetTitle
                        )
                    }
                    .padding(SGSpacing.screenSide)
                    .frame(maxWidth: .infinity, minHeight: proxy.size.height)
                }
            }
            .overlay {
                RoundedRectangle(cornerRadius: SGRadius.mediaCard, style: .continuous)
                    .strokeBorder(SGColor.ink, style: StrokeStyle(lineWidth: SGBorder.card, dash: [SGSpacing.small, SGSpacing.small]))
            }
            .padding(.top, SGSpacing.xsmall)
            .padding(.trailing, SGSpacing.small)
            .padding(.bottom, SGSpacing.small)
            SGButton(title: L10n.EmptyAlbum.otherAlbum, kind: .primary, icon: .chevronDown, iconPlacement: .trailing, action: onOtherAlbum)
                .padding(.trailing, SGShadow.medium.x)
                .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
        }
    }
}

private struct EndStateTitles: View {
    let title: String
    let message: String
    let titleStyle: SGTypeStyle

    var body: some View {
        VStack(spacing: SGSpacing.small) {
            Text(title)
                .sgFont(titleStyle)
                .foregroundStyle(SGColor.text)
                .accessibilityAddTraits(.isHeader)
                .dynamicTypeSize(...SGTypeScale.displayCap)
            Text(message)
                .sgFont(SGTextStyle.body)
                .foregroundStyle(SGColor.textSecondary)
        }
        .multilineTextAlignment(.center)
        .fixedSize(horizontal: false, vertical: true)
    }
}
