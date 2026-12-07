package app.swipegallery.feature.main.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.swipegallery.R
import app.swipegallery.designsystem.SgFontScaleCap
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.components.SgButton
import app.swipegallery.designsystem.components.SgButtonKind
import app.swipegallery.designsystem.components.SgIconPlacement
import app.swipegallery.designsystem.components.SgPill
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
import app.swipegallery.domain.format.Formatters
import app.swipegallery.feature.common.sizeText

/** Album button, "freed" chip and the confirm (trash) button. */
@Composable
fun MainTopBar(
    albumTitle: String,
    freedBytes: Long,
    pendingCount: Int,
    onAlbumTap: () -> Unit,
    onAlbumBounds: (Rect) -> Unit,
    onConfirm: () -> Unit,
    hint: HintFrame? = null
) {
    val colors = SgTheme.colors
    val albumLabel = stringResource(R.string.a11y_pick_album, albumTitle)
    SgFontScaleCap {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SgPill(
                Modifier
                    .weight(1f, fill = false)
                    .padding(end = SgSpacing.Medium)
                    .onGloballyPositioned { onAlbumBounds(it.boundsInRoot()) }
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onAlbumTap)
                    .semantics(mergeDescendants = true) { contentDescription = albumLabel }
                    .testTag("albumButton")
            ) {
                Text(
                    albumTitle,
                    style = SgTextStyle.AlbumName.toTextStyle(),
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(painterResource(SgIcon.ChevronDown.res), null, tint = colors.text, modifier = Modifier.size(SgSize.IconSmall))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(SgSpacing.Small), verticalAlignment = Alignment.CenterVertically) {
                SgPill(Modifier.semantics(mergeDescendants = true) {}, fill = SgAccent.Lime, borderColor = SgAccent.OnAccent) {
                    Text(
                        sizeText(freedBytes),
                        style = SgTextStyle.ChipNumber.toTextStyle(),
                        color = SgAccent.OnAccent,
                        maxLines = 1
                    )
                    Text(
                        stringResource(R.string.main_freed_label),
                        style = SgTextStyle.Caption.toTextStyle(),
                        color = SgAccent.OnAccent,
                        maxLines = 1
                    )
                }
                ConfirmButton(pendingCount, onConfirm, hint)
            }
        }
    }
}

/** Progress bar with "Sorted X of Y". */
@Composable
fun MainProgress(decided: Int, total: Int, progress: Float) {
    val colors = SgTheme.colors
    val shape = RoundedCornerShape(SgRadius.Progress)
    Column(
        Modifier.semantics(mergeDescendants = true) {}.testTag("progress"),
        verticalArrangement = Arrangement.spacedBy(SgSpacing.Small)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(SgSize.ProgressHeight)
                .sgSurface(shape, colors.surface, SgBorder.Chip, colors.ink)
                .clip(shape)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .background(colors.ink, CircleShape)
            )
        }
        Text(
            stringResource(R.string.main_progress, Formatters.count(decided), Formatters.count(total)),
            style = SgTextStyle.Small.toTextStyle(),
            color = colors.textSecondary
        )
    }
}

/** Delete, undo and Keep. */
@Composable
fun MainBottomBar(enabled: Boolean, canUndo: Boolean, onDelete: () -> Unit, onUndo: () -> Unit, onKeep: () -> Unit) {
    Row(
        Modifier.padding(end = SgShadow.Medium.x),
        horizontalArrangement = Arrangement.spacedBy(SgSpacing.Gap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SgButton(
            stringResource(R.string.main_delete),
            SgButtonKind.Delete,
            onDelete,
            Modifier.weight(1f).testTag("deleteButton"),
            SgIcon.ArrowLeft,
            enabled = enabled
        )
        UndoButton(canUndo, onUndo)
        SgButton(
            stringResource(R.string.main_keep),
            SgButtonKind.Keep,
            onKeep,
            Modifier.weight(1f).testTag("keepButton"),
            SgIcon.ArrowRight,
            SgIconPlacement.Trailing,
            enabled = enabled
        )
    }
}

/** Round button that brings back the previous card. */
@Composable
private fun UndoButton(enabled: Boolean, onClick: () -> Unit) {
    val colors = SgTheme.colors
    val label = stringResource(R.string.a11y_undo)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = if (pressed) SgShadow.Medium.x / 2 else 0.dp
    Box(
        Modifier
            .size(SgSize.ConfirmButton)
            .offset(x = press, y = press)
            .alpha(if (enabled) 1f else SgMotion.DisabledOpacity)
            .sgSurface(CircleShape, colors.surface, SgBorder.CircleButton, colors.ink, SgShadow.Medium, colors.ink)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .testTag("undoButton"),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(SgIcon.Undo.res), null, tint = colors.text, modifier = Modifier.size(SgSize.IconLarge))
    }
}

/** Small red trash button that opens the review sheet; shows the number of marked items. */
@Composable
private fun ConfirmButton(count: Int, onClick: () -> Unit, hint: HintFrame?) {
    val colors = SgTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = if (pressed) SgShadow.Medium.x / 2 else 0.dp
    val label =
        if (count > 0) {
            stringResource(R.string.a11y_confirm_deletion, Formatters.count(count))
        } else {
            stringResource(R.string.a11y_confirm_deletion_empty)
        }
    Box(
        Modifier
            .size(SgSize.IconButton)
            .offset(x = press, y = press)
            .graphicsLayer {
                val scale = hint?.buttonScale ?: 1f
                scaleX = scale
                scaleY = scale
            }
    ) {
        if (hint != null && hint.glowOpacity > 0f) {
            // The hint's glow ring grows out of the button and fades.
            Box(
                Modifier
                    .align(Alignment.Center)
                    .requiredSize(SgSize.IconButton + SgBorder.GlowRing * 2)
                    .graphicsLayer {
                        scaleX = hint.glowScale
                        scaleY = hint.glowScale
                        alpha = hint.glowOpacity
                    }.border(SgBorder.GlowRing, colors.ringGlow, CircleShape)
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .sgSurface(CircleShape, SgAccent.Delete, SgBorder.Chip, SgAccent.OnAccent)
                .clip(CircleShape)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label }
                .testTag("confirmButton"),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(SgIcon.Trash.res), null, tint = SgAccent.OnAccent, modifier = Modifier.size(SgSize.Icon))
        }
        if (count > 0) {
            SgFontScaleCap(max = 1f) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = SgSpacing.Small, y = -SgSpacing.Small)
                        .defaultMinSize(minWidth = SgSize.Badge * 0.8f, minHeight = SgSize.Badge * 0.8f)
                        .sgSurface(CircleShape, SgAccent.Lime, SgBorder.Chip, SgAccent.OnAccent)
                        .padding(horizontal = SgSpacing.Xsmall),
                    contentAlignment = Alignment.Center
                ) {
                    Text(Formatters.count(count), style = SgTextStyle.Badge.toTextStyle(), color = SgAccent.OnAccent, maxLines = 1)
                }
            }
        }
    }
}
