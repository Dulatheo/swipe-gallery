package app.swipegallery.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

enum class SgButtonKind { Delete, Keep, Primary, Outline }

enum class SgIconPlacement { Leading, Trailing }

/** The big rounded action button (Delete, Keep, Continue…). */
@Composable
fun SgButton(
    title: String,
    kind: SgButtonKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: SgIcon? = null,
    iconPlacement: SgIconPlacement = SgIconPlacement.Leading,
    enabled: Boolean = true,
    height: Dp = SgSize.ButtonHeight,
    radius: Dp = SgRadius.Button
) {
    val colors = SgTheme.colors
    val fill =
        when (kind) {
            SgButtonKind.Delete -> SgAccent.Delete
            SgButtonKind.Keep -> SgAccent.Keep
            SgButtonKind.Primary -> SgAccent.Lime
            SgButtonKind.Outline -> Color.Transparent
        }
    val foreground = if (kind == SgButtonKind.Outline) colors.text else SgAccent.OnAccent
    val border = if (kind == SgButtonKind.Outline) colors.ink else SgAccent.OnAccent
    val shape = RoundedCornerShape(radius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = if (pressed) SgShadow.Medium.x / 2 else 0.dp

    Row(
        modifier =
        modifier
            .defaultMinSize(minHeight = height)
            .offset(x = press, y = press)
            .alpha(if (enabled) 1f else SgMotion.DisabledOpacity)
            .sgSurface(
                shape = shape,
                fill = fill,
                border = SgBorder.Card,
                borderColor = border,
                shadow = if (kind == SgButtonKind.Outline) null else SgShadow.Medium,
                shadowColor = colors.ink
            ).clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ).padding(horizontal = SgSpacing.Medium),
        horizontalArrangement = Arrangement.spacedBy(SgSpacing.Small, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null && iconPlacement == SgIconPlacement.Leading) ButtonIcon(icon, foreground)
        SgFontScaleCap {
            // Like iOS minimumScaleFactor: a title that does not fit shrinks to 80 %, then ends with "…".
            val base = SgTextStyle.Button.toTextStyle()
            var shrink by remember(title) { mutableFloatStateOf(1f) }
            Text(
                text = title,
                style = base.copy(fontSize = base.fontSize * shrink),
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout ->
                    if (layout.hasVisualOverflow && shrink > MIN_TITLE_SHRINK) {
                        shrink = (shrink - TITLE_SHRINK_STEP).coerceAtLeast(MIN_TITLE_SHRINK)
                    }
                },
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        if (icon != null && iconPlacement == SgIconPlacement.Trailing) ButtonIcon(icon, foreground)
    }
}

@Composable
private fun ButtonIcon(icon: SgIcon, tint: Color) {
    Icon(
        painter = painterResource(icon.res),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(SgSize.Icon)
    )
}

/** Full-width variant used at the bottom of screens. */
@Composable
fun SgWideButton(
    title: String,
    kind: SgButtonKind,
    onClick: () -> Unit,
    icon: SgIcon? = null,
    iconPlacement: SgIconPlacement = SgIconPlacement.Trailing
) {
    SgButton(
        title = title,
        kind = kind,
        onClick = onClick,
        icon = icon,
        iconPlacement = iconPlacement,
        modifier = Modifier.fillMaxWidth().padding(end = SgShadow.Medium.x)
    )
}

private const val MIN_TITLE_SHRINK = 0.8f
private const val TITLE_SHRINK_STEP = 0.05f
