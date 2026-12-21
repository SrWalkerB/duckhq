package dev.srwalkerb.duckhq.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.srwalkerb.duckhq.data.db.SeriesSummary
import dev.srwalkerb.duckhq.ui.common.duckViewModel
import dev.srwalkerb.duckhq.ui.common.editionsLabel
import dev.srwalkerb.duckhq.ui.common.groupedItem
import dev.srwalkerb.duckhq.ui.common.seriesStatus
import dev.srwalkerb.duckhq.ui.components.CountBadge
import dev.srwalkerb.duckhq.ui.components.CoverImage
import dev.srwalkerb.duckhq.ui.components.EmptyState
import dev.srwalkerb.duckhq.ui.components.GroupRow
import dev.srwalkerb.duckhq.ui.components.LargeTitle
import dev.srwalkerb.duckhq.ui.components.SectionHeader
import dev.srwalkerb.duckhq.ui.components.SegmentedControl
import dev.srwalkerb.duckhq.ui.theme.Duck

@Composable
fun SeriesListScreen(bottomPadding: Dp, onOpenSeries: (SeriesSummary) -> Unit) {
    val vm = duckViewModel { c, _ -> SeriesListViewModel(c) }
    val series by vm.series.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val c = Duck.colors
    val list = series ?: return

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding + 24.dp),
    ) {
        item { LargeTitle("Séries", Modifier.statusBarsPadding().padding(top = 8.dp, bottom = 12.dp)) }
        item {
            SegmentedControl(
                listOf("Recentes", "A–Z", "Progresso"),
                sort.ordinal,
                { vm.sort.value = SeriesSort.entries[it] },
                Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        if (list.isEmpty()) {
            item { EmptyState(Icons.Rounded.CollectionsBookmark, "Nenhuma série ainda", "As séries aparecem aqui quando o app organiza suas pastas.") }
        } else {
            item {
                Spacer(Modifier.height(16.dp))
                SectionHeader((if (list.size == 1) "1 série" else "${list.size} séries") + " · " + "${editionsLabel(list.sumOf { it.total })}")
            }
            itemsIndexed(list, key = { _, s -> s.series }) { i, s ->
                var menu by remember { mutableStateOf(false) }
                Box {
                GroupRow(
                    title = s.series,
                    subtitle = "${editionsLabel(s.total)} · ${seriesStatus(s)}",
                    modifier = Modifier.groupedItem(i, list.size, c.card),
                    leading = { CoverImage(s.coverPath, s.series, Modifier.width(38.dp), elevation = 2.dp) },
                    trailing = { if (s.newCount > 0 && s.readCount + s.readingCount > 0) CountBadge(s.newCount) },
                    chevron = true,
                    divider = i > 0,
                    dividerStart = 66.dp,
                    minHeight = 70.dp,
                    onLongClick = { menu = true },
                    onClick = { onOpenSeries(s) },
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Ocultar série") }, onClick = { menu = false; vm.hideSeries(s.series) })
                }
                }
            }
        }
    }
}
