package app.swipegallery.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.swipegallery.R
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.components.SgStateAction
import app.swipegallery.designsystem.components.SgStateScreen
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

/** First launch: explains the idea and asks for photo access. */
@Composable
fun OnboardingScreen(onRequestAccess: () -> Unit) {
    SgStateScreen(
        title = stringResource(R.string.onboarding_title),
        message = null,
        badge = { OnboardingIllustration() },
        primary = SgStateAction(stringResource(R.string.onboarding_cta), icon = SgIcon.ArrowRight, onClick = onRequestAccess)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = SgSpacing.Medium),
            verticalArrangement = Arrangement.spacedBy(SgSpacing.Gap)
        ) {
            OnboardingPoint(SgIcon.ArrowLeft, SgAccent.Delete, stringResource(R.string.onboarding_swipe))
            OnboardingPoint(SgIcon.Undo, null, stringResource(R.string.onboarding_undo))
            OnboardingPoint(SgIcon.Check, SgAccent.Lime, stringResource(R.string.onboarding_safe))
            OnboardingPoint(SgIcon.Shield, SgAccent.Keep, stringResource(R.string.onboarding_privacy))
        }
    }
}

@Composable
private fun OnboardingPoint(icon: SgIcon, accent: Color?, text: String) {
    val colors = SgTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(SgSpacing.Gap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier =
            Modifier
                .size(SgSize.IconButton)
                .sgSurface(CircleShape, accent ?: colors.surface, SgBorder.Chip, if (accent != null) SgAccent.OnAccent else colors.ink),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(icon.res),
                contentDescription = null,
                tint = if (accent != null) SgAccent.OnAccent else colors.text,
                modifier = Modifier.size(SgSize.Icon)
            )
        }
        Text(text, style = SgTextStyle.AlertBody.toTextStyle(), color = colors.text)
    }
}

/** A photo "sticker" with the two decision tags, as on the app icon idea. */
@Composable
private fun OnboardingIllustration() {
    Box(
        modifier = Modifier.height(ILLUSTRATION_HEIGHT.dp).fillMaxWidth().clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        StickerCard(Modifier.offset(x = (-18).dp).rotate(-8f))
        StickerCard(Modifier.offset(x = 14.dp).rotate(6f))
    }
}

@Composable
private fun StickerCard(modifier: Modifier) {
    val colors = SgTheme.colors
    Column(
        modifier =
        modifier
            .size(width = 118.dp, height = 140.dp)
            .sgSurface(RoundedCornerShape(SgRadius.InfoPanel), colors.surface, SgBorder.Card, colors.ink, SgShadow.Large)
            .padding(SgSpacing.Gap)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(SgSpacing.Small)) {
            Tag(SgIcon.ArrowLeft, SgAccent.Delete)
            Tag(SgIcon.ArrowRight, SgAccent.Keep)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(72.dp, SgBorder.CircleButton).sgSurface(CircleShape, colors.ink, 0.dp, colors.ink))
        Spacer(Modifier.height(SgSpacing.Medium))
        Box(Modifier.size(48.dp, SgBorder.CircleButton).sgSurface(CircleShape, colors.ink, 0.dp, colors.ink))
    }
}

@Composable
private fun Tag(icon: SgIcon, fill: Color) {
    Box(
        modifier =
        Modifier
            .size(30.dp)
            .sgSurface(RoundedCornerShape(SgRadius.Progress + 3.dp), fill, SgBorder.Chip, SgAccent.OnAccent),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon.res), contentDescription = null, tint = SgAccent.OnAccent, modifier = Modifier.width(16.dp))
    }
}

private const val ILLUSTRATION_HEIGHT = 170
