package app.swipegallery.feature.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.ExoPlayer
import app.swipegallery.R
import app.swipegallery.designsystem.components.SgScreen
import app.swipegallery.designsystem.generated.SgMotion
import app.swipegallery.designsystem.generated.SgShadow
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.rememberReduceMotion
import app.swipegallery.domain.format.Formatters
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.MediaKind
import app.swipegallery.feature.common.sizeText
import app.swipegallery.feature.done.DoneScreen
import app.swipegallery.feature.main.components.AlbumMenu
import app.swipegallery.feature.main.components.AllDoneContent
import app.swipegallery.feature.main.components.CardControls
import app.swipegallery.feature.main.components.CardFrame
import app.swipegallery.feature.main.components.EmptyAlbumContent
import app.swipegallery.feature.main.components.HintFinger
import app.swipegallery.feature.main.components.HintFrame
import app.swipegallery.feature.main.components.MainBottomBar
import app.swipegallery.feature.main.components.MainProgress
import app.swipegallery.feature.main.components.MainTopBar
import app.swipegallery.feature.main.components.MediaCard
import app.swipegallery.feature.main.components.SwipeableCard
import app.swipegallery.feature.main.components.rememberCardPlayer
import app.swipegallery.feature.review.ReviewRoute

@Composable
fun MainRoute(viewModel: MainViewModel, reviewFactory: ViewModelProvider.Factory) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onAction(MainAction.Appeared) }
    val player = rememberCardPlayer()
    var albumBounds by remember { mutableStateOf(Rect.Zero) }
    val covered = state.menuOpen || state.reviewVisible || state.done != null
    Box(Modifier.fillMaxSize()) {
        // Hidden from screen readers while an overlay covers it.
        Box(if (covered) Modifier.clearAndSetSemantics {} else Modifier) {
            MainScreen(state, viewModel::onAction, player) { albumBounds = it }
        }
        if (state.menuOpen) {
            AlbumMenu(
                albums = state.albums,
                selected = state.album,
                buttonBounds = albumBounds,
                title = { albumTitle(it) },
                onSelect = { viewModel.onAction(MainAction.AlbumSelected(it)) },
                onClose = { viewModel.onAction(MainAction.MenuDismissed) }
            )
        }
        AnimatedVisibility(state.reviewVisible, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            ReviewRoute(state.reviewSession, reviewFactory) { viewModel.onAction(MainAction.ReviewFinished(it)) }
        }
        state.done?.let { summary -> DoneScreen(summary) { viewModel.onAction(MainAction.DoneClosed) } }
    }
}

/** Main swipe screen. Stateless apart from the in-flight swipe command, drag progress and the hint animation. */
@Composable
fun MainScreen(state: MainUiState, onAction: (MainAction) -> Unit, player: ExoPlayer, onAlbumBounds: (Rect) -> Unit) {
    val covered = state.menuOpen || state.reviewVisible || state.done != null
    val playback =
        rememberHint(state.hintPending && state.phase == MainUiState.Phase.Reviewing && state.current != null && !covered) {
            onAction(MainAction.HintFinished)
        }
    val hint = playback.frame
    Box(Modifier.stopsHint(playback)) { MainContent(state, onAction, player, onAlbumBounds, hint) }
}

@Composable
private fun MainContent(
    state: MainUiState,
    onAction: (MainAction) -> Unit,
    player: ExoPlayer,
    onAlbumBounds: (Rect) -> Unit,
    hint: HintFrame?
) {
    var command by remember { mutableStateOf<SwipeDirection?>(null) }
    val albumTitle = albumTitle(state.album)
    val covered = state.menuOpen || state.reviewVisible || state.done != null
    SgScreen {
        Column(Modifier.padding(top = SgSpacing.Gap), verticalArrangement = Arrangement.spacedBy(SgSpacing.Gap)) {
            MainTopBar(albumTitle, state.freedBytes, { onAction(MainAction.AlbumButtonTapped) }, onAlbumBounds)
            MainProgress(state.decidedCount, state.totalCount, state.progress)
        }
        when (state.phase) {
            MainUiState.Phase.Finished ->
                AllDoneContent(
                    albumTitle = albumTitle,
                    totalFreedBytes = state.freedBytes,
                    keptCount = state.keptCount,
                    pendingCount = state.pendingCount,
                    onReview = { onAction(MainAction.ConfirmTapped) },
                    onOtherAlbum = { onAction(MainAction.AlbumButtonTapped) }
                )
            MainUiState.Phase.Empty, MainUiState.Phase.Failed ->
                EmptyAlbumContent(albumTitle) { onAction(MainAction.AlbumButtonTapped) }
            MainUiState.Phase.Loading, MainUiState.Phase.Reviewing -> {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = SgSpacing.Xsmall, end = SgShadow.Large.x, bottom = SgShadow.Large.y)
                        .onSizeChanged { onAction(MainAction.CardSizeChanged(it.width, it.height)) }
                ) {
                    if (state.phase == MainUiState.Phase.Reviewing) {
                        val controls = CardControls(player, !covered, state.soundOn) { onAction(MainAction.SoundToggled) }
                        CardStack(state, command, { command = it }, onAction, controls, hint)
                    }
                    if (hint != null) HintFinger(hint, Modifier.align(BiasAlignment(0f, HINT_FINGER_BIAS)))
                }
                MainBottomBar(
                    pendingCount = state.pendingCount,
                    enabled = state.current != null,
                    onDelete = { command = SwipeDirection.Left },
                    onKeep = { command = SwipeDirection.Right },
                    onConfirm = { onAction(MainAction.ConfirmTapped) },
                    hint = hint
                )
            }
        }
    }
}

