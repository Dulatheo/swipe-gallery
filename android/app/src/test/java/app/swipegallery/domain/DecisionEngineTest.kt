package app.swipegallery.domain

import app.swipegallery.InMemoryDecisionStore
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState.Keep
import app.swipegallery.domain.model.DecisionState.PendingDelete
import app.swipegallery.domain.review.DecisionEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DecisionEngineTest {
    @Test
    fun decisionsArePersisted() = runTest {
        val store = InMemoryDecisionStore()
        val engine = DecisionEngine(store)
        engine.decide(1, Keep, 0)
        engine.decide(2, PendingDelete, 1)
        assertEquals(mapOf(1L to Keep, 2L to PendingDelete), store.decisions)
        assertEquals(listOf(2L), engine.pendingIds)
        assertEquals(1, engine.pendingCount)
    }

    @Test
    fun undoRemovesLastDecisionOnly() = runTest {
        val store = InMemoryDecisionStore()
        val engine = DecisionEngine(store)
        engine.decide(1, Keep, 0)
        engine.decide(2, PendingDelete, 1)
        assertEquals(DecisionEngine.UndoEntry(2, 1, PendingDelete), engine.undo())
        assertEquals(mapOf(1L to Keep), store.decisions)
        assertEquals(0, engine.pendingCount)
        assertEquals(1L, engine.undo()?.assetId)
        assertNull(engine.undo())
    }

    @Test
    fun undoDoesNotCrossSessions() = runTest {
        val engine = DecisionEngine(InMemoryDecisionStore(listOf(Decision(9, Keep, 0))))
        engine.load()
        assertTrue(engine.isDecided(9))
        assertNull(engine.undo())
    }

    @Test
    fun changingADecisionKeepsPendingCountRight() = runTest {
        val engine = DecisionEngine(InMemoryDecisionStore())
        engine.decide(1, PendingDelete, 0)
        engine.decide(1, Keep, 0)
        assertEquals(0, engine.pendingCount)
    }

    @Test
    fun returnToReviewClearsPending() = runTest {
        val engine = DecisionEngine(InMemoryDecisionStore())
        engine.decide(1, PendingDelete, 0)
        engine.decide(2, PendingDelete, 1)
        engine.returnToReview(listOf(1, 2))
        assertEquals(0, engine.pendingCount)
        assertFalse(engine.canUndo)
    }

    @Test
    fun confirmDeletedAddsFreedSpace() = runTest {
        val store = InMemoryDecisionStore()
        val engine = DecisionEngine(store)
        engine.decide(1, PendingDelete, 0)
        engine.confirmDeleted(listOf(1), 5_000_000)
        engine.confirmDeleted(emptyList(), 1_000_000)
        assertEquals(6_000_000, engine.totalFreedBytes)
        assertEquals(6_000_000, store.freed)
        assertFalse(engine.isDecided(1))
    }
}
