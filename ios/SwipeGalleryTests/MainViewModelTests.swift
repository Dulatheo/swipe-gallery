import XCTest
@testable import SwipeGallery

@MainActor
final class MainViewModelTests: XCTestCase {
    private func makeViewModel(
        count: Int = 6,
        store: DecisionStoring = InMemoryDecisionStore(),
        library: FakeLibrary? = nil,
        favorites: FavoritesEditing? = FakeFavorites(),
        preferences: InMemoryPreferences = InMemoryPreferences()
    ) -> (MainViewModel, FakeImages) {
        let images = FakeImages()
        let vm = MainViewModel(
            library: library ?? FakeLibrary(collection: .photos(count)),
            images: images,
            videos: FakeVideos(),
            favorites: favorites,
            preferences: preferences,
            engine: DecisionEngine(store: store),
            allAlbum: .all(title: "All")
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

    // MARK: - Stage 4

    func testAlbumMenuListsAlbumsAndSwitches() async {
        let library = FakeLibrary(collection: .photos(6))
        library.albumCollections["Trips"] = FakeCollection(items: Array(FakeCollection.photos(6).items.suffix(2)))
        let (vm, _) = makeViewModel(library: library)
        await vm.onAction(.appeared)

        await vm.onAction(.albumButtonTapped)
        XCTAssertTrue(vm.state.menuOpen)
        XCTAssertEqual(vm.state.albums.map(\.ref.title), ["All", "Trips"])
        XCTAssertEqual(vm.state.albums.map(\.count), [6, 2])

        let trips = vm.state.albums[1].ref
        await vm.onAction(.albumSelected(trips))
        XCTAssertFalse(vm.state.menuOpen)
        XCTAssertEqual(vm.state.album, trips)
        XCTAssertEqual(vm.state.totalCount, 2)
        XCTAssertEqual(vm.state.current?.id, "a4")
    }

    func testDecisionsCarryAcrossAlbums() async {
        let library = FakeLibrary(collection: .photos(6))
        library.albumCollections["Trips"] = FakeCollection(items: Array(FakeCollection.photos(6).items.prefix(3)))
        let (vm, _) = makeViewModel(library: library)
        await vm.onAction(.appeared)
        await vm.swipeCurrent(.right)
        await vm.onAction(.albumSelected(AlbumRef(id: "Trips", title: "Trips")))
        XCTAssertEqual(vm.state.decidedCount, 1)
        XCTAssertEqual(vm.state.current?.id, "a1")
    }

    func testUndoOfCardFromAnotherAlbumRecounts() async {
        let library = FakeLibrary(collection: .photos(6))
        library.albumCollections["Trips"] = FakeCollection(items: Array(FakeCollection.photos(6).items.suffix(2)))
        let (vm, _) = makeViewModel(library: library)
        await vm.onAction(.appeared)
        await vm.swipeCurrent(.right)
        await vm.onAction(.albumSelected(AlbumRef(id: "Trips", title: "Trips")))
        await vm.swipeCurrent(.left)
        XCTAssertEqual(vm.state.decidedCount, 1)

        await vm.onAction(.undo) // a4, in this album
        XCTAssertEqual(vm.state.current?.id, "a4")
        XCTAssertEqual(vm.state.decidedCount, 0)
        await vm.onAction(.undo) // a0, not in this album
        XCTAssertEqual(vm.state.current?.id, "a4")
        XCTAssertEqual(vm.state.decidedCount, 0)
        XCTAssertFalse(vm.state.canUndo)
    }

    func testSelectingTheSameAlbumOnlyClosesTheMenu() async {
        let (vm, _) = makeViewModel()
        await vm.onAction(.appeared)
        await vm.swipeCurrent(.right)
        await vm.onAction(.albumButtonTapped)
        await vm.onAction(.albumSelected(.all(title: "All")))
        XCTAssertFalse(vm.state.menuOpen)
        XCTAssertEqual(vm.state.current?.id, "a1")
        await vm.onAction(.albumButtonTapped)
        await vm.onAction(.menuDismissed)
        XCTAssertFalse(vm.state.menuOpen)
    }

    func testEmptyAlbumPhase() async {
        let (vm, _) = makeViewModel()
        await vm.onAction(.appeared)
        await vm.onAction(.albumSelected(AlbumRef(id: "Nothing", title: "Nothing")))
        XCTAssertEqual(vm.state.phase, .empty)
        XCTAssertNil(vm.state.current)
    }

    func testSoundStaysOnForTheSession() async {
        let (vm, _) = makeViewModel()
        await vm.onAction(.appeared)
        XCTAssertFalse(vm.state.soundOn)
        await vm.onAction(.soundToggled)
        await vm.swipeCurrent(.right)
        XCTAssertTrue(vm.state.soundOn)
    }

    func testFavoriteIsShownAtOnceAndRevertedWhenRefused() async {
        let favorites = FakeFavorites()
        let (vm, _) = makeViewModel(favorites: favorites)
        await vm.onAction(.appeared)
        XCTAssertTrue(vm.state.favoritesEnabled)
        await vm.onAction(.favoriteToggled)
        XCTAssertEqual(vm.state.current?.item.isFavorite, true)
        XCTAssertEqual(favorites.changes.map(\.0), ["a0"])

        favorites.succeeds = false
        await vm.onAction(.favoriteToggled)
        XCTAssertEqual(vm.state.current?.item.isFavorite, true, "refused change is put back")
    }

    /// Lets other main-actor work run until `condition` holds; fails instead of hanging.
    private func waitUntil(_ condition: () -> Bool, file: StaticString = #filePath, line: UInt = #line) async {
        for _ in 0..<10_000 {
            if condition() { return }
            await Task.yield()
        }
        XCTFail("condition not met", file: file, line: line)
    }

    func testOverlappingRefusedFavoriteEditsEndOnTheStoredValue() async {
        let favorites = GatedFavorites()
        let (vm, _) = makeViewModel(favorites: favorites)
        await vm.onAction(.appeared)
        let first = Task { await vm.onAction(.favoriteToggled) }   // asks for true
        await waitUntil { favorites.waiting == 1 }  // tasks may start in any order
        let second = Task { await vm.onAction(.favoriteToggled) }  // asks for false
        await waitUntil { favorites.waiting == 2 }
        XCTAssertEqual(vm.state.current?.item.isFavorite, false)
        favorites.answer(request: true, saved: false)
        await first.value
        favorites.answer(request: false, saved: false)
        await second.value
        XCTAssertEqual(vm.state.current?.item.isFavorite, false, "neither change was stored")
    }

    func testOverlappingFavoriteEditsKeepTheLastStoredValue() async {
        let favorites = GatedFavorites()
        let (vm, _) = makeViewModel(favorites: favorites)
        await vm.onAction(.appeared)
        let first = Task { await vm.onAction(.favoriteToggled) }   // true, stored
        await waitUntil { favorites.waiting == 1 }  // tasks may start in any order
        let second = Task { await vm.onAction(.favoriteToggled) }  // false, refused
        await waitUntil { favorites.waiting == 2 }
        favorites.answer(request: true, saved: true)
        await first.value
        favorites.answer(request: false, saved: false)
        await second.value
        XCTAssertEqual(vm.state.current?.item.isFavorite, true)
    }

    func testNoFavoritesWithoutEditor() async {
        let (vm, _) = makeViewModel(favorites: nil)
        await vm.onAction(.appeared)
        XCTAssertFalse(vm.state.favoritesEnabled)
        await vm.onAction(.favoriteToggled)
        XCTAssertEqual(vm.state.current?.item.isFavorite, false)
    }

    func testHintPlaysOnceOnFirstLaunch() async {
        let preferences = InMemoryPreferences(hintShown: false)
        let (vm, _) = makeViewModel(preferences: preferences)
        await vm.onAction(.appeared)
        XCTAssertTrue(vm.state.hintPending)
        await vm.onAction(.hintFinished)
        XCTAssertFalse(vm.state.hintPending)
        XCTAssertTrue(preferences.hintShown)

        let (again, _) = makeViewModel(preferences: preferences)
        await again.onAction(.appeared)
        XCTAssertFalse(again.state.hintPending)
    }

    func testAllSortedCountsKeptItems() async {
        let (vm, _) = makeViewModel(count: 3)
        await vm.onAction(.appeared)
        await vm.swipeCurrent(.right)
        await vm.swipeCurrent(.left)
        await vm.swipeCurrent(.right)
        XCTAssertEqual(vm.state.phase, .finished)
        XCTAssertEqual(vm.state.keptCount, 2)
        XCTAssertEqual(vm.state.pendingCount, 1)
        await vm.onAction(.undo)
        XCTAssertEqual(vm.state.keptCount, 1)
        XCTAssertEqual(vm.state.phase, .reviewing)
    }

    func testHintFrameFollowsTheKeyframes() {
        let rest = HintFrame.at(0)
        XCTAssertEqual(rest.cardOffset, 0)
        XCTAssertEqual(rest.fingerOpacity, 0)
        let keep = HintFrame.at(0.22 * 7)
        XCTAssertEqual(keep.cardOffset, 110, accuracy: 0.001)
        XCTAssertEqual(keep.keepAmount, 1, accuracy: 0.001)
        XCTAssertEqual(keep.behindScale, 0.98, accuracy: 0.001)
        let delete = HintFrame.at(0.46 * 7)
        XCTAssertEqual(delete.cardOffset, -110, accuracy: 0.001)
        XCTAssertEqual(delete.deleteAmount, 1, accuracy: 0.001)
        XCTAssertEqual(delete.fingerOffset, -100, accuracy: 0.001)
        XCTAssertEqual(HintFrame.at(0.66 * 7).buttonScale, 1.3, accuracy: 0.001)
        XCTAssertEqual(HintFrame.at(7 + 0.22 * 7).cardOffset, 110, accuracy: 0.001, "second loop")
    }
}

private extension MainViewModel {
    func swipeCurrent(_ direction: SwipeDirection) async {
        guard let id = state.current?.id else { return }
        await onAction(.swiped(id: id, direction))
    }
}
