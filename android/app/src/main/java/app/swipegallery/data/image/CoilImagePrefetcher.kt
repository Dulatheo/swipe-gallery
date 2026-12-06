package app.swipegallery.data.image

import android.content.Context
import app.swipegallery.domain.ImagePrefetcher
import app.swipegallery.domain.model.MediaItem
import coil3.SingletonImageLoader
import coil3.request.Disposable
import coil3.request.ImageRequest

/** Keeps exactly the upcoming cards in flight; requests for cards that are no longer upcoming are disposed. */
class CoilImagePrefetcher(
    private val context: Context
) : ImagePrefetcher {
    private val inFlight = HashMap<Long, Disposable>()
    private var lastSize = 0 to 0

    override fun updatePrefetch(items: List<MediaItem>, widthPx: Int, heightPx: Int) {
        if (widthPx <= 0 || heightPx <= 0) return
        if (lastSize != widthPx to heightPx) {
            inFlight.values.forEach { it.dispose() }
            inFlight.clear()
            lastSize = widthPx to heightPx
        }
        val wanted = items.associateBy { it.id }
        inFlight.keys.retainAll { id ->
            (id in wanted).also { keep -> if (!keep) inFlight[id]?.dispose() }
        }
        val loader = SingletonImageLoader.get(context)
        wanted.values.filterNot { it.id in inFlight }.forEach { item ->
            val request = ImageRequest.Builder(context).data(item.uri).size(widthPx, heightPx).build()
            inFlight[item.id] = loader.enqueue(request)
        }
    }
}
