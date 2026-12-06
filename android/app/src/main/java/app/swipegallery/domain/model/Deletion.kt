package app.swipegallery.domain.model

/** What the system did with a deletion request. */
sealed interface DeletionResult {
    /** These ids are gone; `movedToTrash` when the system keeps them in its trash for a while. */
    data class Deleted(
        val ids: List<Long>,
        val movedToTrash: Boolean
    ) : DeletionResult

    /** The user declined the system confirmation; nothing changed. */
    data object Cancelled : DeletionResult

    data object Failed : DeletionResult
}

/** Numbers for the "Done!" screen. */
data class DeletionSummary(
    val freedBytes: Long,
    val photos: Int,
    val videos: Int,
    val totalFreedBytes: Long,
    val movedToTrash: Boolean
) {
    val deletedCount: Int get() = photos + videos
}
