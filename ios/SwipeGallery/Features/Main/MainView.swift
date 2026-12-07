import SwiftUI

/// Main swipe screen.
struct MainView: View {
    @ObservedObject var viewModel: MainViewModel
    let makeReview: @MainActor (@escaping (ReviewOutcome) -> Void) -> ReviewViewModel
    @State private var command: SwipeDirection?
    @State private var dragProgress: CGFloat = 0
    /// When the first-launch hint started; nil while it is not playing.
    @State private var hintStart: Date?
    @Environment(\.displayScale) private var displayScale
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var state: MainUiState { viewModel.state }
    private var covered: Bool { state.menuOpen || state.reviewVisible || state.done != nil }

    var body: some View {
        ZStack {
            TimelineView(.animation(paused: hintStart == nil)) { context in
                content(hint: hintFrame(at: context.date))
            }
            .simultaneousGesture(DragGesture(minimumDistance: 0).onChanged { _ in stopHint() })
            .accessibilityHidden(covered)
            if let summary = state.done {
                DoneView(summary: summary, note: L10n.Done.noteIos) { send(.doneClosed) }
                    .transition(.opacity)
                    .zIndex(2)
            }
        }
        .overlayPreferenceValue(AlbumButtonAnchorKey.self) { anchor in
            GeometryReader { proxy in
                if state.menuOpen, let anchor {
                    AlbumMenu(
                        albums: state.albums,
                        selected: state.album,
                        buttonFrame: proxy[anchor],
                        onSelect: { send(.albumSelected($0)) },
                        onClose: { send(.menuDismissed) }
                    )
                }
            }
        }
        // System sheet: native drag-to-dismiss, the main screen recedes behind it.
        .sheet(isPresented: Binding(
            get: { state.reviewVisible },
            // Pulled down by the user; closing from inside the sheet already cleared the flag.
            set: { if !$0, state.reviewVisible { send(.reviewFinished(.closed)) } }
        )) {
            ReviewRoute { makeReview { outcome in send(.reviewFinished(outcome)) } }
        }
        .animation(reduceMotion ? nil : .easeOut(duration: 0.25), value: state.done)
        .task { await viewModel.onAction(.appeared) }
        .onChange(of: hintReady) { _ in startHintIfNeeded() }
        .onAppear(perform: startHintIfNeeded)
        .task(id: hintStart) {
            guard hintStart != nil else { return }
            try? await Task.sleep(nanoseconds: UInt64(HintFrame.totalSeconds * 1_000_000_000))
            if !Task.isCancelled { stopHint() }
        }
    }

    private func content(hint: HintFrame?) -> some View {
        SGScreen {
            VStack(spacing: SGSpacing.gap) {
                MainTopBar(
                    albumTitle: state.album.title,
                    freedBytes: state.freedBytes,
                    pendingCount: state.pendingCount,
                    hint: hint,
                    onAlbumTap: { send(.albumButtonTapped) },
                    onConfirm: { send(.confirmTapped) }
                )
                MainProgress(decided: state.decidedCount, total: state.totalCount, progress: state.progress)
                switch state.phase {
                case .finished:
                    AllDoneContent(
                        albumTitle: state.album.title,
                        totalFreedBytes: state.freedBytes,
                        keptCount: state.keptCount,
                        pendingCount: state.pendingCount,
                        onReview: { send(.confirmTapped) },
                        onOtherAlbum: { send(.albumButtonTapped) }
                    )
                case .empty, .failed:
                    EmptyAlbumContent(albumTitle: state.album.title) { send(.albumButtonTapped) }
                case .loading, .reviewing:
                    cardArea(hint: hint)
                        .padding(.top, SGSpacing.xsmall)
                        .padding(.trailing, SGShadow.large.x)
                        .padding(.bottom, SGShadow.large.y)
                    MainBottomBar(
                        enabled: state.current != nil,
                        canUndo: state.canUndo,
                        onDelete: { command = .left },
                        onUndo: { send(.undo) },
                        onKeep: { command = .right }
                    )
                }
            }
            .padding(.top, SGSpacing.gap)
        }
    }

    private func cardArea(hint: HintFrame?) -> some View {
        GeometryReader { proxy in
            ZStack {
                cardStack(hint: hint)
                if let hint {
                    HintFinger(frame: hint)
                        .position(x: proxy.size.width / 2, y: proxy.size.height * 0.44)
                }
            }
            .onAppear { reportSize(proxy.size) }
            .onChange(of: proxy.size) { reportSize($0) }
        }
    }

