package app.swipegallery.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import app.swipegallery.R
import app.swipegallery.designsystem.components.SgTextLink

/** App Store and Google Play require the privacy policy to be reachable inside the app. */
const val PRIVACY_POLICY_URL = "https://github.com/Dulatheo/swipe-gallery/blob/main/docs/PRIVACY.md"

/** Opens the privacy policy in the browser. */
@Composable
fun PrivacyPolicyLink(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    SgTextLink(
        title = stringResource(R.string.links_privacy_policy),
        // No browser installed: nothing to open, but the app must not crash.
        onClick = { runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) } },
        modifier = modifier
    )
}
