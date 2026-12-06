package app.swipegallery.data.media

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import app.swipegallery.domain.MediaCollection
import app.swipegallery.domain.MediaLibrary
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.MediaDetails
import app.swipegallery.domain.model.MediaItem
import app.swipegallery.domain.model.MediaKind
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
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
        val selection = StringBuilder("${FileColumns.MEDIA_TYPE} IN (?, ?)")
        val args = mutableListOf(FileColumns.MEDIA_TYPE_IMAGE.toString(), FileColumns.MEDIA_TYPE_VIDEO.toString())
        if (album is AlbumRef.Bucket) {
            selection.append(" AND $BUCKET_ID = ?")
            args += album.id
        }
        val projection = arrayOf(FileColumns._ID, FileColumns.MEDIA_TYPE, DATE_TAKEN, FileColumns.DATE_ADDED, DURATION)
        val sort = "$DATE_TAKEN DESC, ${FileColumns.DATE_ADDED} DESC, ${FileColumns._ID} DESC"
        resolver.query(filesUri, projection, selection.toString(), args.toTypedArray(), sort)?.use { cursor ->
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
        const val MILLIS_PER_SECOND = 1000L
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
