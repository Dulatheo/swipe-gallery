import XCTest
@testable import SwipeGallery

@MainActor
final class DecisionEngineTests: XCTestCase {
    func testDecisionsArePersisted() throws {
        let store = InMemoryDecisionStore()
        let engine = DecisionEngine(store: store)
        try engine.decide("a", .keep, at: 0)
        try engine.decide("b", .pendingDelete, at: 1)
        XCTAssertEqual(try store.loadAll(), ["a": .keep, "b": .pendingDelete])
        XCTAssertEqual(engine.pendingIds, ["b"])
    }

    func testUndoRemovesLastDecisionOnly() throws {
        let store = InMemoryDecisionStore()
        let engine = DecisionEngine(store: store)
        try engine.decide("a", .keep, at: 0)
        try engine.decide("b", .pendingDelete, at: 1)
        XCTAssertEqual(try engine.undo(), DecisionEngine.UndoEntry(assetId: "b", index: 1, state: .pendingDelete))
        XCTAssertEqual(try store.loadAll(), ["a": .keep])
        XCTAssertEqual(try engine.undo()?.assetId, "a")
        XCTAssertNil(try engine.undo())
    }

    func testUndoDoesNotCrossSessions() async throws {
        let store = InMemoryDecisionStore([Decision(assetId: "old", state: .keep, decidedAt: .now)])
        let engine = DecisionEngine(store: store)
        try await engine.load()
        XCTAssertTrue(engine.isDecided("old"))
        XCTAssertNil(try engine.undo())
    }

    func testReturnToReviewClearsPending() async throws {
        let engine = DecisionEngine(store: InMemoryDecisionStore())
        try engine.decide("a", .pendingDelete, at: 0)
        try engine.decide("b", .pendingDelete, at: 1)
        try await engine.returnToReview(["a", "b"])
        XCTAssertEqual(engine.pendingCount, 0)
        XCTAssertFalse(engine.canUndo)
    }

    func testConfirmDeletedAddsFreedSpace() async throws {
        let store = InMemoryDecisionStore()
        let engine = DecisionEngine(store: store)
        try engine.decide("a", .pendingDelete, at: 0)
        try await engine.confirmDeleted(["a"], freedBytes: 5_000_000)
        try await engine.confirmDeleted([], freedBytes: 1_000_000)
        XCTAssertEqual(engine.totalFreedBytes, 6_000_000)
        XCTAssertEqual(try store.totalFreedBytes(), 6_000_000)
        XCTAssertFalse(engine.isDecided("a"))
    }
}

@MainActor
final class DecisionEnginePendingCountTests: XCTestCase {
    func testChangingADecisionKeepsPendingCountRight() throws {
        let engine = DecisionEngine(store: InMemoryDecisionStore())
        try engine.decide("a", .pendingDelete, at: 0)
        try engine.decide("a", .keep, at: 0)
        XCTAssertEqual(engine.pendingCount, 0)
        _ = try engine.undo()
        XCTAssertEqual(engine.pendingCount, 0)
    }
}
