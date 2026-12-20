package dev.srwalkerb.duckhq.data.archive

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.system.Os
import android.system.OsConstants
import dev.srwalkerb.duckhq.data.db.ComicFormat
import dev.srwalkerb.duckhq.data.metadata.NaturalOrder
import java.io.File
import java.io.IOException

class UnsupportedComicException(message: String) : IOException(message)

class ArchiveOpener(private val context: Context) {

    /** Descobre o formato real pelos primeiros bytes (muito .cbr é zip e vice-versa). */
    fun sniff(uri: Uri, fileName: String): ComicFormat? {
        val head = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val b = ByteArray(8)
                val n = input.read(b)
                if (n <= 0) null else b.copyOf(n)
            }
        }.getOrNull()
        if (head != null && head.size >= 4) {
            val s = String(head, Charsets.ISO_8859_1)
            when {
                s.startsWith("PK") -> return ComicFormat.ZIP
                s.startsWith("Rar!") -> return ComicFormat.RAR
                s.startsWith("%PDF") -> return ComicFormat.PDF
                s.startsWith("7z") -> throw UnsupportedComicException("Arquivos .cb7/7z ainda não são suportados")
            }
        }
        return formatFromName(fileName)
    }

    fun open(uri: Uri, format: ComicFormat): ComicArchive = when (format) {
        ComicFormat.ZIP -> withFile(uri) { file, close -> ZipComicArchive(file, close) }
        ComicFormat.RAR -> withFile(uri) { file, close ->
            try {
                RarComicArchive(file, close)
            } catch (e: Exception) {
                close()
                throw UnsupportedComicException("Este CBR usa RAR 5, que ainda não é suportado. Converta para CBZ.")
            }
        }
        ComicFormat.PDF -> openPdf(uri)
        ComicFormat.FOLDER -> FolderComicArchive(context, listFolderImages(uri))
    }

    private fun openPdf(uri: Uri): ComicArchive {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: throw IOException("Não foi possível abrir o PDF")
        if (isRegularFile(pfd)) return PdfComicArchive(pfd)
        pfd.close()
        val copy = copyToCache(uri)
        val filePfd = ParcelFileDescriptor.open(copy, ParcelFileDescriptor.MODE_READ_ONLY)
        return PdfComicArchive(filePfd) { copy.delete() }
    }

    /**
     * ZipFile e junrar precisam de acesso aleatório a um arquivo. Quando o provedor entrega um
     * arquivo de verdade, usamos /proc/self/fd sem copiar nada; senão (nuvem, pipes) copiamos para o cache.
     */
    private fun <T> withFile(uri: Uri, block: (File, () -> Unit) -> T): T {
        if (uri.scheme == "file") return block(File(requireNotNull(uri.path)), {})
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: throw IOException("Não foi possível abrir o arquivo")
        if (isRegularFile(pfd)) {
            val procFile = File("/proc/self/fd/${pfd.fd}")
            if (procFile.canRead()) {
                return try {
                    block(procFile) { runCatching { pfd.close() } }
                } catch (e: UnsupportedComicException) {
                    throw e
                } catch (e: Exception) {
                    runCatching { pfd.close() }
                    val copy = copyToCache(uri)
                    block(copy) { copy.delete() }
                }
            }
        }
        pfd.close()
        val copy = copyToCache(uri)
        return block(copy) { copy.delete() }
    }

    private fun isRegularFile(pfd: ParcelFileDescriptor): Boolean =
        runCatching { OsConstants.S_ISREG(Os.fstat(pfd.fileDescriptor).st_mode) }.getOrDefault(false)

    private fun copyToCache(uri: Uri): File {
        val dir = File(context.cacheDir, "archives").apply { mkdirs() }
        val out = File.createTempFile("comic", ".tmp", dir)
        context.contentResolver.openInputStream(uri)?.use { input -> out.outputStream().use { input.copyTo(it) } }
            ?: throw IOException("Não foi possível ler o arquivo")
        return out
    }

    fun listFolderImages(folderUri: Uri): List<Uri> {
        val docId = DocumentsContract.getDocumentId(folderUri)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(folderUri, docId)
        val result = mutableListOf<Pair<String, Uri>>()
        context.contentResolver.query(
            children,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val name = c.getString(1) ?: continue
                if (Images.isImage(name)) result += name to DocumentsContract.buildDocumentUriUsingTree(folderUri, id)
            }
        }
        return result.sortedWith(compareBy(NaturalOrder) { it.first }).map { it.second }
    }

    companion object {
        fun formatFromName(name: String): ComicFormat? = when (name.substringAfterLast('.', "").lowercase()) {
            "cbz", "zip" -> ComicFormat.ZIP
            "cbr", "rar" -> ComicFormat.RAR
            "pdf" -> ComicFormat.PDF
            else -> null
        }

        val supportedExtensions = setOf("cbz", "zip", "cbr", "rar", "pdf")
    }
}
