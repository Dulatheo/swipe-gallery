package app.swipegallery.feature.main.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.swipegallery.R
import app.swipegallery.designsystem.SgFontScaleCap
import app.swipegallery.designsystem.SgHaptics
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgFixed
import app.swipegallery.designsystem.generated.SgMotion
import app.swipegallery.designsystem.generated.SgRadius
import app.swipegallery.designsystem.generated.SgShadow
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.hardShadow
import app.swipegallery.designsystem.rememberReduceMotion
import app.swipegallery.designsystem.sgSurface
import app.swipegallery.designsystem.toTextStyle
import app.swipegallery.feature.main.SwipeDirection
import kotlin.math.abs
import kotlinx.coroutines.launch

private const val FLY_OUT_DISTANCE = 1.5f
private const val FLY_OUT_MILLIS = 220
private const val ROTATION_PIVOT_Y = 1.1f
private const val STAMP_ANGLE = 10f
private const val ENTER_DAMPING = 0.82f

/**
 * The top card: follows the finger, tilts, shows the keep / delete layer and stamp,
 * and flies out past the threshold. Also driven by the bottom buttons via [command].
 */
@Composable
fun SwipeableCard(
    command: SwipeDirection?,
    onCommandConsumed: () -> Unit,
    onProgress: (Float) -> Unit,
    onSwiped: (SwipeDirection) -> Unit,
    modifier: Modifier = Modifier,
    /** Set when the card was brought back by undo: it slides in from that side. */
    enterFrom: SwipeDirection? = null,
    /** While the first-launch hint plays, it moves the card instead of the finger. */
    hint: HintFrame? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    // Extra offset in card widths while the card slides back in after an undo.
    val enter = remember {
        Animatable(
            when {
                reduceMotion -> 0f
                enterFrom == SwipeDirection.Right -> FLY_OUT_DISTANCE
                enterFrom == SwipeDirection.Left -> -FLY_OUT_DISTANCE
                else -> 0f
            }
        )
    }
    var flying by remember { mutableStateOf(false) }
    var width by remember { mutableFloatStateOf(1f) }
    val view = LocalView.current
    val velocityThreshold = with(LocalDensity.current) { SgMotion.SwipeVelocityThreshold.dp.toPx() }
    val currentOnSwiped by rememberUpdatedState(onSwiped)
    val currentOnProgress by rememberUpdatedState(onProgress)
    val currentHint by rememberUpdatedState(hint)

    // Where the card is: the finger's offset plus what is left of the undo slide-in.
    fun position() = offset.value + enter.value * width

    fun progressOf(x: Float) = (abs(x) / (width * SgMotion.SwipeThresholdFraction)).coerceIn(0f, 1f)

    fun finish(direction: SwipeDirection) {
        if (flying) return
        flying = true
        SgHaptics.committed(view, delete = direction == SwipeDirection.Left)
        scope.launch {
            if (!reduceMotion) {
                currentOnProgress(1f)
                val target = (if (direction == SwipeDirection.Right) 1f else -1f) * FLY_OUT_DISTANCE * width
                offset.animateTo(target, tween(FLY_OUT_MILLIS, easing = FastOutLinearInEasing))
            }
            currentOnSwiped(direction)
        }
    }

    fun settle() {
        currentOnProgress(0f)
        scope.launch {
            if (reduceMotion) offset.snapTo(0f) else offset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    LaunchedEffect(Unit) {
        if (enter.value != 0f) {
            enter.animateTo(0f, spring(dampingRatio = ENTER_DAMPING, stiffness = Spring.StiffnessMediumLow))
        }
    }

    LaunchedEffect(command) {
        val direction = command ?: return@LaunchedEffect
        onCommandConsumed()
        finish(direction)
    }

    Box(
        modifier
            .onSizeChanged { width = it.width.coerceAtLeast(1).toFloat() }
            .graphicsLayer {
                val hinted = currentHint
                translationX = hinted?.cardOffset?.dp?.toPx() ?: position()
                rotationZ =
                    when {
                        hinted != null -> hinted.cardRotation
                        reduceMotion -> 0f
                        else -> position() / width * SgMotion.SwipeMaxRotationDegrees
                    }
                transformOrigin = TransformOrigin(0.5f, ROTATION_PIVOT_Y)
            }.pointerInput(Unit) {
                val tracker = VelocityTracker()
                // Tracked synchronously: `offset.snapTo` runs in a coroutine and can lag behind a fast fling.
                var dragX = 0f
                // Past the threshold: releasing now commits. Drives the threshold haptic.
                var armed = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        tracker.resetTracking()
                        // Caught mid slide-in: the finger takes the card from where it is.
                        dragX = position()
                        armed = false
                        if (enter.value != 0f) {
                            val from = dragX
                            scope.launch {
                                enter.snapTo(0f)
                                offset.snapTo(from)
                            }
                        }
                    },
                    onDragEnd = {
                        if (flying) return@detectHorizontalDragGestures
                        val velocity = tracker.calculateVelocity().x
                        val passed = abs(dragX) > width * SgMotion.SwipeThresholdFraction
                        val flung = abs(velocity) > velocityThreshold
                        when {
                            passed -> finish(if (dragX >= 0) SwipeDirection.Right else SwipeDirection.Left)
                            flung -> finish(if (velocity >= 0) SwipeDirection.Right else SwipeDirection.Left)
                            else -> settle()
                        }
                    },
                    onDragCancel = { if (!flying) settle() }
                ) { change, amount ->
                    if (flying) return@detectHorizontalDragGestures
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    dragX += amount
                    val pastThreshold = abs(dragX) > width * SgMotion.SwipeThresholdFraction
                    if (pastThreshold != armed) {
                        armed = pastThreshold
                        SgHaptics.thresholdCrossed(view, pastThreshold)
                    }
                    val target = dragX
                    scope.launch { offset.snapTo(target) }
                    currentOnProgress(progressOf(target))
                }
            }
    ) {
        CardFrame(Modifier.fillMaxSize()) {
            content()
            SwipeFeedback(
                keep = { currentHint?.keepAmount ?: position().let { if (it > 0f) progressOf(it) else 0f } },
                delete = { currentHint?.deleteAmount ?: position().let { if (it < 0f) progressOf(it) else 0f } }
            )
        }
    }
}

