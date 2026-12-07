package app.swipegallery.feature.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.swipegallery.R
import app.swipegallery.designsystem.SgFontScaleCap
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgFixed
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgRadius
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.sgSurface
import app.swipegallery.designsystem.toTextStyle
import app.swipegallery.domain.format.Formatters
import app.swipegallery.domain.model.MediaItem
import app.swipegallery.domain.model.MediaKind
import coil3.compose.AsyncImage

/** Three-column grid of marked items; in select mode each cell toggles its selection. */
@Composable
fun ReviewGrid(state: ReviewUiState, onToggle: (Long) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            horizontalArrangement = Arrangement.spacedBy(SgSpacing.GridGap),
            verticalArrangement = Arrangement.spacedBy(SgSpacing.GridGap),
            contentPadding = PaddingValues(SgSpacing.Xsmall),
            modifier = Modifier.fillMaxSize()
        ) {
            items(state.items, key = MediaItem::id) { item ->
                ReviewCell(item, state.selecting, item.id in state.selected) { onToggle(item.id) }
            }
        }
        if (state.phase == ReviewUiState.Phase.Loading) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = SgTheme.colors.text)
        }
    }
}

@Composable
private fun ReviewCell(item: MediaItem, selecting: Boolean, selected: Boolean, onTap: () -> Unit) {
    val shape = RoundedCornerShape(SgRadius.GridCell)
    val title =
        when (item.kind) {
            MediaKind.Video -> stringResource(R.string.a11y_grid_video, Formatters.spokenDuration(item.durationMillis))
            MediaKind.Photo -> stringResource(R.string.a11y_grid_photo, item.createdAtMillis?.let(Formatters::dateTime).orEmpty())
        }
    val label =
        when {
            !selecting -> title
            selected -> stringResource(R.string.a11y_item_selected, title)
            else -> stringResource(R.string.a11y_item_not_selected, title)
        }
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(SgTheme.colors.surface)
            .testTag("reviewItem")
            .clickable(enabled = selecting, role = Role.Checkbox, onClick = onTap)
            .clearAndSetSemantics {
                contentDescription = label
                if (selecting) {
                    role = Role.Checkbox
                    this.selected = selected
                }
            }
    ) {
        AsyncImage(model = item.uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (item.kind == MediaKind.Video) {
            SmallDurationPill(item.durationMillis, Modifier.align(Alignment.BottomStart).padding(SgSpacing.Small))
        }
        if (selecting) SelectionMark(selected)
        Box(Modifier.fillMaxSize().border(SgBorder.Chip, SgTheme.colors.ink, shape))
    }
}

/** Shade plus the ring in the middle of a cell: empty, or lime with a check. */
@Composable
private fun SelectionMark(selected: Boolean) {
    Box(
        Modifier
            .fillMaxSize()
            .background(if (selected) SgFixed.SelectedCardShade else SgFixed.UnselectedCardShade),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(SgSize.SelectRing)
                .sgSurface(
                    CircleShape,
                    if (selected) SgFixed.SelectedRing else SgFixed.UnselectedRingFill,
                    SgBorder.Card,
                    if (selected) SgAccent.OnAccent else SgFixed.UnselectedRingBorder
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(painterResource(SgIcon.Check.res), null, tint = SgAccent.OnAccent, modifier = Modifier.size(SgSize.Icon))
            }
        }
    }
}

@Composable
private fun SmallDurationPill(millis: Long, modifier: Modifier = Modifier) {
    SgFontScaleCap(max = 1f) {
        Row(
            modifier
                .height(SgSize.DurationPillSmall)
                .sgSurface(RoundedCornerShape(SgRadius.DurationPillSmall), SgFixed.InfoPanelBackground, SgBorder.Thin, SgAccent.OnAccent)
                .padding(horizontal = SgSpacing.Small)
                .semantics {},
            horizontalArrangement = Arrangement.spacedBy(SgSpacing.Tiny),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(SgIcon.Play.res), null, tint = SgFixed.InfoPanelText, modifier = Modifier.size(SgSpacing.SmallPlus))
            Text(Formatters.duration(millis), style = SgTextStyle.Small.toTextStyle(), color = SgFixed.InfoPanelText)
        }
    }
}

private const val COLUMNS = 3
