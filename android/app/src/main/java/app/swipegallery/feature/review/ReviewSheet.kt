package app.swipegallery.feature.review

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.swipegallery.R
import app.swipegallery.designsystem.SgFontScaleCap
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.components.SgButton
import app.swipegallery.designsystem.components.SgButtonKind
import app.swipegallery.designsystem.components.SgIconButton
import app.swipegallery.designsystem.consumeTaps
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgMotion
import app.swipegallery.designsystem.generated.SgRadius
import app.swipegallery.designsystem.generated.SgShadow
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.rememberReduceMotion
import app.swipegallery.designsystem.sgSurface
import app.swipegallery.designsystem.toTextStyle
import app.swipegallery.domain.format.Formatters
import app.swipegallery.feature.common.photosText
import app.swipegallery.feature.common.rememberScopedViewModelStoreOwner
import app.swipegallery.feature.common.sizeText
import app.swipegallery.feature.common.videosText
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Owns a fresh review view model for as long as the sheet is shown and reports how it ended. */
@Composable
fun ReviewRoute(session: Int, factory: ViewModelProvider.Factory, onFinish: (ReviewOutcome) -> Unit) {
    val owner = rememberScopedViewModelStoreOwner("review-$session")
    val viewModel: ReviewViewModel = viewModel(viewModelStoreOwner = owner, factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onAction(ReviewAction.Appeared) }
    LaunchedEffect(state.outcome) { state.outcome?.let(onFinish) }
    ReviewSheet(state, viewModel::onAction)
}

/** "To delete" sheet: grid of marked items, select mode, keep / delete and the keep-all alert. */
@Composable
fun ReviewSheet(state: ReviewUiState, onAction: (ReviewAction) -> Unit) {
    val reduceMotion = rememberReduceMotion()
    val sheetLabel = stringResource(R.string.a11y_sheet_label)
    BackHandler { onAction(if (state.showKeepAlert) ReviewAction.CancelKeepAll else ReviewAction.Close) }

    Box(Modifier.fillMaxSize()) {
        ReviewBackdrop()
        DismissablePanel(
            onDismiss = { onAction(ReviewAction.Close) },
            dismissable = state.phase != ReviewUiState.Phase.Working,
            reduceMotion = reduceMotion
        ) { dragHandle ->
            Column(
                Modifier
                    .fillMaxSize()
                    // The keep-all alert is modal for TalkBack too: the panel below drops out of the tree.
                    // Pane title only without the alert: a cleared node cannot carry it (merge crash).
                    .then(
                        if (state.showKeepAlert) Modifier.clearAndSetSemantics {} else Modifier.semantics { paneTitle = sheetLabel }
                    )
                    .padding(top = SgSpacing.Medium, start = SgSpacing.ScreenSide, end = SgSpacing.ScreenSide)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = SgSpacing.ScreenBottom),
                verticalArrangement = Arrangement.spacedBy(SgSpacing.SheetGap)
            ) {
                Column(dragHandle, verticalArrangement = Arrangement.spacedBy(SgSpacing.Small)) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(SgSize.GrabberWidth, SgSize.GrabberHeight)
                            .background(SgTheme.colors.sheetGrabber, CircleShape)
                    )
                    ReviewHeader(state, onAction)
                }
                ReviewGrid(state, { onAction(ReviewAction.Toggle(it)) }, Modifier.weight(1f))
                ReviewFooter(state, onAction)
            }
        }
        AnimatedVisibility(state.showKeepAlert, enter = fadeIn(), exit = fadeOut()) {
            KeepAllAlert(
                count = state.items.size,
                onConfirm = { onAction(ReviewAction.ConfirmKeepAll) },
                onCancel = { onAction(ReviewAction.CancelKeepAll) }
            )
        }
    }

    if (state.showError) {
        AlertDialog(
            onDismissRequest = { onAction(ReviewAction.DismissError) },
            text = { Text(stringResource(R.string.review_delete_failed), style = SgTextStyle.AlertBody.toTextStyle()) },
            confirmButton = {
                TextButton({ onAction(ReviewAction.DismissError) }) { Text(stringResource(R.string.keep_alert_cancel)) }
            },
            containerColor = SgTheme.colors.surface,
            textContentColor = SgTheme.colors.text
        )
    }
}

