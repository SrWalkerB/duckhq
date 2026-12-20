package dev.srwalkerb.duckhq.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ReadingDirection { LTR, RTL, VERTICAL }
enum class PageFit { WIDTH, HEIGHT, SCREEN }
enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val folders: List<String> = emptyList(),
    /** Procurar HQs em todo o armazenamento, não só nas pastas escolhidas. */
    val deviceScan: Boolean = false,
    val autoScan: Boolean = true,
    val direction: ReadingDirection = ReadingDirection.LTR,
    val fit: PageFit = PageFit.WIDTH,
    val tapEdges: Boolean = true,
    val keepScreenOn: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** -1 = brilho do sistema. */
    val brightness: Float = -1f,
    val recentSearches: List<String> = emptyList(),
)

private val Context.dataStore by preferencesDataStore("settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val folders = stringSetPreferencesKey("folders")
        val deviceScan = booleanPreferencesKey("device_scan")
        val autoScan = booleanPreferencesKey("auto_scan")
        val direction = stringPreferencesKey("direction")
        val fit = stringPreferencesKey("fit")
        val tapEdges = booleanPreferencesKey("tap_edges")
        val keepScreenOn = booleanPreferencesKey("keep_screen_on")
        val theme = stringPreferencesKey("theme")
        val brightness = floatPreferencesKey("brightness")
        val recent = stringPreferencesKey("recent_searches")
    }

    /** Separador invisível (unit separator, código 31). */
    private val sep = Char(31).toString()

    val settings: Flow<AppSettings> = context.dataStore.data.map { p -> p.toSettings() }

    private fun Preferences.toSettings() = AppSettings(
        folders = (this[Keys.folders] ?: emptySet()).sorted(),
        deviceScan = this[Keys.deviceScan] ?: false,
        autoScan = this[Keys.autoScan] ?: true,
        direction = enumOr(this[Keys.direction], ReadingDirection.LTR),
        fit = enumOr(this[Keys.fit], PageFit.WIDTH),
        tapEdges = this[Keys.tapEdges] ?: true,
        keepScreenOn = this[Keys.keepScreenOn] ?: true,
        theme = enumOr(this[Keys.theme], ThemeMode.SYSTEM),
        brightness = this[Keys.brightness] ?: -1f,
        recentSearches = this[Keys.recent]?.split(sep)?.filter { it.isNotBlank() } ?: emptyList(),
    )

    private inline fun <reified E : Enum<E>> enumOr(value: String?, default: E): E =
        value?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: default

    suspend fun addFolder(uri: String) = context.dataStore.edit { it[Keys.folders] = (it[Keys.folders] ?: emptySet()) + uri }
    suspend fun removeFolder(uri: String) = context.dataStore.edit { it[Keys.folders] = (it[Keys.folders] ?: emptySet()) - uri }
    suspend fun setDeviceScan(v: Boolean) = context.dataStore.edit { it[Keys.deviceScan] = v }
    suspend fun setAutoScan(v: Boolean) = context.dataStore.edit { it[Keys.autoScan] = v }
    suspend fun setDirection(v: ReadingDirection) = context.dataStore.edit { it[Keys.direction] = v.name }
    suspend fun setFit(v: PageFit) = context.dataStore.edit { it[Keys.fit] = v.name }
    suspend fun setTapEdges(v: Boolean) = context.dataStore.edit { it[Keys.tapEdges] = v }
    suspend fun setKeepScreenOn(v: Boolean) = context.dataStore.edit { it[Keys.keepScreenOn] = v }
    suspend fun setTheme(v: ThemeMode) = context.dataStore.edit { it[Keys.theme] = v.name }
    suspend fun setBrightness(v: Float) = context.dataStore.edit { it[Keys.brightness] = v }

    suspend fun addRecentSearch(q: String) = context.dataStore.edit { p ->
        val query = q.trim()
        if (query.isEmpty()) return@edit
        val old = p[Keys.recent]?.split(sep)?.filter { it.isNotBlank() } ?: emptyList()
        p[Keys.recent] = (listOf(query) + old.filterNot { it.equals(query, ignoreCase = true) }).take(8).joinToString(sep)
    }

    suspend fun clearRecentSearches() = context.dataStore.edit { it.remove(Keys.recent) }
}
