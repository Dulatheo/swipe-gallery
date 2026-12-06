import SwiftUI

/// Photo or video preview with the white info panel.
struct MediaCardView: View {
    let card: CardModel
    let loadImage: (String, CGSize) async -> UIImage?

    @Environment(\.displayScale) private var displayScale
    @State private var image: UIImage?

    var body: some View {
        GeometryReader { proxy in
            ZStack(alignment: .bottom) {
                SGColor.surface
                if let image {
                    Image(uiImage: image)
                        .resizable()
                        .scaledToFill()
                        .frame(width: proxy.size.width, height: proxy.size.height)
                        .clipped()
                }
                if card.item.kind == .video {
                    DurationPill(seconds: card.item.duration)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                        .padding(SGSpacing.gap)
                }
                InfoPanel(card: card)
                    .padding(SGSpacing.infoPanelInset)
            }
            .task(id: TaskKey(id: card.id, size: proxy.size)) {
                let pixels = CGSize(width: proxy.size.width * displayScale, height: proxy.size.height * displayScale)
                image = await loadImage(card.id, pixels)
            }
        }
    }

    private struct TaskKey: Equatable {
        let id: String
        let size: CGSize
    }
}

/// Date, format and size; always on a light panel in both themes.
private struct InfoPanel: View {
    let card: CardModel

    var body: some View {
        VStack(alignment: .leading, spacing: SGSpacing.tiny) {
            Text(card.item.createdAt.map { Formatters.dateTime($0) } ?? " ")
                .sgFont(SGTextStyle.date)
                .foregroundStyle(SGColor.infoPanelText)
            Text(meta)
                .sgFont(SGTextStyle.small)
                .foregroundStyle(SGColor.infoPanelTextSecondary)
        }
        .lineLimit(1)
        .frame(maxWidth: .infinity, minHeight: SGSize.touchMin, alignment: .leading)
        .padding(.vertical, SGSpacing.medium)
        .padding(.leading, SGSpacing.inner)
        .padding(.trailing, SGSpacing.smallPlus)
        .sgSurface(
            RoundedRectangle(cornerRadius: SGRadius.infoPanel, style: .continuous),
            fill: SGColor.infoPanelBackground,
            border: SGBorder.chip,
            borderColor: SGColor.onAccent
        )
        .dynamicTypeSize(...DynamicTypeSize.xxLarge)
        .accessibilityHidden(true)
    }

    private var meta: String {
        guard let details = card.details else { return " " }
        return [details.format, Formatters.size(details.fileSize)]
            .filter { !$0.isEmpty }
            .joined(separator: " · ")
    }
}

private struct DurationPill: View {
    let seconds: TimeInterval

    var body: some View {
        HStack(spacing: SGSpacing.small) {
            SGIcon.play.image.resizable().frame(width: SGSize.durationIcon, height: SGSize.durationIcon)
            Text(Formatters.duration(seconds)).sgFont(SGTextStyle.pill)
        }
        .foregroundStyle(SGColor.infoPanelText)
        .padding(.horizontal, SGSpacing.gap)
        .frame(height: SGSize.durationPill)
        .sgSurface(Capsule(), fill: SGColor.infoPanelBackground, border: SGBorder.chip, borderColor: SGColor.onAccent)
        .dynamicTypeSize(...DynamicTypeSize.xLarge)
        .accessibilityHidden(true)
    }
}