/** The sheet panel; pulling its header down closes it. */
@Composable
private fun DismissablePanel(
    onDismiss: () -> Unit,
    dismissable: Boolean,
    reduceMotion: Boolean,
    content: @Composable (dragHandle: Modifier) -> Unit
) {
    val density = LocalDensity.current
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val threshold = with(density) { SgSize.SheetTopInset.toPx() * DISMISS_DISTANCE_FACTOR }
    val flingVelocity = with(density) { SgSize.SheetTopInset.toPx() * DISMISS_VELOCITY_FACTOR }
    val dragHandle =
        Modifier.draggable(
            orientation = Orientation.Vertical,
            state = rememberDraggableState { delta -> scope.launch { offset.snapTo((offset.value + delta).coerceAtLeast(0f)) } },
            onDragStopped = { velocity ->
                // While the system deletion dialog is up the sheet stays: its result must be shown.
                if (dismissable && (offset.value > threshold || velocity > flingVelocity)) {
                    onDismiss()
                } else if (reduceMotion) {
                    offset.snapTo(0f)
                } else {
                    offset.animateTo(0f)
                }
            }
        )
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + SgSpacing.Small
    Box(
        Modifier
            .fillMaxSize()
            .padding(top = top)
            .offset { IntOffset(0, offset.value.roundToInt()) }
            .topSheetSurface(SgRadius.SheetTop, SgTheme.colors.background, SgBorder.Card, SgTheme.colors.ink)
            // Taps on the panel must not reach the backdrop or the main screen below.
            .consumeTaps()
    ) {
        content(dragHandle)
    }
}

/** Fill with rounded top corners; the border runs along the top and sides only, past the bottom edge. */
private fun Modifier.topSheetSurface(radius: Dp, fill: Color, border: Dp, borderColor: Color): Modifier = drawBehind {
    val r = radius.toPx()
    val stroke = border.toPx()
    fun path(inset: Float) = Path().apply {
        addRoundRect(
            RoundRect(
                left = inset,
                top = inset,
                right = size.width - inset,
                bottom = size.height + r,
                topLeftCornerRadius = CornerRadius(r - inset),
                topRightCornerRadius = CornerRadius(r - inset)
            )
        )
    }
    drawPath(path(0f), fill)
    drawPath(path(stroke / 2), borderColor, style = Stroke(stroke))
}

/** Title with counter, summary, Select / Cancel and ✕. */
@Composable
private fun ReviewHeader(state: ReviewUiState, onAction: (ReviewAction) -> Unit) {
    val colors = SgTheme.colors
    val showCount = !state.selecting && state.items.isNotEmpty()
    SgFontScaleCap {
        Row(horizontalArrangement = Arrangement.spacedBy(SgSpacing.Gap)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SgSpacing.Xsmall)) {
                Row(horizontalArrangement = Arrangement.spacedBy(SgSpacing.Medium), verticalAlignment = Alignment.CenterVertically) {
                    // One line: next to the count and two buttons a wrapped title breaks mid-word.
                    SgFontScaleCap {
                        Text(
                            stringResource(R.string.review_title),
                            style = SgTextStyle.SheetTitle.toTextStyle(),
                            color = colors.text,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    if (showCount) {
                        Box(
                            Modifier
                                .defaultMinSize(minHeight = SgSize.CountPill)
                                .sgSurface(CircleShape, SgAccent.Delete, SgBorder.Chip, SgAccent.OnAccent)
                                .padding(horizontal = SgSpacing.Medium),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(Formatters.count(state.items.size), style = SgTextStyle.Pill.toTextStyle(), color = SgAccent.OnAccent)
                        }
                    }
                }
                if (showCount) Text(summary(state), style = SgTextStyle.Caption.toTextStyle(), color = colors.textSecondary)
            }
            SelectChip(state.selecting, enabled = state.phase == ReviewUiState.Phase.Ready) { onAction(ReviewAction.ToggleSelecting) }
            SgIconButton(
                SgIcon.Close,
                stringResource(R.string.a11y_close),
                { onAction(ReviewAction.Close) },
                Modifier.alpha(if (state.phase == ReviewUiState.Phase.Working) SgMotion.DisabledOpacity else 1f)
            )
        }
    }
}

