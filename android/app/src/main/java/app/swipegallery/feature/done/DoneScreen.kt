package app.swipegallery.feature.done

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.swipegallery.R
import app.swipegallery.designsystem.SgFontScaleCap
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.components.SgButtonKind
import app.swipegallery.designsystem.components.SgCelebrationBadge
import app.swipegallery.designsystem.components.SgIconButton
import app.swipegallery.designsystem.components.SgScreen
import app.swipegallery.designsystem.components.SgStatCard
import app.swipegallery.designsystem.components.SgWideButton
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgMotion
import app.swipegallery.designsystem.generated.SgRadius
import app.swipegallery.designsystem.generated.SgShadow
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
                SgCelebrationBadge(animate = !reduceMotion)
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
        SgStatCard(Formatters.count(summary.deletedCount), deleted, Modifier.weight(1f))
        SgStatCard(sizeText(summary.totalFreedBytes), stringResource(R.string.done_total_freed), Modifier.weight(1f))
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
private const val RISE_MILLIS = 400
