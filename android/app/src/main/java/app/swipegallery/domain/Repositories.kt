package app.swipegallery.domain

import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.model.MediaDetails
import app.swipegallery.domain.model.MediaItem

/** Persistent decisions and the "freed in total" counter. */
interface DecisionStore {
    suspend fun loadAll(): Map<Long, DecisionState>

    suspend fun save(decision: Decision)

    suspend fun remove(assetIds: Collection<Long>)

    suspend fun totalFreedBytes(): Long

    /** Removes deleted items and adds the freed bytes in one transaction. */
    suspend fun commitDeletion(assetIds: Collection<Long>, freedBytes: Long)
}

/** Ordered (newest first), random-access view of an album. Cheap to index; items are built on demand. */
interface MediaCollection {
    val count: Int

    fun idAt(index: Int): Long

    fun itemAt(index: Int): MediaItem
}

interface MediaLibrary {
    suspend fun collection(album: AlbumRef): MediaCollection

    suspend fun details(id: Long): MediaDetails?
}

/** Warms the image cache for the next cards and cancels requests for cards that are no longer upcoming. */
interface ImagePrefetcher {
    fun updatePrefetch(items: List<MediaItem>, widthPx: Int, heightPx: Int)
}
