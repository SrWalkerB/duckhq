package dev.srwalkerb.duckhq.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.DuckType
import java.io.File
import kotlin.math.absoluteValue

/** Logo oficial do DuckHQ (ícone do app). */
@Composable
fun DuckAppIcon(size: Dp, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Image(
        painter = androidx.compose.ui.res.painterResource(dev.srwalkerb.duckhq.R.drawable.duck_logo),
        contentDescription = "DuckHQ",
        modifier = modifier.size(size),
    )
}

/** O pato do DuckHQ desenhado em Canvas. */
@Composable
fun DuckLogo(size: Dp, modifier: Modifier = Modifier, withBackground: Boolean = true) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 64f
        if (withBackground) drawCircle(Color(0xFFFFC531), radius = 30f * s, center = Offset(32f * s, 32f * s))
        drawCircle(Color(0xFF17171A), radius = 4f * s, center = Offset(38f * s, 25f * s))
        val beak = Path().apply {
            moveTo(44f * s, 33f * s)
            cubicTo(52f * s, 33f * s, 58f * s, 35f * s, 58f * s, 38f * s)
            cubicTo(58f * s, 41f * s, 52f * s, 43f * s, 44f * s, 43f * s)
            cubicTo(40f * s, 43f * s, 38f * s, 41f * s, 38f * s, 38f * s)
            cubicTo(38f * s, 35f * s, 40f * s, 33f * s, 44f * s, 33f * s)
            close()
        }
        drawPath(beak, Color(0xFFF07B22))
        val smile = Path().apply {
            moveTo(14f * s, 44f * s)
            cubicTo(20f * s, 50f * s, 32f * s, 52f * s, 42f * s, 47f * s)
        }
        drawPath(smile, Color(0xFF17171A), style = Stroke(width = 3f * s, cap = StrokeCap.Round))
    }
}

private val coverPalette = listOf(
    Color(0xFF22307A), Color(0xFFB3261E), Color(0xFF1F5E4D), Color(0xFF3A3A3F), Color(0xFFD9692A), Color(0xFF5B3E96),
)

/** Capa 2:3 com sombra; sem imagem, mostra o título sobre uma cor derivada do nome. */
@Composable
fun CoverImage(
    path: String?,
    title: String,
    modifier: Modifier = Modifier,
    corner: Dp = 6.dp,
    elevation: Dp = 6.dp,
    dimmed: Boolean = false,
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .aspectRatio(2f / 3f)
            .shadow(elevation, shape, clip = false)
            .clip(shape)
            .background(coverPalette[title.hashCode().absoluteValue % coverPalette.size]),
    ) {
        if (path != null) {
            AsyncImage(
                model = File(path),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                title.uppercase(),
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                lineHeight = 12.sp,
                modifier = Modifier.padding(6.dp),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (dimmed) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.4f)))
    }
}

@Composable
fun LinearProgress(progress: Float, modifier: Modifier = Modifier, height: Dp = 4.dp, color: Color = Duck.colors.label) {
    val c = Duck.colors
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(c.track)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(height).clip(CircleShape).background(color))
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    size: Dp,
    modifier: Modifier = Modifier,
    stroke: Dp = 4.dp,
    color: Color = Duck.colors.label,
    track: Color = Duck.colors.track,
    showLabel: Boolean = false,
    labelColor: Color = Duck.colors.label,
) {
    val pct = (progress.coerceIn(0f, 1f) * 100).toInt()
    Box(modifier.size(size).semantics { contentDescription = "$pct% lido" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val d = this.size.minDimension - w
            val tl = Offset(w / 2, w / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(w))
            drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, tl, Size(d, d), style = Stroke(w, cap = StrokeCap.Round))
        }
        if (showLabel) Text("$pct%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = labelColor)
    }
}

@Composable
fun AccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 50.dp,
    corner: Dp = 14.dp,
    enabled: Boolean = true,
) {
    val c = Duck.colors
    Row(
        modifier
            .heightIn(min = height)
            .clip(RoundedCornerShape(corner))
            .background(if (enabled) c.accent else c.fill)
            .combinedClickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = c.onAccent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = if (enabled) c.onAccent else c.secondary, style = DuckType.headline)
    }
}

