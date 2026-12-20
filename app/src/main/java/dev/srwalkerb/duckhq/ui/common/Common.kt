package dev.srwalkerb.duckhq.ui.common

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.srwalkerb.duckhq.DuckHQApp
import dev.srwalkerb.duckhq.data.AppContainer
import dev.srwalkerb.duckhq.data.db.ComicEntity
import dev.srwalkerb.duckhq.data.db.ComicFormat
import dev.srwalkerb.duckhq.data.db.SeriesSummary
import dev.srwalkerb.duckhq.ui.components.AccentButton
import dev.srwalkerb.duckhq.ui.components.CoverImage
import dev.srwalkerb.duckhq.ui.components.LinearProgress
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.DuckType
import kotlinx.coroutines.launch

@Composable
fun rememberContainer(): AppContainer {
    val context = LocalContext.current
    return remember { (context.applicationContext as DuckHQApp).container }
}

@Composable
inline fun <reified VM : ViewModel> duckViewModel(
    key: String? = null,
    crossinline create: (AppContainer, SavedStateHandle) -> VM,
): VM = viewModel(
    key = key,
    factory = viewModelFactory {
        initializer {
            val app = this[APPLICATION_KEY] as DuckHQApp
            create(app.container, createSavedStateHandle())
        }
    },
)

/** Abre o seletor de pastas do sistema; guarda a permissão e começa a organizar. */
@Composable
fun rememberFolderPicker(onPicked: () -> Unit = {}): () -> Unit {
    val container = rememberContainer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            scope.launch {
                container.settings.addFolder(uri.toString())
                container.scanner.scanAll()
                onPicked()
            }
        }
    }
    return { launcher.launch(null) }
}

/**
 * Liga a busca no celular inteiro. No Android 11+ abre a tela do sistema
 * "Acesso a todos os arquivos"; quando a pessoa volta com a permissão dada, começa a organizar.
 */
@Composable
fun rememberDeviceScan(onStarted: () -> Unit = {}): () -> Unit {
    val container = rememberContainer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val start = {
        scope.launch {
            container.settings.setDeviceScan(true)
            container.scanner.scanAll()
            onStarted()
        }
        Unit
    }
    val settingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (dev.srwalkerb.duckhq.data.storage.StorageAccess.hasAllFiles(context)) start()
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) start()
    }
    return {
        when {
            dev.srwalkerb.duckhq.data.storage.StorageAccess.hasAllFiles(context) -> start()
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R -> {
                val perApp = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + context.packageName))
                runCatching { settingsLauncher.launch(perApp) }
                    .onFailure { runCatching { settingsLauncher.launch(Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) } }
            }
            else -> permissionLauncher.launch(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
}

val comicMimeTypes = arrayOf(
    "application/vnd.comicbook+zip", "application/x-cbz", "application/vnd.comicbook-rar", "application/x-cbr",
    "application/x-rar-compressed", "application/vnd.rar", "application/zip", "application/pdf", "application/octet-stream",
)

/** Abre o seletor de arquivos; importa a HQ escolhida e devolve o id. */
@Composable
fun rememberFilePicker(onImported: (Long) -> Unit): () -> Unit {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch { onImported(container.scanner.importSingle(uri)) }
    }
    return { launcher.launch(comicMimeTypes) }
}

fun formatLabel(f: ComicFormat): String = when (f) {
    ComicFormat.ZIP -> "CBZ"
    ComicFormat.RAR -> "CBR"
    ComicFormat.PDF -> "PDF"
    ComicFormat.FOLDER -> "Pasta de imagens"
}

fun formatSize(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "%.1f GB".format(bytes / 1e9)
    bytes >= 1_000_000 -> "%.0f MB".format(bytes / 1e6)
    bytes >= 1_000 -> "%.0f KB".format(bytes / 1e3)
    else -> "$bytes B"
}

fun editionsLabel(n: Int) = if (n == 1) "1 edição" else "$n edições"

fun yearsLabel(min: Int?, max: Int?): String? = when {
    min == null -> null
    max == null || max == min -> "$min"
    else -> "$min–$max"
}

fun seriesStatus(s: SeriesSummary): String = when {
    s.readCount == s.total -> if (s.total == 1) "lida" else "todas lidas"
    s.readingCount > 0 && s.readCount == 0 -> "lendo"
    s.readCount == 0 -> "não iniciada"
    else -> if (s.readCount == 1) "1 lida" else "${s.readCount} lidas"
}

fun pageLabel(c: ComicEntity): String = "Página ${(c.currentPage + 1).coerceAtMost(c.pageCount.coerceAtLeast(1))} de ${c.pageCount}"

/** Fundo de cartão agrupado para itens soltos de uma LazyColumn (arredonda o primeiro e o último). */
fun Modifier.groupedItem(index: Int, count: Int, color: androidx.compose.ui.graphics.Color): Modifier {
    val top = if (index == 0) 12.dp else 0.dp
    val bottom = if (index == count - 1) 12.dp else 0.dp
    return this.padding(horizontal = 16.dp).fillMaxWidth()
        .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
        .background(color)
}

@Composable
fun ContinueCard(comic: ComicEntity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Duck.colors
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.card).clickable(onClick = onClick).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverImage(comic.coverPath, comic.series, Modifier.width(86.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("CONTINUAR LENDO", style = DuckType.caption, fontWeight = FontWeight.SemiBold, color = c.secondary, letterSpacing = 0.5.sp)
            Text(comic.displayTitle, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = c.label, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${pageLabel(comic)} · ${(comic.progress * 100).toInt()}%", style = DuckType.footnote, color = c.secondary)
            LinearProgress(comic.progress)
            Spacer(Modifier.height(2.dp))
            AccentButton("Continuar", onClick, icon = Icons.Rounded.PlayArrow, height = 34.dp, corner = 17.dp)
        }
    }
}

@Composable
fun ReadLabel() {
    val c = Duck.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Check, null, tint = c.success, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(2.dp))
        Text("Lida", style = DuckType.footnote, fontWeight = FontWeight.SemiBold, color = c.success)
    }
}

@Composable
fun NewLabel() {
    val c = Duck.colors
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(c.accent).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text("NOVA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.onAccent)
    }
}
