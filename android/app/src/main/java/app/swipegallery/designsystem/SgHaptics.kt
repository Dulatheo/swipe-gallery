package app.swipegallery.designsystem

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Haptic feedback for swipes, through the view so the user's "Touch feedback" setting is respected.
 * Newer constants are used where available, with the closest older ones as fallbacks.
 */
object SgHaptics {
    /** The drag crossed the decision threshold: [activated] going past it, false coming back. */
    fun thresholdCrossed(view: View, activated: Boolean) {
        val constant =
            when {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.CLOCK_TICK
                activated -> HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
                else -> HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE
            }
        view.performHapticFeedback(constant)
    }

    /** A swipe was committed: a firmer bump for delete, a lighter confirm for keep. */
    fun committed(view: View, delete: Boolean) {
        val constant =
            when {
                delete -> HapticFeedbackConstants.LONG_PRESS
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONFIRM
                else -> HapticFeedbackConstants.VIRTUAL_KEY
            }
        view.performHapticFeedback(constant)
    }
}