@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = Duck.colors
    Box(
        modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(8.dp))
            .combinedClickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = DuckType.body, color = if (enabled) c.accentText else c.tertiary)
    }
}

@Composable
fun LargeTitle(
    text: String,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(text, style = DuckType.largeTitle, color = Duck.colors.label, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Barra de navegação de tela empilhada: "‹ Voltar" + ações à direita. */
@Composable
fun BackBar(label: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    val c = Duck.colors
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 8.dp, top = 4.dp).height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.clip(RoundedCornerShape(10.dp)).combinedClickable(role = Role.Button, onClick = onBack)
                .heightIn(min = 44.dp).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, null, tint = c.accentText, modifier = Modifier.padding(start = 10.dp).size(20.dp))
            Text(label, style = DuckType.body, color = c.accentText)
        }
        Spacer(Modifier.weight(1f))
        actions()
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = DuckType.footnote,
        color = Duck.colors.secondary,
        modifier = modifier.padding(start = 32.dp, end = 32.dp, bottom = 6.dp),
    )
}

@Composable
fun SectionFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = DuckType.footnote,
        color = Duck.colors.secondary,
        modifier = modifier.padding(start = 32.dp, end = 32.dp, top = 6.dp),
    )
}

@Composable
fun GroupedCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Duck.colors.card),
        content = content,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GroupRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    valueColor: Color? = null,
    titleColor: Color? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    chevron: Boolean = false,
    divider: Boolean = false,
    dividerStart: Dp = 16.dp,
    minHeight: Dp = 44.dp,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = Duck.colors
    Column(modifier.fillMaxWidth()) {
        if (divider) HorizontalDivider(Modifier.padding(start = dividerStart), thickness = 0.5.dp, color = c.separator)
        Row(
            Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null || onLongClick != null) {
                        Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
                    } else Modifier,
                )
                .heightIn(min = minHeight)
                .padding(start = 16.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leading?.invoke()
            Column(if (value == null) Modifier.weight(1f) else Modifier) {
                Text(title, style = DuckType.callout, color = titleColor ?: c.label, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, style = DuckType.footnote, color = c.secondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (value != null) {
                Text(
                    value,
                    style = DuckType.callout,
                    color = valueColor ?: c.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
            trailing?.invoke()
            if (chevron) Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = c.tertiary, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, divider: Boolean = false, dark: Boolean = false) {
    val c = Duck.colors
    GroupRow(
        title = title,
        divider = divider,
        titleColor = if (dark) Color.White else null,
        minHeight = 48.dp,
        onClick = { onCheckedChange(!checked) },
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = c.accent,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = if (dark) Color(0xFF48484A) else c.track,
                    uncheckedBorderColor = Color.Transparent,
                ),
            )
        },
    )
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Duck.colors
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(c.fill).padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(32.dp)
                    .then(if (on) Modifier.shadow(2.dp, RoundedCornerShape(7.dp)) else Modifier)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (on) (if (c.isDark) Color(0xFF636366) else Color.White) else Color.Transparent)
                    .combinedClickable(role = Role.Tab, onClick = { onSelect(i) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = DuckType.subhead, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = c.label)
            }
        }
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Buscar HQs",
    focusRequester: FocusRequester? = null,
    onSearch: () -> Unit = {},
    onClickWhenReadOnly: (() -> Unit)? = null,
) {
    val c = Duck.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(c.fill)
            .then(if (onClickWhenReadOnly != null) Modifier.combinedClickable(onClick = onClickWhenReadOnly) else Modifier)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = c.secondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        if (onClickWhenReadOnly != null) {
            Text(placeholder, style = DuckType.body, color = c.secondary)
        } else {
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(placeholder, style = DuckType.body, color = c.secondary)
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = DuckType.body.copy(color = c.label),
                    cursorBrush = SolidColor(c.accentText),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth().then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier),
                )
            }
        }
    }
}

@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    val c = Duck.colors
    Box(
        modifier.heightIn(min = 22.dp).clip(CircleShape).background(c.accent).padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("$count", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.onAccent)
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, message: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) {
    val c = Duck.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, tint = c.tertiary, modifier = Modifier.size(48.dp))
        Text(title, style = DuckType.title3, color = c.label, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(message, style = DuckType.subhead, color = c.secondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        action()
    }
}
