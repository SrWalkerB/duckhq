package dev.srwalkerb.duckhq.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.srwalkerb.duckhq.BuildConfig
import dev.srwalkerb.duckhq.data.AppContainer
import dev.srwalkerb.duckhq.data.settings.AppSettings
import dev.srwalkerb.duckhq.data.settings.PageFit
import dev.srwalkerb.duckhq.data.settings.ReadingDirection
import dev.srwalkerb.duckhq.data.settings.ThemeMode
import dev.srwalkerb.duckhq.ui.common.AppInfo
import dev.srwalkerb.duckhq.ui.common.duckViewModel
import dev.srwalkerb.duckhq.ui.common.rememberFolderPicker
import dev.srwalkerb.duckhq.ui.common.rememberDeviceScan
import dev.srwalkerb.duckhq.data.storage.StorageAccess
import dev.srwalkerb.duckhq.ui.components.*
import dev.srwalkerb.duckhq.ui.theme.Duck
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(val c: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings?> = c.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val scan = c.scanner.state
    val hiddenCount: StateFlow<Int> = c.comics.observeHiddenCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    fun folderName(uri: String) = c.scanner.folderName(uri)
    fun removeFolder(uri: String) = viewModelScope.launch {
        c.settings.removeFolder(uri)
        c.scanner.removeFolder(uri)
    }
    fun scanNow() = c.scanner.scanAll()
    fun disableDeviceScan() = viewModelScope.launch {
        c.settings.setDeviceScan(false)
        c.scanner.removeFolder(StorageAccess.DEVICE_SOURCE)
    }
    fun setAutoScan(v: Boolean) = viewModelScope.launch { c.settings.setAutoScan(v) }
    fun setDirection(v: ReadingDirection) = viewModelScope.launch { c.settings.setDirection(v) }
    fun setFit(v: PageFit) = viewModelScope.launch { c.settings.setFit(v) }
    fun setTapEdges(v: Boolean) = viewModelScope.launch { c.settings.setTapEdges(v) }
    fun setKeepScreenOn(v: Boolean) = viewModelScope.launch { c.settings.setKeepScreenOn(v) }
    fun setTheme(v: ThemeMode) = viewModelScope.launch { c.settings.setTheme(v) }
}

fun directionLabel(d: ReadingDirection) = when (d) {
    ReadingDirection.LTR -> "Esquerda → direita"
    ReadingDirection.RTL -> "Mangá (direita → esquerda)"
    ReadingDirection.VERTICAL -> "Webtoon (vertical)"
}

fun fitLabel(f: PageFit) = when (f) {
    PageFit.WIDTH -> "Largura"
    PageFit.HEIGHT -> "Altura"
    PageFit.SCREEN -> "Tela inteira"
}

