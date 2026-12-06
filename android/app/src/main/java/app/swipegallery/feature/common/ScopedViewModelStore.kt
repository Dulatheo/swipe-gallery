package app.swipegallery.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

/**
 * A view model store that lives exactly as long as this point of the composition,
 * for overlays (like the review sheet) that need a fresh view model each time they are shown.
 */
@Composable
fun rememberScopedViewModelStoreOwner(): ViewModelStoreOwner {
    val owner =
        remember {
            object : ViewModelStoreOwner {
                override val viewModelStore = ViewModelStore()
            }
        }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    return owner
}
