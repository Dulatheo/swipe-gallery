package app.swipegallery.domain

import app.swipegallery.domain.review.ReviewQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewQueueTest {
    private fun queue() = ReviewQueue(6) { it.toLong() }

    @Test
    fun skipsDecidedItems() {
        assertEquals(2, queue().current { it in setOf(0L, 1L) })
    }

    @Test
    fun upcomingSkipsDecidedAndRespectsLimit() {
        assertEquals(listOf(1, 3, 4), queue().upcoming(0, 3) { it == 2L })
    }

    @Test
    fun endOfQueue() {
        assertNull(queue().current { true })
    }

    @Test
    fun rewindReturnsToEarlierItem() {
        val queue = queue()
        val decided = mutableSetOf(0L, 1L, 2L)
        assertEquals(3, queue.current { it in decided })
        decided -= 2L
        queue.rewind(2)
        assertEquals(2, queue.current { it in decided })
    }

    @Test
    fun rewindNeverMovesForward() {
        val queue = queue()
        queue.current { false }
        queue.rewind(5)
        assertEquals(0, queue.cursor)
    }
}
