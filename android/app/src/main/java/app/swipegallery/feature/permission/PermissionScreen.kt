package app.swipegallery.feature.permission

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.swipegallery.R
import app.swipegallery.designsystem.components.SgBadgeCircle
import app.swipegallery.designsystem.components.SgButtonKind
import app.swipegallery.designsystem.components.SgStateAction
import app.swipegallery.designsystem.components.SgStateScreen
import app.swipegallery.designsystem.components.SgTextLink
import app.swipegallery.designsystem.generated.SgAccent
import app.swipegallery.designsystem.generated.SgIcon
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
                SgTextLink(stringResource(R.string.permission_open_settings), onClick = { onAction(RootAction.OpenSettings) })
            }
    }
}
