package app.swipegallery.data.db

import app.swipegallery.domain.DecisionStore
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState

class RoomDecisionStore(
    private val dao: DecisionDao
) : DecisionStore {
    override suspend fun loadAll(): Map<Long, DecisionState> = dao.all().mapNotNull { entity ->
        stateOf(entity.state)?.let { entity.assetId to it }
    }.toMap(HashMap())

    override suspend fun save(decision: Decision) {
        dao.upsert(DecisionEntity(decision.assetId, nameOf(decision.state), decision.decidedAtMillis))
    }

    override suspend fun remove(assetIds: Collection<Long>) {
        if (assetIds.isNotEmpty()) dao.delete(assetIds)
    }

    override suspend fun totalFreedBytes(): Long = dao.stat(FREED_BYTES) ?: 0L

    override suspend fun commitDeletion(assetIds: Collection<Long>, freedBytes: Long) {
        dao.commitDeletion(assetIds, FREED_BYTES, maxOf(0L, freedBytes))
    }

    private companion object {
        const val FREED_BYTES = "freedBytes"
        const val KEEP = "keep"
        const val PENDING_DELETE = "pendingDelete"

        /** Same values as the iOS table, so the schema reads the same on both platforms. */
        fun nameOf(state: DecisionState) = when (state) {
            DecisionState.Keep -> KEEP
            DecisionState.PendingDelete -> PENDING_DELETE
        }

        fun stateOf(name: String) = when (name) {
            KEEP -> DecisionState.Keep
            PENDING_DELETE -> DecisionState.PendingDelete
            else -> null
        }
    }
}
