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
        case confirmTapped
        case reviewFinished(ReviewOutcome)
        case doneClosed
    }

    /// How many upcoming cards are kept warm.
    static let prefetchCount = 3
    static let undoSearchRadius = 64

    @Published private(set) var state: MainUiState

    private let library: MediaLibraryProviding
    private let images: ImageProviding
    private let engine: DecisionEngine
    private var collection: MediaCollection?
    private var queue: ReviewQueue?
    private var cardPixelSize: CGSize = .zero
    private var detailsTask: Task<Void, Never>?
    private var changesTask: Task<Void, Never>?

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
        case .confirmTapped:
            if state.pendingCount > 0 { state.reviewVisible = true }
        case .reviewFinished(let outcome):
            state.reviewVisible = false
            if case .deleted(let summary) = outcome { state.done = summary }
            await reload()
        case .doneClosed:
            state.done = nil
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
        observeLibrary()
    }

    /// Re-reads the album (after a deletion or any change in the library) and rebuilds the queue.
    private func reload() async {
        guard self.collection != nil else { return }
        reloadGeneration += 1
        let generation = reloadGeneration
        let collection = await library.collection(for: state.album)
        // Swipes may land while counting; count again until the snapshot is current.
        var decided: Int
        var revision: Int
        repeat {
            revision = engine.revision
            decided = await Self.decidedCount(in: collection, decisions: engine.decisions)
            guard generation == reloadGeneration else { return } // a newer reload took over
        } while revision != engine.revision
        self.collection = collection
        queue = ReviewQueue(count: collection.count, idAt: collection.id(at:))
        state.totalCount = collection.count
        state.decidedCount = decided
        refresh()
    }

    private var reloadGeneration = 0

    private func observeLibrary() {
        changesTask = Task { [weak self, library] in
            for await _ in library.changes() {
                guard let self else { return }
                await self.reload()
            }
        }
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
        queue?.rewind(to: index(of: entry.assetId, near: entry.index))
        state.decidedCount = max(0, state.decidedCount - 1)
        refresh()
    }

    /// After a reload items may have shifted a little; look around the old index, else start over from the top.
    private func index(of id: String, near index: Int) -> Int {
        guard let collection else { return 0 }
        if index < collection.count, collection.id(at: index) == id { return index }
        let lower = max(0, index - Self.undoSearchRadius)
        let upper = min(collection.count, index + Self.undoSearchRadius + 1)
        guard lower < upper else { return 0 }
        return (lower..<upper).first { collection.id(at: $0) == id } ?? 0
    }

    // MARK: - State

    private func refresh() {
        guard let collection, var queue else { return }
        let decided = engine.isDecided
        let currentIndex = queue.current(skipping: decided)
        let upcoming = currentIndex.map { queue.upcoming(after: $0, limit: Self.prefetchCount, skipping: decided) } ?? []
        self.queue = queue

        let previousId = state.current?.id
        var current = currentIndex.map { CardModel(item: collection.item(at: $0), index: $0) }
        // Same card (e.g. after a reload): keep its loaded details.
        if current?.id == previousId { current?.details = state.current?.details }
        state.current = current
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
