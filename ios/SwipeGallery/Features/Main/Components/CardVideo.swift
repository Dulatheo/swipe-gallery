import AVFoundation
import SwiftUI

/// Plays the current card's video in a loop and reports how far it got.
/// Lives with the card view; the player is created only for videos.
@MainActor
final class CardVideoPlayer: ObservableObject {
    /// 0…1 of the current loop.
    @Published private(set) var progress: Double = 0
    @Published private(set) var player: AVQueuePlayer?
    private var looper: AVPlayerLooper?
    private var timeObserver: Any?

    func start(_ item: AVPlayerItem, playing: Bool, soundOn: Bool) {
        stop()
        let player = AVQueuePlayer()
        looper = AVPlayerLooper(player: player, templateItem: item)
        timeObserver = player.addPeriodicTimeObserver(
            forInterval: CMTime(value: 1, timescale: 10),
            queue: .main
        ) { [weak self] time in
            MainActor.assumeIsolated { self?.update(time) }
        }
        self.player = player
        setSound(soundOn)
        setPlaying(playing)
    }

    func setPlaying(_ playing: Bool) {
        if playing { player?.play() } else { player?.pause() }
    }

    /// Muted playback mixes with other audio; with sound on it plays even in silent mode.
    func setSound(_ soundOn: Bool) {
        player?.isMuted = !soundOn
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(soundOn ? .playback : .ambient)
        if soundOn { try? session.setActive(true) }
    }

    func stop() {
        if let timeObserver { player?.removeTimeObserver(timeObserver) }
        timeObserver = nil
        player?.pause()
        looper?.disableLooping()
        looper = nil
        player = nil
        progress = 0
    }

    private func update(_ time: CMTime) {
        guard let duration = player?.currentItem?.duration, duration.isNumeric, duration.seconds > 0 else { return }
        progress = min(1, max(0, time.seconds / duration.seconds))
    }
}

/// The video layer over the card's still image; transparent until the first frame.
struct CardVideoLayer: View {
    let id: String
    let playing: Bool
    let soundOn: Bool
    let load: (String) async -> AVPlayerItem?
    @ObservedObject var video: CardVideoPlayer

    var body: some View {
        PlayerLayerView(player: video.player)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
            .task(id: id) {
                guard let item = await load(id), !Task.isCancelled else { return }
                video.start(item, playing: playing, soundOn: soundOn)
            }
            .onChange(of: playing) { video.setPlaying($0) }
            .onChange(of: soundOn) { video.setSound($0) }
            .onDisappear { video.stop() }
    }
}

private struct PlayerLayerView: UIViewRepresentable {
    let player: AVPlayer?

    func makeUIView(context: Context) -> PlayerUIView { PlayerUIView() }

    func updateUIView(_ view: PlayerUIView, context: Context) {
        view.playerLayer?.player = player
    }

    final class PlayerUIView: UIView {
        override static var layerClass: AnyClass { AVPlayerLayer.self }

        var playerLayer: AVPlayerLayer? { layer as? AVPlayerLayer }

        override init(frame: CGRect) {
            super.init(frame: frame)
            playerLayer?.videoGravity = .resizeAspectFill
            isUserInteractionEnabled = false
        }

        @available(*, unavailable)
        required init?(coder: NSCoder) { nil }
    }
}

/// Round white button at the top right of a video card; the icon is crossed out while muted.
struct SoundButton: View {
    let soundOn: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            (soundOn ? SGIcon.soundOn : SGIcon.soundOff).image
                .resizable()
                .frame(width: SGSize.iconMedium, height: SGSize.iconMedium)
                .foregroundStyle(SGColor.infoPanelText)
                .frame(width: SGSize.iconButton, height: SGSize.iconButton)
                .sgSurface(Circle(), fill: SGColor.infoPanelBackground, border: SGBorder.chip, borderColor: SGColor.onAccent)
        }
        .buttonStyle(SGPressStyle())
        .accessibilityHidden(true) // the card offers mute / unmute as custom actions
    }
}
