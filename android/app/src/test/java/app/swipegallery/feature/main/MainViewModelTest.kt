package app.swipegallery.feature.main

import app.swipegallery.FailingStore
import app.swipegallery.FakeCollection
import app.swipegallery.FakeLibrary
import app.swipegallery.FakePrefetcher
import app.swipegallery.InMemoryDecisionStore
import app.swipegallery.domain.DecisionStore
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.model.DeletionSummary
import app.swipegallery.domain.review.DecisionEngine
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
        library: FakeLibrary = FakeLibrary(FakeCollection.of(count))
    ): Pair<MainViewModel, FakePrefetcher> {
        val prefetcher = FakePrefetcher()
        val vm = MainViewModel(library, prefetcher, DecisionEngine(store), background = dispatcher)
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
}
