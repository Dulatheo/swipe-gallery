package app.swipegallery.feature.review

import app.swipegallery.FakeCollection
import app.swipegallery.FakeDeleter
import app.swipegallery.FakeLibrary
import app.swipegallery.InMemoryDecisionStore
import app.swipegallery.domain.MediaDeleter
import app.swipegallery.domain.MediaLibrary
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.model.DeletionResult
import app.swipegallery.domain.model.DeletionSummary
import app.swipegallery.domain.model.MediaItem
import app.swipegallery.domain.review.DecisionEngine
import kotlinx.coroutines.CompletableDeferred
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
class ReviewViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Library 0…5 (4 is a video); `pending` ids are marked for deletion. */
    private fun TestScope.makeViewModel(pending: List<Long>, deleter: FakeDeleter = FakeDeleter()): Pair<ReviewViewModel, DecisionEngine> {
        val store = InMemoryDecisionStore(pending.map { Decision(it, DecisionState.PendingDelete, 0) })
        val engine = DecisionEngine(store)
        val vm = ReviewViewModel(FakeLibrary(FakeCollection.of(6)), deleter, engine)
        vm.onAction(ReviewAction.Appeared)
        advanceUntilIdle()
        return vm to engine
    }

    private fun TestScope.send(vm: ReviewViewModel, action: ReviewAction) {
        vm.onAction(action)
        advanceUntilIdle()
    }

    @Test
    fun footerKnowsWhetherThePhoneAsksAgain() = runTest(dispatcher) {
        assertTrue(makeViewModel(listOf(1)).first.state.value.systemConfirms)
        assertFalse(makeViewModel(listOf(1), FakeDeleter(systemConfirms = false)).first.state.value.systemConfirms)
    }

    @Test
    fun loadListsMarkedItemsNewestFirstWithTotal() = runTest(dispatcher) {
        val (vm, _) = makeViewModel(listOf(4, 1, 2))
        val state = vm.state.value
        assertEquals(ReviewUiState.Phase.Ready, state.phase)
        assertEquals(listOf(1L, 2L, 4L), state.items.map { it.id })
        assertEquals(2, state.photoCount)
        assertEquals(1, state.videoCount)
        assertEquals(3_000L, state.totalBytes)
    }

    @Test
    fun loadForgetsItemsDeletedOutsideTheApp() = runTest(dispatcher) {
        val (vm, engine) = makeViewModel(listOf(1, 99))
        assertEquals(listOf(1L), vm.state.value.items.map { it.id })
        assertEquals(listOf(1L), engine.pendingIds)
        assertEquals(1, engine.pendingCount)
    }

    @Test
    fun nothingMarkedClosesTheSheet() = runTest(dispatcher) {
        val (vm, _) = makeViewModel(listOf(99))
        assertEquals(ReviewOutcome.Closed, vm.state.value.outcome)
    }

    @Test
    fun keepAllAsksFirstThenReturnsEverythingToSorting() = runTest(dispatcher) {
        val (vm, engine) = makeViewModel(listOf(1, 2))
        send(vm, ReviewAction.KeepTapped)
        assertTrue(vm.state.value.showKeepAlert)
        assertEquals(2, engine.pendingCount)

        send(vm, ReviewAction.ConfirmKeepAll)
        assertFalse(vm.state.value.showKeepAlert)
        assertEquals(0, engine.pendingCount)
        assertFalse(engine.isDecided(1))
        assertEquals(ReviewOutcome.Closed, vm.state.value.outcome)
    }

    @Test
    fun cancelKeepAllChangesNothing() = runTest(dispatcher) {
        val (vm, engine) = makeViewModel(listOf(1, 2))
        send(vm, ReviewAction.KeepTapped)
        send(vm, ReviewAction.CancelKeepAll)
        assertFalse(vm.state.value.showKeepAlert)
        assertEquals(2, engine.pendingCount)
        assertNull(vm.state.value.outcome)
    }

    @Test
    fun keepSelectedSkipsTheAlert() = runTest(dispatcher) {
        val (vm, engine) = makeViewModel(listOf(1, 2, 3))
        send(vm, ReviewAction.ToggleSelecting)
        send(vm, ReviewAction.Toggle(2))
        send(vm, ReviewAction.KeepTapped)
        val state = vm.state.value
        assertFalse(state.showKeepAlert)
        assertEquals(listOf(1L, 3L), state.items.map { it.id })
        assertTrue(state.selected.isEmpty())
        assertEquals(2_000L, state.totalBytes)
        assertEquals(2, engine.pendingCount)
        assertNull(state.outcome)
    }

    @Test
    fun selectModeNeedsASelection() = runTest(dispatcher) {
        val deleter = FakeDeleter()
        val (vm, _) = makeViewModel(listOf(1), deleter)
        send(vm, ReviewAction.Toggle(1))
        assertTrue("taps outside select mode do nothing", vm.state.value.selected.isEmpty())

        send(vm, ReviewAction.ToggleSelecting)
        assertFalse(vm.state.value.actionsEnabled)
        send(vm, ReviewAction.DeleteTapped)
        assertTrue(deleter.requests.isEmpty())

        send(vm, ReviewAction.Toggle(1))
        send(vm, ReviewAction.ToggleSelecting)
        assertTrue("leaving select mode clears the selection", vm.state.value.selected.isEmpty())
    }

    @Test
    fun deleteAllReportsSummary() = runTest(dispatcher) {
        val (vm, engine) = makeViewModel(listOf(1, 4))
        send(vm, ReviewAction.DeleteTapped)
        val summary = DeletionSummary(2_000, 1, 1, 2_000, movedToTrash = true)
        assertEquals(ReviewOutcome.Deleted(summary), vm.state.value.outcome)
        assertEquals(0, engine.pendingCount)
        assertEquals(2_000L, engine.totalFreedBytes)
    }

    @Test
    fun deleteSelectedOnlyDeletesSelection() = runTest(dispatcher) {
        val deleter = FakeDeleter()
        val (vm, engine) = makeViewModel(listOf(1, 2), deleter)
        send(vm, ReviewAction.ToggleSelecting)
        send(vm, ReviewAction.Toggle(2))
        send(vm, ReviewAction.DeleteTapped)
        assertEquals(listOf(listOf(2L)), deleter.requests)
        assertEquals(listOf(1L), engine.pendingIds)
    }

    @Test
    fun partialDeletionForgetsOnlyWhatWasDeleted() = runTest(dispatcher) {
        // Android 10 asks per item; the user may stop half-way.
        val (vm, engine) = makeViewModel(listOf(1, 2), FakeDeleter(DeletionResult.Deleted(listOf(1), movedToTrash = false)))
        send(vm, ReviewAction.DeleteTapped)
        assertEquals(listOf(2L), engine.pendingIds)
        val summary = DeletionSummary(1_000, 1, 0, 1_000, movedToTrash = false)
        assertEquals(ReviewOutcome.Deleted(summary), vm.state.value.outcome)
    }

    @Test
    fun cancelledDeletionKeepsMarks() = runTest(dispatcher) {
        val (vm, engine) = makeViewModel(listOf(1), FakeDeleter(DeletionResult.Cancelled))
        send(vm, ReviewAction.DeleteTapped)
        assertEquals(ReviewUiState.Phase.Ready, vm.state.value.phase)
        assertFalse(vm.state.value.showError)
        assertEquals(1, engine.pendingCount)
        assertNull(vm.state.value.outcome)
    }

    @Test
    fun failedDeletionShowsErrorAndKeepsMarks() = runTest(dispatcher) {
        val (vm, engine) = makeViewModel(listOf(1), FakeDeleter(DeletionResult.Failed))
        send(vm, ReviewAction.DeleteTapped)
        assertEquals(ReviewUiState.Phase.Ready, vm.state.value.phase)
        assertTrue(vm.state.value.showError)
        assertEquals(1, engine.pendingCount)
        send(vm, ReviewAction.DismissError)
        assertFalse(vm.state.value.showError)
    }

    @Test
    fun nothingHappensAfterClose() = runTest(dispatcher) {
        val deleter = FakeDeleter()
        val (vm, _) = makeViewModel(listOf(1), deleter)
        send(vm, ReviewAction.Close)
        send(vm, ReviewAction.DeleteTapped)
        assertEquals(ReviewOutcome.Closed, vm.state.value.outcome)
        assertTrue(deleter.requests.isEmpty())
    }

    @Test
    fun failedReadKeepsMarks() = runTest(dispatcher) {
        val store = InMemoryDecisionStore(listOf(Decision(1, DecisionState.PendingDelete, 0)))
        val engine = DecisionEngine(store)
        val vm = ReviewViewModel(FailingLibrary(), FakeDeleter(), engine)
        send(vm, ReviewAction.Appeared)
        assertTrue(vm.state.value.showError)
        assertEquals(1, engine.pendingCount)
        send(vm, ReviewAction.DismissError)
        assertEquals(ReviewOutcome.Closed, vm.state.value.outcome)
    }

    @Test
    fun closeIsIgnoredWhileDeleting() = runTest(dispatcher) {
        val deleter = BlockingDeleter()
        val store = InMemoryDecisionStore(listOf(Decision(1, DecisionState.PendingDelete, 0)))
        val engine = DecisionEngine(store)
        val vm = ReviewViewModel(FakeLibrary(FakeCollection.of(6)), deleter, engine)
        send(vm, ReviewAction.Appeared)
        vm.onAction(ReviewAction.DeleteTapped)
        advanceUntilIdle()
        assertEquals(ReviewUiState.Phase.Working, vm.state.value.phase)
        vm.onAction(ReviewAction.Close)
        deleter.answer.complete(DeletionResult.Deleted(listOf(1), movedToTrash = true))
        advanceUntilIdle()
        assertTrue(vm.state.value.outcome is ReviewOutcome.Deleted)
    }
}

private class FailingLibrary : MediaLibrary by FakeLibrary(FakeCollection.of(0)) {
    override suspend fun items(ids: Collection<Long>): List<MediaItem> = throw IllegalStateException("provider died")
}

private class BlockingDeleter : MediaDeleter {
    override val systemConfirms = true
    val answer = CompletableDeferred<DeletionResult>()

    override suspend fun delete(items: List<MediaItem>): DeletionResult = answer.await()
}
