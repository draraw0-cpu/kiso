package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.GameProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class HomeLayoutMode(val displayName: String, val subtitle: String) {
    CLASSIC_GRID("Kira Air (Lưới kéo thả)", "Lưới tự do kéo thả icon, gộp thư mục & hình nền gốc 120Hz"),
    KIRA_FLOW("Kira Flow (Một tay)", "Danh sách ứng dụng yêu thích + thanh cuộn sóng A–Z tầm ngón cái")
}

enum class WidgetSizeTier(val displayName: String, val heightDp: Int) {
    COMPACT("Nhỏ", 116),
    MEDIUM("Vừa", 188),
    LARGE("Lớn", 280);

    fun next(): WidgetSizeTier = when (this) {
        COMPACT -> MEDIUM
        MEDIUM -> LARGE
        LARGE -> COMPACT
    }
}

@Immutable
data class HostedWidgetSpec(
    val widgetId: Int,
    val sizeTier: WidgetSizeTier = WidgetSizeTier.MEDIUM
)

private val Context.kiraLocalDataStore by preferencesDataStore(name = "kira_local_prefs")

class LocalLauncherPrefs(private val context: Context) {

    private val appContext = context.applicationContext

    private object Keys {
        val WIDGET_IDS = stringPreferencesKey("hosted_widget_ids")
        val LAYOUT_MODE = stringPreferencesKey("home_layout_mode")
        val DYNAMIC_ISLAND = booleanPreferencesKey("show_dynamic_island")
        val ICON_PACK_PKG = stringPreferencesKey("selected_icon_pack_pkg")
        val MONOCHROME_ICONS = booleanPreferencesKey("monochrome_icons_enabled")
        val PER_GAME_PROFILES = stringPreferencesKey("per_game_profiles")
        val AUTO_DND_ON_GAME = booleanPreferencesKey("auto_dnd_on_game")
    }

    val hostedWidgets: Flow<List<HostedWidgetSpec>> = appContext.kiraLocalDataStore.data.map { prefs ->
        parseHostedWidgets(prefs[Keys.WIDGET_IDS].orEmpty())
    }

    val homeLayoutMode: Flow<HomeLayoutMode> = appContext.kiraLocalDataStore.data.map { prefs ->
        val raw = prefs[Keys.LAYOUT_MODE]
        HomeLayoutMode.entries.firstOrNull { it.name == raw } ?: HomeLayoutMode.CLASSIC_GRID
    }

    val showDynamicIsland: Flow<Boolean> = appContext.kiraLocalDataStore.data.map { prefs ->
        prefs[Keys.DYNAMIC_ISLAND] ?: true
    }

    val selectedIconPack: Flow<String> = appContext.kiraLocalDataStore.data.map { prefs ->
        prefs[Keys.ICON_PACK_PKG].orEmpty()
    }

    val monochromeIcons: Flow<Boolean> = appContext.kiraLocalDataStore.data.map { prefs ->
        prefs[Keys.MONOCHROME_ICONS] ?: false
    }

    val perGameProfiles: Flow<Map<String, GameProfile>> = appContext.kiraLocalDataStore.data.map { prefs ->
        parsePerGameProfiles(prefs[Keys.PER_GAME_PROFILES].orEmpty())
    }

    val autoDndOnGame: Flow<Boolean> = appContext.kiraLocalDataStore.data.map { prefs ->
        prefs[Keys.AUTO_DND_ON_GAME] ?: false
    }

    suspend fun addHostedWidget(widgetId: Int, initialTier: WidgetSizeTier = WidgetSizeTier.MEDIUM) {
        appContext.kiraLocalDataStore.edit { prefs ->
            val current = parseHostedWidgets(prefs[Keys.WIDGET_IDS].orEmpty()).toMutableList()
            if (current.none { it.widgetId == widgetId }) {
                current.add(HostedWidgetSpec(widgetId, initialTier))
                prefs[Keys.WIDGET_IDS] = serializeHostedWidgets(current)
            }
        }
    }

    suspend fun updateHostedWidgetTier(widgetId: Int, newTier: WidgetSizeTier) {
        appContext.kiraLocalDataStore.edit { prefs ->
            val current = parseHostedWidgets(prefs[Keys.WIDGET_IDS].orEmpty()).map { spec ->
                if (spec.widgetId == widgetId) spec.copy(sizeTier = newTier) else spec
            }
            prefs[Keys.WIDGET_IDS] = serializeHostedWidgets(current)
        }
    }

    suspend fun removeHostedWidgetId(widgetId: Int) {
        appContext.kiraLocalDataStore.edit { prefs ->
            val current = parseHostedWidgets(prefs[Keys.WIDGET_IDS].orEmpty())
                .filterNot { it.widgetId == widgetId }
            prefs[Keys.WIDGET_IDS] = serializeHostedWidgets(current)
        }
    }

    suspend fun setHomeLayoutMode(mode: HomeLayoutMode) {
        appContext.kiraLocalDataStore.edit { prefs ->
            prefs[Keys.LAYOUT_MODE] = mode.name
        }
    }

    suspend fun setShowDynamicIsland(enabled: Boolean) {
        appContext.kiraLocalDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_ISLAND] = enabled
        }
    }

    suspend fun setSelectedIconPack(packageName: String) {
        appContext.kiraLocalDataStore.edit { prefs ->
            prefs[Keys.ICON_PACK_PKG] = packageName.trim()
        }
    }

    suspend fun setMonochromeIcons(enabled: Boolean) {
        appContext.kiraLocalDataStore.edit { prefs ->
            prefs[Keys.MONOCHROME_ICONS] = enabled
        }
    }

    suspend fun setGameSpecificProfile(packageName: String, profile: GameProfile) {
        appContext.kiraLocalDataStore.edit { prefs ->
            val map = parsePerGameProfiles(prefs[Keys.PER_GAME_PROFILES].orEmpty()).toMutableMap()
            map[packageName] = profile
            prefs[Keys.PER_GAME_PROFILES] = map.entries.joinToString(";") { "${it.key}=${it.value.name}" }
        }
    }

    suspend fun setAutoDndOnGame(enabled: Boolean) {
        appContext.kiraLocalDataStore.edit { prefs ->
            prefs[Keys.AUTO_DND_ON_GAME] = enabled
        }
    }

    private fun parseHostedWidgets(raw: String): List<HostedWidgetSpec> {
        if (raw.isBlank()) return emptyList()
        val seen = HashSet<Int>()
        return raw.split(",").mapNotNull { entry ->
            val parts = entry.trim().split(":")
            val id = parts.firstOrNull()?.toIntOrNull() ?: return@mapNotNull null
            if (!seen.add(id)) return@mapNotNull null
            val tier = parts.getOrNull(1)?.let { t ->
                WidgetSizeTier.entries.firstOrNull { it.name == t }
            } ?: WidgetSizeTier.MEDIUM
            HostedWidgetSpec(id, tier)
        }
    }

    private fun serializeHostedWidgets(specs: List<HostedWidgetSpec>): String {
        return specs.joinToString(",") { "${it.widgetId}:${it.sizeTier.name}" }
    }

    private fun parsePerGameProfiles(raw: String): Map<String, GameProfile> {
        if (raw.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, GameProfile>()
        raw.split(";").forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0 && idx < entry.lastIndex) {
                val pkg = entry.substring(0, idx).trim()
                val profName = entry.substring(idx + 1).trim()
                val prof = GameProfile.entries.firstOrNull { it.name == profName }
                if (pkg.isNotEmpty() && prof != null) {
                    result[pkg] = prof
                }
            }
        }
        return result
    }
}
