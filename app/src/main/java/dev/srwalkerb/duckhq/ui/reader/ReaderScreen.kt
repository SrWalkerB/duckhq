package dev.srwalkerb.duckhq.ui.reader

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.srwalkerb.duckhq.data.settings.AppSettings
import dev.srwalkerb.duckhq.data.settings.ReadingDirection
import dev.srwalkerb.duckhq.ui.common.duckViewModel
import dev.srwalkerb.duckhq.ui.components.AccentButton
import kotlinx.coroutines.launch

private val GlassBg = Color(0xD9242426)
private val GlassBorder = Color(0x24FFFFFF)
private val Gold = Color(0xFFFFC531)

private fun Modifier.glass(shape: androidx.compose.ui.graphics.Shape) =
    this.clip(shape).background(GlassBg).border(0.5.dp, GlassBorder, shape)

@Composable
fun ReaderScreen(id: Long, onBack: () -> Unit, onDetails: (Long) -> Unit) {
    val vm = duckViewModel(key = "reader:$id") { c, _ -> ReaderViewModel(c, id) }
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val s = settings
        when {
            state.loading || s == null -> CircularProgressIndicator(color = Gold)
            state.error != null -> Column(
                Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(state.error!!, color = Color.White, textAlign = TextAlign.Center, fontSize = 17.sp)
                AccentButton("Voltar", onBack)
            }
            else -> ReaderContent(vm, state, s, onBack, onDetails = { onDetails(id) })
        }
    }
}

@Composable
private fun ReaderContent(vm: ReaderViewModel, state: ReaderState, settings: AppSettings, onBack: () -> Unit, onDetails: () -> Unit) {
    val count = state.pageCount
    val comic = state.comic!!
    var uiVisible by rememberSaveable { mutableStateOf(true) }
    var showSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val direction = settings.direction
    val pager = rememberPagerState(initialPage = state.initialPage) { count }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = state.initialPage)
    val current by remember(direction) {
        derivedStateOf { if (direction == ReadingDirection.VERTICAL) list.firstVisibleItemIndex else pager.currentPage }
    }
    LaunchedEffect(current) { vm.onPageChanged(current) }

    fun jumpTo(i: Int, animate: Boolean = true) {
        val target = i.coerceIn(0, count - 1)
        scope.launch {
            if (direction == ReadingDirection.VERTICAL) list.scrollToItem(target)
            else if (animate) pager.animateScrollToPage(target) else pager.scrollToPage(target)
        }
    }

    // Ao trocar de modo (paginado <-> vertical), mantém a página atual.
    LaunchedEffect(direction) {
        if (direction == ReadingDirection.VERTICAL) list.scrollToItem(pager.currentPage) else pager.scrollToPage(list.firstVisibleItemIndex)
    }

    val onTap: (Float, Int) -> Unit = { x, width ->
        when {
            !settings.tapEdges || direction == ReadingDirection.VERTICAL -> uiVisible = !uiVisible
            x < width * 0.25f -> jumpTo(if (direction == ReadingDirection.RTL) current + 1 else current - 1)
            x > width * 0.75f -> jumpTo(if (direction == ReadingDirection.RTL) current - 1 else current + 1)
            else -> uiVisible = !uiVisible
        }
    }

    SystemUiEffects(uiVisible, settings)

    Box(Modifier.fillMaxSize()) {
        if (direction == ReadingDirection.VERTICAL) {
            LazyColumn(state = list, modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { uiVisible = !uiVisible } }) {
                items(count) { i -> VerticalPage(vm, i) }
            }
        } else {
            HorizontalPager(
                state = pager,
                reverseLayout = direction == ReadingDirection.RTL,
                beyondViewportPageCount = 1,
                key = { it },
                modifier = Modifier.fillMaxSize(),
            ) { i ->
                BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val w = constraints.maxWidth
                    val h = constraints.maxHeight
                    val bmp by produceState<ImageBitmap?>(null, i) { value = vm.page(i, w, h)?.asImageBitmap() }
                    val b = bmp
                    if (b == null) CircularProgressIndicator(color = Gold.copy(alpha = 0.6f), modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                    else ZoomableImage(b, settings.fit, onTap = { o, sz -> onTap(o.x, sz.width) })
                }
            }
        }

        AnimatedVisibility(uiVisible, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(44.dp).glass(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, "Voltar", tint = Color.White, modifier = Modifier.padding(start = 6.dp).size(20.dp))
                }
                Column(
                    Modifier.weight(1f).height(44.dp).glass(RoundedCornerShape(22.dp)).clickable(onClick = onDetails),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(comic.displayTitle, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Página ${current + 1} de $count", color = Color(0xFFD1D1D6), fontSize = 11.sp)
                }
                Box(Modifier.size(44.dp).glass(CircleShape).clickable { showSheet = true }, contentAlignment = Alignment.Center) {
                    Text("Aa", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        AnimatedVisibility(uiVisible, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).glass(RoundedCornerShape(26.dp)).padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThumbStrip(vm, count, current, reverse = direction == ReadingDirection.RTL) { jumpTo(it, animate = false) }
                Text("${current + 1} de $count · " + if (current >= count - 1) "última página" else "faltam ${count - current - 1} páginas", color = Color(0xFFD1D1D6), fontSize = 12.sp)
            }
        }

        if (!uiVisible) {
            Text(
                "${current + 1} / $count",
                color = Color(0xFF8E8E93),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 10.dp),
            )
        }
    }

    if (showSheet) {
        ReaderSettingsSheet(
            settings = settings,
            onDismiss = { showSheet = false },
            onDirection = vm::setDirection,
            onFit = vm::setFit,
            onTapEdges = vm::setTapEdges,
            onKeepScreenOn = vm::setKeepScreenOn,
            onBrightness = vm::setBrightness,
        )
    }
}

