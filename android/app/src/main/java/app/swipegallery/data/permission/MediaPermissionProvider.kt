package app.swipegallery.data.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import app.swipegallery.domain.LibraryAccess
import app.swipegallery.domain.LibraryPermissionProvider

/** MediaStore permissions across API 26–36, including Android 14 partial access. */
class MediaPermissionProvider(
    private val context: Context
) : LibraryPermissionProvider {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override val requiredPermissions: Array<String> =
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            else ->
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }

    override fun currentAccess(): LibraryAccess {
        val full =
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                    // The user may grant only photos or only videos: sorting works with what is readable.
                    granted(Manifest.permission.READ_MEDIA_IMAGES) || granted(Manifest.permission.READ_MEDIA_VIDEO)
                else -> granted(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        val partial =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        return when {
            full -> LibraryAccess.Full
            partial -> LibraryAccess.Limited
            prefs.getBoolean(KEY_ASKED, false) -> LibraryAccess.Denied
            else -> LibraryAccess.NotDetermined
        }
    }

    override fun onPermissionResult() {
        prefs.edit { putBoolean(KEY_ASKED, true) }
    }

    private fun granted(permission: String) = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val PREFS = "permission"
        const val KEY_ASKED = "asked"
    }
}
