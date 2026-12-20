package dev.srwalkerb.duckhq.data.archive

import android.graphics.Bitmap
import dev.srwalkerb.duckhq.data.metadata.NaturalOrder
import java.io.File
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

class ZipComicArchive(file: File, private val onClose: () -> Unit = {}) : ComicArchive {
    private val zip: ZipFile = try {
        ZipFile(file).also { z -> z.entries().toList() }
    } catch (e: IllegalArgumentException) {
        // Nomes gravados em CP437 (zip antigos do Windows).
        ZipFile(file, Charset.forName("CP437"))
    }

    private val pages: List<ZipEntry> = zip.entries().toList()
        .filter { !it.isDirectory && Images.isImage(it.name) }
        .sortedWith(compareBy(NaturalOrder) { it.name })

    override val pageCount: Int get() = pages.size

    override fun loadPage(index: Int, maxWidth: Int, maxHeight: Int): Bitmap? {
        val entry = pages.getOrNull(index) ?: return null
        val bytes = synchronized(zip) { zip.getInputStream(entry).use { it.readBytes() } }
        return Images.decode(bytes, maxWidth, maxHeight)
    }

    override fun comicInfoXml(): String? {
        val entry = zip.entries().toList().firstOrNull { it.name.substringAfterLast('/').equals("ComicInfo.xml", ignoreCase = true) }
            ?: return null
        return synchronized(zip) { zip.getInputStream(entry).use { it.readBytes().decodeToString() } }
    }

    override fun close() {
        runCatching { zip.close() }
        onClose()
    }
}
