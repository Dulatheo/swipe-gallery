package app.swipegallery.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import app.swipegallery.designsystem.generated.SgColors
import app.swipegallery.designsystem.generated.SgDarkColors
import app.swipegallery.designsystem.generated.SgLightColors

val LocalSgColors = staticCompositionLocalOf { SgLightColors }

/** App theme: theme colors follow the system light / dark setting. */
@Composable
fun SgTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) SgDarkColors else SgLightColors
    CompositionLocalProvider(LocalSgColors provides colors, content = content)
}

object SgTheme {
    val colors: SgColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSgColors.current
}
