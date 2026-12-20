package dev.srwalkerb.duckhq.data.archive

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri

/** Uma pasta cheia de imagens tratada como uma HQ. */
class FolderComicArchive(
    private val context: Context,
    private val pages: List<Uri>,
) : ComicArchive {
    override val pageCount: Int get() = pages.size

    override fun loadPage(index: Int, maxWidth: Int, maxHeight: Int): Bitmap? {
        val uri = pages.getOrNull(index) ?: return null
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        return Images.decode(bytes, maxWidth, maxHeight)
    }

    override fun close() = Unit
}
