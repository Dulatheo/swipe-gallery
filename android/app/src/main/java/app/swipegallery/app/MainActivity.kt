package app.swipegallery.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.swipegallery.designsystem.SgTheme
import app.swipegallery.feature.root.RootRoute
import app.swipegallery.feature.root.RootViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SwipeGalleryApplication).container
        val factory = viewModelFactory { initializer { RootViewModel(container.permission) } }
        val mainFactory = viewModelFactory { initializer { container.makeMainViewModel() } }
        setContent {
            SgTheme {
                RootRoute(viewModel(factory = factory), mainFactory)
            }
        }
    }
}
