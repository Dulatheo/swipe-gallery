import XCTest
@testable import SwipeGallery

@MainActor
final class MainViewModelTests: XCTestCase {
    private func makeViewModel(
        count: Int = 6,
        store: DecisionStoring = InMemoryDecisionStore(),
        library: FakeLibrary? = nil
    ) -> (MainViewModel, FakeImages) {
        let images = FakeImages()
        let vm = MainViewModel(
            library: library ?? FakeLibrary(collection: .photos(count)),
            images: images,
            engine: DecisionEngine(store: store),
            album: .all(title: "All")
        )
        return (vm, images)
    }

    func testLoadShowsNewestFirstWithNextCard() async {
        let (vm, images) = makeViewModel()
        await vm.onAction(.appeared)
        XCTAssertEqual(vm.state.phase, .reviewing)
        XCTAssertEqual(vm.state.current?.id, "a0")
        XCTAssertEqual(vm.state.next?.id, "a1")
        XCTAssertEqual(vm.state.totalCount, 6)
        XCTAssertEqual(images.prefetched, ["a1", "a2", "a3"])
    }

    func testSwipesAdvanceAndCountPending() async {
        let (vm, images) = makeViewModel()
        await vm.onAction(.appeared)
        await vm.swipeCurrent(.left)
        await vm.swipeCurrent(.right)
        XCTAssertEqual(vm.state.current?.id, "a2")
        XCTAssertEqual(vm.state.pendingCount, 1)
        XCTAssertEqual(vm.state.decidedCount, 2)
        XCTAssertEqual(images.prefetched, ["a3", "a4", "a5"])
    }

    func testTapUndoReturnsPreviousCard() async {
        let (vm, _) = makeViewModel()
        await vm.onAction(.appeared)
        await vm.swipeCurrent(.left)
        await vm.onAction(.undo)
        XCTAssertEqual(vm.state.current?.id, "a0")
        XCTAssertEqual(vm.state.pendingCount, 0)
        XCTAssertEqual(vm.state.decidedCount, 0)
        XCTAssertFalse(vm.state.canUndo)
    }

    func testKeptItemsAreSkippedAfterRestart() async {
        let store = InMemoryDecisionStore([
            Decision(assetId: "a0", state: .keep, decidedAt: .now),
            Decision(assetId: "a1", state: .pendingDelete, decidedAt: .now),
        ])
        let (vm, _) = makeViewModel(store: store)
        await vm.onAction(.appeared)
        XCTAssertEqual(vm.state.current?.id, "a2")
        XCTAssertEqual(vm.state.decidedCount, 2)
        XCTAssertEqual(vm.state.pendingCount, 1)
    }

    func testStaleSwipeIsIgnored() async {
        let (vm, _) = makeViewModel()
        await vm.onAction(.appeared)
        await vm.onAction(.swiped(id: "a0", .left))
        await vm.onAction(.undo)
        await vm.onAction(.swiped(id: "a1", .right))
        XCTAssertEqual(vm.state.current?.id, "a0")
        XCTAssertEqual(vm.state.decidedCount, 0)
    }

    func testFailedSaveKeepsCardAndRebuildsIt() async {
        let (vm, _) = makeViewModel(store: FailingStore())
        await vm.onAction(.appeared)
        await vm.swipeCurrent(.left)
        XCTAssertEqual(vm.state.current?.id, "a0")
        XCTAssertEqual(vm.state.decidedCount, 0)
        XCTAssertEqual(vm.state.cardGeneration, 1)
    }

    func testFinishedAndEmptyPhases() async {
        let (vm, _) = makeViewModel(count: 1)
        await vm.onAction(.appeared)
        await vm.swipeCurrent(.right)
        XCTAssertEqual(vm.state.phase, .finished)
        XCTAssertNil(vm.state.current)

        let (empty, _) = makeViewModel(count: 0)
        await empty.onAction(.appeared)
        XCTAssertEqual(empty.state.phase, .empty)
    }

    func testDetailsLoadForCurrentCard() async {
        let (vm, _) = makeViewModel()
        await vm.onAction(.appeared)
        await vm.waitForDetails()
        XCTAssertEqual(vm.state.current?.details?.format, "HEIC")
    }

    func testFiftyThousandItemsStayResponsive() async {
        let (vm, _) = makeViewModel(count: 50_000)
        await vm.onAction(.appeared)
        let start = Date()
        for _ in 0..<200 { await vm.swipeCurrent(.right) }
        XCTAssertLessThan(Date().timeIntervalSince(start), 1.0)
        XCTAssertEqual(vm.state.current?.id, "a200")
    }

    func testConfirmOpensReviewOnlyWithMarks() async {
        let (vm, _) = makeViewModel()
        await vm.onAction(.appeared)
        await vm.onAction(.confirmTapped)
        XCTAssertFalse(vm.state.reviewVisible)
        await vm.swipeCurrent(.left)
        await vm.onAction(.confirmTapped)
        XCTAssertTrue(vm.state.reviewVisible)
    }

    func testDeletionShowsDoneAndReloadsLibrary() async {
        let library = FakeLibrary(collection: .photos(6))
        let (vm, _) = makeViewModel(library: library)
        await vm.onAction(.appeared)
        await vm.swipeCurrent(.left)
        await vm.onAction(.confirmTapped)

        // The review sheet deleted a0 (it shares the engine in the app; here the library alone changes).
        library.collection = FakeCollection(items: Array(library.collection.items.dropFirst()))
        let summary = DeletionSummary(freedBytes: 1_000, photos: 1, videos: 0, totalFreedBytes: 1_000)
        await vm.onAction(.reviewFinished(.deleted(summary)))
        XCTAssertFalse(vm.state.reviewVisible)
        XCTAssertEqual(vm.state.done, summary)
        XCTAssertEqual(vm.state.totalCount, 5)
        XCTAssertEqual(vm.state.current?.id, "a1")

        await vm.onAction(.doneClosed)
        XCTAssertNil(vm.state.done)
    }

    func testUndoAfterReloadFindsTheCardAgain() async {
        let library = FakeLibrary(collection: .photos(6))
        let (vm, _) = makeViewModel(library: library)
        await vm.onAction(.appeared)
        await vm.swipeCurrent(.right)
        await vm.swipeCurrent(.right)
        await vm.swipeCurrent(.right)
        // a0 is deleted outside the app: every later index shifts up by one.
        library.collection = FakeCollection(items: Array(library.collection.items.dropFirst()))
        await vm.onAction(.reviewFinished(.closed))
        XCTAssertEqual(vm.state.current?.id, "a3")

        await vm.onAction(.undo)
        XCTAssertEqual(vm.state.current?.id, "a2", "the undone card is found at its shifted index")
        XCTAssertEqual(vm.state.decidedCount, 1)
    }
}

private extension MainViewModel {
    func swipeCurrent(_ direction: SwipeDirection) async {
        guard let id = state.current?.id else { return }
        await onAction(.swiped(id: id, direction))
    }
}
