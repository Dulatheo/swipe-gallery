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

/** Round "sticker" badge used on state screens. */
@Composable
fun SgBadgeCircle(icon: SgIcon, fill: Color, modifier: Modifier = Modifier) {
    Box(
        modifier =
        modifier
            .size(SgSize.DoneCircle)
            .sgSurface(
                shape = CircleShape,
                fill = fill,
                border = SgBorder.CircleButton,
                borderColor = SgAccent.OnAccent,
                shadow = SgShadow.Circle,
                shadowColor = SgTheme.colors.ink
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon.res),
            contentDescription = null,
            tint = SgAccent.OnAccent,
            modifier = Modifier.size(SgSize.IconLarge * BADGE_ICON_SCALE)
        )
    }
}

private const val BADGE_ICON_SCALE = 1.4f
