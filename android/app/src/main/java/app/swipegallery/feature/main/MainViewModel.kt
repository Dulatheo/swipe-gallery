package app.swipegallery.feature.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.swipegallery.domain.ImagePrefetcher
import app.swipegallery.domain.MediaCollection
import app.swipegallery.domain.MediaLibrary
import app.swipegallery.domain.Preferences
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.DecisionState
import app.swipegallery.domain.review.DecisionEngine
import app.swipegallery.domain.review.ReviewQueue
import app.swipegallery.feature.common.catchingFailures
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

/** Main screen: the card queue, decisions, undo, progress, albums and video sound. */
class MainViewModel(
    private val library: MediaLibrary,
    private val prefetcher: ImagePrefetcher,
    private val engine: DecisionEngine,
    private val preferences: Preferences,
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
            MainAction.AlbumButtonTapped -> openMenu()
            MainAction.MenuDismissed -> _state.update { it.copy(menuOpen = false) }
            is MainAction.AlbumSelected -> select(action.album)
            MainAction.SoundToggled -> _state.update { it.copy(soundOn = !it.soundOn) }
            MainAction.HintFinished -> {
                preferences.hintShown = true
                _state.update { it.copy(hintPending = false) }
            }
        }
    }

    // region Loading

    private var loaded = false

    private suspend fun load() {
        if (loaded) return
        catchingFailures { engine.load() }.getOrElse {
            _state.update { it.copy(phase = MainUiState.Phase.Failed) }
            return
        }
        loaded = true
        _state.update { it.copy(hintPending = !preferences.hintShown) }
        reload()
        observeLibrary()
    }

    /**
     * Reads the current album (first load, album switch, after a deletion or any change in the library)
     * and rebuilds the queue. Actions are serialized, so the decided count is current before any card is shown.
     */
    private suspend fun reload() {
        if (!loaded) return
        val loadedCollection =
            catchingFailures { library.collection(_state.value.album) }.getOrElse {
                // A failed refresh keeps the album on screen; a failed first read or album switch says so.
                if (collection == null) _state.update { it.copy(phase = MainUiState.Phase.Failed) }
                return
            }
        val decided = decidedCount(loadedCollection, engine.decisions)
        collection = loadedCollection
        queue = ReviewQueue(loadedCollection.count, loadedCollection::idAt)
        _state.update { it.copy(totalCount = loadedCollection.count, decidedCount = decided) }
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
        _state.update { it.copy(returning = null) }
        catchingFailures { engine.decide(current.id, action.direction.decision, current.index) }.getOrElse {
            _state.update { it.copy(cardGeneration = it.cardGeneration + 1) }
            return
        }
        _state.update { it.copy(decidedCount = it.decidedCount + 1) }
        refresh()
    }

    private suspend fun undo() {
        if (collection == null) return
        val entry = catchingFailures { engine.undo() }.getOrNull() ?: return
        val from = if (entry.state == DecisionState.PendingDelete) SwipeDirection.Left else SwipeDirection.Right
        _state.update { it.copy(returning = ReturningCard(entry.assetId, from)) }
        val index = indexOf(entry.assetId, near = entry.index)
        if (index != null) {
            queue?.rewind(index)
            _state.update { it.copy(decidedCount = maxOf(0, it.decidedCount - 1)) }
            refresh()
        } else {
            // Far away or in another album: rebuild the queue from the top and recount.
            reload()
        }
    }

    /** After a reload items may have shifted a little; look around the old index. */
    private fun indexOf(id: Long, near: Int): Int? {
        val collection = collection ?: return null
        if (near < collection.count && collection.idAt(near) == id) return near
        val lower = maxOf(0, near - UNDO_SEARCH_RADIUS)
        val upper = minOf(collection.count, near + UNDO_SEARCH_RADIUS + 1)
        return (lower until upper).firstOrNull { collection.idAt(it) == id }
    }

    // endregion

    // region Albums

    private suspend fun openMenu() {
        _state.update { it.copy(menuOpen = true) }
        val albums = catchingFailures { library.albums() }.getOrNull() ?: return
        _state.update { it.copy(albums = albums) }
    }

    private suspend fun select(album: AlbumRef) {
        _state.update { it.copy(menuOpen = false) }
        // The same album again only retries a read that failed.
        if (album == _state.value.album && collection != null) return
        // Nothing from the old album may be swiped while the new one loads.
        collection = null
        queue = null
        _state.update { it.copy(album = album, current = null, next = null, phase = MainUiState.Phase.Loading) }
        reload()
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
                keptCount = engine.keptCount,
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
                val details = catchingFailures { library.details(id) }.getOrNull()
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
