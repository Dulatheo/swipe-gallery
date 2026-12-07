package app.swipegallery.domain.review

import app.swipegallery.domain.DecisionStore
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState

/**
 * The single place where decisions change. Keeps an in-memory index of all decisions
 * (a few MB for 50 000 items) and writes every change through to the store.
 * Not thread-safe: callers serialize access (view models run on the main thread).
 */
class DecisionEngine(
    private val store: DecisionStore,
    private val now: () -> Long = System::currentTimeMillis
) {
    data class UndoEntry(
        val assetId: Long,
        val index: Int,
        /** The decision that was undone; tells the card which side to come back from. */
        val state: DecisionState
    )

    private val decisionMap = HashMap<Long, DecisionState>()
    private val undoStack = ArrayDeque<UndoEntry>()
    private var loaded = false

    val decisions: Map<Long, DecisionState> get() = decisionMap

    var totalFreedBytes = 0L
        private set

    var pendingCount = 0
        private set

    /** Items the user chose to keep, in all albums; maintained like [pendingCount]. */
    var keptCount = 0
        private set

    val pendingIds: List<Long> get() = decisionMap.filterValues { it == DecisionState.PendingDelete }.keys.toList()

    val canUndo: Boolean get() = undoStack.isNotEmpty()

    fun isDecided(assetId: Long): Boolean = decisionMap.containsKey(assetId)

    /** Loads once per process; later calls keep the in-memory state (shared by several screens). */
    suspend fun load() {
        if (loaded) return
        val all = store.loadAll()
        decisionMap.clear()
        decisionMap.putAll(all)
        pendingCount = all.values.count { it == DecisionState.PendingDelete }
        keptCount = all.values.count { it == DecisionState.Keep }
        totalFreedBytes = store.totalFreedBytes()
        loaded = true
    }

    suspend fun decide(assetId: Long, state: DecisionState, index: Int) {
        store.save(Decision(assetId, state, now()))
        put(assetId, state)
        undoStack.addLast(UndoEntry(assetId, index, state))
    }

    /** Reverts the last decision of this session. Returns it so the item can be shown again. */
    suspend fun undo(): UndoEntry? {
        val last = undoStack.lastOrNull() ?: return null
        store.remove(listOf(last.assetId))
        put(last.assetId, null)
        undoStack.removeLast()
        return last
    }

    /** Pending items go back to sorting (no decision). */
    suspend fun returnToReview(assetIds: Collection<Long>) {
        store.remove(assetIds)
        forget(assetIds)
    }

    /** Called after the system confirmed the deletion. */
    suspend fun confirmDeleted(assetIds: Collection<Long>, freedBytes: Long) {
        store.commitDeletion(assetIds, freedBytes)
        forget(assetIds)
        totalFreedBytes += freedBytes
    }

    private fun forget(assetIds: Collection<Long>) {
        val ids = assetIds.toHashSet()
        ids.forEach { put(it, null) }
        undoStack.removeAll { it.assetId in ids }
    }

    private fun put(assetId: Long, state: DecisionState?) {
        val old = if (state == null) decisionMap.remove(assetId) else decisionMap.put(assetId, state)
        if (old == DecisionState.PendingDelete) pendingCount--
        if (state == DecisionState.PendingDelete) pendingCount++
        if (old == DecisionState.Keep) keptCount--
        if (state == DecisionState.Keep) keptCount++
    }
}
