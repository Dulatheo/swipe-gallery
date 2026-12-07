package app.swipegallery.app.demo

import android.app.Application
import android.content.Intent
import app.swipegallery.app.AppContainer
import app.swipegallery.data.deletion.UserConsentBridge
import app.swipegallery.data.image.CoilImagePrefetcher
import app.swipegallery.domain.LibraryAccess
import app.swipegallery.domain.model.Decision
import app.swipegallery.domain.model.DecisionState
import coil3.ComponentRegistry

/**
 * A generated library for UI tests, screenshots and load tests. Debug builds only.
 *
 * Intent extras (e.g. `adb shell am start -n com.swipe.gallery.app/app.swipegallery.app.MainActivity --ez demo true --ei demoCount 50000`):
 * - `demo` turns it on;
 * - `demoCount` number of items (default 24; every fifth is a video);
 * - `demoAccess` `Full` (default), `Limited`, `Denied` or `NotDetermined`;
 * - `demoPending` marks the first N items for deletion;
 * - `demoHint` plays the first-launch hint;
 * - `demoAlbums` adds a folder "Trips" with 6 items (folders are never empty on Android);
 * - `demoRun` any string; a new value starts from a fresh library (UI tests).
 */
object DemoHooks {
    private var cached: Pair<DemoConfig, AppContainer>? = null

    /** The same container survives activity recreation (rotation, dark mode) for the same extras. */
    fun container(intent: Intent, application: Application): AppContainer? {
        if (!intent.getBooleanExtra("demo", false)) return null
        val config =
            DemoConfig(
                count = intent.getIntExtra("demoCount", DEFAULT_COUNT),
                access = intent.getStringExtra("demoAccess")?.let(LibraryAccess::valueOf) ?: LibraryAccess.Full,
                pending = intent.getIntExtra("demoPending", 0),
                hint = intent.getBooleanExtra("demoHint", false),
                albums = intent.getBooleanExtra("demoAlbums", false),
                run = intent.getStringExtra("demoRun")
            )
        cached?.let { (cachedConfig, container) -> if (cachedConfig == config) return container }
        return makeContainer(config, application).also { cached = config to it }
    }

    fun addImageComponents(builder: ComponentRegistry.Builder) {
        builder.add(DemoImageFetcher.Factory())
    }

    private fun makeContainer(config: DemoConfig, application: Application): AppContainer {
        val library = DemoLibrary(config.count, config.albums)
        val decisions =
            (0 until minOf(config.pending, config.count)).map {
                Decision(it.toLong(), DecisionState.PendingDelete, System.currentTimeMillis())
            }
        return AppContainer(
            permission = DemoPermission(config.access),
            library = library,
            consent = UserConsentBridge(),
            deleter = DemoDeleter(library),
            prefetcher = CoilImagePrefetcher(application),
            preferences = { DemoPreferences(hintShown = !config.hint) },
            store = { DemoDecisionStore(decisions) }
        )
    }

    private const val DEFAULT_COUNT = 24
}

private data class DemoConfig(
    val count: Int,
    val access: LibraryAccess,
    val pending: Int,
    val hint: Boolean,
    val albums: Boolean,
    val run: String?
)
