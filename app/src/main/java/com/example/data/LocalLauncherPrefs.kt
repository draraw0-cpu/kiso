package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppCustomization
import com.example.model.BuiltInWidgetType
import com.example.model.CountdownEvent
import com.example.model.DarkModeOption
import com.example.model.FreeCellGridEngine
import com.example.model.GameProfile
import com.example.model.GameSessionRecord
import com.example.model.GestureAction
import com.example.model.HomeGridSlot
import com.example.model.IconShapeStyle
import com.example.model.KiraVisualSkin
import com.example.model.LauncherConfig
import com.example.model.ThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

enum class HomeLayoutMode(val displayName: String, val subtitle: String) {
    CLASSIC_GRID("Lưới tự do", "Đặt biểu tượng và widget ở bất kỳ ô nào, chừa khoảng thở cho hình nền"),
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
 * plus Kira OS Launcher 6.0 visual skins, Free-Cell Grid slots, built-in widgets & customizations.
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

        // Device-local prefs (v4 + v5)
        val WIDGET_IDS = stringPreferencesKey("hosted_widget_ids")
        val LAYOUT_MODE = stringPreferencesKey("home_layout_mode")
        val ICON_PACK_PKG = stringPreferencesKey("selected_icon_pack_pkg")
        val MONOCHROME_ICONS = booleanPreferencesKey("monochrome_icons_enabled")
        val PER_GAME_PROFILES = stringPreferencesKey("per_game_profiles")
        val AUTO_DND_ON_GAME = booleanPreferencesKey("auto_dnd_on_game")

        // v5.0 additions
        val APP_CUSTOMIZATIONS_JSON = stringPreferencesKey("v5_app_customizations_json")
        val GLASS_OPACITY = floatPreferencesKey("v5_glass_opacity")
        val SHOW_NOTIFICATION_BADGES = booleanPreferencesKey("v5_show_notification_badges")
        val SHOW_LIVE_MEDIA_CAPSULE = booleanPreferencesKey("v5_show_live_media_capsule")
        val SHOW_QUICK_EDGE_HANDLE = booleanPreferencesKey("v5_show_quick_edge_handle")
        val TWO_FINGER_UP_ACTION = stringPreferencesKey("v5_two_finger_up_action")
        val EXTRA_HOME_PAGES = intPreferencesKey("v5_extra_home_pages")

        // v6.0 additions (Phase 1 + Phase 2/3)
        val VISUAL_SKIN = stringPreferencesKey("v6_visual_skin")
        val HOME_GRID_SLOTS_JSON = stringPreferencesKey("v6_home_grid_slots_json")
        val SHOW_HOME_SEARCH_PILL = booleanPreferencesKey("v6_show_home_search_pill")
        val GAME_SESSIONS_JSON = stringPreferencesKey("v6_game_sessions_json")

