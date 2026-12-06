package app.swipegallery.feature.root

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.swipegallery.feature.main.MainRoute
import app.swipegallery.feature.onboarding.OnboardingScreen
import app.swipegallery.feature.permission.PermissionScreen
import app.swipegallery.feature.permission.PermissionScreenKind

@Composable
fun RootRoute(viewModel: RootViewModel, mainFactory: ViewModelProvider.Factory, reviewFactory: ViewModelProvider.Factory) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            viewModel.onAction(RootAction.PermissionResult)
        }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onAction(RootAction.Resumed) }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is RootEffect.RequestPermissions -> launcher.launch(effect.permissions)
                RootEffect.OpenAppSettings ->
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
            }
        }
    }

    when (screen) {
        RootScreen.Onboarding -> OnboardingScreen(onRequestAccess = { viewModel.onAction(RootAction.RequestAccess) })
        RootScreen.Denied -> PermissionScreen(PermissionScreenKind.Denied, viewModel::onAction)
        RootScreen.Limited -> PermissionScreen(PermissionScreenKind.Limited, viewModel::onAction)
        RootScreen.Main -> MainRoute(viewModel(factory = mainFactory), reviewFactory)
    }
}
