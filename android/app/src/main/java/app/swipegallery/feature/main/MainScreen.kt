package app.swipegallery.feature.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swipegallery.R
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.components.SgBadgeCircle
import app.swipegallery.designsystem.components.SgScreen
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgMotion
import app.swipegallery.designsystem.generated.SgShadow
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.toTextStyle
import app.swipegallery.domain.format.Formatters
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.domain.model.MediaKind
import app.swipegallery.feature.common.sizeText
import app.swipegallery.feature.done.DoneScreen
import app.swipegallery.feature.main.components.CardFrame
import app.swipegallery.feature.main.components.MainBottomBar
import app.swipegallery.feature.main.components.MainProgress
import app.swipegallery.feature.main.components.MainTopBar
import app.swipegallery.feature.main.components.MediaCard
import app.swipegallery.feature.main.components.SwipeableCard
import app.swipegallery.feature.review.ReviewRoute

@Composable
fun MainRoute(viewModel: MainViewModel, reviewFactory: ViewModelProvider.Factory) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onAction(MainAction.Appeared) }
    val overlay = state.reviewVisible || state.done != null
    Box(Modifier.fillMaxSize()) {
        // Hidden from screen readers while an overlay covers it.
        Box(if (overlay) Modifier.clearAndSetSemantics {} else Modifier) { MainScreen(state, viewModel::onAction) }
        AnimatedVisibility(state.reviewVisible, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            ReviewRoute(state.reviewSession, reviewFactory) { viewModel.onAction(MainAction.ReviewFinished(it)) }
        }
        state.done?.let { summary -> DoneScreen(summary) { viewModel.onAction(MainAction.DoneClosed) } }
    }
}

/** Main swipe screen. Stateless apart from the in-flight swipe command and drag progress. */
@Composable
fun MainScreen(state: MainUiState, onAction: (MainAction) -> Unit) {
    var command by remember { mutableStateOf<SwipeDirection?>(null) }
    val albumTitle = albumTitle(state.album)
    SgScreen {
        Column(Modifier.padding(top = SgSpacing.Gap), verticalArrangement = Arrangement.spacedBy(SgSpacing.Gap)) {
            MainTopBar(albumTitle, state.freedBytes)
            MainProgress(state.decidedCount, state.totalCount, state.progress)
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = SgSpacing.Xsmall, end = SgShadow.Large.x, bottom = SgShadow.Large.y)
                .onSizeChanged { onAction(MainAction.CardSizeChanged(it.width, it.height)) }
        ) {
            when (state.phase) {
                MainUiState.Phase.Loading -> Unit
                MainUiState.Phase.Reviewing -> CardStack(state, command, { command = it }, onAction)
                else -> MainEndState(state.phase, albumTitle)
            }
        }
        MainBottomBar(
            pendingCount = state.pendingCount,
            enabled = state.current != null,
            onDelete = { command = SwipeDirection.Left },
            onKeep = { command = SwipeDirection.Right },
            onConfirm = { onAction(MainAction.ConfirmTapped) }
        )
    }
}

@Composable
private fun CardStack(state: MainUiState, command: SwipeDirection?, setCommand: (SwipeDirection?) -> Unit, onAction: (MainAction) -> Unit) {
    var dragProgress by remember { mutableFloatStateOf(0f) }
    state.next?.let { next ->
        key(next.id) {
            CardFrame(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = SgMotion.NextCardScaleIdle + (SgMotion.NextCardScaleSwiping - SgMotion.NextCardScaleIdle) * dragProgress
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
        val deleteLabel = stringResource(R.string.a11y_delete_action)
        val keepLabel = stringResource(R.string.a11y_keep_action)
        SwipeableCard(
            command = command,
            onCommandConsumed = { setCommand(null) },
            onProgress = { dragProgress = it },
            onSwiped = { direction ->
                dragProgress = 0f
                onAction(MainAction.Swiped(current.id, direction))
            },
            onTap = { onAction(MainAction.Undo) },
            modifier =
            Modifier.fillMaxSize().clearAndSetSemantics {
                contentDescription = label
                stateDescription = value
                role = Role.Button
                onClick {
                    onAction(MainAction.Undo)
                    true
                }
                customActions =
                    listOf(
                        CustomAccessibilityAction(deleteLabel) {
                            setCommand(SwipeDirection.Left)
                            true
                        },
                        CustomAccessibilityAction(keepLabel) {
                            setCommand(SwipeDirection.Right)
                            true
                        }
                    )
            }
        ) { MediaCard(current) }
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

/** Temporary end-of-queue and empty states; the final screens come in stage 4. */
@Composable
private fun MainEndState(phase: MainUiState.Phase, albumTitle: String) {
    val finished = phase == MainUiState.Phase.Finished
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SgSpacing.Gap, Alignment.CenterVertically)
    ) {
        SgBadgeCircle(if (finished) SgIcon.Check else SgIcon.Photos, SgAccent.Lime)
        Text(
            stringResource(if (finished) R.string.all_done_title else R.string.empty_album_title),
            style = SgTextStyle.SheetTitle.toTextStyle(),
            color = SgTheme.colors.text,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(if (finished) R.string.all_done_body else R.string.empty_album_body, albumTitle),
            style = SgTextStyle.Body.toTextStyle(),
            color = SgTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}
