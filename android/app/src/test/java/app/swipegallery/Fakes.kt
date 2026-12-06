package app.swipegallery

import app.swipegallery.domain.DecisionStore
import app.swipegallery.domain.ImagePrefetcher
import app.swipegallery.domain.MediaCollection
import app.swipegallery.domain.MediaLibrary
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.model.MediaDetails
import app.swipegallery.domain.model.MediaItem
import app.swipegallery.domain.model.MediaKind

class FakeCollection(
    private val ids: LongArray
) : MediaCollection {
    override val count: Int get() = ids.size

    override fun idAt(index: Int): Long = ids[index]

    override fun itemAt(index: Int): MediaItem = MediaItem(
        id = ids[index],
        kind = if (index % 5 == 4) MediaKind.Video else MediaKind.Photo,
        uri = "content://media/${ids[index]}",
        createdAtMillis = 1_000_000L - index,
        durationMillis = 0
    )

    companion object {
        /** Ids 0 until count, newest first. */
        fun of(count: Int) = FakeCollection(LongArray(count) { it.toLong() })
    }
}

class FakeLibrary(
    private val collection: MediaCollection
) : MediaLibrary {
    override suspend fun collection(album: AlbumRef): MediaCollection = collection

    override suspend fun details(id: Long) = MediaDetails("HEIC", 3_200_000)
}

class FakePrefetcher : ImagePrefetcher {
    var prefetched: List<Long> = emptyList()
        private set

    override fun updatePrefetch(items: List<MediaItem>, widthPx: Int, heightPx: Int) {
        prefetched = items.map { it.id }
    }
}

class InMemoryDecisionStore(
    initial: List<Decision> = emptyList()
) : DecisionStore {
    val decisions = initial.associate { it.assetId to it.state }.toMutableMap()
    var freed = 0L

    override suspend fun loadAll(): Map<Long, DecisionState> = decisions.toMap()

    override suspend fun save(decision: Decision) {
        decisions[decision.assetId] = decision.state
    }

    override suspend fun remove(assetIds: Collection<Long>) {
        assetIds.forEach { decisions.remove(it) }
    }

    override suspend fun totalFreedBytes() = freed

    override suspend fun commitDeletion(assetIds: Collection<Long>, freedBytes: Long) {
        assetIds.forEach { decisions.remove(it) }
        freed += maxOf(0L, freedBytes)
    }
}

/** Reads work, every write fails. */
class FailingStore : DecisionStore {
    override suspend fun loadAll(): Map<Long, DecisionState> = emptyMap()

    override suspend fun save(decision: Decision): Unit = throw IllegalStateException("disk full")

    override suspend fun remove(assetIds: Collection<Long>): Unit = throw IllegalStateException("disk full")

    override suspend fun totalFreedBytes() = 0L

    override suspend fun commitDeletion(assetIds: Collection<Long>, freedBytes: Long): Unit = throw IllegalStateException("disk full")
}
