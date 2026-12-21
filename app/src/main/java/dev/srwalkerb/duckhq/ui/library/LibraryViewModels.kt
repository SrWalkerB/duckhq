package dev.srwalkerb.duckhq.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.srwalkerb.duckhq.data.AppContainer
import dev.srwalkerb.duckhq.data.db.ComicEntity
import dev.srwalkerb.duckhq.data.db.SeriesSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val whileSubscribed = SharingStarted.WhileSubscribed(5_000)

class LibraryViewModel(private val c: AppContainer) : ViewModel() {
    fun hideSeries(name: String) = viewModelScope.launch { c.comics.hideSeries(name) }
    val series: StateFlow<List<SeriesSummary>?> = c.comics.observeSeriesSummaries().stateIn(viewModelScope, whileSubscribed, null)
    val continueReading: StateFlow<ComicEntity?> = c.comics.observeInProgress().map { it.firstOrNull() }.stateIn(viewModelScope, whileSubscribed, null)
    val scan = c.scanner.state
}

class ReadingViewModel(c: AppContainer) : ViewModel() {
    val inProgress: StateFlow<List<ComicEntity>?> = c.comics.observeInProgress().stateIn(viewModelScope, whileSubscribed, null)
    val finished: StateFlow<List<ComicEntity>> = c.comics.observeRecentlyFinished().stateIn(viewModelScope, whileSubscribed, emptyList())
}

enum class SeriesSort { RECENT, ALPHA, PROGRESS }

class SeriesListViewModel(private val c: AppContainer) : ViewModel() {
    fun hideSeries(name: String) = viewModelScope.launch { c.comics.hideSeries(name) }
    val sort = MutableStateFlow(SeriesSort.RECENT)
    val series: StateFlow<List<SeriesSummary>?> = combine(c.comics.observeSeriesSummaries(), sort) { list, s ->
        when (s) {
            SeriesSort.RECENT -> list.sortedByDescending { it.recent }
            SeriesSort.ALPHA -> list.sortedBy { it.series.lowercase() }
            SeriesSort.PROGRESS -> list.sortedWith(compareByDescending<SeriesSummary> { it.readingCount > 0 }.thenByDescending { it.progress })
        }
    }.stateIn(viewModelScope, whileSubscribed, null)
}

enum class IssueFilter { ALL, UNREAD, READ }

class SeriesViewModel(private val c: AppContainer, val name: String) : ViewModel() {
    val filter = MutableStateFlow(IssueFilter.ALL)
    val all: StateFlow<List<ComicEntity>?> = c.comics.observeSeries(name).stateIn(viewModelScope, whileSubscribed, null)
    val visible: StateFlow<List<ComicEntity>> = combine(c.comics.observeSeries(name), filter) { list, f ->
        when (f) {
            IssueFilter.ALL -> list
            IssueFilter.UNREAD -> list.filter { !it.finished }
            IssueFilter.READ -> list.filter { it.finished }
        }
    }.stateIn(viewModelScope, whileSubscribed, emptyList())

    fun markRead(id: Long) = viewModelScope.launch { c.comics.markRead(id, System.currentTimeMillis()) }
    fun markUnread(id: Long) = viewModelScope.launch { c.comics.markUnread(id) }
    fun hide(id: Long) = viewModelScope.launch { c.comics.setHidden(id, true) }
    fun hideAll() = viewModelScope.launch { c.comics.hideSeries(name) }
}

class HiddenViewModel(private val c: AppContainer) : ViewModel() {
    val hidden: StateFlow<List<ComicEntity>?> = c.comics.observeHidden().stateIn(viewModelScope, whileSubscribed, null)
    fun show(id: Long) = viewModelScope.launch { c.comics.setHidden(id, false) }
    fun showAll() = viewModelScope.launch { c.comics.unhideAll() }
}
