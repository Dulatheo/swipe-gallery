package app.swipegallery.app.demo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import coil3.ImageLoader
import coil3.Uri
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options

/** Draws `demo://N` as a colored card with its number, so screenshots and tests can tell cards apart. */
class DemoImageFetcher(
    private val id: Long
) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val hue = ((id * HUE_STEP) % FULL_CIRCLE).toFloat()
        canvas.drawColor(Color.HSVToColor(floatArrayOf(hue, 0.45f, 0.85f)))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.HSVToColor(floatArrayOf(hue, 0.6f, 0.6f))
        canvas.drawCircle(WIDTH * 0.72f, HEIGHT * 0.2f, WIDTH * 0.17f, paint)
        paint.color = Color.argb(230, 255, 255, 255)
        paint.textSize = WIDTH * 0.22f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("${id + 1}", WIDTH / 2f, HEIGHT / 2f + paint.textSize / 3, paint)
        return ImageFetchResult(bitmap.asImage(), isSampled = false, dataSource = DataSource.MEMORY)
    }

    class Factory : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (data.scheme != "demo") return null
            return data.authority?.toLongOrNull()?.let(::DemoImageFetcher)
        }
    }

    private companion object {
        const val WIDTH = 600
        const val HEIGHT = 900
        const val HUE_STEP = 47
        const val FULL_CIRCLE = 360
    }
}
