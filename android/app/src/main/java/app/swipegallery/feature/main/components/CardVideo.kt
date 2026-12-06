package app.swipegallery.feature.main.components

import android.graphics.Matrix
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private const val PROGRESS_TICK_MILLIS = 100L

/** One player for the whole screen, reused card after card; released with the screen. */
@Composable
fun rememberCardPlayer(): ExoPlayer {
    val context = LocalContext.current
    val player =
        remember {
            ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f
            }
        }
    DisposableEffect(player) { onDispose { player.release() } }
    return player
}

/**
 * Plays [uri] in a loop over the card's still image, center-cropped like the image.
 * Muted playback does not take audio focus, so the user's music keeps playing.
 */
@OptIn(UnstableApi::class)
@Composable
fun CardVideo(
    uri: String,
    player: ExoPlayer,
    playing: Boolean,
    soundOn: Boolean,
    onProgress: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var rendered by remember(uri) { mutableStateOf(false) }
    var videoSize by remember(uri) { mutableStateOf(VideoSize.UNKNOWN) }
    var resumed by remember { mutableStateOf(true) }

    DisposableEffect(uri, player) {
        val listener =
            object : Player.Listener {
                override fun onRenderedFirstFrame() {
                    rendered = true
                }

                override fun onVideoSizeChanged(size: VideoSize) {
                    videoSize = size
                }
            }
        player.addListener(listener)
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        onDispose {
            player.removeListener(listener)
            // The next card may already have taken the player over.
            if (player.currentMediaItem?.localConfiguration?.uri?.toString() == uri) player.clearMediaItems()
        }
    }
    LaunchedEffect(soundOn) {
        player.volume = if (soundOn) 1f else 0f
        val attributes = AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build()
        player.setAudioAttributes(attributes, soundOn)
    }
    LaunchedEffect(playing, resumed) { player.playWhenReady = playing && resumed }
    LifecycleResumeEffect(player) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    LaunchedEffect(uri, player) {
        while (isActive) {
            val duration = player.duration
            if (duration > 0) onProgress((player.currentPosition.toFloat() / duration).coerceIn(0f, 1f))
            delay(PROGRESS_TICK_MILLIS)
        }
    }
    AndroidView(
        // Attached once: re-attaching on every recomposition would reset the surface and flush the decoder.
        factory = { context -> TextureView(context).also(player::setVideoTextureView) },
        modifier = modifier.graphicsLayer { alpha = if (rendered) 1f else 0f },
        update = { view -> view.centerCrop(videoSize) },
        onRelease = { view -> player.clearVideoTextureView(view) }
    )
}

/** Scales the video to fill the view and crops the overflow, like `ContentScale.Crop`. */
private fun TextureView.centerCrop(size: VideoSize) {
    if (size.width == 0 || size.height == 0 || width == 0 || height == 0) {
        if (width == 0) post { centerCrop(size) }
        return
    }
    val videoWidth = size.width * size.pixelWidthHeightRatio
    val videoHeight = size.height.toFloat()
    val scale = maxOf(width / videoWidth, height / videoHeight)
    val matrix = Matrix()
    matrix.setScale(videoWidth * scale / width, videoHeight * scale / height, width / 2f, height / 2f)
    setTransform(matrix)
}
