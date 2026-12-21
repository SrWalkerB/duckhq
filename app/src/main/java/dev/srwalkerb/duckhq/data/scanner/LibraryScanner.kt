package dev.srwalkerb.duckhq.data.scanner

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import dev.srwalkerb.duckhq.data.archive.ArchiveOpener
import dev.srwalkerb.duckhq.data.archive.Images
import dev.srwalkerb.duckhq.data.db.ComicDao
import dev.srwalkerb.duckhq.data.db.ComicEntity
import dev.srwalkerb.duckhq.data.db.ComicFormat
import dev.srwalkerb.duckhq.data.db.MetadataSource
import dev.srwalkerb.duckhq.data.metadata.ComicInfoParser
import dev.srwalkerb.duckhq.data.metadata.FilenameParser
import dev.srwalkerb.duckhq.data.settings.SettingsRepository
import dev.srwalkerb.duckhq.data.storage.StorageAccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ScanItem(val comicId: Long, val title: String, val fileName: String, val coverPath: String?)

data class ScanState(
    val running: Boolean = false,
    val folderName: String? = null,
    val total: Int = 0,
    val processed: Int = 0,
    val recognized: List<ScanItem> = emptyList(),
    val review: List<ScanItem> = emptyList(),
    val lastFinishedAt: Long? = null,
)