/** The first-launch hint: the current [frame] (null while not playing) and [stop] for the first touch. */
private class HintPlayback {
    var running by mutableStateOf(false)
    var frame by mutableStateOf<HintFrame?>(null)
    var onFinished: () -> Unit = {}

    fun stop() {
        if (!running) return
        running = false
        frame = null
        onFinished()
    }
}

/** Plays the hint (two loops) once [ready]; skipped when animations are off. */
@Composable
private fun rememberHint(ready: Boolean, onFinished: () -> Unit): HintPlayback {
    val reduceMotion = rememberReduceMotion()
    val hint = remember { HintPlayback() }
    hint.onFinished = onFinished
    LaunchedEffect(ready) {
        if (!ready || hint.running) return@LaunchedEffect
        if (reduceMotion) onFinished() else hint.running = true
    }
    LaunchedEffect(hint.running) {
        if (!hint.running) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (hint.running) {
            val elapsed = (withFrameNanos { it } - start) / NANOS_PER_SECOND
            if (elapsed >= HintFrame.totalSeconds) break
            hint.frame = HintFrame.at(elapsed)
        }
        hint.stop()
    }
    return hint
}

/** The first touch anywhere ends the hint; the touch itself still reaches the screen. */
private fun Modifier.stopsHint(hint: HintPlayback): Modifier = pointerInput(hint) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        hint.stop()
    }
}

@Composable
private fun CardStack(
    state: MainUiState,
    command: SwipeDirection?,
    setCommand: (SwipeDirection?) -> Unit,
    onAction: (MainAction) -> Unit,
    controls: CardControls,
    hint: HintFrame?
) {
    var dragProgress by remember { mutableFloatStateOf(0f) }
    state.next?.let { next ->
        key(next.id) {
            CardFrame(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val idle = SgMotion.NextCardScaleIdle
                        val scale = hint?.behindScale ?: (idle + (SgMotion.NextCardScaleSwiping - idle) * dragProgress)
                        scaleX = scale
                        scaleY = scale
                    }.clearAndSetSemantics {}
            ) { MediaCard(next) }
        }
    }
    val current = state.current ?: return
    key(current.id, state.cardGeneration) {
        val label = cardLabel(current)
        val value = cardValue(current)
        val actions = cardActions(current, state.soundOn, setCommand, onAction)
        SwipeableCard(
            command = command,
            onCommandConsumed = { setCommand(null) },
            onProgress = { dragProgress = it },
            onSwiped = { direction ->
                dragProgress = 0f
                onAction(MainAction.Swiped(current.id, direction))
            },
            onTap = { onAction(MainAction.Undo) },
            hint = hint,
            modifier =
            Modifier.fillMaxSize().testTag("card").clearAndSetSemantics {
                contentDescription = label
                stateDescription = value
                role = Role.Button
                onClick {
                    onAction(MainAction.Undo)
                    true
                }
                customActions = actions
            }
        ) { MediaCard(current, controls = controls) }
    }
}

/** Delete and keep, plus mute / unmute on videos. */
@Composable
private fun cardActions(
    card: CardModel,
    soundOn: Boolean,
    setCommand: (SwipeDirection?) -> Unit,
    onAction: (MainAction) -> Unit
): List<CustomAccessibilityAction> {
    val deleteLabel = stringResource(R.string.a11y_delete_action)
    val keepLabel = stringResource(R.string.a11y_keep_action)
    val soundLabel = stringResource(if (soundOn) R.string.a11y_mute else R.string.a11y_unmute)
    return buildList {
        add(
            CustomAccessibilityAction(deleteLabel) {
                setCommand(SwipeDirection.Left)
                true
            }
        )
        add(
            CustomAccessibilityAction(keepLabel) {
                setCommand(SwipeDirection.Right)
                true
            }
        )
        if (card.item.kind == MediaKind.Video) {
            add(
                CustomAccessibilityAction(soundLabel) {
                    onAction(MainAction.SoundToggled)
                    true
                }
            )
        }
    }
}

/** What the info panel shows that the label does not: the date for videos, format and size. */
@Composable
private fun cardValue(card: CardModel): String {
    val size = card.details?.let { sizeText(it.fileSize) }
    return buildList {
        if (card.item.kind == MediaKind.Video) card.item.createdAtMillis?.let { add(Formatters.dateTime(it)) }
        card.details?.let { details ->
            if (details.format.isNotEmpty()) add(details.format)
            size?.let(::add)
        }
    }.joinToString(", ")
}

@Composable
private fun cardLabel(card: CardModel): String = when (card.item.kind) {
    MediaKind.Video -> stringResource(R.string.a11y_video_undo, Formatters.spokenDuration(card.item.durationMillis))
    MediaKind.Photo -> stringResource(R.string.a11y_photo_undo, card.item.createdAtMillis?.let(Formatters::dateTime).orEmpty())
}

@Composable
private fun albumTitle(album: AlbumRef): String = when (album) {
    AlbumRef.All -> stringResource(R.string.album_all)
    is AlbumRef.Bucket -> album.title
}

/** The finger sits a little above the card's middle, as in the design (44 % from the top). */
private const val HINT_FINGER_BIAS = -0.12f
private const val NANOS_PER_SECOND = 1_000_000_000f
