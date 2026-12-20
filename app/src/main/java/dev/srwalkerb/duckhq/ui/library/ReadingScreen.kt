package dev.srwalkerb.duckhq.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.srwalkerb.duckhq.ui.common.ContinueCard
import dev.srwalkerb.duckhq.ui.common.duckViewModel
import dev.srwalkerb.duckhq.ui.common.groupedItem
import dev.srwalkerb.duckhq.ui.common.pageLabel
import dev.srwalkerb.duckhq.ui.components.CoverImage
import dev.srwalkerb.duckhq.ui.components.EmptyState
import dev.srwalkerb.duckhq.ui.components.GroupRow
import dev.srwalkerb.duckhq.ui.components.LargeTitle
import dev.srwalkerb.duckhq.ui.components.ProgressRing
import dev.srwalkerb.duckhq.ui.components.SectionHeader
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.DuckType

@Composable
fun ReadingScreen(bottomPadding: Dp, onRead: (Long) -> Unit, onDetails: (Long) -> Unit) {
    val vm = duckViewModel { c, _ -> ReadingViewModel(c) }
    val inProgress by vm.inProgress.collectAsStateWithLifecycle()
    val finished by vm.finished.collectAsStateWithLifecycle()
    val c = Duck.colors
    val list = inProgress ?: return
    val rest = list.drop(1)

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item { LargeTitle("Lendo agora", Modifier.statusBarsPadding().padding(top = 8.dp, bottom = 14.dp)) }
        if (list.isEmpty() && finished.isEmpty()) {
            item { EmptyState(Icons.Rounded.AutoStories, "Nada em andamento", "Abra uma HQ na Biblioteca e ela aparece aqui para você continuar de onde parou.") }
        }
        list.firstOrNull()?.let { first ->
            item { ContinueCard(first, { onRead(first.id) }, Modifier.padding(horizontal = 20.dp)) }
        }
        if (rest.isNotEmpty()) {
            item { Spacer(Modifier.height(24.dp)); SectionHeader("Em andamento") }
            itemsIndexed(rest, key = { _, it -> it.id }) { i, comic ->
                GroupRow(
                    title = comic.displayTitle,
                    subtitle = pageLabel(comic),
                    modifier = Modifier.groupedItem(i, rest.size, c.card),
                    leading = { CoverImage(comic.coverPath, comic.series, Modifier.width(38.dp), elevation = 2.dp) },
                    trailing = { ProgressRing(comic.progress, 34.dp) },
                    divider = i > 0,
                    dividerStart = 66.dp,
                    minHeight = 70.dp,
                    onLongClick = { onDetails(comic.id) },
                    onClick = { onRead(comic.id) },
                )
            }
        }
        if (finished.isNotEmpty()) {
            item {
                Text(
                    "Lidas recentemente",
                    style = DuckType.title2,
                    color = c.label,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 12.dp),
                )
            }
            finished.chunked(3).forEach { row ->
                item {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        row.forEach { comic ->
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { onDetails(comic.id) },
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box {
                                    CoverImage(comic.coverPath, comic.series, Modifier.fillMaxWidth())
                                    Box(
                                        Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.White),
                                        contentAlignment = Alignment.Center,
                                    ) { Icon(Icons.Rounded.Check, "Lida", tint = c.success, modifier = Modifier.size(16.dp)) }
                                }
                                Text(comic.displayTitle, style = DuckType.footnote, fontWeight = FontWeight.SemiBold, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