/** Media card frame: clipped corners, ink border and the large hard shadow. */
@Composable
fun CardFrame(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(SgRadius.MediaCard)
    val ink = SgTheme.colors.ink
    Box(
        modifier
            .hardShadow(shape, SgShadow.Large, ink)
            .clip(shape)
            .border(SgBorder.Card, ink, shape),
        content = content
    )
}

/** Colored layers and stamps shown while dragging; [keep] and [delete] are 0…1. */
@Composable
private fun BoxScope.SwipeFeedback(keep: () -> Float, delete: () -> Float) {
    val showKeep by remember { derivedStateOf { keep() > 0f } }
    val showDelete by remember { derivedStateOf { delete() > 0f } }
    if (showKeep) FeedbackLayer(keep = true, amount = keep)
    if (showDelete) FeedbackLayer(keep = false, amount = delete)
}

@Composable
private fun BoxScope.FeedbackLayer(keep: Boolean, amount: () -> Float) {
    Box(
        Modifier
            .matchParentSize()
            .graphicsLayer { alpha = amount() }
    ) {
        Box(Modifier.matchParentSize().background(overlay(keep)))
        SwipeStamp(
            text = stringResource(if (keep) R.string.swipe_stamp_keep else R.string.swipe_stamp_delete),
            fill = if (keep) SgFixed.SwipeKeepStamp else SgFixed.SwipeDeleteStamp,
            angle = if (keep) -STAMP_ANGLE else STAMP_ANGLE,
            modifier = Modifier.align(if (keep) Alignment.TopStart else Alignment.TopEnd)
        )
    }
}

private fun overlay(keep: Boolean) = if (keep) SgFixed.SwipeKeepOverlay else SgFixed.SwipeDeleteOverlay

@Composable
fun SwipeStamp(text: String, fill: Color, angle: Float, modifier: Modifier = Modifier) {
    SgFontScaleCap {
        Text(
            text = text,
            style = SgTextStyle.Stamp.toTextStyle(),
            color = SgAccent.OnAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
            modifier
                .padding(vertical = SgSpacing.StampInset, horizontal = SgSpacing.ScreenSide)
                .rotate(angle)
                .sgSurface(RoundedCornerShape(SgRadius.Stamp), fill, SgBorder.Card, SgAccent.OnAccent)
                .padding(vertical = SgSpacing.Small, horizontal = SgSpacing.Inner)
        )
    }
}
