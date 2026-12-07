package app.swipegallery

import app.swipegallery.domain.DecisionStore
import app.swipegallery.domain.ImagePrefetcher
import app.swipegallery.domain.MediaCollection
import app.swipegallery.domain.MediaDeleter
import app.swipegallery.domain.MediaLibrary
import app.swipegallery.domain.Preferences
import app.swipegallery.domain.model.Album
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.model.DeletionResult
import app.swipegallery.domain.model.MediaDetails
import app.swipegallery.domain.model.MediaItem
import app.swipegallery.domain.model.MediaKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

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

/**
 * Every item is 1 000 bytes. `collection` can be swapped to simulate changes made outside the app;
 * [buckets] holds the other albums by name (the name is also the bucket id).
 */
class FakeLibrary(
    var collection: MediaCollection
) : MediaLibrary {
    val buckets = mutableMapOf<String, MediaCollection>()

    /** The next collection read throws once, like a MediaStore query that fails. */
    var failNextRead = false

    override suspend fun collection(album: AlbumRef): MediaCollection = when {
        failNextRead -> {
            failNextRead = false
            throw IllegalStateException("query failed")
        }
        else -> collectionOf(album)
    }

    private fun collectionOf(album: AlbumRef): MediaCollection = when (album) {
        AlbumRef.All -> collection
        is AlbumRef.Bucket -> buckets[album.id] ?: FakeCollection(LongArray(0))
    }

    override suspend fun albums(): List<Album> = listOf(Album(AlbumRef.All, collection.count)) +
        buckets.keys.sorted().map { Album(AlbumRef.Bucket(it, it), buckets.getValue(it).count) }

    override suspend fun details(id: Long) = MediaDetails("HEIC", 3_200_000)

    override suspend fun items(ids: Collection<Long>): List<MediaItem> {
        val wanted = ids.toHashSet()
        return (0 until collection.count).map(collection::itemAt).filter { it.id in wanted }
    }

    override suspend fun sizes(ids: Collection<Long>): Map<Long, Long> = items(ids).associate { it.id to 1_000L }

    override fun changes(): Flow<Unit> = emptyFlow()
}

/** Answers with `result`, or deletes everything requested when it is null. */
class FakeDeleter(
    var result: DeletionResult? = null,
    override val systemConfirms: Boolean = true
) : MediaDeleter {
    val requests = mutableListOf<List<Long>>()

    override suspend fun delete(items: List<MediaItem>): DeletionResult {
        requests += items.map(MediaItem::id)
        return result ?: DeletionResult.Deleted(items.map(MediaItem::id), movedToTrash = true)
    }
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

class InMemoryPreferences(
    override var hintShown: Boolean = true
) : Preferences
