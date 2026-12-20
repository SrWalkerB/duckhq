package dev.srwalkerb.duckhq.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.srwalkerb.duckhq.data.AppContainer
import dev.srwalkerb.duckhq.data.db.ComicEntity
import dev.srwalkerb.duckhq.data.db.ComicFormat
import dev.srwalkerb.duckhq.ui.common.duckViewModel
import dev.srwalkerb.duckhq.ui.common.formatLabel
import dev.srwalkerb.duckhq.ui.common.groupedItem
import dev.srwalkerb.duckhq.ui.common.pageLabel
import dev.srwalkerb.duckhq.ui.components.*
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.DuckType
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface SearchFilter {
    val label: String
    fun matches(c: ComicEntity): Boolean

    data object Unread : SearchFilter { override val label = "Não lidas"; override fun matches(c: ComicEntity) = !c.finished }
    data object Reading : SearchFilter { override val label = "Lendo"; override fun matches(c: ComicEntity) = c.isReading }
    data object Favorites : SearchFilter { override val label = "Favoritas"; override fun matches(c: ComicEntity) = c.favorite }
    data class Year(val y: Int) : SearchFilter { override val label = "$y"; override fun matches(c: ComicEntity) = c.year == y }
    data class Group(val g: String) : SearchFilter { override val label = g; override fun matches(c: ComicEntity) = c.scanGroup == g }
    data class Format(val f: ComicFormat) : SearchFilter { override val label = formatLabel(f); override fun matches(c: ComicEntity) = c.format == f }
}

class SearchViewModel(private val c: AppContainer) : ViewModel() {
    val query = MutableStateFlow("")
    val filter = MutableStateFlow<SearchFilter?>(null)
    private val all = c.comics.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recent = c.settings.settings.map { it.recentSearches }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filters: StateFlow<List<SearchFilter>> = all.map { list ->
        buildList {
            add(SearchFilter.Unread); add(SearchFilter.Reading); add(SearchFilter.Favorites)
            list.mapNotNull { it.year }.distinct().sortedDescending().take(4).forEach { add(SearchFilter.Year(it)) }
            list.mapNotNull { it.scanGroup }.distinct().take(3).forEach { add(SearchFilter.Group(it)) }
            list.map { it.format }.distinct().takeIf { it.size > 1 }?.forEach { add(SearchFilter.Format(it)) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val results: StateFlow<List<ComicEntity>> = combine(query, filter, all) { q, f, list ->
        val term = q.trim()
        if (term.isEmpty() && f == null) return@combine emptyList()
        list.filter { comic ->
            (f == null || f.matches(comic)) && (
                term.isEmpty() ||
                    comic.series.contains(term, true) || comic.fileName.contains(term, true) ||
                    (comic.scanGroup?.contains(term, true) == true) || (comic.writer?.contains(term, true) == true) ||
                    (comic.artist?.contains(term, true) == true) || comic.year?.toString() == term
                )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun commit() = viewModelScope.launch { c.settings.addRecentSearch(query.value) }
    fun clearRecent() = viewModelScope.launch { c.settings.clearRecentSearches() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(bottomPadding: Dp, focusOnOpen: Boolean, onOpen: (Long) -> Unit) {
    val vm = duckViewModel { c, _ -> SearchViewModel(c) }
    val query by vm.query.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val c = Duck.colors
    LaunchedEffect(focusOnOpen) { if (focusOnOpen) runCatching { focus.requestFocus() } }
    val searching = query.isNotBlank() || filter != null

    Column(Modifier.fillMaxSize().background(c.bg)) {
        LargeTitle("Buscar", Modifier.statusBarsPadding().padding(top = 20.dp, bottom = 12.dp))
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SearchField(query, { vm.query.value = it }, Modifier.weight(1f), focusRequester = focus, onSearch = { vm.commit(); focusManager.clearFocus() })
            if (searching) TextAction("Cancelar", { vm.query.value = ""; vm.filter.value = null; focusManager.clearFocus() })
        }
        LazyColumn(contentPadding = PaddingValues(top = 16.dp, bottom = bottomPadding + 24.dp)) {
            item {
                SectionHeader("Filtrar por")
                FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filters.forEach { f ->
                        val on = f == filter
                        Box(
                            Modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(18.dp)).background(if (on) c.accent else c.card)
                                .clickable { vm.filter.value = if (on) null else f }.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(f.label, style = DuckType.subhead, color = if (on) c.onAccent else c.label) }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
            if (searching) {
                if (results.isEmpty()) {
                    item { EmptyState(Icons.Rounded.SearchOff, "Nada encontrado", "Tente outro nome, número, ano ou grupo.") }
                } else {
                    item { SectionHeader("Edições · ${results.size}") }
                    itemsIndexed(results, key = { _, it -> it.id }) { i, comic ->
                        GroupRow(
                            title = comic.displayTitle,
                            subtitle = listOfNotNull(comic.year?.toString(), if (comic.isReading) pageLabel(comic).lowercase() else null).joinToString(" · ").ifEmpty { null },
                            modifier = Modifier.groupedItem(i, results.size, c.card),
                            leading = { CoverImage(comic.coverPath, comic.series, Modifier.width(38.dp), elevation = 2.dp) },
                            chevron = true,
                            divider = i > 0,
                            dividerStart = 66.dp,
                            minHeight = 70.dp,
                            onClick = { vm.commit(); onOpen(comic.id) },
                        )
                    }
                }
            } else if (recent.isNotEmpty()) {
                item {
                    Row(Modifier.padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        SectionHeader("Buscas recentes", Modifier.weight(1f))
                        TextAction("Limpar", { vm.clearRecent() })
                    }
                }
                itemsIndexed(recent) { i, q ->
                    GroupRow(q, Modifier.groupedItem(i, recent.size, c.card), chevron = true, divider = i > 0, onClick = { vm.query.value = q })
                }
            }
        }
    }
}
