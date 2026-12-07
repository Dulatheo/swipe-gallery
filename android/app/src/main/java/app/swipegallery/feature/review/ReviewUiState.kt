package app.swipegallery.feature.review

import app.swipegallery.domain.model.DeletionSummary
import app.swipegallery.domain.model.MediaItem
import app.swipegallery.domain.model.MediaKind

data class ReviewUiState(
    val phase: Phase = Phase.Loading,
    /** Marked items that still exist, newest first. */
    val items: List<MediaItem> = emptyList(),
    val selecting: Boolean = false,
    val selected: Set<Long> = emptySet(),
    /** Total size of all marked items; `null` while it is being read. */
    val totalBytes: Long? = null,
    val showKeepAlert: Boolean = false,
    val showError: Boolean = false,
    /** The phone asks again before deleting; false on Android 8–9, where deletion is immediate. */
    val systemConfirms: Boolean = true,
    /** Set once; the screen reports it to the main screen and goes away. */
    val outcome: ReviewOutcome? = null
) {
    enum class Phase { Loading, Ready, Working }

    val photoCount: Int get() = items.count { it.kind == MediaKind.Photo }
    val videoCount: Int get() = items.size - photoCount

    /** Delete / Keep act on the selection in select mode, otherwise on everything. */
    val actionsEnabled: Boolean get() = phase == Phase.Ready && (!selecting || selected.isNotEmpty())
}

/** How the sheet ended. */
sealed interface ReviewOutcome {
    data object Closed : ReviewOutcome

    data class Deleted(
        val summary: DeletionSummary
    ) : ReviewOutcome
}

sealed interface ReviewAction {
    data object Appeared : ReviewAction

    data object ToggleSelecting : ReviewAction

    data class Toggle(
        val id: Long
    ) : ReviewAction

    data object DeleteTapped : ReviewAction

    data object KeepTapped : ReviewAction

    data object ConfirmKeepAll : ReviewAction

    data object CancelKeepAll : ReviewAction

    data object DismissError : ReviewAction

    data object Close : ReviewAction
}
