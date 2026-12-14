package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DarkModeOption
import com.example.model.GameProfile
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.LauncherConfig
import com.example.model.ThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class HomeLayoutMode(val displayName: String, val subtitle: String) {
    CLASSIC_GRID("Lưới OS", "Lưới ứng dụng kéo thả tự do, thư mục kính mờ & hình nền gốc"),
    KIRA_FLOW("Dòng chảy 1 tay", "Danh sách yêu thích gọn tầm ngón cái kèm thanh trượt A–Z")
}

enum class WidgetSizeTier(val displayName: String, val heightDp: Int) {
    COMPACT("Nhỏ", 120),
    MEDIUM("Vừa", 196),
    LARGE("Lớn", 288);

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

private val Context.kiraLocalDataStore by preferencesDataStore(name = "kira_os_v4_prefs")

/**
 * Local-First DataStore cache for instant (<50ms) zero-spinner Home rendering
 * plus device-specific launcher preferences (widgets, icon pack, layout mode, per-game profiles).
 */
class LocalLauncherPrefs(context: Context) {

    private val appContext = context.applicationContext

    private object Keys {
        val HAS_CACHED_CONFIG = booleanPreferencesKey("has_cached_config")
        val THEME_STYLE = stringPreferencesKey("cfg_theme_style")
        val DARK_MODE = stringPreferencesKey("cfg_dark_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("cfg_dynamic_color")
        val GRID_COLUMNS = intPreferencesKey("cfg_grid_columns")
        val ICON_SHAPE = stringPreferencesKey("cfg_icon_shape")
        val ICON_SCALE = doublePreferencesKey("cfg_icon_scale")
        val SHOW_LABELS = booleanPreferencesKey("cfg_show_labels")
        val WALLPAPER_ID = stringPreferencesKey("cfg_wallpaper_id")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("cfg_custom_wallpaper_uri")
        val DOCK_PACKAGES = stringPreferencesKey("cfg_dock_packages")
        val PINNED_HOME_PACKAGES = stringPreferencesKey("cfg_pinned_home_packages")
        val HIDDEN_PACKAGES = stringPreferencesKey("cfg_hidden_packages")
        val GAME_PACKAGES = stringPreferencesKey("cfg_game_packages")
        val GAME_PROFILE = stringPreferencesKey("cfg_game_profile")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("cfg_double_tap_action")
        val VAULT_PIN_HASH = stringPreferencesKey("cfg_vault_pin_hash")
        val VAULT_SALT = stringPreferencesKey("cfg_vault_salt")

        // Device-local prefs
        val WIDGET_IDS = stringPreferencesKey("hosted_widget_ids")
        val LAYOUT_MODE = stringPreferencesKey("home_layout_mode")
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

    suspend fun readCachedConfig(): LauncherConfig? {
        return runCatching {
            val prefs = appContext.kiraLocalDataStore.data.first()
            if (prefs[Keys.HAS_CACHED_CONFIG] != true) return null
            LauncherConfig(
                themeStyle = prefs[Keys.THEME_STYLE] ?: ThemeStyle.MATERIAL_YOU.name,
                darkMode = prefs[Keys.DARK_MODE] ?: DarkModeOption.SYSTEM.name,
                useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
                gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
                gridRows = 5,
                iconShape = prefs[Keys.ICON_SHAPE] ?: IconShapeStyle.SQUIRCLE.name,
                iconScale = (prefs[Keys.ICON_SCALE] ?: 1.0).coerceIn(0.85, 1.2),
                showLabels = prefs[Keys.SHOW_LABELS] ?: true,
                wallpaperId = prefs[Keys.WALLPAPER_ID] ?: "system",
                customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI].orEmpty(),
                dockPackages = splitList(prefs[Keys.DOCK_PACKAGES]),
                pinnedHomePackages = splitList(prefs[Keys.PINNED_HOME_PACKAGES]),
                hiddenPackages = splitList(prefs[Keys.HIDDEN_PACKAGES]),
                gamePackages = splitList(prefs[Keys.GAME_PACKAGES]),
                gameProfile = prefs[Keys.GAME_PROFILE] ?: GameProfile.BALANCED.name,
                doubleTapAction = prefs[Keys.DOUBLE_TAP_ACTION] ?: GestureAction.OPEN_SPOTLIGHT.name,
                vaultPinHash = prefs[Keys.VAULT_PIN_HASH].orEmpty(),
                vaultSalt = prefs[Keys.VAULT_SALT].orEmpty(),
                mascotEnabled = false
            )
        }.getOrNull()
    }

    suspend fun saveCachedConfig(config: LauncherConfig) {
        runCatching {
            appContext.kiraLocalDataStore.edit { prefs ->
                prefs[Keys.HAS_CACHED_CONFIG] = true
                prefs[Keys.THEME_STYLE] = config.themeStyle
                prefs[Keys.DARK_MODE] = config.darkMode
                prefs[Keys.USE_DYNAMIC_COLOR] = config.useDynamicColor
                prefs[Keys.GRID_COLUMNS] = config.gridColumns.coerceIn(4, 5)
                prefs[Keys.ICON_SHAPE] = config.iconShape
                prefs[Keys.ICON_SCALE] = config.iconScale.coerceIn(0.85, 1.2)
                prefs[Keys.SHOW_LABELS] = config.showLabels
                prefs[Keys.WALLPAPER_ID] = config.wallpaperId.ifBlank { "system" }
                prefs[Keys.CUSTOM_WALLPAPER_URI] = config.customWallpaperUri
                prefs[Keys.DOCK_PACKAGES] = config.dockPackages.take(5).joinToString("|")
                prefs[Keys.PINNED_HOME_PACKAGES] = config.pinnedHomePackages.take(40).joinToString("|")
                prefs[Keys.HIDDEN_PACKAGES] = config.hiddenPackages.joinToString("|")
                prefs[Keys.GAME_PACKAGES] = config.gamePackages.joinToString("|")
                prefs[Keys.GAME_PROFILE] = config.gameProfile
                prefs[Keys.DOUBLE_TAP_ACTION] = config.doubleTapAction
                prefs[Keys.VAULT_PIN_HASH] = config.vaultPinHash
                prefs[Keys.VAULT_SALT] = config.vaultSalt
            }
        }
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

    private fun splitList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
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
