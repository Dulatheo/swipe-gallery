package app.swipegallery.designsystem

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Keeps taps on a panel from reaching what lies below (a scrim that dismisses, the main screen).
 * Unlike an empty `clickable`, it adds no semantics: `clickable` merges every child into one
 * TalkBack node, which hides the panel's buttons and breaks pane titles.
 */
fun Modifier.consumeTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }
