package app.swipegallery.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgShadow
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.sgSurface

/** Round 44×44 icon button on the themed surface (✕, sound…). */
@Composable
fun SgIconButton(
    icon: SgIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fill: Color = SgTheme.colors.surface,
    tint: Color = SgTheme.colors.text,
    borderColor: Color = SgTheme.colors.ink
) {
    Box(
        modifier =
        modifier
            .size(SgSize.IconButton)
            .sgSurface(CircleShape, fill, SgBorder.Chip, borderColor)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon.res), contentDescription = null, tint = tint, modifier = Modifier.size(SgSize.Icon))
    }
}

/**
 * Round "sticker" badge used on state screens.
 * [foreground] colors the icon and the border; `SgTheme.colors.ink` on the theme surface.
 */
@Composable
fun SgBadgeCircle(icon: SgIcon, fill: Color, modifier: Modifier = Modifier, foreground: Color = SgAccent.OnAccent) {
    Box(
        modifier =
        modifier
            .size(SgSize.DoneCircle)
            .sgSurface(
                shape = CircleShape,
                fill = fill,
                border = SgBorder.CircleButton,
                borderColor = foreground,
                shadow = SgShadow.Circle,
                shadowColor = SgTheme.colors.ink
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon.res),
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(SgSize.BadgeIcon)
        )
    }
}
