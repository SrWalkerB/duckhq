package dev.srwalkerb.duckhq.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.srwalkerb.duckhq.data.AppContainer
import dev.srwalkerb.duckhq.data.db.ComicEntity
import dev.srwalkerb.duckhq.data.db.MetadataSource
import dev.srwalkerb.duckhq.data.metadata.FilenameParser
import dev.srwalkerb.duckhq.ui.common.duckViewModel
import dev.srwalkerb.duckhq.ui.common.formatLabel
import dev.srwalkerb.duckhq.ui.common.formatSize
import dev.srwalkerb.duckhq.ui.components.*
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.DuckType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetailsViewModel(private val c: AppContainer, val id: Long) : ViewModel() {
    val comic: StateFlow<ComicEntity?> = c.comics.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(e: EditState) = viewModelScope.launch {
        val cur = c.comics.get(id) ?: return@launch
        val number = e.number.trim().takeIf { it.isNotEmpty() }?.let { FilenameParser.normalizeNumber(it.replace(',', '.')) }
        c.comics.update(
            cur.copy(
                series = e.series.trim().ifEmpty { cur.series },
                number = number,
                numberSort = FilenameParser.numberSort(number),
                year = e.year.trim().toIntOrNull(),
                scanGroup = e.group.trim().ifEmpty { null },
                writer = e.writer.trim().ifEmpty { null },
                artist = e.artist.trim().ifEmpty { null },
                metadataSource = MetadataSource.MANUAL,
                needsReview = false,
            ),
        )
    }

    fun toggleHidden() = viewModelScope.launch { comic.value?.let { c.comics.setHidden(id, !it.hidden) } }
    fun toggleFavorite() = viewModelScope.launch { comic.value?.let { c.comics.setFavorite(id, !it.favorite) } }
    fun toggleRead() = viewModelScope.launch {
        val cur = comic.value ?: return@launch
        if (cur.finished) c.comics.markUnread(id) else c.comics.markRead(id, System.currentTimeMillis())
    }
}

data class EditState(
    val series: String = "",
    val number: String = "",
    val year: String = "",
    val group: String = "",
    val writer: String = "",
    val artist: String = "",
)

private fun ComicEntity.toEdit() = EditState(series, number ?: "", year?.toString() ?: "", scanGroup ?: "", writer ?: "", artist ?: "")

