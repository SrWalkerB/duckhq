package dev.srwalkerb.duckhq.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.srwalkerb.duckhq.ui.common.duckViewModel
import dev.srwalkerb.duckhq.ui.common.groupedItem
import dev.srwalkerb.duckhq.ui.components.BackBar
import dev.srwalkerb.duckhq.ui.components.CoverImage
import dev.srwalkerb.duckhq.ui.components.EmptyState
import dev.srwalkerb.duckhq.ui.components.GroupRow
import dev.srwalkerb.duckhq.ui.components.LargeTitle
import dev.srwalkerb.duckhq.ui.components.SectionFooter
import dev.srwalkerb.duckhq.ui.components.SectionHeader
import dev.srwalkerb.duckhq.ui.components.TextAction
import dev.srwalkerb.duckhq.ui.library.HiddenViewModel
import dev.srwalkerb.duckhq.ui.theme.Duck

/** Arquivos que o usuário escondeu da biblioteca. Um toque em "Mostrar" devolve o item. */
@Composable
fun HiddenScreen(onBack: () -> Unit) {
    val vm = duckViewModel { c, _ -> HiddenViewModel(c) }
    val hidden by vm.hidden.collectAsStateWithLifecycle()
    val c = Duck.colors
    val list = hidden

    Column(Modifier.fillMaxSize().background(c.bg)) {
        BackBar("Ajustes", onBack) {
            if (!list.isNullOrEmpty()) TextAction("Mostrar todas", { vm.showAll() })
        }
        if (list == null) return@Column
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), modifier = Modifier.navigationBarsPadding()) {
            item { LargeTitle("HQs ocultas", Modifier.padding(bottom = 12.dp)) }
            if (list.isEmpty()) {
                item { EmptyState(Icons.Rounded.VisibilityOff, "Nada oculto", "Segure uma série ou uma edição na biblioteca e toque em Ocultar para tirar daqui o que não é HQ.") }
            } else {
                item { SectionHeader(if (list.size == 1) "1 arquivo" else "${list.size} arquivos") }
                itemsIndexed(list, key = { _, it -> it.id }) { i, comic ->
                    GroupRow(
                        title = comic.displayTitle,
                        subtitle = comic.fileName,
                        modifier = Modifier.groupedItem(i, list.size, c.card),
                        leading = { CoverImage(comic.coverPath, comic.series, Modifier.width(34.dp), elevation = 2.dp, dimmed = true) },
                        trailing = { TextAction("Mostrar", { vm.show(comic.id) }) },
                        divider = i > 0,
                        dividerStart = 62.dp,
                        minHeight = 62.dp,
                    )
                }
                item { SectionFooter("Os arquivos continuam no celular. Ocultas não aparecem na biblioteca, nas séries nem na busca, e continuam ocultas quando o app organiza de novo.") }
            }
        }
    }
}
