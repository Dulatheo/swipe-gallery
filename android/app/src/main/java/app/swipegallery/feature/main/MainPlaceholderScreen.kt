package app.swipegallery.feature.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.swipegallery.R
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.components.SgButton
import app.swipegallery.designsystem.components.SgButtonKind
import app.swipegallery.designsystem.components.SgIconPlacement
import app.swipegallery.designsystem.components.SgPill
import app.swipegallery.designsystem.components.SgScreen
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgBorder
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgRadius
import app.swipegallery.designsystem.generated.SgShadow
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.generated.SgSpacing
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.sgSurface
import app.swipegallery.designsystem.toTextStyle

/** Temporary main screen for stage 1: the layout skeleton with design components. Replaced in stage 2. */
@Composable
fun MainPlaceholderScreen() {
    val colors = SgTheme.colors
    SgScreen {
        Row(Modifier.fillMaxWidth().padding(top = SgSpacing.Gap)) {
            SgPill {
                Text(stringResource(R.string.album_all), style = SgTextStyle.AlbumName.toTextStyle(), color = colors.text)
                Icon(painterResource(SgIcon.ChevronDown.res), null, tint = colors.text, modifier = Modifier.size(SgSize.IconSmall))
            }
            Spacer(Modifier.weight(1f))
            SgPill(fill = SgAccent.Lime, borderColor = SgAccent.OnAccent) {
                Text("0 " + stringResource(R.string.units_mb), style = SgTextStyle.ChipNumber.toTextStyle(), color = SgAccent.OnAccent)
                Text(stringResource(R.string.main_freed_label), style = SgTextStyle.Caption.toTextStyle(), color = SgAccent.OnAccent)
            }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(end = SgShadow.Large.x)
                .sgSurface(RoundedCornerShape(SgRadius.MediaCard), colors.surface, SgBorder.Card, colors.ink, SgShadow.Large)
        )
        Row(Modifier.padding(end = SgShadow.Medium.x), horizontalArrangement = Arrangement.spacedBy(SgSpacing.Gap)) {
            SgButton(stringResource(R.string.main_delete), SgButtonKind.Delete, {}, Modifier.weight(1f), SgIcon.ArrowLeft)
            SgButton(
                stringResource(R.string.main_keep),
                SgButtonKind.Keep,
                {},
                Modifier.weight(1f),
                SgIcon.ArrowRight,
                SgIconPlacement.Trailing
            )
        }
    }
}
