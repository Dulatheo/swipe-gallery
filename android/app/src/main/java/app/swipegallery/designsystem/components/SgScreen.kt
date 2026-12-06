package app.swipegallery.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.toTextStyle

/** Screen container: themed background (`null` to draw over what is behind), safe area and the standard insets. */
@Composable
fun SgScreen(background: Color? = SgTheme.colors.background, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .then(if (background != null) Modifier.background(background) else Modifier)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = SgSpacing.ScreenSide, end = SgSpacing.ScreenSide, bottom = SgSpacing.ScreenBottom),
        verticalArrangement = Arrangement.spacedBy(SgSpacing.Gap),
        content = content
    )
}

data class SgStateAction(
    val title: String,
    val kind: SgButtonKind = SgButtonKind.Primary,
    val icon: SgIcon? = null,
    val onClick: () -> Unit
)

/** Shared layout for full-screen states: onboarding, no access, empty album. */
@Composable
fun SgStateScreen(
    title: String,
    message: String?,
    badge: @Composable () -> Unit,
    primary: SgStateAction?,
    secondary: SgStateAction? = null,
    extra: @Composable ColumnScope.() -> Unit = {}
) {
    SgScreen {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SgSpacing.Gap, Alignment.CenterVertically)
        ) {
            Spacer(Modifier.heightIn(min = SgSpacing.Gap))
            badge()
            Text(
                text = title,
                style = SgTextStyle.Title.toTextStyle(),
                color = SgTheme.colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            if (message != null) {
                Text(
                    text = message,
                    style = SgTextStyle.Body.toTextStyle(),
                    color = SgTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
            extra()
        }
        listOfNotNull(primary, secondary).forEach { action ->
            SgWideButton(action.title, action.kind, action.onClick, action.icon)
        }
    }
}
