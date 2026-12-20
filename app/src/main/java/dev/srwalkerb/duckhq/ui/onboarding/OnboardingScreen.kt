package dev.srwalkerb.duckhq.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.srwalkerb.duckhq.ui.common.rememberDeviceScan
import dev.srwalkerb.duckhq.ui.common.rememberFilePicker
import dev.srwalkerb.duckhq.ui.common.rememberFolderPicker
import dev.srwalkerb.duckhq.ui.components.AccentButton
import dev.srwalkerb.duckhq.ui.components.DuckAppIcon
import dev.srwalkerb.duckhq.ui.components.TextAction
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.DuckType

@Composable
fun OnboardingScreen(onFolderPicked: () -> Unit, onFileOpened: (Long) -> Unit) {
    val pickFolder = rememberFolderPicker(onFolderPicked)
    val pickFile = rememberFilePicker(onFileOpened)
    val scanDevice = rememberDeviceScan(onFolderPicked)
    val c = Duck.colors
    Column(
        Modifier.fillMaxSize().background(c.card).systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        DuckAppIcon(120.dp)
        Spacer(Modifier.height(24.dp))
        Text("Bem-vindo ao DuckHQ", style = DuckType.largeTitle, color = c.label, textAlign = TextAlign.Center)
        Spacer(Modifier.height(36.dp))
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Feature(Icons.Rounded.LibraryBooks, "Sua estante, organizada", "Série, número e ano lidos dos arquivos, mesmo quando eles não têm metadados.")
            Feature(Icons.Rounded.AutoStories, "Leitura confortável", "Zoom, modo mangá da direita para a esquerda e rolagem vertical para webtoons.")
            Feature(Icons.Rounded.Lock, "Grátis, aberto e sem anúncios", "Seus arquivos não saem do celular. O código é aberto no GitHub.")
        }
        Spacer(Modifier.weight(1f).heightIn(min = 32.dp))
        Text("CBZ · CBR · PDF · pastas de imagens", style = DuckType.footnote, color = c.secondary)
        Spacer(Modifier.height(16.dp))
        AccentButton("Procurar no celular todo", scanDevice, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Text(
            "O Android vai pedir acesso a todos os arquivos. Nada sai do celular.",
            style = DuckType.footnote,
            color = c.secondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            TextAction("Escolher uma pasta", pickFolder)
            TextAction("Abrir um arquivo", pickFile)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, text: String) {
    val c = Duck.colors
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(icon, null, tint = c.accentText, modifier = Modifier.padding(top = 2.dp).size(30.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = DuckType.headline, color = c.label)
            Text(text, style = DuckType.subhead, color = c.secondary)
        }
    }
}
