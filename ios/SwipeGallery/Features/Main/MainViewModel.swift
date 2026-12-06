import Foundation
import UIKit

/// Main screen: the card queue, decisions, undo and progress.
@MainActor
final class MainViewModel: ObservableObject {
    enum Action {
        case appeared
        /// `id` is the card that was swiped; a stale id (the queue moved on) is ignored.
        case swiped(id: String, SwipeDirection)
        case undo
        case cardSizeChanged(CGSize)
    }

    /// How many upcoming cards are kept warm.
    static let prefetchCount = 3

    @Published private(set) var state: MainUiState

    private let library: MediaLibraryProviding
    private let images: ImageProviding
    private let engine: DecisionEngine
    private var collection: MediaCollection?
    private var queue: ReviewQueue?
    private var cardPixelSize: CGSize = .zero
    private var detailsTask: Task<Void, Never>?

    init(library: MediaLibraryProviding, images: ImageProviding, engine: DecisionEngine, album: AlbumRef) {
        self.library = library
        self.images = images
        self.engine = engine
        state = MainUiState(album: album)
    }

    func onAction(_ action: Action) async {
        switch action {
        case .appeared:
            await load()
        case .swiped(let id, let direction):
            decide(id, direction)
        case .undo:
            undo()
        case .cardSizeChanged(let size):
            cardPixelSize = size
            updatePrefetch()
        }
    }

    // MARK: - Loading

    private var loadStarted = false

    private func load() async {
        // `.task` can run again while the first load is still awaiting.
        guard !loadStarted else { return }
        loadStarted = true
        do {
            try await engine.load()
        } catch {
            state.phase = .failed
            return
        }
        let collection = await library.collection(for: state.album)
        self.collection = collection
        queue = ReviewQueue(count: collection.count, idAt: collection.id(at:))
        state.totalCount = collection.count
        // Counted before any card is shown, so no swipe can happen against a stale snapshot.
        state.decidedCount = await Self.decidedCount(in: collection, decisions: engine.decisions)
        refresh()
    }

    /// One pass over identifiers only, off the main thread; done once per album.
    nonisolated private static func decidedCount(in collection: MediaCollection, decisions: [String: DecisionState]) async -> Int {
        guard !decisions.isEmpty else { return 0 }
        return await Task.detached(priority: .userInitiated) {
            (0..<collection.count).reduce(0) { $0 + (decisions[collection.id(at: $1)] != nil ? 1 : 0) }
        }.value
    }

    // MARK: - Decisions

    private func decide(_ id: String, _ direction: SwipeDirection) {
        guard let current = state.current, current.id == id else { return }
        do {
            try engine.decide(current.id, direction.decision, at: current.index)
            state.decidedCount += 1
        } catch {
            state.cardGeneration += 1
            return
        }
        refresh()
    }

    private func undo() {
        guard let entry = try? engine.undo() else { return }
        queue?.rewind(to: entry.index)
        state.decidedCount = max(0, state.decidedCount - 1)
        refresh()
    }

    // MARK: - State

    private func refresh() {
        guard let collection, var queue else { return }
        let decided = engine.isDecided
        let currentIndex = queue.current(skipping: decided)
        let upcoming = currentIndex.map { queue.upcoming(after: $0, limit: Self.prefetchCount, skipping: decided) } ?? []
        self.queue = queue

        let previousId = state.current?.id
        state.current = currentIndex.map { CardModel(item: collection.item(at: $0), index: $0) }
        state.next = upcoming.first.map { CardModel(item: collection.item(at: $0), index: $0) }
        state.pendingCount = engine.pendingCount
        state.freedBytes = engine.totalFreedBytes
        state.canUndo = engine.canUndo
        state.phase = collection.count < 1 ? .empty : (currentIndex == nil ? .finished : .reviewing)

        images.updatePrefetch(ids: upcoming.map(collection.id(at:)), targetSize: cardPixelSize)
        if state.current?.id != previousId { loadDetails() }
    }

    private func updatePrefetch() {
        guard let collection, let queue, let current = state.current else { return }
        let upcoming = queue.upcoming(after: current.index, limit: Self.prefetchCount, skipping: engine.isDecided)
        images.updatePrefetch(ids: upcoming.map(collection.id(at:)), targetSize: cardPixelSize)
    }

    private func loadDetails() {
        detailsTask?.cancel()
        guard let id = state.current?.id else { return }
        detailsTask = Task { [library] in
            let details = await library.details(for: id)
            guard !Task.isCancelled, self.state.current?.id == id else { return }
            self.state.current?.details = details
        }
    }

    func image(for id: String, targetSize: CGSize) async -> UIImage? {
        await images.image(for: id, targetSize: targetSize)
    }

    /// For tests: waits until the details request of the current card finishes.
    func waitForDetails() async { await detailsTask?.value }
}
