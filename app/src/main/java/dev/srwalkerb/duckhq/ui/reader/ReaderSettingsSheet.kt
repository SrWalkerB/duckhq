package dev.srwalkerb.duckhq.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.srwalkerb.duckhq.data.settings.AppSettings
import dev.srwalkerb.duckhq.data.settings.PageFit
import dev.srwalkerb.duckhq.data.settings.ReadingDirection
import dev.srwalkerb.duckhq.ui.components.SwitchRow

private val Sheet = Color(0xFF1C1C1E)
private val Tile = Color(0xFF2C2C2E)
private val Muted = Color(0xFFAEAEB2)
private val Gold = Color(0xFFFFC531)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSettingsSheet(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onDirection: (ReadingDirection) -> Unit,
    onFit: (PageFit) -> Unit,
    onTapEdges: (Boolean) -> Unit,
    onKeepScreenOn: (Boolean) -> Unit,
    onBrightness: (Float) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Sheet,
        contentColor = Color.White,
        dragHandle = { Box(Modifier.padding(top = 8.dp).size(36.dp, 5.dp).clip(CircleShape).background(Color(0xFF48484A))) },
    ) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Leitura", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onDismiss) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(Tile), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, "Fechar", tint = Color(0xFFD1D1D6), modifier = Modifier.size(16.dp))
                    }
                }
            }
            Label("Direção")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Option(Icons.AutoMirrored.Rounded.ArrowForward, "Normal", settings.direction == ReadingDirection.LTR) { onDirection(ReadingDirection.LTR) }
                Option(Icons.AutoMirrored.Rounded.ArrowBack, "Mangá", settings.direction == ReadingDirection.RTL) { onDirection(ReadingDirection.RTL) }
                Option(Icons.Rounded.ArrowDownward, "Webtoon", settings.direction == ReadingDirection.VERTICAL) { onDirection(ReadingDirection.VERTICAL) }
            }
            if (settings.direction != ReadingDirection.VERTICAL) {
                Label("Ajuste da página")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Option(Icons.Rounded.SwapHoriz, "Largura", settings.fit == PageFit.WIDTH) { onFit(PageFit.WIDTH) }
                    Option(Icons.Rounded.SwapVert, "Altura", settings.fit == PageFit.HEIGHT) { onFit(PageFit.HEIGHT) }
                    Option(Icons.Rounded.Fullscreen, "Tela inteira", settings.fit == PageFit.SCREEN) { onFit(PageFit.SCREEN) }
                }
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Tile).padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.BrightnessLow, null, tint = Muted, modifier = Modifier.size(20.dp))
                Slider(
                    value = if (settings.brightness < 0f) 0.5f else settings.brightness,
                    onValueChange = onBrightness,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color(0xFF48484A),
                    ),
                )
                Icon(Icons.Rounded.BrightnessHigh, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            if (settings.brightness >= 0f) {
                Text(
                    "Usar o brilho do sistema",
                    color = Gold,
                    fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onBrightness(-1f) }.padding(horizontal = 4.dp, vertical = 8.dp),
                )
            }
            Column(Modifier.clip(RoundedCornerShape(14.dp)).background(Tile)) {
                SwitchRow("Tocar nas bordas vira a página", settings.tapEdges, onTapEdges, dark = true)
                SwitchRow("Manter a tela ligada", settings.keepScreenOn, onKeepScreenOn, divider = true, dark = true)
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), color = Muted, fontSize = 13.sp)
}

@Composable
private fun RowScope.Option(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .weight(1f)
            .heightIn(min = 72.dp)
            .clip(shape)
            .background(Tile)
            .border(2.dp, if (selected) Gold else Color.Transparent, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, null, tint = Color.White)
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
