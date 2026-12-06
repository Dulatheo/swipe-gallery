import Foundation

/// Non-persistent store: fallback if the database cannot be opened, and a test double.
final class InMemoryDecisionStore: DecisionStoring, @unchecked Sendable {
    private let lock = NSLock()
    private var decisions: [String: Decision] = [:]
    private var freed: Int64 = 0

    init(_ initial: [Decision] = []) {
        initial.forEach { decisions[$0.assetId] = $0 }
    }

    func loadAll() throws -> [String: DecisionState] {
        lock.withLock { decisions.mapValues(\.state) }
    }

    func save(_ decision: Decision) throws {
        lock.withLock { decisions[decision.assetId] = decision }
    }

    func remove(_ assetIds: [String]) throws {
        lock.withLock { assetIds.forEach { decisions[$0] = nil } }
    }

    func totalFreedBytes() throws -> Int64 { lock.withLock { freed } }

    func commitDeletion(_ assetIds: [String], freedBytes: Int64) throws {
        lock.withLock {
            assetIds.forEach { decisions[$0] = nil }
            freed += max(0, freedBytes)
        }
    }
}
