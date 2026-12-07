package app.swipegallery.app.demo

import android.app.Application
import android.content.Intent
import app.swipegallery.app.AppContainer
import coil3.ComponentRegistry

/** Release builds have no demo library. */
object DemoHooks {
    @Suppress("UnusedParameter")
    fun container(intent: Intent, application: Application): AppContainer? = null

    @Suppress("UnusedParameter")
    fun addImageComponents(builder: ComponentRegistry.Builder) = Unit
}
