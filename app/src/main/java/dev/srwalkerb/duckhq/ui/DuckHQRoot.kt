package dev.srwalkerb.duckhq.ui

import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.srwalkerb.duckhq.data.AppContainer
import dev.srwalkerb.duckhq.data.db.SeriesSummary
import dev.srwalkerb.duckhq.data.settings.ThemeMode
import dev.srwalkerb.duckhq.ui.common.rememberFolderPicker
import dev.srwalkerb.duckhq.ui.details.DetailsScreen
import dev.srwalkerb.duckhq.ui.library.LibraryScreen
import dev.srwalkerb.duckhq.ui.library.ReadingScreen
import dev.srwalkerb.duckhq.ui.library.SeriesListScreen
import dev.srwalkerb.duckhq.ui.onboarding.OnboardingScreen
import dev.srwalkerb.duckhq.ui.reader.ReaderScreen
import dev.srwalkerb.duckhq.ui.scan.ScanningScreen
import dev.srwalkerb.duckhq.ui.search.SearchScreen
import dev.srwalkerb.duckhq.ui.series.SeriesScreen
import dev.srwalkerb.duckhq.ui.settings.HiddenScreen
import dev.srwalkerb.duckhq.ui.settings.SettingsScreen
import dev.srwalkerb.duckhq.ui.theme.Duck
import dev.srwalkerb.duckhq.ui.theme.isDarkFor

object Routes {
    const val ONBOARDING = "onboarding"
    const val SCANNING = "scanning"
    const val MAIN = "main"
    const val SETTINGS = "settings"
    const val HIDDEN = "hidden"
    const val SERIES = "series/{name}"
    const val DETAILS = "details/{id}"
    const val READER = "reader/{id}"
    fun series(name: String) = "series/" + Uri.encode(name)
    fun details(id: Long) = "details/$id"
    fun reader(id: Long) = "reader/$id"
}

enum class Tab(val label: String, val icon: ImageVector, val outlined: ImageVector) {
    READING("Lendo", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
    LIBRARY("Biblioteca", Icons.Rounded.LibraryBooks, Icons.Outlined.LibraryBooks),
    SERIES("Séries", Icons.Rounded.CollectionsBookmark, Icons.Outlined.CollectionsBookmark),
    SEARCH("Buscar", Icons.Rounded.Search, Icons.Outlined.Search),
}

@Composable
fun DuckHQRoot(container: AppContainer, startDestination: String, theme: ThemeMode, pendingOpen: Uri?, onPendingConsumed: () -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    // Ícones da barra de status: escuros no tema claro, claros no escuro e no leitor.
    val activity = LocalActivity.current
    val view = LocalView.current
    val dark = isDarkFor(theme, isSystemInDarkTheme())
    LaunchedEffect(dark, route) {
        if (activity != null && route != Routes.READER) {
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    LaunchedEffect(pendingOpen) {
        val uri = pendingOpen ?: return@LaunchedEffect
        val id = container.scanner.importSingle(uri)
        onPendingConsumed()
        nav.navigate(Routes.reader(id))
    }

    val openSeries: (SeriesSummary) -> Unit = { s ->
        if (s.total == 1) nav.navigate(Routes.details(s.firstId)) else nav.navigate(Routes.series(s.series))
    }

    NavHost(nav, startDestination = startDestination, modifier = Modifier.fillMaxSize().background(Duck.colors.bg)) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onFolderPicked = { nav.navigate(Routes.SCANNING) { popUpTo(Routes.ONBOARDING) { inclusive = true } } },
                onFileOpened = { id ->
                    nav.navigate(Routes.MAIN) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                    nav.navigate(Routes.reader(id))
                },
            )
        }
        composable(Routes.SCANNING) {
            ScanningScreen(
                onDone = { nav.navigate(Routes.MAIN) { popUpTo(0) { inclusive = true } } },
                onReview = { nav.navigate(Routes.details(it)) },
            )
        }
        composable(Routes.MAIN) { MainTabs(nav, openSeries) }
        composable(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }, onHidden = { nav.navigate(Routes.HIDDEN) }) }
        composable(Routes.HIDDEN) { HiddenScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.SERIES, arguments = listOf(navArgument("name") { type = NavType.StringType })) { entry ->
            val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
            SeriesScreen(
                name = name,
                onBack = { nav.popBackStack() },
                onRead = { nav.navigate(Routes.reader(it)) },
                onDetails = { nav.navigate(Routes.details(it)) },
            )
        }
        composable(Routes.DETAILS, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            DetailsScreen(
                id = entry.arguments?.getLong("id") ?: 0L,
                onBack = { nav.popBackStack() },
                onRead = { nav.navigate(Routes.reader(it)) },
            )
        }
        composable(Routes.READER, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            ReaderScreen(
                id = id,
                onBack = { nav.popBackStack() },
                onDetails = { nav.navigate(Routes.details(it)) },
            )
        }
    }
}

@Composable
private fun MainTabs(nav: NavHostController, openSeries: (SeriesSummary) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.LIBRARY) }
    var focusSearch by remember { mutableStateOf(false) }
    val pickFolder = rememberFolderPicker { nav.navigate(Routes.SCANNING) }
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottom = 78.dp + navBar
    val c = Duck.colors

    Box(Modifier.fillMaxSize().background(c.bg)) {
        when (tab) {
            Tab.READING -> ReadingScreen(bottom, onRead = { nav.navigate(Routes.reader(it)) }, onDetails = { nav.navigate(Routes.details(it)) })
            Tab.LIBRARY -> LibraryScreen(
                bottomPadding = bottom,
                onOpenSeries = openSeries,
                onRead = { nav.navigate(Routes.reader(it)) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onSeeAllSeries = { tab = Tab.SERIES },
                onSearch = { focusSearch = true; tab = Tab.SEARCH },
                onScanning = { nav.navigate(Routes.SCANNING) },
                onPickFolder = pickFolder,
            )
            Tab.SERIES -> SeriesListScreen(bottom, openSeries)
            Tab.SEARCH -> SearchScreen(bottom, focusOnOpen = focusSearch, onOpen = { nav.navigate(Routes.details(it)) })
        }
        TabBar(tab, Modifier.align(Alignment.BottomCenter)) {
            if (it != Tab.SEARCH) focusSearch = false
            tab = it
        }
    }
}

@Composable
private fun TabBar(selected: Tab, modifier: Modifier = Modifier, onSelect: (Tab) -> Unit) {
    val c = Duck.colors
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .fillMaxWidth()
            .height(62.dp)
            .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.18f))
            .clip(shape)
            .background(c.card.copy(alpha = 0.96f))
            .border(0.5.dp, c.separator, shape)
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { t ->
            val on = t == selected
            val bg by animateColorAsState(if (on) c.accent.copy(alpha = 0.18f) else Color.Transparent, label = "tab")
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(bg)
                    .clickable(role = Role.Tab) { onSelect(t) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(if (on) t.icon else t.outlined, null, tint = if (on) c.accentText else c.secondary, modifier = Modifier.size(23.dp))
                Spacer(Modifier.height(2.dp))
                Text(
                    t.label,
                    style = TextStyle(fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = 0.sp),
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (on) c.accentText else c.secondary,
                    maxLines = 1,
                )
            }
        }
    }
}
