package app.swipegallery.domain.model

enum class MediaKind { Photo, Video }

/** One photo or video. `uri` is the platform location used to load its preview. */
data class MediaItem(
    val id: Long,
    val kind: MediaKind,
    val uri: String,
    val createdAtMillis: Long?,
    val durationMillis: Long
)

/** Metadata that needs an extra query; loaded lazily for the visible card only. */
data class MediaDetails(
    val format: String,
    val fileSize: Long
)

/** Which part of the library is being sorted. */
sealed interface AlbumRef {
    data object All : AlbumRef

    data class Bucket(
        val id: String,
        val title: String
    ) : AlbumRef
}
