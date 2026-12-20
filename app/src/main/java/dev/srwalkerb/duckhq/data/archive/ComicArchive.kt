package dev.srwalkerb.duckhq.data.archive

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.Closeable

/** Uma HQ aberta: sabe quantas páginas tem e devolve cada uma como Bitmap. */
interface ComicArchive : Closeable {
    val pageCount: Int

    /** Decodifica a página [index] com tamanho próximo de [maxWidth] x [maxHeight] (nunca menor que isso, se a imagem permitir). */
    fun loadPage(index: Int, maxWidth: Int, maxHeight: Int): Bitmap?

    /** Conteúdo do ComicInfo.xml, se existir. */
    fun comicInfoXml(): String? = null
}

object Images {
    private val exts = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif", "heic", "heif")

    fun isImage(path: String): Boolean {
        val name = path.substringAfterLast('/').substringAfterLast('\\')
        if (name.startsWith(".") || path.contains("__MACOSX")) return false
        return name.substringAfterLast('.', "").lowercase() in exts
    }

    fun decode(bytes: ByteArray, maxWidth: Int, maxHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxWidth, maxHeight)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    fun sampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var sample = 1
        if (reqWidth <= 0 || reqHeight <= 0) return 1
        // A imagem decodificada precisa cobrir a área pedida (página inteira visível com qualidade).
        while (width / (sample * 2) >= reqWidth && height / (sample * 2) >= reqHeight) sample *= 2
        // Proteção contra páginas gigantes (ex.: webtoons muito altos).
        while ((width / sample).toLong() * (height / sample) > 16_000_000L) sample *= 2
        return sample
    }
}
