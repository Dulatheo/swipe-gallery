package app.swipegallery.domain

import app.swipegallery.domain.model.Album
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.model.DeletionResult
import app.swipegallery.domain.model.MediaDetails
import app.swipegallery.domain.model.MediaItem
import kotlinx.coroutines.flow.Flow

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

    /** The items that still exist, newest first. Missing ids are left out. */
    suspend fun items(ids: Collection<Long>): List<MediaItem>

    /** File size of each existing item, in bytes. */
    suspend fun sizes(ids: Collection<Long>): Map<Long, Long>

    /** Emits whenever the library changes (items added, edited or deleted). Cold; observes while collected. */
    fun changes(): Flow<Unit>

    /** "All photos" first, then every folder (bucket) that has photos or videos, by name. */
    suspend fun albums(): List<Album>
}

/** Small flags that outlive the session. */
interface Preferences {
    /** The swipe hint on the first card has been shown (or skipped). */
    var hintShown: Boolean
}

/** Deletes items through the platform, asking the user where the system requires it. */
interface MediaDeleter {
    /** False where the platform deletes without its own confirmation dialog (Android 8–9). */
    val systemConfirms: Boolean

    suspend fun delete(items: List<MediaItem>): DeletionResult
}

/** Warms the image cache for the next cards and cancels requests for cards that are no longer upcoming. */
interface ImagePrefetcher {
    fun updatePrefetch(items: List<MediaItem>, widthPx: Int, heightPx: Int)
}
