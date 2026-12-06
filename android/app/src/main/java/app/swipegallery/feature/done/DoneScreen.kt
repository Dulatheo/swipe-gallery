package app.swipegallery.feature.done

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.swipegallery.R
import app.swipegallery.designsystem.SgFontScaleCap
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.components.SgButtonKind
import app.swipegallery.designsystem.components.SgIconButton
import app.swipegallery.designsystem.components.SgScreen
import app.swipegallery.designsystem.components.SgWideButton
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
import app.swipegallery.domain.model.DeletionSummary
import app.swipegallery.feature.common.photosText
import app.swipegallery.feature.common.sizeText
import app.swipegallery.feature.common.videosText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** "Done!" after a deletion: freed space, counts, the all-time total and a note about the trash. */
@Composable
fun DoneScreen(summary: DeletionSummary, onClose: () -> Unit) {
    val reduceMotion = rememberReduceMotion()
    BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().background(SgTheme.colors.background)) {
        if (!reduceMotion) Confetti(Modifier.fillMaxSize().clearAndSetSemantics {})
        SgScreen(background = null) {
            Row(Modifier.fillMaxWidth().padding(top = SgSpacing.Gap)) {
                Spacer(Modifier.weight(1f))
                SgIconButton(SgIcon.Close, stringResource(R.string.a11y_close), onClose)
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = SgSpacing.Gap),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SgSpacing.DoneGap)
            ) {
                DoneBadge(animate = !reduceMotion)
                Rise(1, reduceMotion) { Titles() }
                Rise(2, reduceMotion) { FreedCard(summary.freedBytes) }
                Rise(3, reduceMotion) { Stats(summary) }
            }
            SgFontScaleCap {
                Text(
                    stringResource(if (summary.movedToTrash) R.string.done_note_android_trash else R.string.done_note_android_permanent),
                    style = SgTextStyle.Small.toTextStyle(),
                    color = SgTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SgWideButton(stringResource(R.string.done_cta), SgButtonKind.Keep, onClose, SgIcon.ArrowRight)
        }
    }
}

@Composable
private fun Titles() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SgSpacing.Small)) {
        Text(
            stringResource(R.string.done_title),
            style = SgTextStyle.Title.toTextStyle(),
            color = SgTheme.colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            stringResource(R.string.done_subtitle),
            style = SgTextStyle.Body.toTextStyle(),
            color = SgTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FreedCard(bytes: Long) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(end = SgShadow.Large.x)
            .sgSurface(
                RoundedCornerShape(SgRadius.BigCard),
                SgAccent.Lime,
                SgBorder.Card,
                SgAccent.OnAccent,
                SgShadow.Large,
                SgTheme.colors.ink
            )
            .padding(vertical = SgSpacing.DoneGap, horizontal = SgSpacing.ScreenSide)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SgSpacing.Tiny)
    ) {
        SgFontScaleCap {
            Text(sizeText(bytes), style = SgTextStyle.BigNumber.toTextStyle(), color = SgAccent.OnAccent, maxLines = 1)
        }
        Text(stringResource(R.string.done_freed_label), style = SgTextStyle.AlertBody.toTextStyle(), color = SgAccent.OnAccent)
    }
}

@Composable
private fun Stats(summary: DeletionSummary) {
    val deleted =
        when {
            summary.videos == 0 -> stringResource(R.string.done_deleted_single, photosText(summary.photos))
            summary.photos == 0 -> stringResource(R.string.done_deleted_single, videosText(summary.videos))
            else -> stringResource(R.string.done_deleted, photosText(summary.photos), videosText(summary.videos))
        }
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(end = SgShadow.Medium.x),
        horizontalArrangement = Arrangement.spacedBy(SgSpacing.Gap)
    ) {
        StatCard(Formatters.count(summary.deletedCount), deleted, Modifier.weight(1f))
        StatCard(sizeText(summary.totalFreedBytes), stringResource(R.string.done_total_freed), Modifier.weight(1f))
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier) {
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

/** Lime circle with a check that pops in, over slowly turning rays. */
@Composable
private fun DoneBadge(animate: Boolean) {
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

/** Fades and slides up, one block after another. */
@Composable
private fun Rise(step: Int, reduceMotion: Boolean, content: @Composable () -> Unit) {
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reduceMotion) return@LaunchedEffect
        val delay = (SgMotion.DonePopSeconds * MILLIS * step / 2).toInt()
        progress.animateTo(1f, tween(RISE_MILLIS, delayMillis = delay))
    }
    val distance = with(LocalDensity.current) { SgSpacing.ScreenSide.toPx() }
    Box(
        Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * distance
        }
    ) { content() }
}

private const val MILLIS = 1000f
private const val FULL_TURN = 360f
private const val RAYS = 8
private const val RAY_LENGTH = 0.18f
private const val RISE_MILLIS = 400
