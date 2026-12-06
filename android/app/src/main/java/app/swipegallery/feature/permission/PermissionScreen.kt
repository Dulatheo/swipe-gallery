package app.swipegallery.feature.permission

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import app.swipegallery.R
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.designsystem.components.SgBadgeCircle
import app.swipegallery.designsystem.components.SgButtonKind
import app.swipegallery.designsystem.components.SgStateAction
import app.swipegallery.designsystem.components.SgStateScreen
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgIcon
import app.swipegallery.designsystem.generated.SgSize
import app.swipegallery.designsystem.generated.SgTextStyle
import app.swipegallery.designsystem.toTextStyle
import app.swipegallery.feature.root.RootAction

enum class PermissionScreenKind { Denied, Limited }

/** "No access" and "limited access" states. */
@Composable
fun PermissionScreen(kind: PermissionScreenKind, onAction: (RootAction) -> Unit) {
    when (kind) {
        PermissionScreenKind.Denied ->
            SgStateScreen(
                title = stringResource(R.string.permission_denied_title),
                message = stringResource(R.string.permission_denied_body),
                badge = { SgBadgeCircle(SgIcon.Lock, SgAccent.Delete) },
                primary =
                SgStateAction(stringResource(R.string.permission_open_settings), icon = SgIcon.ArrowRight) {
                    onAction(RootAction.OpenSettings)
                },
                secondary =
                SgStateAction(stringResource(R.string.onboarding_cta), kind = SgButtonKind.Outline) {
                    onAction(RootAction.RequestAccess)
                }
            )
        PermissionScreenKind.Limited ->
            SgStateScreen(
                title = stringResource(R.string.permission_limited_title),
                message = stringResource(R.string.permission_limited_body),
                badge = { SgBadgeCircle(SgIcon.Photos, SgAccent.Lime) },
                primary =
                SgStateAction(stringResource(R.string.permission_continue_limited), SgButtonKind.Keep, SgIcon.ArrowRight) {
                    onAction(RootAction.ContinueWithLimited)
                },
                secondary =
                SgStateAction(stringResource(R.string.permission_select_more), SgButtonKind.Outline) {
                    onAction(RootAction.SelectMorePhotos)
                }
            ) {
                Text(
                    text = stringResource(R.string.permission_open_settings),
                    style = SgTextStyle.Button.toTextStyle().copy(textDecoration = TextDecoration.Underline),
                    color = SgTheme.colors.text,
                    modifier =
                    Modifier
                        .defaultMinSize(minHeight = SgSize.TouchMin)
                        .clickable(role = Role.Button) { onAction(RootAction.OpenSettings) }
                )
            }
    }
}