        // v6.5 Ultimate additions
        val COUNTDOWN_EVENTS_JSON = stringPreferencesKey("v65_countdown_events_json")
        val WORLD_CLOCK_PRESET_INDEX = intPreferencesKey("v65_world_clock_preset_idx")
    }

    val hostedWidgets: Flow<List<HostedWidgetSpec>> = appContext.kiraLocalDataStore.data.map { prefs ->
        parseHostedWidgets(prefs[Keys.WIDGET_IDS].orEmpty())
    }

    val homeLayoutMode: Flow<HomeLayoutMode> = appContext.kiraLocalDataStore.data.map { prefs ->
        val raw = prefs[Keys.LAYOUT_MODE]
        HomeLayoutMode.entries.firstOrNull { it.name == raw } ?: HomeLayoutMode.CLASSIC_GRID
    }

    val visualSkin: Flow<KiraVisualSkin> = appContext.kiraLocalDataStore.data.map { prefs ->
        val raw = prefs[Keys.VISUAL_SKIN]
        KiraVisualSkin.entries.firstOrNull { it.name == raw } ?: KiraVisualSkin.LIQUID_GLASS
    }

    val homeGridSlots: Flow<List<HomeGridSlot>> = appContext.kiraLocalDataStore.data.map { prefs ->
        FreeCellGridEngine.deserializeSlots(prefs[Keys.HOME_GRID_SLOTS_JSON].orEmpty())
    }

    val showHomeSearchPill: Flow<Boolean> = appContext.kiraLocalDataStore.data.map { prefs ->
        prefs[Keys.SHOW_HOME_SEARCH_PILL] ?: true
    }

    val gameSessions: Flow<List<GameSessionRecord>> = appContext.kiraLocalDataStore.data.map { prefs ->
        parseGameSessions(prefs[Keys.GAME_SESSIONS_JSON].orEmpty())
    }

    val countdownEvents: Flow<List<CountdownEvent>> = appContext.kiraLocalDataStore.data.map { prefs ->
        parseCountdownEvents(prefs[Keys.COUNTDOWN_EVENTS_JSON].orEmpty())
    }

    val worldClockPresetIndex: Flow<Int> = appContext.kiraLocalDataStore.data.map { prefs ->
        (prefs[Keys.WORLD_CLOCK_PRESET_INDEX] ?: 0).coerceAtLeast(0)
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

    val appCustomizations: Flow<Map<String, AppCustomization>> = appContext.kiraLocalDataStore.data.map { prefs ->
        parseAppCustomizations(prefs[Keys.APP_CUSTOMIZATIONS_JSON].orEmpty())
    }

    val glassOpacity: Flow<Float> = appContext.kiraLocalDataStore.data.map { prefs ->
        (prefs[Keys.GLASS_OPACITY] ?: 0.30f).coerceIn(0.14f, 0.72f)
    }

    val showNotificationBadges: Flow<Boolean> = appContext.kiraLocalDataStore.data.map { prefs ->
        prefs[Keys.SHOW_NOTIFICATION_BADGES] ?: true
    }

    val showLiveMediaCapsule: Flow<Boolean> = appContext.kiraLocalDataStore.data.map { prefs ->
        prefs[Keys.SHOW_LIVE_MEDIA_CAPSULE] ?: true
    }

    // Default OFF in v6.0 for a clean, clutter-free Home canvas (opt-in inside Studio)
    val showQuickEdgeHandle: Flow<Boolean> = appContext.kiraLocalDataStore.data.map { prefs ->
        prefs[Keys.SHOW_QUICK_EDGE_HANDLE] ?: false
    }

    val twoFingerUpAction: Flow<GestureAction> = appContext.kiraLocalDataStore.data.map { prefs ->
        val raw = prefs[Keys.TWO_FINGER_UP_ACTION]
        GestureAction.entries.firstOrNull { it.name == raw } ?: GestureAction.OPEN_GAMESPACE
    }

    val extraHomePages: Flow<Int> = appContext.kiraLocalDataStore.data.map { prefs ->
        (prefs[Keys.EXTRA_HOME_PAGES] ?: 0).coerceIn(0, 3)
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

    suspend fun updateAppCustomization(
        packageName: String,
        transform: (AppCustomization) -> AppCustomization
    ) {
        appContext.kiraLocalDataStore.edit { prefs ->
            val map = parseAppCustomizations(prefs[Keys.APP_CUSTOMIZATIONS_JSON].orEmpty()).toMutableMap()
            val updated = transform(map[packageName] ?: AppCustomization())
            map[packageName] = updated
            prefs[Keys.APP_CUSTOMIZATIONS_JSON] = serializeAppCustomizations(map)
        }
    }

    suspend fun setGlassOpacity(alpha: Float) {
        appContext.kiraLocalDataStore.edit { prefs ->
            prefs[Keys.GLASS_OPACITY] = alpha.coerceIn(0.16f, 0.72f)
        }
    }

    suspend fun setShowNotificationBadges(enabled: Boolean) {
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.SHOW_NOTIFICATION_BADGES] = enabled }
    }

    suspend fun setShowLiveMediaCapsule(enabled: Boolean) {
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.SHOW_LIVE_MEDIA_CAPSULE] = enabled }
    }

    suspend fun setShowQuickEdgeHandle(enabled: Boolean) {
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.SHOW_QUICK_EDGE_HANDLE] = enabled }
    }

    suspend fun setTwoFingerUpAction(action: GestureAction) {
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.TWO_FINGER_UP_ACTION] = action.name }
    }

    suspend fun setExtraHomePages(count: Int) {
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.EXTRA_HOME_PAGES] = count.coerceIn(0, 3) }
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
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.LAYOUT_MODE] = mode.name }
    }

    suspend fun setSelectedIconPack(packageName: String) {
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.ICON_PACK_PKG] = packageName.trim() }
    }

    suspend fun setMonochromeIcons(enabled: Boolean) {
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.MONOCHROME_ICONS] = enabled }
    }

    suspend fun setGameSpecificProfile(packageName: String, profile: GameProfile) {
        appContext.kiraLocalDataStore.edit { prefs ->
            val map = parsePerGameProfiles(prefs[Keys.PER_GAME_PROFILES].orEmpty()).toMutableMap()
            map[packageName] = profile
            prefs[Keys.PER_GAME_PROFILES] = map.entries.joinToString(";") { "${it.key}=${it.value.name}" }
        }
    }

    suspend fun setAutoDndOnGame(enabled: Boolean) {
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.AUTO_DND_ON_GAME] = enabled }
    }

    private fun splitList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    private fun parseAppCustomizations(raw: String): Map<String, AppCustomization> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, AppCustomization>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val obj = root.optJSONObject(pkg) ?: continue
                result[pkg] = AppCustomization(
                    customLabel = obj.optString("label", ""),
                    hideLabel = obj.optBoolean("hideLabel", false),
                    lockedWithPin = obj.optBoolean("locked", false),
                    launchCount = obj.optInt("count", 0),
                    lastLaunchedAtMs = obj.optLong("lastMs", 0L),
                    swipeUpTarget = obj.optString("swipeUp", "")
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun serializeAppCustomizations(map: Map<String, AppCustomization>): String {
        val root = JSONObject()
        map.forEach { (pkg, c) ->
            val obj = JSONObject()
            if (c.customLabel.isNotBlank()) obj.put("label", c.customLabel)
            if (c.hideLabel) obj.put("hideLabel", true)
            if (c.lockedWithPin) obj.put("locked", true)
            if (c.launchCount > 0) obj.put("count", c.launchCount)
            if (c.lastLaunchedAtMs > 0L) obj.put("lastMs", c.lastLaunchedAtMs)
            if (c.swipeUpTarget.isNotBlank()) obj.put("swipeUp", c.swipeUpTarget)
            root.put(pkg, obj)
        }
        return root.toString()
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

    suspend fun setVisualSkin(skin: KiraVisualSkin) {
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.VISUAL_SKIN] = skin.name }
    }

    suspend fun setShowHomeSearchPill(show: Boolean) {
        appContext.kiraLocalDataStore.edit { prefs -> prefs[Keys.SHOW_HOME_SEARCH_PILL] = show }
    }

    suspend fun saveHomeGridSlots(slots: List<HomeGridSlot>) {
        runCatching {
            appContext.kiraLocalDataStore.edit { prefs ->
                prefs[Keys.HOME_GRID_SLOTS_JSON] = FreeCellGridEngine.serializeSlots(slots)
            }
        }
    }

    suspend fun saveCountdownEvents(events: List<CountdownEvent>) {
        runCatching {
            appContext.kiraLocalDataStore.edit { prefs ->
                val arr = JSONArray()
                events.take(12).forEach { e ->
                    val obj = JSONObject()
                    obj.put("id", e.id)
                    obj.put("title", e.title.take(40))
                    obj.put("day", e.targetEpochDay)
                    arr.put(obj)
                }
                prefs[Keys.COUNTDOWN_EVENTS_JSON] = arr.toString()
            }
        }
    }

    suspend fun cycleWorldClockPreset(totalPresets: Int) {
        val safeTotal = totalPresets.coerceAtLeast(1)
        runCatching {
            appContext.kiraLocalDataStore.edit { prefs ->
                val cur = prefs[Keys.WORLD_CLOCK_PRESET_INDEX] ?: 0
                prefs[Keys.WORLD_CLOCK_PRESET_INDEX] = (cur + 1) % safeTotal
            }
        }
    }

    private fun parseCountdownEvents(raw: String): List<CountdownEvent> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = ArrayList<CountdownEvent>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").ifBlank { continue }
                val title = obj.optString("title", "").ifBlank { continue }
                val day = obj.optLong("day", 0L)
                if (day > 0L) {
                    result.add(CountdownEvent(id = id, title = title, targetEpochDay = day))
                }
            }
            result.sortedBy { it.targetEpochDay }
        }.getOrDefault(emptyList())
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

    suspend fun appendGameSession(record: GameSessionRecord) {
        runCatching {
            appContext.kiraLocalDataStore.edit { prefs ->
                val prev = parseGameSessions(prefs[Keys.GAME_SESSIONS_JSON].orEmpty())
                val next = (listOf(record) + prev).take(15)
                prefs[Keys.GAME_SESSIONS_JSON] = serializeGameSessions(next)
            }
        }
    }

    private fun parseGameSessions(raw: String): List<GameSessionRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = ArrayList<GameSessionRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").ifBlank { continue }
                val pkg = obj.optString("pkg", "").ifBlank { continue }
                result.add(
                    GameSessionRecord(
                        id = id,
                        packageName = pkg,
                        gameLabel = obj.optString("label", pkg),
                        startedAtMs = obj.optLong("startMs", 0L),
                        durationMinutes = obj.optInt("mins", 1).coerceAtLeast(1),
                        startTempC = obj.optDouble("st", 34.0).toFloat(),
                        endTempC = obj.optDouble("et", 35.0).toFloat(),
                        startBatteryPercent = obj.optInt("sb", 80),
                        endBatteryPercent = obj.optInt("eb", 79)
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun serializeGameSessions(sessions: List<GameSessionRecord>): String {
        val arr = JSONArray()
        sessions.forEach { s ->
            val obj = JSONObject()
            obj.put("id", s.id)
            obj.put("pkg", s.packageName)
            obj.put("label", s.gameLabel)
            obj.put("startMs", s.startedAtMs)
            obj.put("mins", s.durationMinutes)
            obj.put("st", s.startTempC.toDouble())
            obj.put("et", s.endTempC.toDouble())
            obj.put("sb", s.startBatteryPercent)
            obj.put("eb", s.endBatteryPercent)
            arr.put(obj)
        }
        return arr.toString()
    }
}
