package app.swipegallery.feature.main

import app.swipegallery.domain.model.Album
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.model.DeletionSummary
import app.swipegallery.domain.model.MediaDetails
import app.swipegallery.domain.model.MediaItem
import app.swipegallery.feature.review.ReviewOutcome

/** One card on the main screen. */
data class CardModel(
    val item: MediaItem,
    val index: Int,
    val details: MediaDetails? = null
) {
    val id: Long get() = item.id
}

data class MainUiState(
    val phase: Phase = Phase.Loading,
    val album: AlbumRef = AlbumRef.All,
    /** Albums for the menu; loaded when the menu opens. */
    val albums: List<Album> = emptyList(),
    val menuOpen: Boolean = false,
    val freedBytes: Long = 0,
    val decidedCount: Int = 0,
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    /** Kept items in all albums, for the "All sorted" screen. */
    val keptCount: Int = 0,
    val current: CardModel? = null,
    val next: CardModel? = null,
    val canUndo: Boolean = false,
    /** The card brought back by undo slides in from the side it was swiped to. */
    val returning: ReturningCard? = null,
    /** Videos play with sound once the user turned it on; resets with the session. */
    val soundOn: Boolean = false,
    /** The swipe hint should play on the current card (first launch only). */
    val hintPending: Boolean = false,
    /** Bumped when a swipe could not be saved, so the view rebuilds the card back in place. */
    val cardGeneration: Int = 0,
    val reviewVisible: Boolean = false,
    /** Bumped each time the review sheet opens, so every opening gets a fresh view model. */
    val reviewSession: Int = 0,
    /** Set after a deletion: the "Done!" screen is shown until it is closed. */
    val done: DeletionSummary? = null
) {
    enum class Phase { Loading, Reviewing, Finished, Empty, Failed }

    val progress: Float get() = if (totalCount == 0) 0f else decidedCount.toFloat() / totalCount
}

data class ReturningCard(val id: Long, val from: SwipeDirection)

enum class SwipeDirection(
    val decision: DecisionState
) {
    Left(DecisionState.PendingDelete),
    Right(DecisionState.Keep)
}

sealed interface MainAction {
    data object Appeared : MainAction

    /** `id` is the card that was swiped; a stale id (the queue moved on) is ignored. */
    data class Swiped(
        val id: Long,
        val direction: SwipeDirection
    ) : MainAction

    data object Undo : MainAction

    data class CardSizeChanged(
        val widthPx: Int,
        val heightPx: Int
    ) : MainAction

    /** The round ✓ button: opens the review sheet when something is marked. */
    data object ConfirmTapped : MainAction

    data class ReviewFinished(
        val outcome: ReviewOutcome
    ) : MainAction

    data object DoneClosed : MainAction

    data object AlbumButtonTapped : MainAction

    data object MenuDismissed : MainAction

    data class AlbumSelected(
        val album: AlbumRef
    ) : MainAction

    data object SoundToggled : MainAction

    /** The hint finished, was interrupted by a touch, or was skipped (animations off). */
    data object HintFinished : MainAction
}
