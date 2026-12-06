package app.swipegallery.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import app.swipegallery.R

private val weights = listOf(500, 600, 700, 800)

@OptIn(ExperimentalTextApi::class)
private fun variableFamily(resId: Int) = FontFamily(
    weights.map { weight ->
        Font(
            resId = resId,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight))
        )
    }
)

/** Bundled variable fonts (SIL OFL), see design/fonts. */
object SgFonts {
    val Display = variableFamily(R.font.unbounded)
    val Body = variableFamily(R.font.rubik)
}

fun SgTypeStyle.toTextStyle(): TextStyle = TextStyle(
    fontFamily = if (role == SgFontFamilyRole.Display) SgFonts.Display else SgFonts.Body,
    fontWeight = FontWeight(weight),
    fontSize = size
)

/** Caps the user's font scale in dense places (buttons, chips) so the layout does not break. */
@Composable
fun SgFontScaleCap(max: Float = MAX_DENSE_FONT_SCALE, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val capped = Density(density.density, density.fontScale.coerceAtMost(max))
    CompositionLocalProvider(LocalDensity provides capped, content = content)
}

const val MAX_DENSE_FONT_SCALE = 1.3f
