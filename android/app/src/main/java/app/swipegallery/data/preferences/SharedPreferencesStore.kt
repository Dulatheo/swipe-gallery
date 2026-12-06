package app.swipegallery.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import app.swipegallery.domain.Preferences

class SharedPreferencesStore(
    context: Context
) : Preferences {
    private val prefs: SharedPreferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override var hintShown: Boolean
        get() = prefs.getBoolean(KEY_HINT_SHOWN, false)
        set(value) = prefs.edit { putBoolean(KEY_HINT_SHOWN, value) }

    private companion object {
        const val FILE = "swipegallery"
        const val KEY_HINT_SHOWN = "hintShown"
    }
}
