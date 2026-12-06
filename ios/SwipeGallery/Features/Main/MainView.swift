import SwiftUI

/// Main swipe screen.
struct MainView: View {
    @ObservedObject var viewModel: MainViewModel
    @State private var command: SwipeDirection?
    @State private var dragProgress: CGFloat = 0
    @Environment(\.displayScale) private var displayScale

    private var state: MainUiState { viewModel.state }

    var body: some View {
        SGScreen {
            VStack(spacing: SGSpacing.gap) {
                MainTopBar(albumTitle: state.album.title, freedBytes: state.freedBytes)
                MainProgress(decided: state.decidedCount, total: state.totalCount, progress: state.progress)
                cardArea
                    .padding(.top, SGSpacing.xsmall)
                    .padding(.trailing, SGShadow.large.x)
                    .padding(.bottom, SGShadow.large.y)
                MainBottomBar(
                    pendingCount: state.pendingCount,
                    enabled: state.current != nil,
                    onDelete: { command = .left },
                    onKeep: { command = .right },
                    onConfirm: {}
                )
            }
            .padding(.top, SGSpacing.gap)
        }
        .task { await viewModel.onAction(.appeared) }
    }

    @ViewBuilder private var cardArea: some View {
        GeometryReader { proxy in
            ZStack {
                switch state.phase {
                case .loading:
                    Color.clear
                case .empty, .finished, .failed:
                    MainEndState(phase: state.phase, albumTitle: state.album.title)
                case .reviewing:
                    cardStack
                }
            }
            .onAppear { reportSize(proxy.size) }
            .onChange(of: proxy.size) { reportSize($0) }
        }
    }

    @ViewBuilder private var cardStack: some View {
        if let next = state.next {
            MediaCardView(card: next, loadImage: viewModel.image(for:targetSize:))
                .sgCardFrame()
                .scaleEffect(SGMotion.nextCardScaleIdle + (SGMotion.nextCardScaleSwiping - SGMotion.nextCardScaleIdle) * dragProgress)
                .accessibilityHidden(true)
                .id(next.id)
        }
        if let current = state.current {
            SwipeableCard(
                command: $command,
                progress: $dragProgress,
                onSwiped: { swiped(current.id, $0) },
                onTap: { send(.undo) },
                content: { MediaCardView(card: current, loadImage: viewModel.image(for:targetSize:)) }
            )
            .id(CardIdentity(id: current.id, generation: state.cardGeneration))
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(cardLabel(current))
            .accessibilityValue(cardValue(current))
            .accessibilityAddTraits(.isButton)
            .accessibilityAction(named: L10n.A11y.deleteAction) { command = .left }
            .accessibilityAction(named: L10n.A11y.keepAction) { command = .right }
        }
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
            return L10n.A11y.videoUndo(duration: Formatters.spokenDuration(card.item.duration))
        case .photo:
            return L10n.A11y.photoUndo(date: card.item.createdAt.map { Formatters.dateTime($0) } ?? "")
        }
    }
}

private struct CardIdentity: Hashable {
    let id: String
    let generation: Int
}

/// Temporary end-of-queue and empty states; the final screens come in stage 4.
private struct MainEndState: View {
    let phase: MainUiState.Phase
    let albumTitle: String

    var body: some View {
        VStack(spacing: SGSpacing.gap) {
            SGBadgeCircle(icon: phase == .finished ? .check : .photos)
            Text(phase == .finished ? L10n.AllDone.title : L10n.EmptyAlbum.title)
                .sgFont(SGTextStyle.sheetTitle)
                .multilineTextAlignment(.center)
            Text(phase == .finished ? L10n.AllDone.body(album: albumTitle) : L10n.EmptyAlbum.body(album: albumTitle))
                .sgFont(SGTextStyle.body)
                .foregroundStyle(SGColor.textSecondary)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}
