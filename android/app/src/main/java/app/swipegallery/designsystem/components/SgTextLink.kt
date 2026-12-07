package app.swipegallery.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.toTextStyle

/** Underlined text button for secondary actions ("Open Settings", "Privacy policy"). */
@Composable
fun SgTextLink(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = SgTextStyle.Button.toTextStyle().copy(textDecoration = TextDecoration.Underline),
        color = SgTheme.colors.text,
        modifier =
        modifier
            .defaultMinSize(minHeight = SgSize.TouchMin)
            .clickable(role = Role.Button, onClick = onClick)
    )
}
