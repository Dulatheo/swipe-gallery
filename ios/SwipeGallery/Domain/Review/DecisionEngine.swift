import Foundation

/// The single place where decisions change. Keeps an in-memory index of all decisions
/// (a few MB for 50 000 items) and writes every change through to the store.
@MainActor
final class DecisionEngine {
    struct UndoEntry: Equatable {
        let assetId: String
        let index: Int
        /// The decision that was undone; tells the card which side to come back from.
        let state: DecisionState
    }

    private let store: DecisionStoring
    private let now: () -> Date
    private(set) var decisions: [String: DecisionState] = [:]
    private(set) var totalFreedBytes: Int64 = 0
    /// Decisions made in this session, newest last.
    private var undoStack: [UndoEntry] = []

    init(store: DecisionStoring, now: @escaping () -> Date = Date.init) {
        self.store = store
        self.now = now
    }

    private var loaded = false

    /// Reads the whole table off the main actor (50 000 rows); loads once per process,
    /// later calls keep the in-memory state shared by several screens.
    /// Single-row writes stay synchronous: one WAL insert is well under a millisecond.
    func load() async throws {
        guard !loaded else { return }
        let store = store
        let (all, freed) = try await Task.detached(priority: .userInitiated) {
            (try store.loadAll(), try store.totalFreedBytes())
        }.value
        guard !loaded else { return }
        decisions = all
        pendingCount = all.values.lazy.filter { $0 == .pendingDelete }.count
        keptCount = all.values.lazy.filter { $0 == .keep }.count
        totalFreedBytes = freed
        loaded = true
    }

    var pendingIds: [String] { decisions.filter { $0.value == .pendingDelete }.map(\.key) }
    /// Maintained incrementally so a swipe never scans all decisions.
    private(set) var pendingCount = 0
    /// Items the user chose to keep, in all albums; maintained like `pendingCount`.
    private(set) var keptCount = 0
    var canUndo: Bool { !undoStack.isEmpty }

    func isDecided(_ assetId: String) -> Bool { decisions[assetId] != nil }

    func decide(_ assetId: String, _ state: DecisionState, at index: Int) throws {
        try store.save(Decision(assetId: assetId, state: state, decidedAt: now()))
        set(assetId, state)
        undoStack.append(UndoEntry(assetId: assetId, index: index, state: state))
    }

    /// Reverts the last decision of this session. Returns it so the item can be shown again.
    func undo() throws -> UndoEntry? {
        guard let last = undoStack.last else { return nil }
        try store.remove([last.assetId])
        set(last.assetId, nil)
        undoStack.removeLast()
        return last
    }

    /// Pending items go back to sorting (no decision). Bulk write runs off the main actor.
    func returnToReview(_ assetIds: [String]) async throws {
        guard !assetIds.isEmpty else { return }
        let store = store
        try await Task.detached(priority: .userInitiated) { try store.remove(assetIds) }.value
        forget(assetIds)
    }

    /// Called after the system confirmed the deletion. Bulk write runs off the main actor.
    func confirmDeleted(_ assetIds: [String], freedBytes: Int64) async throws {
        let store = store
        try await Task.detached(priority: .userInitiated) { try store.commitDeletion(assetIds, freedBytes: freedBytes) }.value
        forget(assetIds)
        totalFreedBytes += freedBytes
    }

    private func forget(_ assetIds: [String]) {
        let ids = Set(assetIds)
        ids.forEach { set($0, nil) }
        undoStack.removeAll { ids.contains($0.assetId) }
    }

    /// Bumped on every change, so slow readers can tell their snapshot went stale.
    private(set) var revision = 0

    private func set(_ assetId: String, _ state: DecisionState?) {
        revision += 1
        let old = decisions[assetId]
        decisions[assetId] = state
        if old == .pendingDelete { pendingCount -= 1 }
        if state == .pendingDelete { pendingCount += 1 }
        if old == .keep { keptCount -= 1 }
        if state == .keep { keptCount += 1 }
    }
}