@Composable
private fun VerticalPage(vm: ReaderViewModel, index: Int) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val w = constraints.maxWidth
        val bmp by produceState<ImageBitmap?>(null, index) { value = vm.page(index, w, 1)?.asImageBitmap() }
        val b = bmp
        if (b == null) {
            Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Gold.copy(alpha = 0.6f), modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
            }
        } else {
            Image(b, null, Modifier.fillMaxWidth().aspectRatio(b.width.toFloat() / b.height), contentScale = ContentScale.FillWidth)
        }
    }
}

@Composable
private fun ThumbStrip(vm: ReaderViewModel, count: Int, current: Int, reverse: Boolean, onPick: (Int) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (current - 4).coerceAtLeast(0))
    LaunchedEffect(current) { state.animateScrollToItem((current - 4).coerceAtLeast(0)) }
    LazyRow(
        state = state,
        reverseLayout = reverse,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        contentPadding = PaddingValues(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(count, key = { it }) { i ->
            val on = i == current
            Box(
                Modifier.width(if (on) 34.dp else 28.dp).height(50.dp).clickable { onPick(i) },
                contentAlignment = Alignment.Center,
            ) {
                val shape = RoundedCornerShape(if (on) 4.dp else 3.dp)
                val thumb by produceState<ImageBitmap?>(null, i) { value = vm.thumb(i)?.asImageBitmap() }
                Box(
                    Modifier.size(if (on) 30.dp else 22.dp, if (on) 45.dp else 33.dp)
                        .clip(shape)
                        .background(Color(0xFF3A3A3C))
                        .then(if (on) Modifier.border(2.dp, Gold, shape) else Modifier.alpha(0.75f)),
                ) {
                    thumb?.let { Image(it, "Página ${i + 1}", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                }
            }
        }
    }
}

/** Esconde as barras do sistema com os controles, mantém a tela ligada e aplica o brilho escolhido. */
@Composable
private fun SystemUiEffects(uiVisible: Boolean, settings: AppSettings) {
    val activity = LocalActivity.current ?: return
    val view = LocalView.current
    val window = activity.window
    DisposableEffect(Unit) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) }
    }
    LaunchedEffect(uiVisible) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (uiVisible) controller.show(WindowInsetsCompat.Type.systemBars()) else controller.hide(WindowInsetsCompat.Type.systemBars())
    }
    DisposableEffect(settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(settings.brightness) {
        val attrs = window.attributes
        attrs.screenBrightness = if (settings.brightness < 0f) WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE else settings.brightness.coerceIn(0.02f, 1f)
        window.attributes = attrs
        onDispose {
            val a = window.attributes
            a.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = a
        }
    }
}
