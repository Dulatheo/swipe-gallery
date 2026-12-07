package app.swipegallery.app

import android.content.Context
import app.swipegallery.data.db.DecisionDatabase
import app.swipegallery.data.db.RoomDecisionStore
import app.swipegallery.data.deletion.MediaStoreDeleter
import app.swipegallery.data.deletion.UserConsentBridge
import app.swipegallery.data.image.CoilImagePrefetcher
import app.swipegallery.data.media.MediaStoreLibrary
import app.swipegallery.data.permission.MediaPermissionProvider
import app.swipegallery.data.preferences.SharedPreferencesStore
import app.swipegallery.domain.DecisionStore
import app.swipegallery.domain.ImagePrefetcher
import app.swipegallery.domain.LibraryPermissionProvider
import app.swipegallery.domain.MediaDeleter
import app.swipegallery.domain.MediaLibrary
import app.swipegallery.domain.Preferences
import app.swipegallery.domain.review.DecisionEngine
import app.swipegallery.feature.main.MainViewModel
import app.swipegallery.feature.review.ReviewViewModel

/**
 * Composition root: builds the object graph once and hands dependencies to view models.
 * Stores and preferences are created on first use (they touch the disk).
 */
class AppContainer(
    val permission: LibraryPermissionProvider,
    private val library: MediaLibrary,
    /** System confirmation dialogs for deletion, shown by the activity. */
    val consent: UserConsentBridge,
    private val deleter: MediaDeleter,
    private val prefetcher: ImagePrefetcher,
    preferences: () -> Preferences,
    store: () -> DecisionStore
) {
    private val preferences by lazy(preferences)

    /** Shared by every screen that reads or changes decisions. */
    val engine by lazy { DecisionEngine(store()) }

    fun makeMainViewModel(): MainViewModel = MainViewModel(library, prefetcher, engine, preferences)

    fun makeReviewViewModel(): ReviewViewModel = ReviewViewModel(library, deleter, engine)

    companion object {
        /** The real graph: MediaStore, Room and the system deletion dialogs. */
        fun create(context: Context): AppContainer {
            val appContext = context.applicationContext
            val consent = UserConsentBridge()
            return AppContainer(
                permission = MediaPermissionProvider(appContext),
                library = MediaStoreLibrary(appContext.contentResolver),
                consent = consent,
                deleter = MediaStoreDeleter(appContext.contentResolver, consent),
                prefetcher = CoilImagePrefetcher(appContext),
                preferences = { SharedPreferencesStore(appContext) },
                store = { RoomDecisionStore(DecisionDatabase.create(appContext).decisionDao()) }
            )
        }
    }
}
