package app.swipegallery.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.swipegallery.data.db.DecisionDatabase
import app.swipegallery.data.db.RoomDecisionStore
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState.Keep
import app.swipegallery.domain.model.DecisionState.PendingDelete
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomDecisionStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "test-decisions.db"

    private fun open() = Room.databaseBuilder(context, DecisionDatabase::class.java, name).allowMainThreadQueries().build()

    @After
    fun tearDown() {
        context.deleteDatabase(name)
    }

    @Test
    fun survivesReopen() = runTest {
        open().apply {
            val store = RoomDecisionStore(decisionDao())
            store.save(Decision(1, Keep, 0))
            store.save(Decision(2, PendingDelete, 0))
            store.save(Decision(3, PendingDelete, 0))
            store.commitDeletion(listOf(3), 10)
            store.commitDeletion(emptyList(), 32)
            close()
        }
        val db = open()
        val store = RoomDecisionStore(db.decisionDao())
        assertEquals(mapOf(1L to Keep, 2L to PendingDelete), store.loadAll())
        assertEquals(42L, store.totalFreedBytes())
        db.close()
    }

    @Test
    fun replaceAndRemoveInChunks() = runTest {
        val db = open()
        val store = RoomDecisionStore(db.decisionDao())
        store.save(Decision(1, PendingDelete, 0))
        store.save(Decision(1, Keep, 0))
        (2L..1_500L).forEach { store.save(Decision(it, Keep, 0)) }
        store.remove((2L..1_500L).toList() + 99_999L)
        assertEquals(mapOf(1L to Keep), store.loadAll())
        db.close()
    }
}
