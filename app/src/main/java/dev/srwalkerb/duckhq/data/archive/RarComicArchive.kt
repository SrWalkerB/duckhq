package dev.srwalkerb.duckhq.data.archive

import android.graphics.Bitmap
import com.github.junrar.Archive
import com.github.junrar.rarfile.FileHeader
import dev.srwalkerb.duckhq.data.metadata.NaturalOrder
import java.io.ByteArrayOutputStream
import java.io.File

/** CBR/RAR via junrar. Suporta RAR 4; RAR 5 gera erro (limitação da biblioteca). */
class RarComicArchive(file: File, private val onClose: () -> Unit = {}) : ComicArchive {
    private val archive = Archive(file)

    private val headers: List<FileHeader> = archive.fileHeaders
        .filter { !it.isDirectory && Images.isImage(it.fileName) }
        .sortedWith(compareBy(NaturalOrder) { it.fileName })

    override val pageCount: Int get() = headers.size

    override fun loadPage(index: Int, maxWidth: Int, maxHeight: Int): Bitmap? {
        val header = headers.getOrNull(index) ?: return null
        val bytes = synchronized(archive) {
            ByteArrayOutputStream().also { out -> archive.extractFile(header, out) }.toByteArray()
        }
        return Images.decode(bytes, maxWidth, maxHeight)
    }

    override fun comicInfoXml(): String? {
        val header = archive.fileHeaders.firstOrNull {
            it.fileName.substringAfterLast('/').substringAfterLast('\\').equals("ComicInfo.xml", ignoreCase = true)
        } ?: return null
        return synchronized(archive) {
            ByteArrayOutputStream().also { out -> archive.extractFile(header, out) }.toByteArray().decodeToString()
        }
    }

    override fun close() {
        runCatching { archive.close() }
        onClose()
    }
}
