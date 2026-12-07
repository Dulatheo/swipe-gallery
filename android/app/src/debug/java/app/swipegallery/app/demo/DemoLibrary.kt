package app.swipegallery.app.demo

import app.swipegallery.domain.DecisionStore
import app.swipegallery.domain.LibraryAccess
import app.swipegallery.domain.LibraryPermissionProvider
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
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Items 0, 1, … newest first; every fifth is a 0:12 video, each is 2.5 MB. Nothing is kept per item,
 * so it scales to 50 000 items and more. Preview URIs use the `demo://` scheme, drawn by [DemoImageFetcher].
 */
class DemoLibrary(
    private val count: Int,
    private val albums: Boolean
) : MediaLibrary {
    private val removed = HashSet<Long>()
    private val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @Synchronized
    fun remove(ids: Collection<Long>) {
        removed += ids
        changes.tryEmit(Unit)
    }

    @Synchronized
    private fun exists(id: Long) = id in 0 until count && id !in removed

    @Synchronized
    private fun removedSnapshot() = removed.toSet()

    override suspend fun collection(album: AlbumRef): MediaCollection {
        val removed = removedSnapshot()
        val indices =
            when (album) {
                AlbumRef.All -> if (removed.isEmpty()) null else (0L until count).filterNot { it in removed }.toLongArray()
                is AlbumRef.Bucket -> tripsIds().filterNot { it in removed }.toLongArray()
            }
        return DemoCollection(indices, count)
    }

    private fun tripsIds() = (1L until minOf(count.toLong(), TRIPS_END) step TRIPS_STEP).toList()

    override suspend fun albums(): List<Album> {
        val all = Album(AlbumRef.All, collection(AlbumRef.All).count)
        if (!albums) return listOf(all)
        val trips = AlbumRef.Bucket(TRIPS_ID, "Trips")
        return listOf(all, Album(trips, collection(trips).count))
    }

    override suspend fun details(id: Long): MediaDetails? =
        if (exists(id)) MediaDetails(if (isVideo(id)) "MP4" else "JPG", ITEM_SIZE) else null

    override suspend fun items(ids: Collection<Long>): List<MediaItem> = ids.filter(::exists).sorted().map(::item)

    override suspend fun sizes(ids: Collection<Long>): Map<Long, Long> = ids.filter(::exists).associateWith { ITEM_SIZE }

    override fun changes(): Flow<Unit> = changes

    companion object {
        const val ITEM_SIZE = 2_500_000L
        private const val TRIPS_ID = "demo-trips"
        private const val TRIPS_END = 19L
        private const val TRIPS_STEP = 3L
        private const val NEWEST_MILLIS = 1_780_000_000_000L
        private const val HOUR_MILLIS = 3_600_000L
        private const val VIDEO_MILLIS = 12_000L

        private fun isVideo(id: Long) = id % 5 == 4L

        fun item(id: Long) = MediaItem(
            id = id,
            kind = if (isVideo(id)) MediaKind.Video else MediaKind.Photo,
            uri = "demo://$id",
            createdAtMillis = NEWEST_MILLIS - id * HOUR_MILLIS,
            durationMillis = if (isVideo(id)) VIDEO_MILLIS else 0
        )
    }
}

/** Either every id below `total`, or the given ones. */
private class DemoCollection(
    private val ids: LongArray?,
    total: Int
) : MediaCollection {
    override val count: Int = ids?.size ?: total

    override fun idAt(index: Int): Long = ids?.get(index) ?: index.toLong()

    override fun itemAt(index: Int): MediaItem = DemoLibrary.item(idAt(index))
}

class DemoPermission(
    private var access: LibraryAccess
) : LibraryPermissionProvider {
    override val requiredPermissions: Array<String> = emptyArray()

    override fun currentAccess(): LibraryAccess = access

    override fun onPermissionResult() {
        access = LibraryAccess.Full
    }
}

/** Deletes from the generated library, like the system would after confirmation. */
class DemoDeleter(
    private val library: DemoLibrary
) : MediaDeleter {
    override val systemConfirms: Boolean = true

    override suspend fun delete(items: List<MediaItem>): DeletionResult {
        val ids = items.map(MediaItem::id)
        library.remove(ids)
        return DeletionResult.Deleted(ids, movedToTrash = true)
    }
}

class DemoPreferences(
    override var hintShown: Boolean
) : Preferences

class DemoDecisionStore(
    initial: List<Decision>
) : DecisionStore {
    private val lock = Any()
    private val decisions = initial.associate { it.assetId to it.state }.toMutableMap()
    private var freed = 0L

    override suspend fun loadAll(): Map<Long, DecisionState> = synchronized(lock) { decisions.toMap() }

    override suspend fun save(decision: Decision) = synchronized(lock) {
        decisions[decision.assetId] = decision.state
    }

    override suspend fun remove(assetIds: Collection<Long>) = synchronized(lock) {
        assetIds.forEach(decisions::remove)
    }

    override suspend fun totalFreedBytes(): Long = synchronized(lock) { freed }

    override suspend fun commitDeletion(assetIds: Collection<Long>, freedBytes: Long) = synchronized(lock) {
        assetIds.forEach(decisions::remove)
        freed += maxOf(0L, freedBytes)
    }
}
