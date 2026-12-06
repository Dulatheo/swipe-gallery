package app.swipegallery.feature.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel

/** Keeps per-overlay view model stores alive across activity recreation. */
class ScopedViewModelStores : ViewModel() {
    private val stores = HashMap<String, ViewModelStore>()

    fun get(key: String): ViewModelStore = stores.getOrPut(key, ::ViewModelStore)

    fun clear(key: String) {
        stores.remove(key)?.clear()
    }

    override fun onCleared() {
        stores.values.forEach(ViewModelStore::clear)
        stores.clear()
    }
}

/**
 * A view model store for an overlay (like the review sheet) that needs a fresh view model each time it is shown.
 * It survives configuration changes (an open system dialog keeps its owner) and is cleared when the overlay leaves.
 */
@Composable
fun rememberScopedViewModelStoreOwner(key: String): ViewModelStoreOwner {
    val stores: ScopedViewModelStores = viewModel()
    val activity = LocalContext.current.findActivity()
    val owner =
        remember(key) {
            object : ViewModelStoreOwner {
                override val viewModelStore = stores.get(key)
            }
        }
    DisposableEffect(key) {
        onDispose { if (activity?.isChangingConfigurations != true) stores.clear(key) }
    }
    return owner
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
