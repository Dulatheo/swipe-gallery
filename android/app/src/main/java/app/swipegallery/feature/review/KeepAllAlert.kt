package app.swipegallery.feature.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import app.swipegallery.R
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.components.SgButton
import app.swipegallery.designsystem.components.SgButtonKind
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgFixed
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgRadius
import app.swipegallery.designsystem.generated.SgShadow
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.sgSurface
import app.swipegallery.designsystem.toTextStyle
import app.swipegallery.domain.format.Formatters

/** "Keep all N?" card over a dark scrim. */
@Composable
fun KeepAllAlert(count: Int, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val colors = SgTheme.colors
    val title = stringResource(R.string.keep_alert_title, Formatters.count(count))
    Box(
        Modifier
            .fillMaxSize()
            .background(SgFixed.AlertScrim)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onCancel)
            .clearAndSetSemantics {}
    )
    Box(Modifier.fillMaxSize().padding(SgSpacing.ScreenSide), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .widthIn(max = SgSize.AlertMaxWidth)
                .sgSurface(RoundedCornerShape(SgRadius.Alert), colors.surface, SgBorder.Card, colors.ink, SgShadow.Large)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {})
                .padding(SgSpacing.AlertPadding)
                .semantics { paneTitle = title },
            verticalArrangement = Arrangement.spacedBy(SgSpacing.SheetGap)
        ) {
            Box(
                Modifier
                    .size(SgSize.AlertIcon)
                    .sgSurface(CircleShape, SgAccent.Keep, SgBorder.Card, SgAccent.OnAccent),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(SgIcon.Undo.res), null, tint = SgAccent.OnAccent, modifier = Modifier.size(SgSize.Icon))
            }
            Text(title, style = SgTextStyle.AlertTitle.toTextStyle(), color = colors.text, modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.keep_alert_body), style = SgTextStyle.AlertBody.toTextStyle(), color = colors.textSecondary)
            Column(
                Modifier.fillMaxWidth().padding(top = SgSpacing.Xsmall, end = SgShadow.Medium.x),
                verticalArrangement = Arrangement.spacedBy(SgSpacing.Medium)
            ) {
                SgButton(
                    stringResource(R.string.keep_alert_confirm),
                    SgButtonKind.Keep,
                    onConfirm,
                    Modifier.fillMaxWidth(),
                    height = SgSize.AlertButtonHeight,
                    radius = SgRadius.AlertButton
                )
                SgButton(
                    stringResource(R.string.keep_alert_cancel),
                    SgButtonKind.Outline,
                    onCancel,
                    Modifier.fillMaxWidth(),
                    height = SgSize.AlertButtonHeight,
                    radius = SgRadius.AlertButton
                )
            }
        }
    }
}
