package design // замените на пакет модуля вашего Android-приложения

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// SwipeGallery · стиль «E · Яркий счёт». Значения см. в design-tokens.json.

/** Акценты, одинаковые в обеих темах. Текст на них всегда OnAccent. */
object SgAccent {
    val Lime = Color(0xFFC6F432)
    val Delete = Color(0xFFFF7A45)
    val Keep = Color(0xFF22C55E)
    val OnAccent = Color(0xFF1A1A1A)
}

/** Цвета, одинаковые в обеих темах. */
object SgFixed {
    val InfoPanelBackground = Color(0xFFFFFFFF)
    val InfoPanelText = Color(0xFF1A1A1A)
    val InfoPanelTextSecondary = Color(0xFF4A453D)
    val InfoPanelTrack = Color(0xFFE5E0D6)
    val Favorite = Color(0xFFE11D48)
    val SwipeKeepOverlay = Color(0x6122C55E)    // 38%
    val SwipeDeleteOverlay = Color(0x61EF4444)  // 38%
    val SwipeDeleteStamp = Color(0xFFEF4444)
    val AlertScrim = Color(0x8C0A0814)          // 55%
    val MenuScrim = Color(0x470A0814)           // 28%
    val Confetti = listOf(
        Color(0xFFC6F432), Color(0xFFFF7A45), Color(0xFF22C55E),
        Color(0xFF2A62F0), Color(0xFFFFFFFF), Color(0xFFFFD23F)
    )
}

/** Цвета, зависящие от темы. */
data class SgColors(
    val background: Color,
    val surface: Color,
    val text: Color,
    val textSecondary: Color,
    val ink: Color,          // обводки и жёсткие тени
    val ringGlow: Color,
    val sheetBackdrop: Color,
    val sheetGrabber: Color
)

val SgLightColors = SgColors(
    background = Color(0xFFFFF6E6),
    surface = Color(0xFFFFFFFF),
    text = Color(0xFF1A1A1A),
    textSecondary = Color(0xFF5C554A),
    ink = Color(0xFF1A1A1A),
    ringGlow = Color(0xFF65A30D),
    sheetBackdrop = Color(0xFF5E574C),
    sheetGrabber = Color(0xFFB8AF9F)
)

val SgDarkColors = SgColors(
    background = Color(0xFF15131F),
    surface = Color(0xFF221F30),
    text = Color(0xFFF5F1E8),
    textSecondary = Color(0xFFBDB6C9),
    ink = Color(0xFFF5F1E8),
    ringGlow = Color(0xFFC6F432),
    sheetBackdrop = Color(0xFF07060B),
    sheetGrabber = Color(0xFF5A5470)
)

val LocalSgColors = staticCompositionLocalOf { SgLightColors }

object SgMetric {
    // Обводки
    val BorderCard = 2.5.dp
    val BorderChip = 2.dp
    val BorderCircleButton = 3.dp
    // Жёсткие тени (без размытия): смещение вправо-вниз
    val ShadowLarge = 6.dp
    val ShadowMedium = 4.dp
    val ShadowCircle = 5.dp
    // Радиусы
    val RadiusPill = 22.dp
    val RadiusButton = 18.dp
    val RadiusMediaCard = 24.dp
    val RadiusInfoPanel = 16.dp
    val RadiusSheetTop = 28.dp
    val RadiusGridCell = 14.dp
    val RadiusAlert = 24.dp
    // Размеры
    val TouchMin = 44.dp
    val ChipHeight = 44.dp
    val ButtonHeight = 58.dp
    val ConfirmButton = 62.dp
    val ProgressHeight = 10.dp
    // Отступы
    val ScreenSide = 18.dp
    val Gap = 12.dp
    val GridGap = 10.dp
}

// Шрифты Unbounded (display) и Rubik (body) положите в res/font и опишите FontFamily в теме приложения.
