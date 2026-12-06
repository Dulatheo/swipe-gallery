import AVFoundation
import SwiftUI

/// Plays the current card's video in a loop and reports how far it got.
/// Lives with the card view; the player is created only for videos. The wanted play / sound state
/// is kept even before the item has loaded (it may take a while to download from iCloud).
@MainActor
final class CardVideoPlayer: ObservableObject {
    /// 0…1 of the current loop.
    @Published private(set) var progress: Double = 0
    @Published private(set) var player: AVQueuePlayer?
    private var looper: AVPlayerLooper?
    private var timeObserver: Any?
    private var playing = false
    private var soundOn = false

    func start(_ item: AVPlayerItem) {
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
        apply()
    }

    func setPlaying(_ playing: Bool) {
        self.playing = playing
        apply()
    }

    func setSound(_ soundOn: Bool) {
        self.soundOn = soundOn
        apply()
    }

    func stop() {
        if let timeObserver { player?.removeTimeObserver(timeObserver) }
        timeObserver = nil
        player?.pause()
        looper?.disableLooping()
        looper = nil
        player = nil
        progress = 0
        VideoAudioSession.release(self)
    }

    private func apply() {
        guard let player else { return }
        VideoAudioSession.prepare()
        player.isMuted = !soundOn
        if playing { player.play() } else { player.pause() }
        if playing && soundOn { VideoAudioSession.acquire(self) } else { VideoAudioSession.release(self) }
    }

    private func update(_ time: CMTime) {
        guard let duration = player?.currentItem?.duration, duration.isNumeric, duration.seconds > 0 else { return }
        progress = min(1, max(0, time.seconds / duration.seconds))
    }
}

/// Muted videos mix with other apps' audio. While a video plays with sound the session takes over
/// (and plays in silent mode); when no video is audible any more, other apps are told they can resume.
@MainActor
private enum VideoAudioSession {
    private static var owners: Set<ObjectIdentifier> = []
    private static var prepared = false

    /// The default category would stop other apps' music even for a muted video.
    static func prepare() {
        guard !prepared else { return }
        prepared = true
        try? AVAudioSession.sharedInstance().setCategory(.ambient)
    }

    static func acquire(_ owner: AnyObject) {
        guard owners.insert(ObjectIdentifier(owner)).inserted, owners.count == 1 else { return }
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(.playback)
        try? session.setActive(true)
    }

    static func release(_ owner: AnyObject) {
        guard owners.remove(ObjectIdentifier(owner)) != nil, owners.isEmpty else { return }
        let session = AVAudioSession.sharedInstance()
        try? session.setActive(false, options: .notifyOthersOnDeactivation)
        try? session.setCategory(.ambient)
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
                video.setPlaying(playing)
                video.setSound(soundOn)
                guard let item = await load(id), !Task.isCancelled else { return }
                video.start(item)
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
