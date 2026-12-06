package app.swipegallery.domain

/** What the app may read from the photo library. */
enum class LibraryAccess {
    /** The user has not been asked yet. */
    NotDetermined,

    /** Full access to photos and videos. */
    Full,

    /** Access to the items the user picked (Android 14+ partial access). */
    Limited,

    /** Denied by the user. */
    Denied
}

/** Reads photo library access and lists the runtime permissions to request. Implemented in the data layer. */
interface LibraryPermissionProvider {
    val requiredPermissions: Array<String>

    fun currentAccess(): LibraryAccess

    /** Called after the system permission dialog returns. */
    fun onPermissionResult()
}
