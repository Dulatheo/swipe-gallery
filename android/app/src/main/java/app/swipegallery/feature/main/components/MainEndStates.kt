package app.swipegallery.feature.main.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import app.swipegallery.R
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.components.SgBadgeCircle
import app.swipegallery.designsystem.components.SgButton
import app.swipegallery.designsystem.components.SgButtonKind
import app.swipegallery.designsystem.components.SgCelebrationBadge
import app.swipegallery.designsystem.components.SgIconPlacement
import app.swipegallery.designsystem.components.SgStatCard
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgRadius
import app.swipegallery.designsystem.generated.SgShadow
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.rememberReduceMotion
import app.swipegallery.designsystem.toTextStyle
import app.swipegallery.domain.format.Formatters
import app.swipegallery.feature.common.sizeText

/** "All sorted": nothing left to sort in this album. Replaces the cards and the bottom buttons. */
@Composable
fun ColumnScope.AllDoneContent(
    albumTitle: String,
    totalFreedBytes: Long,
    keptCount: Int,
    pendingCount: Int,
    onReview: () -> Unit,
    onOtherAlbum: () -> Unit
) {
    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SgSpacing.DoneGap, Alignment.CenterVertically)
    ) {
        SgCelebrationBadge(animate = !rememberReduceMotion())
        EndStateTitles(
            stringResource(R.string.all_done_title),
            stringResource(R.string.all_done_body, albumTitle),
            SgTextStyle.Title.toTextStyle()
        )
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(end = SgShadow.Medium.x),
            horizontalArrangement = Arrangement.spacedBy(SgSpacing.Gap)
        ) {
            SgStatCard(sizeText(totalFreedBytes), stringResource(R.string.done_total_freed), Modifier.weight(1f))
            SgStatCard(Formatters.count(keptCount), stringResource(R.string.all_done_kept), Modifier.weight(1f))
        }
    }
    Column(Modifier.padding(end = SgShadow.Medium.x), verticalArrangement = Arrangement.spacedBy(SgSpacing.Medium)) {
        if (pendingCount > 0) {
            SgButton(
                stringResource(R.string.all_done_review, Formatters.count(pendingCount)),
                SgButtonKind.Delete,
                onReview,
                Modifier.fillMaxWidth(),
                SgIcon.Trash
            )
        }
        SgButton(stringResource(R.string.all_done_other_album), SgButtonKind.Outline, onOtherAlbum, Modifier.fillMaxWidth())
    }
}

/** "Nothing here": a dashed empty card instead of media and one button to pick another album. */
@Composable
fun ColumnScope.EmptyAlbumContent(albumTitle: String, onOtherAlbum: () -> Unit) {
    val ink = SgTheme.colors.ink
    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(top = SgSpacing.Xsmall, end = SgSpacing.Small, bottom = SgSpacing.Small)
            .drawBehind {
                val stroke = SgBorder.Card.toPx()
                val dash = SgSpacing.Small.toPx()
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(SgRadius.MediaCard.toPx()),
                    style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
                )
            }.verticalScroll(rememberScrollState())
            .padding(SgSpacing.ScreenSide),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SgSpacing.Inner, Alignment.CenterVertically)
    ) {
        SgBadgeCircle(SgIcon.Photos, SgTheme.colors.surface, foreground = ink)
        EndStateTitles(
            stringResource(R.string.empty_album_title),
            stringResource(R.string.empty_album_body, albumTitle),
            SgTextStyle.SheetTitle.toTextStyle()
        )
    }
    SgButton(
        stringResource(R.string.empty_album_other_album),
        SgButtonKind.Primary,
        onOtherAlbum,
        Modifier.fillMaxWidth().padding(end = SgShadow.Medium.x),
        SgIcon.ChevronDown,
        SgIconPlacement.Trailing
    )
}

@Composable
private fun EndStateTitles(title: String, message: String, titleStyle: TextStyle) {
    val colors = SgTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SgSpacing.Small)) {
        Text(title, style = titleStyle, color = colors.text, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(message, style = SgTextStyle.Body.toTextStyle(), color = colors.textSecondary, textAlign = TextAlign.Center)
    }
}
