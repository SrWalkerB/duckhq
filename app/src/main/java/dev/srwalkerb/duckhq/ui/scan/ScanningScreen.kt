package dev.srwalkerb.duckhq.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.srwalkerb.duckhq.data.scanner.ScanItem
import dev.srwalkerb.duckhq.ui.common.groupedItem
import dev.srwalkerb.duckhq.ui.common.rememberContainer
import dev.srwalkerb.duckhq.ui.components.*
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.DuckType

@Composable
fun ScanningScreen(onDone: () -> Unit, onReview: (Long) -> Unit) {
    val container = rememberContainer()
    val scan by container.scanner.state.collectAsStateWithLifecycle()
    val c = Duck.colors
    val done = !scan.running

    Box(Modifier.fillMaxSize().background(c.bg)) {
        LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
            item { LargeTitle(if (done) "Pronto!" else "Organizando", Modifier.statusBarsPadding().padding(top = 20.dp)) }
            item {
                scan.folderName?.let { Text(if (it == "Celular inteiro") "No celular todo" else "Pasta $it", style = DuckType.subhead, color = c.secondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
                Column(
                    Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.card).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row {
                        Text(if (done) "Concluído" else "Lendo arquivos…", style = DuckType.subhead, fontWeight = FontWeight.SemiBold, color = c.label, modifier = Modifier.weight(1f))
                        Text("${scan.processed} de ${scan.total}", style = DuckType.subhead, color = c.secondary)
                    }
                    LinearProgress(if (scan.total == 0) (if (done) 1f else 0f) else scan.processed.toFloat() / scan.total, height = 6.dp, color = c.accent)
                    Text(
                        when {
                            done && scan.total == 0 -> "Nenhuma HQ encontrada nessa pasta. Procuramos arquivos .cbz, .cbr, .pdf e pastas com imagens."
                            done -> "Sua estante está pronta."
                            else -> "Pode usar o app enquanto isso. A estante se completa sozinha."
                        },
                        style = DuckType.footnote,
                        color = c.secondary,
                    )
                }
            }
            if (scan.recognized.isNotEmpty()) {
                item { SectionHeader("Reconhecidas") }
                itemsIndexed(scan.recognized, key = { _, it -> "ok" + it.comicId }) { i, item ->
                    ScanRow(item, Modifier.groupedItem(i, scan.recognized.size, c.card), i > 0) {
                        Icon(Icons.Rounded.CheckCircle, "Reconhecida", tint = c.success)
                    }
                }
            }
            if (scan.review.isNotEmpty()) {
                item { Spacer(Modifier.height(20.dp)); SectionHeader("Precisa de revisão") }
                itemsIndexed(scan.review, key = { _, it -> "rv" + it.comicId }) { i, item ->
                    ScanRow(item, Modifier.groupedItem(i, scan.review.size, c.card), i > 0) {
                        TextAction("Revisar", { onReview(item.comicId) })
                    }
                }
            }
        }
        AccentButton(
            "Ir para a biblioteca",
            onDone,
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth(),
        )
    }
}

@Composable
private fun ScanRow(item: ScanItem, modifier: Modifier, divider: Boolean, trailing: @Composable () -> Unit) {
    val c = Duck.colors
    Column(modifier) {
        if (divider) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 64.dp), thickness = 0.5.dp, color = c.separator)
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CoverImage(item.coverPath, item.title, Modifier.width(34.dp), elevation = 2.dp)
            Column(Modifier.weight(1f)) {
                Text(item.title, style = DuckType.subhead, fontWeight = FontWeight.SemiBold, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.fileName, style = DuckType.caption2, fontFamily = FontFamily.Monospace, color = c.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            trailing()
        }
    }
}
