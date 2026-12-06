package app.swipegallery.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.sgSurface

/** 44 dp pill used for the album button and the "freed" chip. */
@Composable
fun SgPill(
    modifier: Modifier = Modifier,
    fill: Color = SgTheme.colors.surface,
    borderColor: Color = SgTheme.colors.ink,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier =
        modifier
            .defaultMinSize(minHeight = SgSize.ChipHeight)
            .sgSurface(CircleShape, fill, SgBorder.Chip, borderColor)
            .padding(horizontal = SgSpacing.Gap + SgBorder.Chip),
        horizontalArrangement = Arrangement.spacedBy(SgSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
