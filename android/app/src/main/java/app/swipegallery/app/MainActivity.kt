package app.swipegallery.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.swipegallery.app.demo.DemoHooks
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.feature.root.RootRoute
import app.swipegallery.feature.root.RootViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = DemoHooks.container(intent, application) ?: (application as SwipeGalleryApplication).container
        hostConsentDialogs(container)
        val factory = viewModelFactory { initializer { RootViewModel(container.permission) } }
        val mainFactory = viewModelFactory { initializer { container.makeMainViewModel() } }
        val reviewFactory = viewModelFactory { initializer { container.makeReviewViewModel() } }
        setContent {
            SgTheme {
                RootRoute(viewModel(factory = factory), mainFactory, reviewFactory)
            }
        }
    }

    /** Shows the system "Allow deleting…" dialogs requested by the data layer and reports the answer back. */
    private fun hostConsentDialogs(container: AppContainer) {
        val launcher =
            registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
                container.consent.onResult(result.resultCode == Activity.RESULT_OK)
            }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.consent.pending.collect { sender ->
                    try {
                        launcher.launch(IntentSenderRequest.Builder(sender).build())
                    } catch (e: ActivityNotFoundException) {
                        container.consent.onResult(false)
                    }
                }
            }
        }
    }
}