@Composable
fun SettingsScreen(onBack: () -> Unit, onHidden: () -> Unit) {
    val vm = duckViewModel { c, _ -> SettingsViewModel(c) }
    val s by vm.settings.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    val hiddenCount by vm.hiddenCount.collectAsStateWithLifecycle()
    val pickFolder = rememberFolderPicker()
    val scanDevice = rememberDeviceScan()
    val context = LocalContext.current
    var confirmRemove by remember { mutableStateOf<String?>(null) }
    val c = Duck.colors
    val settings = s ?: return

    Column(Modifier.fillMaxSize().background(c.bg)) {
        BackBar("Voltar", onBack)
        LazyColumn(contentPadding = PaddingValues(bottom = 40.dp), modifier = Modifier.navigationBarsPadding()) {
            item { LargeTitle("Ajustes", Modifier.padding(bottom = 18.dp)) }
            item {
                SectionHeader("Biblioteca")
                GroupedCard {
                    SwitchRow(
                        "Procurar no celular todo",
                        settings.deviceScan && StorageAccess.hasAllFiles(context),
                        { on -> if (on) scanDevice() else vm.disableDeviceScan() },
                    )
                    settings.folders.forEachIndexed { i, folder ->
                        GroupRow(
                            vm.folderName(folder),
                            leading = { Icon(Icons.Rounded.Folder, null, tint = c.accentText) },
                            trailing = {
                                IconButton({ confirmRemove = folder }) {
                                    Icon(Icons.Rounded.RemoveCircleOutline, "Remover pasta", tint = c.secondary)
                                }
                            },
                            divider = true,
                            dividerStart = 52.dp,
                        )
                    }
                    GroupRow("Adicionar pasta", titleColor = c.accentText, divider = true, onClick = pickFolder)
                    SwitchRow("Organizar ao abrir o app", settings.autoScan, vm::setAutoScan, divider = true)
                    GroupRow(
                        "Organizar agora",
                        titleColor = if (scan.running) c.tertiary else c.accentText,
                        value = if (scan.running) "${scan.processed} de ${scan.total}" else null,
                        divider = true,
                        onClick = { if (!scan.running) vm.scanNow() },
                    )
                    GroupRow("HQs ocultas", value = if (hiddenCount > 0) "$hiddenCount" else null, chevron = true, divider = true, onClick = onHidden)
                }
                SectionFooter("A busca no celular todo acha CBZ e CBR em qualquer pasta, inclusive anexos do WhatsApp e do Telegram. PDFs e pastas de imagens entram pelas pastas escolhidas. Achou um .zip que não é HQ? Segure ele na biblioteca e toque em Ocultar.")
                Spacer(Modifier.height(22.dp))
            }
            item {
                SectionHeader("Leitura")
                GroupedCard {
                    ChoiceRow("Direção", ReadingDirection.entries, settings.direction, ::directionLabel, vm::setDirection, divider = false)
                    ChoiceRow("Ajuste da página", PageFit.entries, settings.fit, ::fitLabel, vm::setFit, divider = true)
                    SwitchRow("Tocar nas bordas vira a página", settings.tapEdges, vm::setTapEdges, divider = true)
                    SwitchRow("Manter a tela ligada", settings.keepScreenOn, vm::setKeepScreenOn, divider = true)
                }
                Spacer(Modifier.height(22.dp))
            }
            item {
                SectionHeader("Aparência")
                GroupedCard {
                    SegmentedControl(
                        listOf("Sistema", "Claro", "Escuro"),
                        settings.theme.ordinal,
                        { vm.setTheme(ThemeMode.entries[it]) },
                        Modifier.padding(12.dp),
                    )
                }
                Spacer(Modifier.height(22.dp))
            }
            item {
                SectionHeader("Sobre")
                GroupedCard {
                    GroupRow("Versão", value = BuildConfig.VERSION_NAME)
                    GroupRow("Formatos", value = "CBZ, CBR, PDF, pastas", divider = true)
                    GroupRow(
                        "Código-fonte",
                        value = "GitHub",
                        chevron = true,
                        divider = true,
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppInfo.REPO_URL))) } },
                    )
                }
                SectionFooter("DuckHQ é gratuito, de código aberto e sem anúncios. Seus arquivos ficam só no seu aparelho.")
            }
        }
    }

    confirmRemove?.let { folder ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text("Remover pasta?") },
            text = { Text("As HQs de \"${vm.folderName(folder)}\" saem da biblioteca. Os arquivos não são apagados.") },
            confirmButton = { TextButton({ vm.removeFolder(folder); confirmRemove = null }) { Text("Remover") } },
            dismissButton = { TextButton({ confirmRemove = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun <T> ChoiceRow(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, divider: Boolean) {
    var open by remember { mutableStateOf(false) }
    Box {
        GroupRow(title, value = label(selected), chevron = true, divider = divider, onClick = { open = true })
        DropdownMenu(open, { open = false }) {
            options.forEach { o -> DropdownMenuItem(text = { Text(label(o)) }, onClick = { onSelect(o); open = false }) }
        }
    }
}