/** Varre as pastas escolhidas, lê os metadados e mantém a tabela de HQs atualizada. */
class LibraryScanner(
    private val context: Context,
    private val dao: ComicDao,
    private val settings: SettingsRepository,
    private val archives: ArchiveOpener,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(ScanState())
    val state: StateFlow<ScanState> = _state.asStateFlow()
    private var job: Job? = null

    private data class Candidate(
        val uri: Uri,
        val name: String,
        val size: Long,
        val lastModified: Long,
        val isFolder: Boolean,
    )

    fun scanAll(): Job {
        job?.takeIf { it.isActive }?.let { return it }
        return scope.launch(Dispatchers.IO) {
            val s = settings.settings.first()
            _state.value = ScanState(running = true)
            for (folder in s.folders) runCatching { scanFolder(Uri.parse(folder)) }
            if (s.deviceScan && StorageAccess.hasAllFiles(context)) runCatching { scanDevice() }
            _state.update { it.copy(running = false, lastFinishedAt = System.currentTimeMillis()) }
        }.also { job = it }
    }

    suspend fun removeFolder(folder: String) = withContext(Dispatchers.IO) {
        dao.coversOf(folder).forEach { path -> path?.let { File(it).delete() } }
        dao.deleteSource(folder)
        if (folder == StorageAccess.DEVICE_SOURCE) return@withContext
        runCatching {
            context.contentResolver.releasePersistableUriPermission(Uri.parse(folder), Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun folderName(folder: String): String =
        if (folder == StorageAccess.DEVICE_SOURCE) "Celular inteiro" else runCatching { DocumentFile.fromTreeUri(context, Uri.parse(folder))?.name }.getOrNull()
            ?: Uri.parse(folder).lastPathSegment?.substringAfterLast(':') ?: folder

    private suspend fun scanFolder(treeUri: Uri) {
        val source = treeUri.toString()
        _state.update { it.copy(folderName = folderName(source)) }
        val candidates = mutableListOf<Candidate>()
        collect(treeUri, DocumentsContract.getTreeDocumentId(treeUri), candidates, depth = 0)
        sync(source, candidates, skipEmpty = false)
    }

    /**
     * Procura em todo o armazenamento. Entram CBZ e CBR; ZIP e RAR só se tiverem imagens.
     * PDFs e pastas de imagens ficam de fora (o celular tem muitos que não são HQ):
     * esses entram pelas pastas escolhidas.
     */
    private suspend fun scanDevice() {
        val source = StorageAccess.DEVICE_SOURCE
        _state.update { it.copy(folderName = folderName(source)) }
        val found = mutableListOf<Candidate>()
        StorageAccess.roots(context).forEach { walk(it, found, 0) }
        val elsewhere = dao.fileKeysOutside(source).toHashSet()
        sync(source, found.filter { "${it.name}|${it.size}" !in elsewhere }, skipEmpty = true)
    }

    private fun walk(dir: File, out: MutableList<Candidate>, depth: Int) {
        if (depth > 12) return
        val children = dir.listFiles() ?: return
        for (f in children) {
            val name = f.name
            if (name.startsWith(".")) continue
            if (f.isDirectory) {
                // Android/data e Android/obb são de outros apps; Android/media guarda anexos (WhatsApp, Telegram).
                if (depth == 0 && name == "Android") File(f, "media").takeIf { it.isDirectory }?.let { walk(it, out, depth + 2) }
                else walk(f, out, depth + 1)
            } else if (name.substringAfterLast('.', "").lowercase() in deviceExtensions) {
                out += Candidate(Uri.fromFile(f), name, f.length(), f.lastModified(), false)
            }
        }
    }

    private val deviceExtensions = setOf("cbz", "cbr", "zip", "rar")

    private suspend fun sync(source: String, candidates: List<Candidate>, skipEmpty: Boolean) {
        val existing = dao.fingerprints(source).associateBy { it.uri }
        _state.update { it.copy(total = it.total + candidates.size) }

        val seen = HashSet<String>()
        for (c in candidates) {
            val key = c.uri.toString()
            seen += key
            val old = existing[key]
            if (old != null && old.lastModified == c.lastModified && old.sizeBytes == c.size) {
                _state.update { it.copy(processed = it.processed + 1) }
                continue
            }
            val ext = c.name.substringAfterLast('.', "").lowercase()
            val saved = runCatching { process(c, source, skipEmpty = skipEmpty && (ext == "zip" || ext == "rar")) }.getOrNull()
            _state.update { s ->
                val item = saved?.let { ScanItem(it.id, it.displayTitle, c.name, it.coverPath) }
                when {
                    item == null -> s.copy(processed = s.processed + 1)
                    saved.needsReview -> s.copy(processed = s.processed + 1, review = (s.review + item).takeLast(20))
                    else -> s.copy(processed = s.processed + 1, recognized = (listOf(item) + s.recognized).take(30))
                }
            }
        }
        val removed = existing.values.filter { it.uri !in seen }
        if (removed.isNotEmpty()) removed.map { it.id }.chunked(500).forEach { dao.deleteIds(it) }
    }

    private fun collect(treeUri: Uri, parentDocId: String, out: MutableList<Candidate>, depth: Int) {
        if (depth > 8) return
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        var imageCount = 0
        var newest = 0L
        var totalSize = 0L
        val subfolders = mutableListOf<String>()
        context.contentResolver.query(children, projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val name = c.getString(1) ?: continue
                val mime = c.getString(2)
                val size = if (c.isNull(3)) 0L else c.getLong(3)
                val modified = if (c.isNull(4)) 0L else c.getLong(4)
                when {
                    mime == DocumentsContract.Document.MIME_TYPE_DIR -> if (!name.startsWith(".")) subfolders += id
                    Images.isImage(name) -> {
                        imageCount++
                        totalSize += size
                        newest = maxOf(newest, modified)
                    }
                    name.substringAfterLast('.', "").lowercase() in ArchiveOpener.supportedExtensions ->
                        out += Candidate(DocumentsContract.buildDocumentUriUsingTree(treeUri, id), name, size, modified, false)
                }
            }
        }
        // Pasta com várias imagens soltas (e que não é a raiz escolhida) vira uma HQ.
        if (depth > 0 && imageCount >= 3) {
            val folderUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            val name = DocumentFile.fromSingleUri(context, folderUri)?.name ?: parentDocId.substringAfterLast('/')
            out += Candidate(folderUri, name, totalSize, newest, true)
        }
        subfolders.forEach { collect(treeUri, it, out, depth + 1) }
    }

    /** Lê uma HQ e grava/atualiza no banco, preservando progresso e edições manuais. */
    private suspend fun process(c: Candidate, source: String?, skipEmpty: Boolean = false): ComicEntity? {
        val previous = dao.byUri(c.uri.toString())
        var format: ComicFormat? = if (c.isFolder) ComicFormat.FOLDER else null
        var pageCount = 0
        var comicInfoXml: String? = null
        var cover: Bitmap? = null
        var failed = false
        try {
            if (format == null) format = archives.sniff(c.uri, c.name)
            val fmt = format ?: throw IllegalStateException("Formato desconhecido")
            archives.open(c.uri, fmt).use { archive ->
                pageCount = archive.pageCount
                comicInfoXml = archive.comicInfoXml()
                if (pageCount > 0) cover = archive.loadPage(0, 360, 540)
            }
        } catch (e: Exception) {
            failed = true
        }

        if (skipEmpty && (failed || pageCount == 0)) {
            cover?.recycle()
            return null
        }
        val info = comicInfoXml?.let { ComicInfoParser.parse(it) }
        val parsed = FilenameParser.parse(c.name)
        val coverPath = cover?.let { saveCover(c.uri.toString(), c.lastModified, it) }

        val manual = previous?.metadataSource == MetadataSource.MANUAL
        val series = info?.series ?: parsed.series
        val number = info?.number ?: parsed.number
        val entity = ComicEntity(
            id = previous?.id ?: 0,
            uri = c.uri.toString(),
            sourceUri = source ?: previous?.sourceUri,
            fileName = c.name,
            format = format ?: ComicFormat.ZIP,
            sizeBytes = c.size,
            lastModified = c.lastModified,
            series = if (manual) previous!!.series else series,
            number = if (manual) previous!!.number else number,
            numberSort = FilenameParser.numberSort(if (manual) previous!!.number else number),
            year = if (manual) previous!!.year else info?.year ?: parsed.year,
            scanGroup = if (manual) previous!!.scanGroup else parsed.group,
            writer = if (manual) previous!!.writer else info?.writer,
            artist = if (manual) previous!!.artist else info?.artist,
            summary = info?.summary ?: previous?.summary,
            pageCount = pageCount,
            currentPage = previous?.currentPage?.coerceAtMost((pageCount - 1).coerceAtLeast(0)) ?: 0,
            lastReadAt = previous?.lastReadAt,
            finished = previous?.finished ?: false,
            favorite = previous?.favorite ?: false,
            hidden = previous?.hidden ?: false,
            addedAt = previous?.addedAt ?: System.currentTimeMillis(),
            metadataSource = when {
                manual -> MetadataSource.MANUAL
                info?.series != null -> MetadataSource.COMIC_INFO
                else -> MetadataSource.FILENAME
            },
            hasComicInfo = info != null,
            coverPath = coverPath ?: previous?.coverPath,
            needsReview = failed || pageCount == 0,
        )
        previous?.coverPath?.takeIf { coverPath != null && it != coverPath }?.let { File(it).delete() }
        return if (previous == null) entity.copy(id = dao.insert(entity)) else entity.also { dao.update(it) }
    }

    private fun saveCover(uri: String, modified: Long, bitmap: Bitmap): String? = runCatching {
        val dir = File(context.filesDir, "covers").apply { mkdirs() }
        val file = File(dir, "${uri.hashCode().toUInt()}_$modified.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        bitmap.recycle()
        file.absolutePath
    }.getOrNull()

    /** Importa um arquivo aberto avulso (de outro app ou do seletor). Devolve o id da HQ. */
    suspend fun importSingle(uri: Uri): Long = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "HQ"
        var size = 0L
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getString(0)?.let { name = it }
                if (!c.isNull(1)) size = c.getLong(1)
            }
        }
        val existing = dao.byUri(uri.toString())
        if (existing != null && existing.sizeBytes == size && existing.pageCount > 0) return@withContext existing.id
        requireNotNull(process(Candidate(uri, name, size, size, false), null)).id
    }
}
