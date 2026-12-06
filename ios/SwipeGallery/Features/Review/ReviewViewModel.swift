import Foundation
import UIKit

/// Review sheet: lists the marked items, keeps or deletes all or a selection.
@MainActor
final class ReviewViewModel: ObservableObject {
    enum Action: Equatable {
        case appeared
        case toggleSelecting
        case toggle(String)
        case deleteTapped
        case keepTapped
        case confirmKeepAll
        case cancelKeepAll
        case dismissError
        case close
    }

    @Published private(set) var state = ReviewUiState()

    private let library: MediaLibraryProviding
    private let deleter: MediaDeleting
    private let images: ImageProviding
    private let engine: DecisionEngine
    private let onFinish: (ReviewOutcome) -> Void
    private var finished = false

    init(
        library: MediaLibraryProviding,
        deleter: MediaDeleting,
        images: ImageProviding,
        engine: DecisionEngine,
        onFinish: @escaping (ReviewOutcome) -> Void
    ) {
        self.library = library
        self.deleter = deleter
        self.images = images
        self.engine = engine
        self.onFinish = onFinish
    }

    func onAction(_ action: Action) async {
        // Finished: the sheet is going away, nothing else may change.
        guard !finished else { return }
        switch action {
        case .appeared: await load()
        case .toggleSelecting: toggleSelecting()
        case .toggle(let id): toggle(id)
        case .deleteTapped: await delete()
        case .keepTapped: await keepTapped()
        case .confirmKeepAll:
            state.showKeepAlert = false
            await keep(state.items.map(\.id))
        case .cancelKeepAll: state.showKeepAlert = false
        case .dismissError: state.showError = false
        case .close:
            // The system deletion dialog may be up: the result must still be recorded and shown.
            guard state.phase != .working else { return }
            finish(.closed)
        }
    }

    func image(for id: String, targetSize: CGSize) async -> UIImage? {
        await images.image(for: id, targetSize: targetSize)
    }

    // MARK: - Loading

    private func load() async {
        guard state.phase == .loading else { return }
        let ids = engine.pendingIds
        let items = await library.items(for: ids)
        // Marked items deleted outside the app: forget them so the counter stays honest.
        let existing = Set(items.map(\.id))
        let missing = ids.filter { !existing.contains($0) }
        if !missing.isEmpty { try? await engine.returnToReview(missing) }
        state.items = items
        state.phase = .ready
        guard !items.isEmpty else { return finish(.closed) }
        await refreshTotal()
    }

    // MARK: - Selection

    private func toggleSelecting() {
        state.selecting.toggle()
        state.selected = []
    }

    private func toggle(_ id: String) {
        guard state.selecting else { return }
        if state.selected.remove(id) == nil { state.selected.insert(id) }
    }

    // MARK: - Keep

    private func keepTapped() async {
        guard state.actionsEnabled else { return }
        if state.selecting {
            await keep(Array(state.selected))
        } else {
            state.showKeepAlert = true
        }
    }

    /// Kept items go back to sorting (no decision).
    private func keep(_ ids: [String]) async {
        state.phase = .working
        defer { if state.phase == .working { state.phase = .ready } }
        do {
            try await engine.returnToReview(ids)
        } catch {
            state.showError = true
            return
        }
        remove(ids)
    }

    // MARK: - Delete

    private func delete() async {
        guard state.actionsEnabled else { return }
        let targets = state.selecting ? state.items.filter { state.selected.contains($0.id) } : state.items
        state.phase = .working
        defer { if state.phase == .working { state.phase = .ready } }
        // Sizes are read before deleting: afterwards the files are gone.
        let sizes = await library.sizes(of: targets.map(\.id))
        switch await deleter.delete(targets.map(\.id)) {
        case .cancelled:
            return
        case .failed:
            state.showError = true
        case .deleted(let deletedIds):
            await confirm(Set(deletedIds), of: targets, sizes: sizes)
        }
    }

    private func confirm(_ deletedIds: Set<String>, of targets: [MediaItem], sizes: [String: Int64]) async {
        let deleted = targets.filter { deletedIds.contains($0.id) }
        let freed = deleted.reduce(Int64(0)) { $0 + (sizes[$1.id] ?? 0) }
        // Requested but already gone: drop their decisions too.
        let gone = targets.map(\.id).filter { !deletedIds.contains($0) }
        do {
            try await engine.confirmDeleted(deleted.map(\.id) + gone, freedBytes: freed)
        } catch {
            state.showError = true
            return
        }
        guard !deleted.isEmpty else { return finish(.closed) }
        let photos = deleted.filter { $0.kind == .photo }.count
        finish(.deleted(DeletionSummary(
            freedBytes: freed,
            photos: photos,
            videos: deleted.count - photos,
            totalFreedBytes: engine.totalFreedBytes
        )))
    }

    // MARK: - Helpers

    private func remove(_ ids: [String]) {
        let removed = Set(ids)
        state.items.removeAll { removed.contains($0.id) }
        state.selected.subtract(removed)
        if state.items.isEmpty { return finish(.closed) }
        Task { await refreshTotal() }
    }

    /// Applied only if the item set did not change meanwhile; a newer refresh is on its way otherwise.
    private func refreshTotal() async {
        let ids = state.items.map(\.id)
        let sizes = await library.sizes(of: ids)
        guard state.items.map(\.id) == ids else { return }
        state.totalBytes = sizes.values.reduce(0, +)
    }

    private func finish(_ outcome: ReviewOutcome) {
        guard !finished else { return }
        finished = true
        onFinish(outcome)
    }
}
