package app.swipegallery.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp

/**
 * The design's "sticker" surface: an optional hard shadow (same shape, offset, no blur),
 * then the fill and the ink border.
 */
fun Modifier.sgSurface(
    shape: Shape,
    fill: Color,
    border: Dp,
    borderColor: Color,
    shadow: SgHardShadow? = null,
    shadowColor: Color = borderColor
): Modifier = this
    .then(if (shadow != null) Modifier.hardShadow(shape, shadow, shadowColor) else Modifier)
    .background(fill, shape)
    .border(border, borderColor, shape)

fun Modifier.hardShadow(shape: Shape, shadow: SgHardShadow, color: Color): Modifier = drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    translate(left = shadow.x.toPx(), top = shadow.y.toPx()) {
        drawOutline(outline, color)
    }
}
