package app.swipegallery.feature.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.swipegallery.domain.MediaDeleter
import app.swipegallery.domain.MediaLibrary
import app.swipegallery.domain.model.DeletionResult
import app.swipegallery.domain.model.DeletionSummary
import app.swipegallery.domain.model.MediaItem
import app.swipegallery.domain.model.MediaKind
import app.swipegallery.domain.review.DecisionEngine
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Review sheet: lists the marked items, keeps or deletes all or a selection. */
class ReviewViewModel(
    private val library: MediaLibrary,
    private val deleter: MediaDeleter,
    private val engine: DecisionEngine
) : ViewModel() {
    private val _state = MutableStateFlow(ReviewUiState(systemConfirms = deleter.systemConfirms))
    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    /** Actions run one at a time, in order. */
    private val actions = Mutex()

    fun onAction(action: ReviewAction) {
        viewModelScope.launch { actions.withLock { handle(action) } }
    }

    private suspend fun handle(action: ReviewAction) {
        // Finished: the sheet is going away, nothing else may change.
        if (_state.value.outcome != null) return
        when (action) {
            ReviewAction.Appeared -> load()
            ReviewAction.ToggleSelecting -> _state.update { it.copy(selecting = !it.selecting, selected = emptySet()) }
            is ReviewAction.Toggle -> toggle(action.id)
            ReviewAction.DeleteTapped -> delete()
            ReviewAction.KeepTapped -> keepTapped()
            ReviewAction.ConfirmKeepAll -> {
                _state.update { it.copy(showKeepAlert = false) }
                keep(_state.value.items.map(MediaItem::id))
            }
            ReviewAction.CancelKeepAll -> _state.update { it.copy(showKeepAlert = false) }
            ReviewAction.DismissError -> {
                _state.update { it.copy(showError = false) }
                // Nothing could be read: there is nothing to show.
                if (_state.value.items.isEmpty()) finish(ReviewOutcome.Closed)
            }
            // While the system deletion dialog is up the sheet stays: its result must be recorded and shown.
            ReviewAction.Close -> if (_state.value.phase != ReviewUiState.Phase.Working) finish(ReviewOutcome.Closed)
        }
    }

    // region Loading

    private suspend fun load() {
        if (_state.value.phase != ReviewUiState.Phase.Loading) return
        safely { engine.load() }
        val ids = engine.pendingIds
        val items = safely { library.items(ids) }
        if (items == null) {
            // A failed read must not look like "everything is gone": keep the marks.
            _state.update { it.copy(phase = ReviewUiState.Phase.Ready, showError = true) }
            return
        }
        // Marked items deleted outside the app: forget them so the counter stays honest.
        val existing = items.mapTo(HashSet(), MediaItem::id)
        val missing = ids.filterNot { it in existing }
        if (missing.isNotEmpty()) safely { engine.returnToReview(missing) }
        _state.update { it.copy(items = items, phase = ReviewUiState.Phase.Ready) }
        if (items.isEmpty()) return finish(ReviewOutcome.Closed)
        refreshTotal()
    }

    // endregion

    // region Selection and keep

    private fun toggle(id: Long) {
        _state.update {
            if (!it.selecting) it else it.copy(selected = if (id in it.selected) it.selected - id else it.selected + id)
        }
    }

    private suspend fun keepTapped() {
        val state = _state.value
        if (!state.actionsEnabled) return
        if (state.selecting) keep(state.selected.toList()) else _state.update { it.copy(showKeepAlert = true) }
    }

    /** Kept items go back to sorting (no decision). */
    private suspend fun keep(ids: List<Long>) {
        if (safely { engine.returnToReview(ids) } == null) {
            _state.update { it.copy(showError = true) }
            return
        }
        val removed = ids.toHashSet()
        _state.update { state -> state.copy(items = state.items.filterNot { it.id in removed }, selected = state.selected - removed) }
        if (_state.value.items.isEmpty()) return finish(ReviewOutcome.Closed)
        refreshTotal()
    }

    // endregion

    // region Delete

    private suspend fun delete() {
        val state = _state.value
        if (!state.actionsEnabled) return
        val targets = if (state.selecting) state.items.filter { it.id in state.selected } else state.items
        _state.update { it.copy(phase = ReviewUiState.Phase.Working) }
        // Sizes are read before deleting: afterwards the files are gone.
        val sizes = safely { library.sizes(targets.map(MediaItem::id)) }.orEmpty()
        when (val result = deleter.delete(targets)) {
            DeletionResult.Cancelled -> Unit
            DeletionResult.Failed -> _state.update { it.copy(showError = true) }
            is DeletionResult.Deleted -> confirm(result, targets, sizes)
        }
        _state.update { if (it.phase == ReviewUiState.Phase.Working) it.copy(phase = ReviewUiState.Phase.Ready) else it }
    }

    private suspend fun confirm(result: DeletionResult.Deleted, targets: List<MediaItem>, sizes: Map<Long, Long>) {
        val deletedIds = result.ids.toHashSet()
        val deleted = targets.filter { it.id in deletedIds }
        val freed = deleted.sumOf { sizes[it.id] ?: 0L }
        if (safely { engine.confirmDeleted(deletedIds, freed) } == null) {
            _state.update { it.copy(showError = true) }
            return
        }
        if (deleted.isEmpty()) return finish(ReviewOutcome.Closed)
        val photos = deleted.count { it.kind == MediaKind.Photo }
        val summary = DeletionSummary(freed, photos, deleted.size - photos, engine.totalFreedBytes, result.movedToTrash)
        finish(ReviewOutcome.Deleted(summary))
    }

    // endregion

    private suspend fun refreshTotal() {
        val ids = _state.value.items.map(MediaItem::id)
        val total = safely { library.sizes(ids) }?.values?.sum()
        _state.update { it.copy(totalBytes = total) }
    }

    private fun finish(outcome: ReviewOutcome) {
        _state.update { if (it.outcome == null) it.copy(outcome = outcome) else it }
    }

    /** Runs a store or library call; `null` when it failed. */
    private suspend fun <T> safely(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (
        @Suppress("TooGenericExceptionCaught") e: Exception
    ) {
        null
    }
}
