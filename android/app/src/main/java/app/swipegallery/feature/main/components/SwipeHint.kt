package app.swipegallery.feature.main.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgFixed
import app.swipegallery.designsystem.generated.SgMotion
import app.swipegallery.designsystem.generated.SgSize
import kotlin.math.abs

/**
 * One moment of the first-launch hint: the card swings right (keep), then left (delete),
 * a finger shows the gesture, then the confirm button pulses twice with a glow ring.
 * Values follow the keyframes of the design (`E-Swipe.dc.html`, one 7 s loop). Offsets are in dp.
 */
data class HintFrame(
    val cardOffset: Float = 0f,
    val cardRotation: Float = 0f,
    val behindScale: Float = SgMotion.NextCardScaleIdle,
    val keepAmount: Float = 0f,
    val deleteAmount: Float = 0f,
    val fingerOffset: Float = 0f,
    val fingerScale: Float = 1f,
    val fingerOpacity: Float = 0f,
    val buttonScale: Float = 1f,
    val glowScale: Float = 1f,
    val glowOpacity: Float = 0f
) {
    companion object {
        const val LOOPS = 2
        val totalSeconds: Float get() = SgMotion.HintLoopSeconds * LOOPS

        /** [elapsed] seconds since the hint started. */
        fun at(elapsed: Float): HintFrame {
            val phase = (elapsed % SgMotion.HintLoopSeconds) / SgMotion.HintLoopSeconds
            val finger = SgMotion.HintFingerTravel
            val pulse = SgMotion.ConfirmPulseScale
            val glow = SgMotion.RingGlowMaxScale
            val idle = SgMotion.NextCardScaleIdle
            val swiping = SgMotion.NextCardScaleSwiping
            val swing = track(CARD, phase)
            return HintFrame(
                cardOffset = swing * SgMotion.HintSwipeOffset,
                cardRotation = swing * SgMotion.HintSwipeRotationDegrees,
                behindScale = idle + (swiping - idle) * abs(swing),
                keepAmount = track(KEEP, phase),
                deleteAmount = track(DELETE, phase),
                fingerOffset = track(FINGER_X, phase) * finger,
                fingerScale = track(FINGER_SCALE, phase),
                fingerOpacity = track(FINGER_ALPHA, phase),
                buttonScale = 1f + (pulse - 1f) * track(BUTTON, phase),
                glowScale = 1f + (glow - 1f) * track(GLOW_SCALE, phase),
                glowOpacity = track(GLOW_ALPHA, phase)
            )
        }

        /** Eased (ease-in-out) interpolation between keyframe stops, like CSS keyframes. */
        private fun track(stops: List<Pair<Float, Float>>, phase: Float): Float {
            val next = stops.indexOfFirst { it.first > phase }
            if (next <= 0) return stops.last().second
            val (startAt, startValue) = stops[next - 1]
            val (endAt, endValue) = stops[next]
            val x = (phase - startAt) / (endAt - startAt)
            val eased = x * x * (3 - 2 * x)
            return startValue + (endValue - startValue) * eased
        }

        private val CARD = listOf(0f to 0f, .08f to 0f, .20f to 1f, .24f to 1f, .34f to 0f, .44f to -1f, .48f to -1f, .58f to 0f, 1f to 0f)
        private val KEEP = listOf(0f to 0f, .08f to 0f, .20f to 1f, .24f to 1f, .34f to 0f, 1f to 0f)
        private val DELETE = listOf(0f to 0f, .34f to 0f, .44f to 1f, .48f to 1f, .58f to 0f, 1f to 0f)
        private val FINGER_X = listOf(0f to 0f, .06f to 0f, .20f to 1f, .26f to 1f, .30f to 0f, .34f to 0f, .46f to -1f, 1f to -1f)
        private val FINGER_SCALE = listOf(0f to 1.25f, .06f to 1f, .26f to 1f, .30f to 1.25f, .34f to 1f, 1f to 1f)
        private val FINGER_ALPHA =
            listOf(0f to 0f, .06f to 1f, .20f to 1f, .26f to 0f, .30f to 0f, .34f to 1f, .46f to 1f, .52f to 0f, 1f to 0f)

        /** 0 = scale 1, 1 = the full pulse; the 1.06 dip between the pulses is 0.2 of it. */
        private val BUTTON = listOf(0f to 0f, .60f to 0f, .66f to 1f, .72f to .2f, .78f to 1f, .86f to 0f, 1f to 0f)
        private val GLOW_SCALE = listOf(0f to 0f, .63f to 0f, .72f to 1f, .72f to 0f, .74f to 0f, .84f to 1f, .84f to 0f, 1f to 0f)
        private val GLOW_ALPHA = listOf(0f to 0f, .60f to 0f, .63f to 1f, .72f to 0f, .74f to 1f, .84f to 0f, 1f to 0f)
    }
}

/** The translucent "finger" circle of the hint. Its soft shadow is the one allowed exception to hard shadows. */
@Composable
fun HintFinger(frame: HintFrame, modifier: Modifier = Modifier) {
    Box(
        modifier
            .graphicsLayer {
                translationX = frame.fingerOffset.dp.toPx()
                scaleX = frame.fingerScale
                scaleY = frame.fingerScale
                alpha = frame.fingerOpacity
            }.size(SgSize.HintFinger)
            .shadow(SgSize.HintFingerShadowBlur, CircleShape, ambientColor = SgFixed.HintFingerShadow, spotColor = SgFixed.HintFingerShadow)
            .background(SgFixed.HintFingerFill, CircleShape)
            .border(SgBorder.CircleButton, SgFixed.HintFingerBorder, CircleShape)
            .clearAndSetSemantics {}
    )
}
