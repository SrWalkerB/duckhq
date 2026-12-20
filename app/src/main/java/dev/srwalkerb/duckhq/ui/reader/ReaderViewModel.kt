package dev.srwalkerb.duckhq.ui.reader

import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.srwalkerb.duckhq.data.AppContainer
import dev.srwalkerb.duckhq.data.archive.ComicArchive
import dev.srwalkerb.duckhq.data.archive.UnsupportedComicException
import dev.srwalkerb.duckhq.data.db.ComicEntity
import dev.srwalkerb.duckhq.data.settings.AppSettings
import dev.srwalkerb.duckhq.data.settings.PageFit
import dev.srwalkerb.duckhq.data.settings.ReadingDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReaderState(
    val loading: Boolean = true,
    val comic: ComicEntity? = null,
    val pageCount: Int = 0,
    val initialPage: Int = 0,
    val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModel(private val c: AppContainer, private val id: Long) : ViewModel() {
    private val _state = MutableStateFlow(ReaderState())
    val state: StateFlow<ReaderState> = _state.asStateFlow()
    val settings: StateFlow<AppSettings?> = c.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    @Volatile private var archive: ComicArchive? = null
    private val decoder = Dispatchers.IO.limitedParallelism(2)
    private val pages = object : LruCache<Int, Bitmap>((Runtime.getRuntime().maxMemory() / 1024 / 5).toInt()) {
        override fun sizeOf(key: Int, value: Bitmap) = value.byteCount / 1024
    }
    private val thumbs = object : LruCache<Int, Bitmap>(12 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap) = value.byteCount / 1024
    }
    private var saveJob: Job? = null
    private var lastPage = -1

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val comic = c.comics.get(id)
            if (comic == null) {
                _state.value = ReaderState(loading = false, error = "HQ não encontrada.")
                return@launch
            }
            try {
                val a = c.archives.open(Uri.parse(comic.uri), comic.format)
                archive = a
                val count = a.pageCount
                if (count == 0) {
                    _state.value = ReaderState(loading = false, comic = comic, error = "Nenhuma página encontrada neste arquivo.")
                    return@launch
                }
                val start = if (comic.finished) 0 else comic.currentPage.coerceIn(0, count - 1)
                _state.value = ReaderState(loading = false, comic = comic, pageCount = count, initialPage = start)
            } catch (e: SecurityException) {
                _state.value = ReaderState(loading = false, comic = comic, error = "O app perdeu a permissão para ler este arquivo. Adicione a pasta de novo nos Ajustes.")
            } catch (e: UnsupportedComicException) {
                _state.value = ReaderState(loading = false, comic = comic, error = e.message)
            } catch (e: Exception) {
                _state.value = ReaderState(loading = false, comic = comic, error = "Não foi possível abrir este arquivo.")
            }
        }
    }

    suspend fun page(index: Int, width: Int, height: Int): Bitmap? {
        pages.get(index)?.let { return it }
        return withContext(decoder) {
            runCatching { archive?.loadPage(index, width, height) }.getOrNull()?.also { pages.put(index, it) }
        }
    }

    suspend fun thumb(index: Int): Bitmap? {
        thumbs.get(index)?.let { return it }
        return withContext(decoder) {
            runCatching { archive?.loadPage(index, 90, 135) }.getOrNull()?.let { full ->
                val h = (90f * full.height / full.width).toInt().coerceAtLeast(1)
                val small = Bitmap.createScaledBitmap(full, 90, h, true)
                if (small != full) full.recycle()
                small
            }?.also { thumbs.put(index, it) }
        }
    }

    fun onPageChanged(index: Int) {
        val count = _state.value.pageCount
        if (count == 0 || index == lastPage) return
        lastPage = index
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(400)
            c.comics.saveProgress(id, index, System.currentTimeMillis(), finished = index >= count - 1)
        }
    }

    fun setDirection(v: ReadingDirection) = viewModelScope.launch { c.settings.setDirection(v) }
    fun setFit(v: PageFit) = viewModelScope.launch { c.settings.setFit(v) }
    fun setTapEdges(v: Boolean) = viewModelScope.launch { c.settings.setTapEdges(v) }
    fun setKeepScreenOn(v: Boolean) = viewModelScope.launch { c.settings.setKeepScreenOn(v) }
    fun setBrightness(v: Float) = viewModelScope.launch { c.settings.setBrightness(v) }

    override fun onCleared() {
        val count = _state.value.pageCount
        val page = lastPage
        if (page >= 0 && count > 0) {
            c.appScope.launch { c.comics.saveProgress(id, page, System.currentTimeMillis(), page >= count - 1) }
        }
        val a = archive
        archive = null
        c.appScope.launch(Dispatchers.IO) { runCatching { a?.close() } }
        pages.evictAll()
        thumbs.evictAll()
    }
}
