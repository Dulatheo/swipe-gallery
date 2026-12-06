package app.swipegallery.data.media

import android.content.ContentResolver
import android.content.ContentUris
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import app.swipegallery.domain.MediaCollection
import app.swipegallery.domain.MediaLibrary
import app.swipegallery.domain.model.Album
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.MediaDetails
import app.swipegallery.domain.model.MediaItem
import app.swipegallery.domain.model.MediaKind
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext

/**
 * MediaStore-backed library. An album is read once into primitive arrays
 * (about 25 bytes per item, ~1.3 MB for 50 000); everything else is loaded lazily.
 */
class MediaStoreLibrary(
    private val resolver: ContentResolver,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : MediaLibrary {
    private val filesUri: Uri = MediaStore.Files.getContentUri("external")

    override suspend fun collection(album: AlbumRef): MediaCollection = withContext(io) {
        val selection = StringBuilder(MEDIA_SELECTION)
        val args = mutableListOf(*MEDIA_ARGS)
        if (album is AlbumRef.Bucket) {
            selection.append(" AND $BUCKET_ID = ?")
            args += album.id
        }
        query(selection.toString(), args.toTypedArray())
    }

    override suspend fun items(ids: Collection<Long>): List<MediaItem> = withContext(io) {
        ids
            .chunked(QUERY_CHUNK)
            .flatMap { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                val found = query("$MEDIA_SELECTION AND ${FileColumns._ID} IN ($placeholders)", MEDIA_ARGS + chunk.map(Long::toString))
                (0 until found.count).map(found::itemAt)
            }.sortedWith(compareByDescending<MediaItem> { it.createdAtMillis ?: 0L }.thenByDescending { it.id })
    }

    override suspend fun sizes(ids: Collection<Long>): Map<Long, Long> = withContext(io) {
        val result = HashMap<Long, Long>(ids.size)
        ids.chunked(QUERY_CHUNK).forEach { chunk ->
            val placeholders = chunk.joinToString(",") { "?" }
            val projection = arrayOf(FileColumns._ID, FileColumns.SIZE)
            val selection = "${FileColumns._ID} IN ($placeholders)"
            resolver.query(filesUri, projection, selection, chunk.map(Long::toString).toTypedArray(), null)?.use { cursor ->
                while (cursor.moveToNext()) result[cursor.getLong(0)] = cursor.getLong(1)
            }
        }
        result
    }

    override fun changes(): Flow<Unit> = callbackFlow {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    trySend(Unit)
                }
            }
        resolver.registerContentObserver(filesUri, true, observer)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.conflate()

    override suspend fun albums(): List<Album> = withContext(io) {
        // One pass over two small columns; GROUP BY is not available through the API on every version.
        val counts = HashMap<String, Int>()
        val names = HashMap<String, String>()
        var total = 0
        resolver.query(filesUri, arrayOf(BUCKET_ID, BUCKET_NAME), MEDIA_SELECTION, MEDIA_ARGS, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                total++
                val id = cursor.getString(0) ?: continue
                counts[id] = (counts[id] ?: 0) + 1
                cursor.getString(1)?.let { names.putIfAbsent(id, it) }
            }
        }
        val buckets =
            counts.mapNotNull { (id, count) -> names[id]?.let { Album(AlbumRef.Bucket(id, it), count) } }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { (it.ref as AlbumRef.Bucket).title })
        listOf(Album(AlbumRef.All, total)) + buckets
    }

    /** Reads matching rows, newest first, into primitive arrays. */
    private fun query(selection: String, args: Array<String>): ArrayMediaCollection {
        val projection = arrayOf(FileColumns._ID, FileColumns.MEDIA_TYPE, DATE_TAKEN, FileColumns.DATE_ADDED, DURATION)
        val sort = "$DATE_TAKEN DESC, ${FileColumns.DATE_ADDED} DESC, ${FileColumns._ID} DESC"
        return resolver.query(filesUri, projection, selection, args, sort)?.use { cursor ->
            val size = cursor.count
            val ids = LongArray(size)
            val videos = BooleanArray(size)
            val dates = LongArray(size)
            val durations = LongArray(size)
            var i = 0
            while (cursor.moveToNext() && i < size) {
                ids[i] = cursor.getLong(0)
                videos[i] = cursor.getInt(1) == FileColumns.MEDIA_TYPE_VIDEO
                val taken = if (cursor.isNull(2)) 0L else cursor.getLong(2)
                dates[i] = if (taken > 0) taken else cursor.getLong(3) * MILLIS_PER_SECOND
                durations[i] = if (cursor.isNull(4)) 0L else cursor.getLong(4)
                i++
            }
            ArrayMediaCollection(ids, videos, dates, durations, i)
        } ?: ArrayMediaCollection(LongArray(0), BooleanArray(0), LongArray(0), LongArray(0), 0)
    }

    override suspend fun details(id: Long): MediaDetails? = withContext(io) {
        val projection = arrayOf(FileColumns.SIZE, FileColumns.MIME_TYPE, FileColumns.DISPLAY_NAME)
        resolver.query(filesUri, projection, "${FileColumns._ID} = ?", arrayOf(id.toString()), null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val name = cursor.getString(2).orEmpty()
            val mime = cursor.getString(1).orEmpty()
            val format = name.substringAfterLast('.', "").ifEmpty { mime.substringAfter('/', "") }
            MediaDetails(format = format.uppercase(Locale.ROOT), fileSize = cursor.getLong(0))
        }
    }

    private companion object {
        // Plain column names: the typed constants are API 29+ on MediaColumns, but the columns exist on API 26.
        const val DATE_TAKEN = "datetaken"
        const val DURATION = "duration"
        const val BUCKET_ID = "bucket_id"
        const val BUCKET_NAME = "bucket_display_name"
        const val MILLIS_PER_SECOND = 1000L

        /** Stays well under SQLite's bound-parameter limit (999 on old devices). */
        const val QUERY_CHUNK = 500
        val MEDIA_SELECTION = "${FileColumns.MEDIA_TYPE} IN (?, ?)"
        val MEDIA_ARGS = arrayOf(FileColumns.MEDIA_TYPE_IMAGE.toString(), FileColumns.MEDIA_TYPE_VIDEO.toString())
    }
}

private class ArrayMediaCollection(
    private val ids: LongArray,
    private val videos: BooleanArray,
    private val dates: LongArray,
    private val durations: LongArray,
    override val count: Int
) : MediaCollection {
    override fun idAt(index: Int): Long = ids[index]

    override fun itemAt(index: Int): MediaItem {
        val video = videos[index]
        val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        return MediaItem(
            id = ids[index],
            kind = if (video) MediaKind.Video else MediaKind.Photo,
            uri = ContentUris.withAppendedId(base, ids[index]).toString(),
            createdAtMillis = dates[index].takeIf { it > 0 },
            durationMillis = durations[index]
        )
    }
}
