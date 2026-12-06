package app.swipegallery.app

import android.app.Application

class SwipeGalleryApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
