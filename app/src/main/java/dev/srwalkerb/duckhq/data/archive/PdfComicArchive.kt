package dev.srwalkerb.duckhq.data.archive

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlin.math.max
import kotlin.math.roundToInt

class PdfComicArchive(private val pfd: ParcelFileDescriptor, private val onClose: () -> Unit = {}) : ComicArchive {
    private val renderer = PdfRenderer(pfd)

    override val pageCount: Int get() = renderer.pageCount

    override fun loadPage(index: Int, maxWidth: Int, maxHeight: Int): Bitmap? = synchronized(renderer) {
        if (index !in 0 until renderer.pageCount) return null
        renderer.openPage(index).use { page ->
            // Escala para cobrir a área pedida, com limite de memória.
            var scale = max(maxWidth.toFloat() / page.width, maxHeight.toFloat() / page.height).coerceAtLeast(0.1f)
            while (page.width * scale * page.height * scale > 12_000_000f) scale *= 0.8f
            val w = (page.width * scale).roundToInt().coerceAtLeast(1)
            val h = (page.height * scale).roundToInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        }
    }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
        onClose()
    }
}
