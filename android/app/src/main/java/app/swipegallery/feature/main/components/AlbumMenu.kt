package app.swipegallery.feature.main.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import app.swipegallery.R
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgFixed
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgRadius
import app.swipegallery.designsystem.generated.SgShadow
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.rememberReduceMotion
import app.swipegallery.designsystem.sgSurface
import app.swipegallery.designsystem.toTextStyle
import app.swipegallery.domain.format.Formatters
import app.swipegallery.domain.model.Album
import app.swipegallery.domain.model.AlbumRef
import app.swipegallery.feature.common.PrivacyPolicyLink

private const val MENU_IN_SCALE = 0.92f
private const val MENU_IN_MILLIS = 160

/**
 * Dropdown of albums with a light scrim behind it; tapping the scrim or Back closes it.
 * [buttonBounds] is the album button in this layout's coordinates.
 */
@Composable
fun AlbumMenu(
    albums: List<Album>,
    selected: AlbumRef,
    buttonBounds: Rect,
    title: @Composable (AlbumRef) -> String,
    onSelect: (AlbumRef) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val reduceMotion = rememberReduceMotion()
    val shown = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(MENU_IN_MILLIS)) }
    val closeLabel = stringResource(R.string.a11y_close_menu)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(SgFixed.MenuScrim)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClose)
                .semantics { contentDescription = closeLabel }
        )
        val density = LocalDensity.current
        val top = buttonBounds.bottom + with(density) { SgSpacing.Small.toPx() }
        val maxHeight = with(density) { (constraints.maxHeight - top).toDp() } - SgSpacing.ScreenBottom
        Column(
            Modifier
                .offset { IntOffset(buttonBounds.left.toInt(), top.toInt()) }
                .graphicsLayer {
                    val scale = MENU_IN_SCALE + (1f - MENU_IN_SCALE) * shown.value
                    scaleX = scale
                    scaleY = scale
                    alpha = shown.value
                    transformOrigin = TransformOrigin(0f, 0f)
                }.width(SgSize.MenuWidth)
                .heightIn(max = maxHeight.coerceAtLeast(SgSize.MenuItemHeight))
                .sgSurface(RoundedCornerShape(SgRadius.Menu), SgTheme.colors.surface, SgBorder.Card, SgTheme.colors.ink, SgShadow.Large)
                .clip(RoundedCornerShape(SgRadius.Menu))
                .verticalScroll(rememberScrollState())
                .padding(SgSpacing.MenuPadding),
            verticalArrangement = Arrangement.spacedBy(SgSpacing.Tiny)
        ) {
            albums.forEach { album ->
                AlbumRow(album, title(album.ref), album.ref == selected) { onSelect(album.ref) }
            }
            PrivacyPolicyLink(Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun AlbumRow(album: Album, title: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = SgTheme.colors
    val shape = RoundedCornerShape(SgRadius.MenuItem)
    val foreground = if (isSelected) SgAccent.OnAccent else colors.text
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = SgSize.MenuItemHeight)
            .clip(shape)
            .then(if (isSelected) Modifier.background(SgAccent.Lime).border(SgBorder.Chip, SgAccent.OnAccent, shape) else Modifier)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(start = SgSpacing.SmallPlus, end = SgSpacing.Medium, top = SgSpacing.Small, bottom = SgSpacing.Small),
        horizontalArrangement = Arrangement.spacedBy(SgSpacing.Medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(SgSize.IconMedium), contentAlignment = Alignment.Center) {
            if (isSelected) Icon(painterResource(SgIcon.Check.res), null, tint = foreground, modifier = Modifier.size(SgSize.Icon))
        }
        Text(
            title,
            style = SgTextStyle.AlbumName.toTextStyle(),
            color = foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            Formatters.count(album.count),
            style = SgTextStyle.Caption.toTextStyle(),
            color = if (isSelected) SgAccent.OnAccent else colors.textSecondary,
            maxLines = 1
        )
    }
}
