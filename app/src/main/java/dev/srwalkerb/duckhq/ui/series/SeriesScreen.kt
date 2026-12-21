package dev.srwalkerb.duckhq.ui.series

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.srwalkerb.duckhq.data.db.ComicEntity
import dev.srwalkerb.duckhq.ui.common.NewLabel
import dev.srwalkerb.duckhq.ui.common.ReadLabel
import dev.srwalkerb.duckhq.ui.common.duckViewModel
import dev.srwalkerb.duckhq.ui.common.editionsLabel
import dev.srwalkerb.duckhq.ui.common.groupedItem
import dev.srwalkerb.duckhq.ui.common.yearsLabel
import dev.srwalkerb.duckhq.ui.components.AccentButton
import dev.srwalkerb.duckhq.ui.components.BackBar
import dev.srwalkerb.duckhq.ui.components.CoverImage
import dev.srwalkerb.duckhq.ui.components.GroupRow
import dev.srwalkerb.duckhq.ui.components.LinearProgress
import dev.srwalkerb.duckhq.ui.components.ProgressRing
import dev.srwalkerb.duckhq.ui.components.SegmentedControl
import dev.srwalkerb.duckhq.ui.library.IssueFilter
import dev.srwalkerb.duckhq.ui.library.SeriesViewModel
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.DuckType

@Composable
fun SeriesScreen(name: String, onBack: () -> Unit, onRead: (Long) -> Unit, onDetails: (Long) -> Unit) {
    val vm = duckViewModel(key = "series:$name") { c, _ -> SeriesViewModel(c, name) }
    val all by vm.all.collectAsStateWithLifecycle()
    val visible by vm.visible.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val c = Duck.colors
    val issues = all ?: emptyList()
    val next = issues.filter { it.isReading }.maxByOrNull { it.lastReadAt ?: 0 }
        ?: issues.firstOrNull { !it.finished }
    val readCount = issues.count { it.finished }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        var topMenu by remember { mutableStateOf(false) }
        BackBar("Voltar", onBack) {
            Box {
                IconButton({ topMenu = true }) { Icon(Icons.Rounded.MoreHoriz, "Mais opções", tint = c.accentText) }
                DropdownMenu(expanded = topMenu, onDismissRequest = { topMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Ocultar série") },
                        leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
                        onClick = { topMenu = false; vm.hideAll(); onBack() },
                    )
                }
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), modifier = Modifier.navigationBarsPadding()) {
            item {
                Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CoverImage(issues.firstOrNull()?.coverPath, name, Modifier.width(116.dp), elevation = 8.dp)
                    Column(Modifier.weight(1f).align(androidx.compose.ui.Alignment.Bottom), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(name, fontSize = 28.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = c.label)
                        val years = yearsLabel(issues.mapNotNull { it.year }.minOrNull(), issues.mapNotNull { it.year }.maxOrNull())
                        Text(listOfNotNull(editionsLabel(issues.size), years).joinToString(" · "), style = DuckType.subhead, color = c.secondary)
                        LinearProgress(if (issues.isEmpty()) 0f else readCount.toFloat() / issues.size, Modifier.padding(top = 4.dp))
                        Text("$readCount de ${issues.size} lidas", style = DuckType.footnote, color = c.secondary)
                        Spacer(Modifier.height(4.dp))
                        val target = next ?: issues.firstOrNull()
                        if (target != null) {
                            val label = when {
                                next == null -> "Ler de novo"
                                next.isReading -> "Continuar" + (next.number?.let { " #${it.padStart(2, '0')}" } ?: "")
                                else -> "Ler" + (next.number?.let { " #${it.padStart(2, '0')}" } ?: "")
                            }
                            AccentButton(label, { onRead(target.id) }, icon = Icons.Rounded.PlayArrow, height = 36.dp, corner = 18.dp)
                        }
                    }
                }
            }
            item {
                SegmentedControl(
                    listOf("Todas", "Não lidas", "Lidas"),
                    filter.ordinal,
                    { vm.filter.value = IssueFilter.entries[it] },
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                )
            }
            itemsIndexed(visible, key = { _, it -> it.id }) { i, comic ->
                IssueRow(
                    comic = comic,
                    modifier = Modifier.groupedItem(i, visible.size, c.card),
                    divider = i > 0,
                    onClick = { onRead(comic.id) },
                    onDetails = { onDetails(comic.id) },
                    onToggleRead = { if (comic.finished) vm.markUnread(comic.id) else vm.markRead(comic.id) },
                    onHide = { vm.hide(comic.id) },
                )
            }
        }
    }
}

@Composable
private fun IssueRow(
    comic: ComicEntity,
    modifier: Modifier,
    divider: Boolean,
    onClick: () -> Unit,
    onDetails: () -> Unit,
    onToggleRead: () -> Unit,
    onHide: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        GroupRow(
            title = comic.displayTitle,
            subtitle = listOfNotNull(
                comic.year?.toString(),
                if (comic.isReading) "página ${comic.currentPage + 1} de ${comic.pageCount}" else "${comic.pageCount} páginas",
            ).joinToString(" · "),
            leading = { CoverImage(comic.coverPath, comic.series, Modifier.width(34.dp), elevation = 2.dp, dimmed = comic.finished) },
            trailing = {
                when {
                    comic.finished -> ReadLabel()
                    comic.isReading -> ProgressRing(comic.progress, 30.dp)
                    else -> NewLabel()
                }
            },
            divider = divider,
            dividerStart = 62.dp,
            minHeight = 66.dp,
            onLongClick = { menu = true },
            onClick = onClick,
        )
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Detalhes") }, onClick = { menu = false; onDetails() })
            DropdownMenuItem(
                text = { Text(if (comic.finished) "Marcar como não lida" else "Marcar como lida") },
                onClick = { menu = false; onToggleRead() },
            )
            DropdownMenuItem(text = { Text("Ocultar") }, onClick = { menu = false; onHide() })
        }
    }
}
