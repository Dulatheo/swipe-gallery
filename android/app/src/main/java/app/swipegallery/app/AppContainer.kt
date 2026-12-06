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
import app.swipegallery.domain.ImagePrefetcher
import app.swipegallery.domain.LibraryPermissionProvider
import app.swipegallery.domain.MediaDeleter
import app.swipegallery.domain.MediaLibrary
import app.swipegallery.domain.Preferences
import app.swipegallery.domain.review.DecisionEngine
import app.swipegallery.feature.main.MainViewModel
import app.swipegallery.feature.review.ReviewViewModel

/** Composition root: builds the object graph once and hands dependencies to view models. */
class AppContainer(
    context: Context
) {
    private val appContext = context.applicationContext

    val permission: LibraryPermissionProvider = MediaPermissionProvider(appContext)
    private val library: MediaLibrary = MediaStoreLibrary(appContext.contentResolver)

    /** System confirmation dialogs for deletion, shown by the activity. */
    val consent = UserConsentBridge()
    private val deleter: MediaDeleter = MediaStoreDeleter(appContext.contentResolver, consent)
    private val prefetcher: ImagePrefetcher = CoilImagePrefetcher(appContext)
    private val preferences: Preferences by lazy { SharedPreferencesStore(appContext) }
    private val database by lazy { DecisionDatabase.create(appContext) }

    /** Shared by every screen that reads or changes decisions. */
    val engine by lazy { DecisionEngine(RoomDecisionStore(database.decisionDao())) }

    fun makeMainViewModel(): MainViewModel = MainViewModel(library, prefetcher, engine, preferences)

    fun makeReviewViewModel(): ReviewViewModel = ReviewViewModel(library, deleter, engine)
}
