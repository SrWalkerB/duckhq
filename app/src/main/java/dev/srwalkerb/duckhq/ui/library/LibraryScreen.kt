package dev.srwalkerb.duckhq.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.srwalkerb.duckhq.data.db.SeriesSummary
import dev.srwalkerb.duckhq.ui.common.ContinueCard
import dev.srwalkerb.duckhq.ui.common.duckViewModel
import dev.srwalkerb.duckhq.ui.common.editionsLabel
import dev.srwalkerb.duckhq.ui.components.AccentButton
import dev.srwalkerb.duckhq.ui.components.CoverImage
import dev.srwalkerb.duckhq.ui.components.DuckAppIcon
import dev.srwalkerb.duckhq.ui.components.EmptyState
import dev.srwalkerb.duckhq.ui.components.LargeTitle
import dev.srwalkerb.duckhq.ui.components.SearchField
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.DuckType

@Composable
fun LibraryScreen(
    bottomPadding: Dp,
    onOpenSeries: (SeriesSummary) -> Unit,
    onRead: (Long) -> Unit,
    onSettings: () -> Unit,
    onSeeAllSeries: () -> Unit,
    onSearch: () -> Unit,
    onScanning: () -> Unit,
    onPickFolder: () -> Unit,
) {
    val vm = duckViewModel { c, _ -> LibraryViewModel(c) }
    val series by vm.series.collectAsStateWithLifecycle()
    val cont by vm.continueReading.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    val c = Duck.colors
    val full: androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomPadding + 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = full) {
            LargeTitle("Biblioteca", Modifier.statusBarsPadding().padding(top = 8.dp), horizontalPadding = 0.dp) {
                DuckAppIcon(40.dp, Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onSettings))
            }
        }
        item(span = full) { SearchField("", {}, onClickWhenReadOnly = onSearch) }
        if (scan.running) {
            item(span = full) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.card).clickable(onClick = onScanning)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = c.accentText, strokeWidth = 2.dp)
                    Text("Organizando… ${scan.processed} de ${scan.total}", style = DuckType.subhead, color = c.label, modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = c.tertiary, modifier = Modifier.size(14.dp))
                }
            }
        }
        cont?.let { comic -> item(span = full) { ContinueCard(comic, onClick = { onRead(comic.id) }) } }

        val list = series
        if (list != null && list.isEmpty() && !scan.running) {
            item(span = full) {
                EmptyState(Icons.Rounded.LibraryBooks, "Sua estante está vazia", "Escolha a pasta onde estão suas HQs (.cbz, .cbr ou .pdf).") {
                    AccentButton("Escolher pasta", onPickFolder, icon = Icons.Rounded.CreateNewFolder)
                }
            }
        } else if (list != null && list.isNotEmpty()) {
            item(span = full) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    Text("Séries", style = DuckType.title2, color = c.label, modifier = Modifier.weight(1f))
                    Row(
                        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onSeeAllSeries).heightIn(min = 44.dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Ver tudo", style = DuckType.subhead, color = c.accentText)
                        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = c.accentText, modifier = Modifier.padding(start = 2.dp).size(12.dp))
                    }
                }
            }
            items(list, key = { it.series }) { s -> SeriesTile(s, onHide = { vm.hideSeries(s.series) }) { onOpenSeries(s) } }
        }
    }
}

@Composable
private fun SeriesTile(s: SeriesSummary, onHide: () -> Unit, onClick: () -> Unit) {
    val c = Duck.colors
    var menu by remember { mutableStateOf(false) }
    Box {
    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
        DropdownMenuItem(text = { Text("Ocultar série") }, onClick = { menu = false; onHide() })
    }
    Column(Modifier.clip(RoundedCornerShape(8.dp)).combinedClickable(onLongClick = { menu = true }, onClick = onClick), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box {
            CoverImage(s.coverPath, s.series, Modifier.fillMaxWidth())
            if (s.newCount > 0 && s.readCount + s.readingCount > 0) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(5.dp).clip(CircleShape).background(c.accent).padding(horizontal = 6.dp, vertical = 1.dp),
                ) { Text("${s.newCount}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.onAccent) }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(s.series, style = DuckType.footnote, fontWeight = FontWeight.SemiBold, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(editionsLabel(s.total), style = DuckType.caption, color = c.secondary)
    }
    }
}
