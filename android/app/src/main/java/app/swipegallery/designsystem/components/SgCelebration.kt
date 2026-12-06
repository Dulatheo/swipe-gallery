package app.swipegallery.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.swipegallery.designsystem.SgFontScaleCap
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgMotion
import app.swipegallery.designsystem.generated.SgRadius
import app.swipegallery.designsystem.generated.SgShadow
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.sgSurface
import app.swipegallery.designsystem.toTextStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Number with a caption on a surface card (Done and All sorted screens). */
@Composable
fun SgStatCard(value: String, label: String, modifier: Modifier = Modifier) {
    val colors = SgTheme.colors
    Column(
        modifier
            .fillMaxHeight()
            .sgSurface(RoundedCornerShape(SgRadius.StatCard), colors.surface, SgBorder.Chip, colors.ink, SgShadow.Medium)
            .padding(vertical = SgSpacing.Gap, horizontal = SgSpacing.Inner)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(SgSpacing.Tiny)
    ) {
        SgFontScaleCap {
            Text(value, style = SgTextStyle.StatNumber.toTextStyle(), color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(label, style = SgTextStyle.Small.toTextStyle(), color = colors.textSecondary)
    }
}

/** Lime circle with a check that pops in, over slowly turning rays (Done and All sorted screens). */
@Composable
fun SgCelebrationBadge(animate: Boolean) {
    val ink = SgTheme.colors.ink
    val scale = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        // 0 → 1.2 → 0.94 → 1, spread over DonePopSeconds.
        val step = (SgMotion.DonePopSeconds * MILLIS / (SgMotion.DoneCheckPop.size - 1)).toInt()
        SgMotion.DoneCheckPop.drop(1).forEach { scale.animateTo(it, tween(step)) }
    }
    val angle =
        if (animate) {
            val transition = rememberInfiniteTransition(label = "rays")
            val value by transition.animateFloat(
                0f,
                FULL_TURN,
                infiniteRepeatable(tween((SgMotion.DoneRaysRotationSeconds * MILLIS).toInt(), easing = LinearEasing), RepeatMode.Restart),
                label = "rays"
            )
            value
        } else {
            0f
        }
    val stroke = with(LocalDensity.current) { SgBorder.CircleButton.toPx() }
    Box(Modifier.size(SgSize.DoneRays).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            rotate(angle) {
                val outer = size.minDimension / 2
                val length = outer * RAY_LENGTH
                repeat(RAYS) { index ->
                    val a = index * PI / (RAYS / 2)
                    val direction = Offset(cos(a).toFloat(), sin(a).toFloat())
                    drawLine(ink, center + direction * (outer - length), center + direction * outer, stroke, StrokeCap.Round)
                }
            }
        }
        Box(
            Modifier
                .size(SgSize.DoneCircle)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }.sgSurface(CircleShape, SgAccent.Lime, SgBorder.CircleButton, SgAccent.OnAccent, SgShadow.Circle, ink),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(SgIcon.Check.res), null, tint = SgAccent.OnAccent, modifier = Modifier.size(SgSize.DoneCircle / 2))
        }
    }
}

private const val MILLIS = 1000f
private const val FULL_TURN = 360f
private const val RAYS = 8
private const val RAY_LENGTH = 0.18f
