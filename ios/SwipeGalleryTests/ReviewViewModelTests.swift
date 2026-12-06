import XCTest
@testable import SwipeGallery

@MainActor
final class ReviewViewModelTests: XCTestCase {
    private var outcomes: [ReviewOutcome] = []

    /// Library a0…a5 (a4 is a video); `pending` ids are marked for deletion.
    private func makeViewModel(
        pending: [String],
        deleter: FakeDeleter = FakeDeleter(),
        store: DecisionStoring? = nil
    ) async throws -> (ReviewViewModel, DecisionEngine) {
        let decisions = pending.map { Decision(assetId: $0, state: .pendingDelete, decidedAt: .now) }
        let engine = DecisionEngine(store: store ?? InMemoryDecisionStore(decisions))
        try await engine.load()
        outcomes = []
        let vm = ReviewViewModel(
            library: FakeLibrary(collection: .photos(6)),
            deleter: deleter,
            images: FakeImages(),
            engine: engine,
            onFinish: { [weak self] in self?.outcomes.append($0) }
        )
        await vm.onAction(.appeared)
        return (vm, engine)
    }

    func testLoadListsMarkedItemsNewestFirstWithTotal() async throws {
        let (vm, _) = try await makeViewModel(pending: ["a4", "a1", "a2"])
        XCTAssertEqual(vm.state.phase, .ready)
        XCTAssertEqual(vm.state.items.map(\.id), ["a1", "a2", "a4"])
        XCTAssertEqual(vm.state.photoCount, 2)
        XCTAssertEqual(vm.state.videoCount, 1)
        XCTAssertEqual(vm.state.totalBytes, 3_000)
    }

    func testLoadForgetsItemsDeletedOutsideTheApp() async throws {
        let (vm, engine) = try await makeViewModel(pending: ["a1", "gone"])
        XCTAssertEqual(vm.state.items.map(\.id), ["a1"])
        XCTAssertEqual(engine.pendingIds, ["a1"])
        XCTAssertEqual(engine.pendingCount, 1)
    }

    func testNothingMarkedClosesTheSheet() async throws {
        _ = try await makeViewModel(pending: ["gone"])
        XCTAssertEqual(outcomes, [.closed])
    }

    func testKeepAllAsksFirstThenReturnsEverythingToSorting() async throws {
        let (vm, engine) = try await makeViewModel(pending: ["a1", "a2"])
        await vm.onAction(.keepTapped)
        XCTAssertTrue(vm.state.showKeepAlert)
        XCTAssertEqual(engine.pendingCount, 2)

        await vm.onAction(.confirmKeepAll)
        XCTAssertFalse(vm.state.showKeepAlert)
        XCTAssertEqual(engine.pendingCount, 0)
        XCTAssertFalse(engine.isDecided("a1"))
        XCTAssertEqual(outcomes, [.closed])
    }

    func testCancelKeepAllChangesNothing() async throws {
        let (vm, engine) = try await makeViewModel(pending: ["a1", "a2"])
        await vm.onAction(.keepTapped)
        await vm.onAction(.cancelKeepAll)
        XCTAssertFalse(vm.state.showKeepAlert)
        XCTAssertEqual(engine.pendingCount, 2)
        XCTAssertTrue(outcomes.isEmpty)
    }

    func testKeepSelectedSkipsTheAlert() async throws {
        let (vm, engine) = try await makeViewModel(pending: ["a1", "a2", "a3"])
        await vm.onAction(.toggleSelecting)
        await vm.onAction(.toggle("a2"))
        await vm.onAction(.keepTapped)
        XCTAssertFalse(vm.state.showKeepAlert)
        XCTAssertEqual(vm.state.items.map(\.id), ["a1", "a3"])
        XCTAssertTrue(vm.state.selected.isEmpty)
        XCTAssertEqual(engine.pendingCount, 2)
        XCTAssertTrue(outcomes.isEmpty)
    }

    func testSelectModeNeedsASelection() async throws {
        let deleter = FakeDeleter()
        let (vm, _) = try await makeViewModel(pending: ["a1"], deleter: deleter)
        await vm.onAction(.toggle("a1"))
        XCTAssertTrue(vm.state.selected.isEmpty, "taps outside select mode do nothing")

        await vm.onAction(.toggleSelecting)
        XCTAssertFalse(vm.state.actionsEnabled)
        await vm.onAction(.deleteTapped)
        XCTAssertTrue(deleter.requests.isEmpty)

        await vm.onAction(.toggle("a1"))
        await vm.onAction(.toggleSelecting)
        XCTAssertTrue(vm.state.selected.isEmpty, "leaving select mode clears the selection")
    }

    func testDeleteAllReportsSummary() async throws {
        let (vm, engine) = try await makeViewModel(pending: ["a1", "a4"])
        await vm.onAction(.deleteTapped)
        let summary = DeletionSummary(freedBytes: 2_000, photos: 1, videos: 1, totalFreedBytes: 2_000)
        XCTAssertEqual(outcomes, [.deleted(summary)])
        XCTAssertEqual(engine.pendingCount, 0)
        XCTAssertEqual(engine.totalFreedBytes, 2_000)
    }

    func testDeleteSelectedOnlyDeletesSelection() async throws {
        let deleter = FakeDeleter()
        let (vm, engine) = try await makeViewModel(pending: ["a1", "a2"], deleter: deleter)
        await vm.onAction(.toggleSelecting)
        await vm.onAction(.toggle("a2"))
        await vm.onAction(.deleteTapped)
        XCTAssertEqual(deleter.requests, [["a2"]])
        XCTAssertEqual(engine.pendingIds, ["a1"])
    }

    func testCancelledDeletionKeepsMarks() async throws {
        let (vm, engine) = try await makeViewModel(pending: ["a1"], deleter: FakeDeleter(result: .cancelled))
        await vm.onAction(.deleteTapped)
        XCTAssertEqual(vm.state.phase, .ready)
        XCTAssertFalse(vm.state.showError)
        XCTAssertEqual(engine.pendingCount, 1)
        XCTAssertTrue(outcomes.isEmpty)
    }

    func testFailedDeletionShowsErrorAndKeepsMarks() async throws {
        let (vm, engine) = try await makeViewModel(pending: ["a1"], deleter: FakeDeleter(result: .failed))
        await vm.onAction(.deleteTapped)
        XCTAssertEqual(vm.state.phase, .ready)
        XCTAssertTrue(vm.state.showError)
        XCTAssertEqual(engine.pendingCount, 1)
        await vm.onAction(.dismissError)
        XCTAssertFalse(vm.state.showError)
    }

    func testAlreadyGoneItemsAreForgottenWithoutSummary() async throws {
        let (vm, engine) = try await makeViewModel(pending: ["a1"], deleter: FakeDeleter(result: .deleted([])))
        await vm.onAction(.deleteTapped)
        XCTAssertEqual(engine.pendingCount, 0)
        XCTAssertEqual(outcomes, [.closed])
    }

    func testCloseFinishesOnce() async throws {
        let (vm, _) = try await makeViewModel(pending: ["a1"])
        await vm.onAction(.close)
        await vm.onAction(.close)
        XCTAssertEqual(outcomes, [.closed])
    }
}
