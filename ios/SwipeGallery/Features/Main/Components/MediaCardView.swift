import AVFoundation
import SwiftUI

/// What the top card can do beyond showing the media: play video with sound, mark a favorite.
struct CardControls {
    /// False while something covers the card (menu, review sheet).
    let playing: Bool
    let soundOn: Bool
    let showsFavorite: Bool
    let loadVideo: (String) async -> AVPlayerItem?
    let onToggleSound: () -> Void
    let onToggleFavorite: () -> Void
}

/// Photo or video preview with the white info panel. `controls` is nil for the card underneath.
struct MediaCardView: View {
    let card: CardModel
    let loadImage: (String, CGSize) async -> UIImage?
    var controls: CardControls?

    @Environment(\.displayScale) private var displayScale
    @State private var image: UIImage?
    @StateObject private var video = CardVideoPlayer()

    /// Last images shown, by item id. The card underneath and the top card are separate views:
    /// without this the top card starts empty and flashes the surface color for a frame
    /// before the same image loads again.
    private static let shown: NSCache<NSString, UIImage> = {
        let cache = NSCache<NSString, UIImage>()
        cache.countLimit = 6
        return cache
    }()

    init(card: CardModel, loadImage: @escaping (String, CGSize) async -> UIImage?, controls: CardControls? = nil) {
        self.card = card
        self.loadImage = loadImage
        self.controls = controls
        _image = State(initialValue: Self.shown.object(forKey: card.id as NSString))
    }

    private var isVideo: Bool { card.item.kind == .video }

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
                if isVideo, let controls {
                    CardVideoLayer(
                        id: card.id,
                        playing: controls.playing,
                        soundOn: controls.soundOn,
                        load: controls.loadVideo,
                        video: video
                    )
                        .frame(width: proxy.size.width, height: proxy.size.height)
                }
                if isVideo {
                    DurationPill(seconds: card.item.duration)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                        .padding(SGSpacing.gap)
                }
                if isVideo, let controls {
                    SoundButton(soundOn: controls.soundOn, action: controls.onToggleSound)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)
                        .padding(SGSpacing.smallPlus)
                }
                InfoPanel(
                    card: card,
                    // Shown at 0 before the item loads, as before, so the panel does not change height.
                    playback: isVideo && controls != nil
                        ? Playback(video: video, playing: controls?.playing == true && video.player != nil)
                        : nil,
                    onToggleFavorite: controls?.showsFavorite == true ? controls?.onToggleFavorite : nil
                )
                .padding(SGSpacing.infoPanelInset)
            }
            .task(id: TaskKey(id: card.id, size: proxy.size)) {
                let pixels = CGSize(width: proxy.size.width * displayScale, height: proxy.size.height * displayScale)
                guard let loaded = await loadImage(card.id, pixels), !Task.isCancelled else { return }
                image = loaded
                Self.shown.setObject(loaded, forKey: card.id as NSString)
            }
        }
    }

    private struct TaskKey: Equatable {
        let id: String
        let size: CGSize
    }
}

/// Date, format and size, the playback bar of a video and the favorite heart;
/// always on a light panel in both themes.
private struct InfoPanel: View {
    let card: CardModel
    /// The playing video, nil otherwise.
    let playback: Playback?
    /// Nil hides the heart (the card underneath, or no favorites on the platform).
    let onToggleFavorite: (() -> Void)?

    var body: some View {
        HStack(spacing: SGSpacing.smallPlus) {
            VStack(alignment: .leading, spacing: SGSpacing.tiny) {
                Text(card.item.createdAt.map { Formatters.dateTime($0) } ?? " ")
                    .sgFont(SGTextStyle.date)
                    .foregroundStyle(SGColor.infoPanelText)
                Text(meta)
                    .sgFont(SGTextStyle.small)
                    .foregroundStyle(SGColor.infoPanelTextSecondary)
                if let playback { PlaybackBar(playback: playback).padding(.top, SGSpacing.xsmall) }
            }
            .lineLimit(1)
            .frame(maxWidth: .infinity, alignment: .leading)
            if let onToggleFavorite {
                FavoriteButton(isFavorite: card.item.isFavorite, action: onToggleFavorite)
            }
        }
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

/// The top card's video player and whether it is playing (paused while the card is covered).
private struct Playback {
    let video: CardVideoPlayer
    let playing: Bool
}

/// Redrawn every display frame while playing, so it moves smoothly even on a two-second video.
private struct PlaybackBar: View {
    let playback: Playback

    var body: some View {
        TimelineView(.animation(paused: !playback.playing)) { _ in
            let progress = playback.video.currentProgress
            GeometryReader { proxy in
                Rectangle()
                    .fill(SGColor.infoPanelText)
                    .frame(width: proxy.size.width * progress)
            }
        }
        .frame(height: SGSize.trackerHeight)
        .background(SGColor.infoPanelTrack)
        .clipShape(RoundedRectangle(cornerRadius: SGRadius.tracker))
    }
}

/// Red filled heart for favorites, an ink outline otherwise.
private struct FavoriteButton: View {
    let isFavorite: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Group {
                if isFavorite {
                    SGIcon.heartFill.image.resizable().foregroundStyle(SGColor.favorite)
                } else {
                    SGIcon.heart.image.resizable().foregroundStyle(SGColor.infoPanelText)
                }
            }
            .frame(width: SGSize.iconMedium, height: SGSize.iconMedium)
            .frame(width: SGSize.iconButton, height: SGSize.iconButton)
            .contentShape(Rectangle())
        }
        .buttonStyle(SGPressStyle())
        .accessibilityLabel(isFavorite ? L10n.A11y.unfavorite : L10n.A11y.favorite)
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
