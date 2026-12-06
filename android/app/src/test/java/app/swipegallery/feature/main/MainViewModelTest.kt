package app.swipegallery.feature.main

import app.swipegallery.FailingStore
import app.swipegallery.FakeCollection
import app.swipegallery.FakeLibrary
import app.swipegallery.FakePrefetcher
import app.swipegallery.InMemoryDecisionStore
import app.swipegallery.domain.DecisionStore
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.review.DecisionEngine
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

    private fun makeViewModel(count: Int = 6, store: DecisionStore = InMemoryDecisionStore()): Pair<MainViewModel, FakePrefetcher> {
        val prefetcher = FakePrefetcher()
        val vm = MainViewModel(FakeLibrary(FakeCollection.of(count)), prefetcher, DecisionEngine(store), background = dispatcher)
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
}