    @ViewBuilder private func cardStack(hint: HintFrame?) -> some View {
        if let next = state.next {
            MediaCardView(card: next, loadImage: viewModel.image(for:targetSize:))
                .sgCardFrame()
                .scaleEffect(hint?.behindScale ?? nextCardScale)
                .accessibilityHidden(true)
                .id(next.id)
        }
        if let current = state.current {
            SwipeableCard(
                command: $command,
                progress: $dragProgress,
                onSwiped: { swiped(current.id, $0) },
                enterFrom: state.returning?.id == current.id ? state.returning?.from : nil,
                hint: hint,
                content: { MediaCardView(card: current, loadImage: viewModel.image(for:targetSize:), controls: controls) }
            )
            .id(CardIdentity(id: current.id, generation: state.cardGeneration))
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(cardLabel(current))
            .accessibilityValue(cardValue(current))
            .accessibilityIdentifier("card")
            .accessibilityAction(named: L10n.A11y.deleteAction) { command = .left }
            .accessibilityAction(named: L10n.A11y.keepAction) { command = .right }
            .accessibilityActions { extraActions(current) }
        }
    }

    private var nextCardScale: CGFloat {
        SGMotion.nextCardScaleIdle + (SGMotion.nextCardScaleSwiping - SGMotion.nextCardScaleIdle) * dragProgress
    }

    private var controls: CardControls {
        CardControls(
            playing: !covered,
            soundOn: state.soundOn,
            showsFavorite: state.favoritesEnabled,
            loadVideo: viewModel.playerItem(for:),
            onToggleSound: { send(.soundToggled) },
            onToggleFavorite: { send(.favoriteToggled) }
        )
    }

    @ViewBuilder private func extraActions(_ card: CardModel) -> some View {
        if card.item.kind == .video {
            Button(state.soundOn ? L10n.A11y.mute : L10n.A11y.unmute) { send(.soundToggled) }
        }
        if state.favoritesEnabled {
            Button(card.item.isFavorite ? L10n.A11y.unfavorite : L10n.A11y.favorite) { send(.favoriteToggled) }
        }
    }

    // MARK: - Hint

    /// The hint plays on the first card of the first launch, never under Reduce Motion.
    private var hintReady: Bool { state.hintPending && state.phase == .reviewing && state.current != nil && !covered }

    private func startHintIfNeeded() {
        guard hintReady, hintStart == nil else { return }
        if reduceMotion {
            send(.hintFinished)
        } else {
            hintStart = Date()
        }
    }

    /// Ends the hint when it finished or on the first touch.
    private func stopHint() {
        guard hintStart != nil else { return }
        withAnimation(.easeOut(duration: 0.2)) { hintStart = nil }
        send(.hintFinished)
    }

    private func hintFrame(at date: Date) -> HintFrame? {
        guard let hintStart else { return nil }
        return HintFrame.at(date.timeIntervalSince(hintStart))
    }

    private func swiped(_ id: String, _ direction: SwipeDirection) {
        dragProgress = 0
        send(.swiped(id: id, direction))
    }

    private func send(_ action: MainViewModel.Action) {
        Task { await viewModel.onAction(action) }
    }

    private func reportSize(_ size: CGSize) {
        send(.cardSizeChanged(CGSize(width: size.width * displayScale, height: size.height * displayScale)))
    }

    /// What the info panel shows that the label does not: the date for videos, format and size.
    private func cardValue(_ card: CardModel) -> String {
        var parts: [String] = []
        if card.item.kind == .video, let date = card.item.createdAt { parts.append(Formatters.dateTime(date)) }
        if let details = card.details {
            if !details.format.isEmpty { parts.append(details.format) }
            parts.append(Formatters.size(details.fileSize))
        }
        return parts.joined(separator: ", ")
    }

    private func cardLabel(_ card: CardModel) -> String {
        switch card.item.kind {
        case .video:
            return L10n.A11y.gridVideo(duration: Formatters.spokenDuration(card.item.duration))
        case .photo:
            return L10n.A11y.gridPhoto(date: card.item.createdAt.map { Formatters.dateTime($0) } ?? "")
        }
    }
}

private struct CardIdentity: Hashable {
    let id: String
    let generation: Int
}
