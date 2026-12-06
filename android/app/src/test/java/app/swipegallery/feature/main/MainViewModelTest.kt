package app.swipegallery.feature.main

import app.swipegallery.FailingStore
import app.swipegallery.FakeCollection
import app.swipegallery.FakeLibrary
import app.swipegallery.FakePrefetcher
import app.swipegallery.InMemoryDecisionStore
import app.swipegallery.InMemoryPreferences
import app.swipegallery.domain.DecisionStore
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.model.DeletionSummary
import app.swipegallery.domain.review.DecisionEngine
import app.swipegallery.feature.main.components.HintFrame
import app.swipegallery.feature.review.ReviewOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun makeViewModel(
        count: Int = 6,
        store: DecisionStore = InMemoryDecisionStore(),
        library: FakeLibrary = FakeLibrary(FakeCollection.of(count)),
        preferences: InMemoryPreferences = InMemoryPreferences()
    ): Pair<MainViewModel, FakePrefetcher> {
        val prefetcher = FakePrefetcher()
        val vm = MainViewModel(library, prefetcher, DecisionEngine(store), preferences, background = dispatcher)
        return vm to prefetcher
    }

    private fun TestScope.send(vm: MainViewModel, action: MainAction) {
        vm.onAction(action)
        advanceUntilIdle()
    }

    private fun TestScope.swipe(vm: MainViewModel, direction: SwipeDirection) {
        send(vm, MainAction.Swiped(vm.state.value.current!!.id, direction))
    }

    @Test
    fun loadShowsNewestFirstWithNextCard() = runTest(dispatcher) {
        val (vm, prefetcher) = makeViewModel()
        send(vm, MainAction.Appeared)
        val state = vm.state.value
        assertEquals(MainUiState.Phase.Reviewing, state.phase)
        assertEquals(0L, state.current?.id)
        assertEquals(1L, state.next?.id)
        assertEquals(6, state.totalCount)
        assertEquals(listOf(1L, 2L, 3L), prefetcher.prefetched)
        assertEquals("HEIC", state.current?.details?.format)
    }

    @Test
    fun swipesAdvanceAndCountPending() = runTest(dispatcher) {
        val (vm, prefetcher) = makeViewModel()
        send(vm, MainAction.Appeared)
        swipe(vm, SwipeDirection.Left)
        swipe(vm, SwipeDirection.Right)
        val state = vm.state.value
        assertEquals(2L, state.current?.id)
        assertEquals(1, state.pendingCount)
        assertEquals(2, state.decidedCount)
        assertEquals(listOf(3L, 4L, 5L), prefetcher.prefetched)
    }

    @Test
    fun tapUndoReturnsPreviousCard() = runTest(dispatcher) {
        val (vm, _) = makeViewModel()
        send(vm, MainAction.Appeared)
        swipe(vm, SwipeDirection.Left)
        send(vm, MainAction.Undo)
        val state = vm.state.value
        assertEquals(0L, state.current?.id)
        assertEquals(0, state.pendingCount)
        assertEquals(0, state.decidedCount)
        assertFalse(state.canUndo)
    }

    @Test
    fun staleSwipeIsIgnored() = runTest(dispatcher) {
        val (vm, _) = makeViewModel()
        send(vm, MainAction.Appeared)
        send(vm, MainAction.Swiped(0, SwipeDirection.Left))
        send(vm, MainAction.Undo)
        send(vm, MainAction.Swiped(1, SwipeDirection.Right))
        assertEquals(0L, vm.state.value.current?.id)
        assertEquals(0, vm.state.value.decidedCount)
    }

    @Test
    fun keptItemsAreSkippedAfterRestart() = runTest(dispatcher) {
        val store = InMemoryDecisionStore(listOf(Decision(0, DecisionState.Keep, 0), Decision(1, DecisionState.PendingDelete, 0)))
        val (vm, _) = makeViewModel(store = store)
        send(vm, MainAction.Appeared)
        val state = vm.state.value
        assertEquals(2L, state.current?.id)
        assertEquals(2, state.decidedCount)
        assertEquals(1, state.pendingCount)
    }

    @Test
    fun failedSaveKeepsCardAndRebuildsIt() = runTest(dispatcher) {
        val (vm, _) = makeViewModel(store = FailingStore())
        send(vm, MainAction.Appeared)
        swipe(vm, SwipeDirection.Left)
        val state = vm.state.value
        assertEquals(0L, state.current?.id)
        assertEquals(0, state.decidedCount)
        assertEquals(1, state.cardGeneration)
    }

    @Test
    fun finishedAndEmptyPhases() = runTest(dispatcher) {
        val (vm, _) = makeViewModel(count = 1)
        send(vm, MainAction.Appeared)
        swipe(vm, SwipeDirection.Right)
        assertEquals(MainUiState.Phase.Finished, vm.state.value.phase)
        assertNull(vm.state.value.current)

        val (empty, _) = makeViewModel(count = 0)
        send(empty, MainAction.Appeared)
        assertEquals(MainUiState.Phase.Empty, empty.state.value.phase)
    }

    @Test
    fun fiftyThousandItemsStayResponsive() = runTest(dispatcher) {
        val (vm, _) = makeViewModel(count = 50_000)
        send(vm, MainAction.Appeared)
        val start = System.nanoTime()
        repeat(200) { swipe(vm, SwipeDirection.Right) }
        assertTrue((System.nanoTime() - start) / 1_000_000 < 2_000)
        assertEquals(200L, vm.state.value.current?.id)
    }

    @Test
    fun confirmOpensReviewOnlyWithMarks() = runTest(dispatcher) {
        val (vm, _) = makeViewModel()
        send(vm, MainAction.Appeared)
        send(vm, MainAction.ConfirmTapped)
        assertFalse(vm.state.value.reviewVisible)
        swipe(vm, SwipeDirection.Left)
        send(vm, MainAction.ConfirmTapped)
        assertTrue(vm.state.value.reviewVisible)
    }

    @Test
    fun deletionShowsDoneAndReloadsLibrary() = runTest(dispatcher) {
        val library = FakeLibrary(FakeCollection.of(6))
        val (vm, _) = makeViewModel(library = library)
        send(vm, MainAction.Appeared)
        swipe(vm, SwipeDirection.Left)
        send(vm, MainAction.ConfirmTapped)

        // The sheet deleted item 0 (in the app it shares the engine; here only the library changes).
        library.collection = FakeCollection(LongArray(5) { it + 1L })
        val summary = DeletionSummary(1_000, 1, 0, 1_000, movedToTrash = true)
        send(vm, MainAction.ReviewFinished(ReviewOutcome.Deleted(summary)))
        val state = vm.state.value
        assertFalse(state.reviewVisible)
        assertEquals(summary, state.done)
        assertEquals(5, state.totalCount)
        assertEquals(1L, state.current?.id)

        send(vm, MainAction.DoneClosed)
        assertNull(vm.state.value.done)
    }

    @Test
    fun undoAfterReloadFindsTheCardAtItsShiftedIndex() = runTest(dispatcher) {
        val library = FakeLibrary(FakeCollection.of(6))
        val (vm, _) = makeViewModel(library = library)
        send(vm, MainAction.Appeared)
        repeat(3) { swipe(vm, SwipeDirection.Right) }
        // Item 0 is deleted outside the app: every later index shifts up by one.
        library.collection = FakeCollection(LongArray(5) { it + 1L })
        send(vm, MainAction.ReviewFinished(ReviewOutcome.Closed))
        assertEquals(3L, vm.state.value.current?.id)

        send(vm, MainAction.Undo)
        assertEquals(2L, vm.state.value.current?.id)
        assertEquals(1, vm.state.value.decidedCount)
    }

    // region Stage 4

    @Test
    fun albumMenuListsAlbumsAndSwitches() = runTest(dispatcher) {
        val library = FakeLibrary(FakeCollection.of(6))
        library.buckets["Trips"] = FakeCollection(longArrayOf(4, 5))
        val (vm, _) = makeViewModel(library = library)
        send(vm, MainAction.Appeared)

        send(vm, MainAction.AlbumButtonTapped)
        assertTrue(vm.state.value.menuOpen)
        assertEquals(listOf(6, 2), vm.state.value.albums.map { it.count })

        val trips = vm.state.value.albums[1].ref
        send(vm, MainAction.AlbumSelected(trips))
        val state = vm.state.value
        assertFalse(state.menuOpen)
        assertEquals(trips, state.album)
        assertEquals(2, state.totalCount)
        assertEquals(4L, state.current?.id)
    }

    @Test
    fun undoOfCardFromAnotherAlbumRecounts() = runTest(dispatcher) {
        val library = FakeLibrary(FakeCollection.of(6))
        library.buckets["Trips"] = FakeCollection(longArrayOf(4, 5))
        val (vm, _) = makeViewModel(library = library)
        send(vm, MainAction.Appeared)
        swipe(vm, SwipeDirection.Right)
        send(vm, MainAction.AlbumSelected(AlbumRef.Bucket("Trips", "Trips")))
        swipe(vm, SwipeDirection.Left)
        assertEquals(1, vm.state.value.decidedCount)

        send(vm, MainAction.Undo) // 4, in this album
        assertEquals(4L, vm.state.value.current?.id)
        assertEquals(0, vm.state.value.decidedCount)
        send(vm, MainAction.Undo) // 0, not in this album
        assertEquals(4L, vm.state.value.current?.id)
        assertEquals(0, vm.state.value.decidedCount)
        assertFalse(vm.state.value.canUndo)
    }

    @Test
    fun sameAlbumOnlyClosesTheMenuAndEmptyAlbumIsEmpty() = runTest(dispatcher) {
        val (vm, _) = makeViewModel()
        send(vm, MainAction.Appeared)
        swipe(vm, SwipeDirection.Right)
        send(vm, MainAction.AlbumButtonTapped)
        send(vm, MainAction.AlbumSelected(AlbumRef.All))
        assertFalse(vm.state.value.menuOpen)
        assertEquals(1L, vm.state.value.current?.id)

        send(vm, MainAction.AlbumSelected(AlbumRef.Bucket("gone", "Gone")))
        assertEquals(MainUiState.Phase.Empty, vm.state.value.phase)
        assertNull(vm.state.value.current)
    }

    @Test
    fun failedAlbumSwitchShowsFailureAndPickingItAgainRetries() = runTest(dispatcher) {
        val library = FakeLibrary(FakeCollection.of(6))
        library.buckets["Trips"] = FakeCollection(longArrayOf(4, 5))
        val (vm, _) = makeViewModel(library = library)
        send(vm, MainAction.Appeared)
        val trips = AlbumRef.Bucket("Trips", "Trips")

        library.failNextRead = true
        send(vm, MainAction.AlbumSelected(trips))
        assertEquals(MainUiState.Phase.Failed, vm.state.value.phase)

        send(vm, MainAction.AlbumSelected(trips))
        assertEquals(MainUiState.Phase.Reviewing, vm.state.value.phase)
        assertEquals(4L, vm.state.value.current?.id)
    }

    @Test
    fun failedRefreshKeepsTheAlbum() = runTest(dispatcher) {
        val library = FakeLibrary(FakeCollection.of(6))
        val (vm, _) = makeViewModel(library = library)
        send(vm, MainAction.Appeared)
        library.failNextRead = true
        send(vm, MainAction.ReviewFinished(ReviewOutcome.Closed))
        assertEquals(MainUiState.Phase.Reviewing, vm.state.value.phase)
        assertEquals(0L, vm.state.value.current?.id)
    }

    @Test
    fun soundStaysOnForTheSession() = runTest(dispatcher) {
        val (vm, _) = makeViewModel()
        send(vm, MainAction.Appeared)
        assertFalse(vm.state.value.soundOn)
        send(vm, MainAction.SoundToggled)
        swipe(vm, SwipeDirection.Right)
        assertTrue(vm.state.value.soundOn)
    }

    @Test
    fun hintPlaysOnceOnFirstLaunch() = runTest(dispatcher) {
        val preferences = InMemoryPreferences(hintShown = false)
        val (vm, _) = makeViewModel(preferences = preferences)
        send(vm, MainAction.Appeared)
        assertTrue(vm.state.value.hintPending)
        send(vm, MainAction.HintFinished)
        assertFalse(vm.state.value.hintPending)
        assertTrue(preferences.hintShown)

        val (again, _) = makeViewModel(preferences = preferences)
        send(again, MainAction.Appeared)
        assertFalse(again.state.value.hintPending)
    }

    @Test
    fun allSortedCountsKeptItems() = runTest(dispatcher) {
        val (vm, _) = makeViewModel(count = 3)
        send(vm, MainAction.Appeared)
        swipe(vm, SwipeDirection.Right)
        swipe(vm, SwipeDirection.Left)
        swipe(vm, SwipeDirection.Right)
        assertEquals(MainUiState.Phase.Finished, vm.state.value.phase)
        assertEquals(2, vm.state.value.keptCount)
        assertEquals(1, vm.state.value.pendingCount)
        send(vm, MainAction.Undo)
        assertEquals(1, vm.state.value.keptCount)
        assertEquals(MainUiState.Phase.Reviewing, vm.state.value.phase)
    }

    @Test
    fun hintFrameFollowsTheKeyframes() {
        val loop = 7f
        assertEquals(0f, HintFrame.at(0f).cardOffset, 0.001f)
        val keep = HintFrame.at(0.22f * loop)
        assertEquals(110f, keep.cardOffset, 0.001f)
        assertEquals(1f, keep.keepAmount, 0.001f)
        assertEquals(0.98f, keep.behindScale, 0.001f)
        val delete = HintFrame.at(0.46f * loop)
        assertEquals(-110f, delete.cardOffset, 0.001f)
        assertEquals(-100f, delete.fingerOffset, 0.001f)
        assertEquals(1.3f, HintFrame.at(0.66f * loop).buttonScale, 0.001f)
        assertEquals(110f, HintFrame.at(loop + 0.22f * loop).cardOffset, 0.01f)
    }

    // endregion
}
