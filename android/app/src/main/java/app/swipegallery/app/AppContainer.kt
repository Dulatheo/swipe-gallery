package app.swipegallery.app

import android.content.Context
import app.swipegallery.data.permission.MediaPermissionProvider
import app.swipegallery.domain.LibraryPermissionProvider

/** Composition root: builds the object graph once and hands dependencies to view models. */
class AppContainer(
    context: Context
) {
    val permission: LibraryPermissionProvider = MediaPermissionProvider(context.applicationContext)
}
