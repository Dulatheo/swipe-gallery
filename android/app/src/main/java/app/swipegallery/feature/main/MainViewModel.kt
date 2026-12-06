package app.swipegallery.feature.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.swipegallery.domain.ImagePrefetcher
import app.swipegallery.domain.MediaCollection
import app.swipegallery.domain.MediaLibrary
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.review.DecisionEngine
import app.swipegallery.domain.review.ReviewQueue
import app.swipegallery.feature.review.ReviewOutcome
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Main screen: the card queue, decisions, undo and progress. */
class MainViewModel(
    private val library: MediaLibrary,
    private val prefetcher: ImagePrefetcher,
    private val engine: DecisionEngine,
    album: AlbumRef = AlbumRef.All,
    private val background: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val _state = MutableStateFlow(MainUiState(album = album))
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    /** Actions run one at a time, in order, so a swipe and an undo can never interleave. */
    private val actions = Mutex()
    private var collection: MediaCollection? = null
    private var queue: ReviewQueue? = null
    private var cardSize = 0 to 0
    private var detailsJob: Job? = null

    fun onAction(action: MainAction) {
        viewModelScope.launch { actions.withLock { handle(action) } }
    }

    private suspend fun handle(action: MainAction) {
        when (action) {
            MainAction.Appeared -> load()
            is MainAction.Swiped -> decide(action)
            MainAction.Undo -> undo()
            is MainAction.CardSizeChanged -> {
                cardSize = action.widthPx to action.heightPx
                updatePrefetch()
            }
            MainAction.ConfirmTapped ->
                _state.update {
                    if (it.pendingCount > 0 && !it.reviewVisible) {
                        it.copy(
                            reviewVisible = true,
                            reviewSession = it.reviewSession + 1
                        )
                    } else {
                        it
                    }
                }
            is MainAction.ReviewFinished -> {
                val done = (action.outcome as? ReviewOutcome.Deleted)?.summary
                _state.update { it.copy(reviewVisible = false, done = done ?: it.done) }
                reload()
            }
            MainAction.DoneClosed -> _state.update { it.copy(done = null) }
        }
    }

    // region Loading

    private suspend fun load() {
        if (collection != null) return
        val loaded = runCatching {
            engine.load()
            library.collection(_state.value.album)
        }.getOrElse {
            _state.update { it.copy(phase = MainUiState.Phase.Failed) }
            return
        }
        collection = loaded
        queue = ReviewQueue(loaded.count, loaded::idAt)
        // Counted before any card is shown, so no swipe can happen against a stale snapshot.
        val decided = decidedCount(loaded, engine.decisions)
        _state.update { it.copy(totalCount = loaded.count, decidedCount = decided) }
        refresh()
        observeLibrary()
    }

    /** Re-reads the album (after a deletion or any change in the library) and rebuilds the queue. */
    private suspend fun reload() {
        if (collection == null) return
        val loaded = runCatching { library.collection(_state.value.album) }.getOrNull() ?: return
        val decided = decidedCount(loaded, engine.decisions)
        collection = loaded
        queue = ReviewQueue(loaded.count, loaded::idAt)
        _state.update { it.copy(totalCount = loaded.count, decidedCount = decided) }
        refresh()
    }

    private fun observeLibrary() {
        viewModelScope.launch {
            library.changes().collect { actions.withLock { reload() } }
        }
    }

    /** One pass over identifiers only, off the main thread; done once per album. */
    private suspend fun decidedCount(collection: MediaCollection, decisions: Map<Long, DecisionState>): Int {
        if (decisions.isEmpty()) return 0
        val snapshot = HashSet(decisions.keys)
        return withContext(background) { (0 until collection.count).count { collection.idAt(it) in snapshot } }
    }

    // endregion

    // region Decisions

    private suspend fun decide(action: MainAction.Swiped) {
        val current = _state.value.current?.takeIf { it.id == action.id } ?: return
        runCatching { engine.decide(current.id, action.direction.decision, current.index) }.getOrElse {
            _state.update { it.copy(cardGeneration = it.cardGeneration + 1) }
            return
        }
        _state.update { it.copy(decidedCount = it.decidedCount + 1) }
        refresh()
    }

    private suspend fun undo() {
        val entry = runCatching { engine.undo() }.getOrNull() ?: return
        queue?.rewind(indexOf(entry.assetId, near = entry.index))
        _state.update { it.copy(decidedCount = maxOf(0, it.decidedCount - 1)) }
        refresh()
    }

    /** After a reload items may have shifted a little; look around the old index, else start over from the top. */
    private fun indexOf(id: Long, near: Int): Int {
        val collection = collection ?: return 0
        if (near < collection.count && collection.idAt(near) == id) return near
        val lower = maxOf(0, near - UNDO_SEARCH_RADIUS)
        val upper = minOf(collection.count, near + UNDO_SEARCH_RADIUS + 1)
        return (lower until upper).firstOrNull { collection.idAt(it) == id } ?: 0
    }

    // endregion

    // region State

    private fun refresh() {
        val collection = collection ?: return
        val queue = queue ?: return
        val currentIndex = queue.current(engine::isDecided)
        val upcoming = currentIndex?.let { queue.upcoming(it, PREFETCH_COUNT, engine::isDecided) }.orEmpty()
        val previousId = _state.value.current?.id
        val current = currentIndex?.let { CardModel(collection.itemAt(it), it) }
        _state.update {
            it.copy(
                current = if (current?.id == previousId) it.current else current,
                next = upcoming.firstOrNull()?.let { index -> CardModel(collection.itemAt(index), index) },
                pendingCount = engine.pendingCount,
                freedBytes = engine.totalFreedBytes,
                canUndo = engine.canUndo,
                phase = when {
                    collection.count == 0 -> MainUiState.Phase.Empty
                    current == null -> MainUiState.Phase.Finished
                    else -> MainUiState.Phase.Reviewing
                }
            )
        }
        prefetch(upcoming)
        if (current?.id != previousId) loadDetails()
    }

    private fun updatePrefetch() {
        val queue = queue ?: return
        val current = _state.value.current ?: return
        prefetch(queue.upcoming(current.index, PREFETCH_COUNT, engine::isDecided))
    }

    private fun prefetch(indices: List<Int>) {
        val collection = collection ?: return
        prefetcher.updatePrefetch(indices.map(collection::itemAt), cardSize.first, cardSize.second)
    }

    private fun loadDetails() {
        detailsJob?.cancel()
        val id = _state.value.current?.id ?: return
        detailsJob =
            viewModelScope.launch {
                val details = runCatching { library.details(id) }.getOrNull()
                _state.update { state ->
                    if (state.current?.id == id) state.copy(current = state.current.copy(details = details)) else state
                }
            }
    }

    // endregion

    private companion object {
        const val PREFETCH_COUNT = 3
        const val UNDO_SEARCH_RADIUS = 64
    }
}
