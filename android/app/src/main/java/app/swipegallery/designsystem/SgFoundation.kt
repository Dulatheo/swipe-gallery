package app.swipegallery.designsystem

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

/** A hard shadow: a copy of the shape offset to the bottom-right, never blurred. */
data class SgHardShadow(
    val x: Dp,
    val y: Dp
)

enum class SgFontFamilyRole { Display, Body }

/** A text style from the design type scale. */
data class SgTypeStyle(
    val role: SgFontFamilyRole,
    val size: TextUnit,
    val weight: Int
)