@Composable
private fun SelectChip(selecting: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = SgTheme.colors
    Box(
        Modifier
            .defaultMinSize(minHeight = SgSize.ChipHeight)
            .alpha(if (enabled) 1f else SgMotion.DisabledOpacity)
            .sgSurface(
                RoundedCornerShape(SgRadius.Pill),
                if (selecting) SgAccent.Lime else colors.surface,
                SgBorder.Chip,
                if (selecting) SgAccent.OnAccent else colors.ink
            ).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { selected = selecting }
            .padding(horizontal = SgSpacing.Inner),
        contentAlignment = Alignment.Center
    ) {
        Text(
            stringResource(if (selecting) R.string.review_cancel_select else R.string.review_select),
            style = SgTextStyle.Button.toTextStyle(),
            color = if (selecting) SgAccent.OnAccent else colors.text,
            maxLines = 1
        )
    }
}

@Composable
private fun summary(state: ReviewUiState): String {
    val size = state.totalBytes?.let { sizeText(it) } ?: "…"
    return when {
        state.videoCount == 0 -> stringResource(R.string.review_summary_single, photosText(state.photoCount), size)
        state.photoCount == 0 -> stringResource(R.string.review_summary_single, videosText(state.videoCount), size)
        else -> stringResource(R.string.review_summary, photosText(state.photoCount), videosText(state.videoCount), size)
    }
}

/** Delete / Keep and the hint under them. */
@Composable
private fun ReviewFooter(state: ReviewUiState, onAction: (ReviewAction) -> Unit) {
    val selected = Formatters.count(state.selected.size)
    Box(contentAlignment = Alignment.Center) {
        Column(verticalArrangement = Arrangement.spacedBy(SgSpacing.Medium)) {
            Row(Modifier.padding(end = SgShadow.Medium.x), horizontalArrangement = Arrangement.spacedBy(SgSpacing.Gap)) {
                SgButton(
                    title = if (state.selecting) {
                        stringResource(
                            R.string.review_delete_selected,
                            selected
                        )
                    } else {
                        stringResource(R.string.review_delete_all)
                    },
                    kind = SgButtonKind.Delete,
                    onClick = { onAction(ReviewAction.DeleteTapped) },
                    modifier = Modifier.weight(1f).testTag("reviewDelete"),
                    icon = SgIcon.Trash,
                    enabled = state.actionsEnabled
                )
                SgButton(
                    title = if (state.selecting) {
                        stringResource(
                            R.string.review_keep_selected,
                            selected
                        )
                    } else {
                        stringResource(R.string.review_keep_all)
                    },
                    kind = SgButtonKind.Keep,
                    onClick = { onAction(ReviewAction.KeepTapped) },
                    modifier = Modifier.weight(1f).testTag("reviewKeep"),
                    icon = SgIcon.Undo,
                    enabled = state.actionsEnabled
                )
            }
            SgFontScaleCap {
                Text(
                    stringResource(footerText(state)),
                    style = SgTextStyle.Small.toTextStyle(),
                    color = SgTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (state.phase == ReviewUiState.Phase.Working) CircularProgressIndicator(color = SgTheme.colors.text)
    }
}

/** Dimmed backdrop behind the sheet with the edge of the main screen peeking out above it. */
@Composable
private fun ReviewBackdrop() {
    val colors = SgTheme.colors
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val peekTop = (statusBar - SgSize.SheetTopInset + SgSpacing.SheetGap).coerceAtLeast(SgSpacing.Tiny)
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.sheetBackdrop)
    ) {
        Box(
            Modifier
                .padding(top = peekTop, start = SgSpacing.ScreenSide, end = SgSpacing.ScreenSide)
                .fillMaxWidth()
                .height(SgSize.SheetTopInset * 2)
                .alpha(PEEK_OPACITY)
                .topSheetSurface(SgRadius.MediaCard, colors.background, SgBorder.Card, colors.ink)
        )
    }
}

private const val DISMISS_DISTANCE_FACTOR = 3f
private const val DISMISS_VELOCITY_FACTOR = 20f
private const val PEEK_OPACITY = 0.6f

private fun footerText(state: ReviewUiState): Int = when {
    state.systemConfirms && state.selecting -> R.string.review_footer_selecting
    state.systemConfirms -> R.string.review_footer_default
    state.selecting -> R.string.review_footer_selecting_immediate
    else -> R.string.review_footer_default_immediate
}
