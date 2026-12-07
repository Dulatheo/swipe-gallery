package app.swipegallery.app

import android.app.Application
import app.swipegallery.app.demo.DemoHooks
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.video.VideoFrameDecoder

class SwipeGalleryApplication :
    Application(),
    SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer.create(this)
    }

    /** Video previews come from a decoded frame. */
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader
        .Builder(context)
        .components {
            add(VideoFrameDecoder.Factory())
            DemoHooks.addImageComponents(this)
        }
        .build()
}
