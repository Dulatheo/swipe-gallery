package app.swipegallery.feature.done

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgFixed
import app.swipegallery.designsystem.generated.SgMotion
import app.swipegallery.designsystem.generated.SgRadius
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.generated.SgSpacing

/** One burst of falling confetti (circles, squares, strips with an ink outline). Plays once. */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val pieces = remember { List(SgMotion.ConfettiCount.toInt(), ::ConfettiPiece) }
    var elapsed by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        // Frames stop once the last piece has fallen.
        while (elapsed < LASTS_SECONDS) {
            elapsed = withFrameNanos { (it - start) / NANOS_PER_SECOND }
        }
    }
    if (elapsed >= LASTS_SECONDS) return
    Canvas(modifier) { pieces.forEach { it.draw(this, elapsed) } }
}

private class ConfettiPiece(
    index: Int
) {
    private enum class Shape { Circle, Square, Strip }

    private val shape = Shape.entries[index % Shape.entries.size]
    private val side = SgSpacing.Medium + SgSpacing.Tiny * ((index * 7) % 9) / 2
    private val x = ((index * 37 + 11) % 96) / 100f
    private val color: Color = SgFixed.Confetti[index % SgFixed.Confetti.size]
    private val fall = FALL[0] + (index % 5) * (FALL[1] - FALL[0]) / 4
    private val delay = ((index * 27) % 300) / 100f

    fun draw(scope: DrawScope, elapsed: Float) = with(scope) {
        val progress = (elapsed - delay) / fall
        if (progress <= 0f || progress >= 1f) return
        val base = side.toPx()
        val extra = SgSpacing.SmallPlus.toPx()
        val width = if (shape == Shape.Strip) base + extra else base
        val height = if (shape == Shape.Strip) extra else base
        val travel = SgSize.BadgeIcon.toPx() * 2
        val y = -travel + (size.height + travel) * progress
        val alpha = if (progress > FADE_FROM) (1f - progress) / (1f - FADE_FROM) else 1f
        translate(size.width * x, y) {
            rotate(TURN_DEGREES * progress, pivot = Offset.Zero) {
                val topLeft = Offset(-width / 2, -height / 2)
                val box = Size(width, height)
                val outline = Stroke(SgBorder.Chip.toPx())
                if (shape == Shape.Circle) {
                    drawOval(color, topLeft, box, alpha)
                    drawOval(SgAccent.OnAccent, topLeft, box, alpha, outline)
                } else {
                    val corner = CornerRadius(SgRadius.Tracker.toPx())
                    drawRoundRect(color, topLeft, box, corner, alpha = alpha)
                    drawRoundRect(SgAccent.OnAccent, topLeft, box, corner, outline, alpha)
                }
            }
        }
    }
}

private val FALL = SgMotion.ConfettiFallSeconds
private val LASTS_SECONDS = FALL[1] + 3f
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val FADE_FROM = 0.85f
private const val TURN_DEGREES = 540f