@Composable
fun DetailsScreen(id: Long, onBack: () -> Unit, onRead: (Long) -> Unit) {
    val vm = duckViewModel(key = "details:$id") { c, _ -> DetailsViewModel(c, id) }
    val comic by vm.comic.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    var edit by remember { mutableStateOf(EditState()) }
    val c = Duck.colors

    Column(Modifier.fillMaxSize().background(c.bg)) {
        BackBar("Voltar", onBack) {
            val cur = comic
            if (cur != null) {
                TextAction(if (editing) "Salvar" else "Editar", {
                    if (editing) vm.save(edit) else edit = cur.toEdit()
                    editing = !editing
                })
            }
        }
        val cm = comic ?: return@Column
        LazyColumn(Modifier.imePadding(), contentPadding = PaddingValues(bottom = 40.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CoverImage(cm.coverPath, cm.series, Modifier.width(124.dp), elevation = 10.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(cm.displayTitle, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = c.label, textAlign = TextAlign.Center)
                    Text(
                        listOfNotNull(cm.year?.toString(), "${cm.pageCount} páginas").joinToString(" · "),
                        style = DuckType.subhead,
                        color = c.secondary,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentButton(
                            if (cm.isReading) "Continuar" else "Ler agora",
                            { onRead(cm.id) },
                            Modifier.weight(1f),
                            icon = Icons.Rounded.PlayArrow,
                            height = 44.dp,
                            corner = 12.dp,
                        )
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(c.card).clickable { vm.toggleFavorite() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (cm.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                if (cm.favorite) "Remover dos favoritos" else "Favoritar",
                                tint = c.accentText,
                            )
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(24.dp))
                SectionHeader("Informações")
                GroupedCard {
                    if (editing) {
                        EditRow("Série", edit.series, false) { edit = edit.copy(series = it) }
                        EditRow("Número", edit.number, true, numeric = true) { edit = edit.copy(number = it) }
                        EditRow("Ano", edit.year, true, numeric = true) { edit = edit.copy(year = it) }
                        EditRow("Grupo", edit.group, true) { edit = edit.copy(group = it) }
                    } else {
                        GroupRow("Série", value = cm.series)
                        GroupRow("Número", value = cm.number ?: "—", divider = true)
                        GroupRow("Ano", value = cm.year?.toString() ?: "—", divider = true)
                        GroupRow("Grupo", value = cm.scanGroup ?: "—", divider = true)
                    }
                }
            }
            item {
                Spacer(Modifier.height(22.dp))
                SectionHeader("Créditos")
                GroupedCard {
                    if (editing) {
                        EditRow("Roteiro", edit.writer, false) { edit = edit.copy(writer = it) }
                        EditRow("Arte", edit.artist, true) { edit = edit.copy(artist = it) }
                    } else {
                        val add = { edit = cm.toEdit(); editing = true }
                        GroupRow("Roteiro", value = cm.writer ?: "Adicionar", valueColor = if (cm.writer == null) c.accentText else null, onClick = add)
                        GroupRow("Arte", value = cm.artist ?: "Adicionar", valueColor = if (cm.artist == null) c.accentText else null, divider = true, onClick = add)
                    }
                }
            }
            cm.summary?.let { summary ->
                item {
                    Spacer(Modifier.height(22.dp))
                    SectionHeader("Sinopse")
                    GroupedCard { Text(summary, style = DuckType.subhead, color = c.label, modifier = Modifier.padding(16.dp)) }
                }
            }
            item {
                Spacer(Modifier.height(22.dp))
                SectionHeader("Arquivo")
                GroupedCard {
                    GroupRow("Nome", value = cm.fileName)
                    GroupRow("Tamanho", value = "${formatSize(cm.sizeBytes)} · ${formatLabel(cm.format)}", divider = true)
                    GroupRow(
                        "Metadados",
                        value = when (cm.metadataSource) {
                            MetadataSource.COMIC_INFO -> "ComicInfo.xml"
                            MetadataSource.FILENAME -> "Do nome do arquivo"
                            MetadataSource.MANUAL -> "Editados por você"
                        },
                        divider = true,
                    )
                }
                if (!cm.hasComicInfo) SectionFooter("Este arquivo não tem ComicInfo.xml. Edite o que quiser; o arquivo original não é alterado.")
                if (cm.needsReview) SectionFooter("Não conseguimos ler as páginas deste arquivo. Ele pode estar corrompido ou usar RAR 5.")
            }
            item {
                Spacer(Modifier.height(22.dp))
                GroupedCard {
                    GroupRow(
                        if (cm.finished) "Marcar como não lida" else "Marcar como lida",
                        titleColor = c.accentText,
                        onClick = { vm.toggleRead() },
                    )
                    GroupRow(
                        if (cm.hidden) "Mostrar na biblioteca" else "Ocultar da biblioteca",
                        titleColor = if (cm.hidden) c.accentText else c.destructive,
                        divider = true,
                        onClick = { vm.toggleHidden(); if (!cm.hidden) onBack() },
                    )
                }
                SectionFooter("Ocultar não apaga o arquivo. Ele continua no celular e volta pelos Ajustes, em HQs ocultas.")
            }
        }
    }
}

@Composable
private fun EditRow(label: String, value: String, divider: Boolean, numeric: Boolean = false, onChange: (String) -> Unit) {
    val c = Duck.colors
    Column {
        if (divider) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = c.separator)
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = DuckType.callout, color = c.label, modifier = Modifier.width(96.dp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = DuckType.callout.copy(color = c.accentText, textAlign = TextAlign.End),
                cursorBrush = SolidColor(c.accentText),
                keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
