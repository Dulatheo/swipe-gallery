package app.swipegallery.feature.main.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.media3.exoplayer.ExoPlayer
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
import app.swipegallery.domain.model.MediaKind
import app.swipegallery.feature.common.sizeText
import app.swipegallery.feature.main.CardModel
import coil3.compose.AsyncImage

/** What the top card can do beyond showing the media: play its video, with sound on request. */
class CardControls(
    val player: ExoPlayer,
    /** False while something covers the card (menu, review sheet). */
    val playing: Boolean,
    val soundOn: Boolean,
    val onToggleSound: () -> Unit
)

/**
 * Photo or video preview with the white info panel. The image request is cancelled when the card leaves composition.
 * [controls] is null for the card underneath.
 */
@Composable
fun MediaCard(card: CardModel, modifier: Modifier = Modifier, controls: CardControls? = null) {
    val video = card.item.kind == MediaKind.Video
    var progress by remember(card.id) { mutableFloatStateOf(0f) }
    Box(modifier.fillMaxSize().background(SgTheme.colors.surface)) {
        AsyncImage(
            model = card.item.uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (video && controls != null) {
            CardVideo(card.item.uri, controls.player, controls.playing, controls.soundOn, { progress = it }, Modifier.fillMaxSize())
        }
        if (video) {
            DurationPill(card.item.durationMillis, Modifier.align(Alignment.TopStart).padding(SgSpacing.Gap))
        }
        if (video && controls != null) {
            SoundButton(controls.soundOn, controls.onToggleSound, Modifier.align(Alignment.TopEnd).padding(SgSpacing.SmallPlus))
        }
        InfoPanel(
            card,
            progress = if (video && controls != null) progress else null,
            modifier = Modifier.align(Alignment.BottomCenter).padding(SgSpacing.InfoPanelInset)
        )
    }
}

/** Round white button at the top right of a video card; the icon is crossed out while muted. */
@Composable
private fun SoundButton(soundOn: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(SgSize.IconButton)
            .sgSurface(CircleShape, SgFixed.InfoPanelBackground, SgBorder.Chip, SgAccent.OnAccent)
            .clip(CircleShape)
            // The card offers mute / unmute as custom actions.
            .clickable(onClick = onClick)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(if (soundOn) SgIcon.SoundOn.res else SgIcon.SoundOff.res),
            null,
            tint = SgFixed.InfoPanelText,
            modifier = Modifier.size(SgSize.IconMedium)
        )
    }
}

/** Date, format and size, and the playback bar of a playing video; always on a light panel in both themes. */
@Composable
private fun InfoPanel(card: CardModel, progress: Float?, modifier: Modifier = Modifier) {
    val date = remember(card.item.createdAtMillis) { card.item.createdAtMillis?.let(Formatters::dateTime) ?: " " }
    val details = card.details
    val meta =
        if (details == null) {
            " "
        } else {
            listOf(details.format, sizeText(details.fileSize))
                .filter { it.isNotEmpty() }
                .joinToString(" · ")
        }
    SgFontScaleCap {
        Column(
            modifier
                .fillMaxWidth()
                .heightIn(min = SgSize.TouchMin)
                .sgSurface(RoundedCornerShape(SgRadius.InfoPanel), SgFixed.InfoPanelBackground, SgBorder.Chip, SgAccent.OnAccent)
                .padding(vertical = SgSpacing.Medium)
                .padding(start = SgSpacing.Inner, end = SgSpacing.SmallPlus)
                .clearAndSetSemantics {},
            verticalArrangement = Arrangement.spacedBy(SgSpacing.Tiny)
        ) {
            Text(
                date,
                style = SgTextStyle.Date.toTextStyle(),
                color = SgFixed.InfoPanelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(meta, style = SgTextStyle.Small.toTextStyle(), color = SgFixed.InfoPanelTextSecondary, maxLines = 1)
            if (progress != null) PlaybackBar(progress, Modifier.padding(top = SgSpacing.Xsmall))
        }
    }
}

@Composable
private fun PlaybackBar(progress: Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(SgSize.TrackerHeight)
            .clip(RoundedCornerShape(SgRadius.Tracker))
            .background(SgFixed.InfoPanelTrack)
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(SgFixed.InfoPanelText))
    }
}

@Composable
private fun DurationPill(millis: Long, modifier: Modifier = Modifier) {
    SgFontScaleCap {
        Row(
            modifier
                .height(SgSize.DurationPill)
                .sgSurface(CircleShape, SgFixed.InfoPanelBackground, SgBorder.Chip, SgAccent.OnAccent)
                .padding(horizontal = SgSpacing.Gap)
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(SgSpacing.Small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(SgIcon.Play.res), null, tint = SgFixed.InfoPanelText, modifier = Modifier.size(SgSize.DurationIcon))
            Text(Formatters.duration(millis), style = SgTextStyle.Pill.toTextStyle(), color = SgFixed.InfoPanelText)
        }
    }
}
