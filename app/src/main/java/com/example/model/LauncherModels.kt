package com.example.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeStyle(val displayName: String, val subtitle: String) {
    SAKURA("Sakura Dream", "Hồng hoa anh đào & bầu trời Sora"),
    CYBER_NEON("Cyber Neon", "Đêm Tokyo neon & OLED sâu"),
    MATCHA("Matcha Mochi", "Trà xanh ấm áp & kem dịu mắt"),
    STARLIGHT("Starlight Pastel", "Tím oải hương & ánh sao lấp lánh"),
    SUNSET("Sunset Shrine", "Hoàng hôn mùa thu & sắc son ấm"),
    MATERIAL_YOU("Material You", "Tự động trích màu từ Android 14+"),
    GAMING_MECHA("Cyber Mecha", "Đỏ-tím gaming OLED & HUD sắc nét"),
    OCEAN_SORA("Ocean Sora", "Xanh đại dương mùa hè trong trẻo")
}

enum class DarkModeOption(val displayName: String) {
    SYSTEM("Theo hệ thống"),
    LIGHT("Sáng"),
    DARK("Tối")
}

enum class IconShapeStyle(val displayName: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Tròn"),
    ROUNDED_SQUARE("Vuông bo"),
    TEARDROP("Giọt nước"),
    FLOWER("Hoa Sakura")
}

enum class MascotMoodStyle(val displayName: String) {
    CHEERFUL("Năng động"),
    COZY("Êm dịu"),
    CYBER("Cá tính"),
    ZEN("Tĩnh lặng")
}

enum class GestureAction(val displayName: String) {
    OPEN_DRAWER("Mở ngăn kéo ứng dụng"),
    OPEN_SPOTLIGHT("Mở tìm kiếm Spotlight"),
    OPEN_PRESETS("Mở Studio Preset"),
    OPEN_VAULT("Mở Két riêng tư"),
    OPEN_GAMESPACE("Mở Không gian Trò chơi"),
    TOGGLE_MINIMAL("Bật/Tắt chế độ gọn gàng")
}

enum class GameProfile(val displayName: String, val badge: String, val description: String) {
    BALANCED("Cân bằng", "60-90Hz", "Mượt mà, tối ưu nhiệt độ & pin"),
    PRO_GAMER("Hiệu năng Pro", "Max FPS", "Ẩn Mascot, ưu tiên tập trung & không làm phiền"),
    BATTERY_SAVER("Tiết kiệm Pin", "Eco", "Giảm hiệu ứng động, kéo dài thời gian chơi")
}

enum class WidgetType(val id: String, val displayName: String, val description: String) {
    CLOCK("CLOCK", "Đồng hồ Anime", "Giờ, thứ ngày kiểu Nhật-Anh và lời chào"),
    SEARCH("SEARCH", "Thanh Spotlight", "Truy cập nhanh tìm kiếm, máy tính & lệnh"),
    GAMESPACE("GAMESPACE", "Game Space Mini", "Vào nhanh game yêu thích + RAM & Nhiệt độ"),
    BATTERY("BATTERY", "Pin & Hệ thống", "Phần trăm pin, nhiệt độ & phím tắt nhanh"),
    MUSIC("MUSIC", "Điều khiển Nhạc", "Phát/tạm dừng, chuyển bài tức thì"),
    NOTES("NOTES", "Ghi chú Kira", "Danh sách việc cần nhớ đồng bộ đám mây")
}

enum class NoteAccentTag(val displayName: String) {
    SAKURA("Sakura"),
    SORA("Sora"),
    GOLD("Ánh sao"),
    MATCHA("Matcha")
}

enum class AppCategory(val displayName: String) {
    ALL("Tất cả"),
    GAMES("Trò chơi"),
    SOCIAL("Kết nối"),
    ENTERTAINMENT("Giải trí"),
    PRODUCTIVITY("Công việc"),
    UTILITIES("Công cụ"),
    SYSTEM("Hệ thống")
}

inline fun <reified T : Enum<T>> safeEnumValueOf(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
}

@Keep
@Immutable
@IgnoreExtraProperties
data class LauncherConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activePresetId: String = "sakura_dream",
    val themeStyle: String = ThemeStyle.SAKURA.name,
    val darkMode: String = DarkModeOption.SYSTEM.name,
    val useDynamicColor: Boolean = false,
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val iconShape: String = IconShapeStyle.SQUIRCLE.name,
    val iconScale: Double = 1.0,
    val showLabels: Boolean = true,
    val glassBlurAlpha: Double = 0.78,
    val wallpaperId: String = "sakura",
    val customWallpaperUri: String = "",
    val dockPackages: List<String> = emptyList(),
    val pinnedHomePackages: List<String> = emptyList(),
    val enabledWidgets: List<String> = listOf("CLOCK", "SEARCH", "GAMESPACE", "NOTES"),
    val mascotEnabled: Boolean = true,
    val mascotMoodStyle: String = MascotMoodStyle.CHEERFUL.name,
    val mascotPosX: Double = 0.80,
    val mascotPosY: Double = 0.24,
    val swipeUpAction: String = GestureAction.OPEN_DRAWER.name,
    val swipeDownAction: String = GestureAction.OPEN_SPOTLIGHT.name,
    val doubleTapAction: String = GestureAction.OPEN_GAMESPACE.name,
    val vaultPinHash: String = "",
    val vaultSalt: String = "",
    val hiddenPackages: List<String> = emptyList(),
    val gamePackages: List<String> = emptyList(),
    val gameProfile: String = GameProfile.BALANCED.name,
    val recentPackages: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedThemeStyle(): ThemeStyle = safeEnumValueOf(themeStyle, ThemeStyle.SAKURA)
    fun resolvedDarkMode(): DarkModeOption = safeEnumValueOf(darkMode, DarkModeOption.SYSTEM)
    fun resolvedIconShape(): IconShapeStyle = safeEnumValueOf(iconShape, IconShapeStyle.SQUIRCLE)
    fun resolvedMascotMood(): MascotMoodStyle = safeEnumValueOf(mascotMoodStyle, MascotMoodStyle.CHEERFUL)
    fun resolvedSwipeUp(): GestureAction = safeEnumValueOf(swipeUpAction, GestureAction.OPEN_DRAWER)
    fun resolvedSwipeDown(): GestureAction = safeEnumValueOf(swipeDownAction, GestureAction.OPEN_SPOTLIGHT)
    fun resolvedDoubleTap(): GestureAction = safeEnumValueOf(doubleTapAction, GestureAction.OPEN_GAMESPACE)
    fun resolvedGameProfile(): GameProfile = safeEnumValueOf(gameProfile, GameProfile.BALANCED)
    fun hasVaultPin(): Boolean = vaultPinHash.isNotBlank() && vaultSalt.isNotBlank()
}

@Keep
@Immutable
@IgnoreExtraProperties
data class UserPreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val tagline: String = "",
    val themeStyle: String = ThemeStyle.SAKURA.name,
    val darkMode: String = DarkModeOption.SYSTEM.name,
    val useDynamicColor: Boolean = false,
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val iconShape: String = IconShapeStyle.SQUIRCLE.name,
    val iconScale: Double = 1.0,
    val showLabels: Boolean = true,
    val glassBlurAlpha: Double = 0.78,
    val wallpaperId: String = "sakura",
    val enabledWidgets: List<String> = listOf("CLOCK", "SEARCH"),
    val mascotEnabled: Boolean = true,
    val mascotMoodStyle: String = MascotMoodStyle.CHEERFUL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class QuickNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val content: String = "",
    val completed: Boolean = false,
    val accentTag: String = NoteAccentTag.SAKURA.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedAccent(): NoteAccentTag = safeEnumValueOf(accentTag, NoteAccentTag.SAKURA)
}

@Keep
@Immutable
@IgnoreExtraProperties
data class AppFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val accentTag: String = NoteAccentTag.SAKURA.name,
    val packages: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedAccent(): NoteAccentTag = safeEnumValueOf(accentTag, NoteAccentTag.SAKURA)
}

@Immutable
data class BuiltInPreset(
    val id: String,
    val name: String,
    val tagline: String,
    val badge: String,
    val themeStyle: ThemeStyle,
    val darkMode: DarkModeOption,
    val useDynamicColor: Boolean,
    val gridColumns: Int,
    val gridRows: Int,
    val iconShape: IconShapeStyle,
    val iconScale: Double,
    val showLabels: Boolean,
    val glassBlurAlpha: Double,
    val wallpaperId: String,
    val enabledWidgets: List<String>,
    val mascotEnabled: Boolean,
    val mascotMoodStyle: MascotMoodStyle
)

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val activityName: String = "",
    val label: String,
    val category: AppCategory,
    val isDetectedGame: Boolean = false,
    val icon: ImageBitmap? = null
)

enum class ThermalLevel(val label: String) {
    COOL("Mát mẻ"),
    WARM("Ấm nhẹ"),
    HOT("Hơi nóng"),
    THROTTLING("Giảm xung")
}

@Immutable
data class DeviceTelemetry(
    val timeText: String = "09:41",
    val dateText: String = "Chủ Nhật, 14 Th12",
    val jpDayLabel: String = "日曜日",
    val hourOfDay: Int = 9,
    val batteryPercent: Int = 100,
    val batteryTempC: Float = 32.0f,
    val charging: Boolean = false,
    val ramUsedPercent: Int = 45,
    val ramAvailableGb: Float = 4.2f,
    val ramTotalGb: Float = 8.0f,
    val refreshRateHz: Int = 120,
    val thermalLevel: ThermalLevel = ThermalLevel.COOL,
    val networkPingMs: Int = -1
)

sealed interface SpotlightResult {
    data class MathAnswer(val expression: String, val result: String) : SpotlightResult
    data class UnitConversion(val query: String, val converted: String) : SpotlightResult
    data class AppMatch(val app: InstalledAppInfo) : SpotlightResult
    data class QuickCommand(val id: String, val title: String, val subtitle: String) : SpotlightResult
    data class WebSearch(val query: String) : SpotlightResult
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// ---- Kira Launcher 5.0 Models ----

@Immutable
data class AppCustomization(
    val customLabel: String = "",
    val hideLabel: Boolean = false,
    val lockedWithPin: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedAtMs: Long = 0L
)

@Immutable
data class ActiveMediaState(
    val title: String,
    val artist: String,
    val packageName: String,
    val isPlaying: Boolean,
    val albumArt: ImageBitmap? = null
)

@Immutable
data class TelemetrySample(
    val timestampMs: Long,
    val tempC: Float,
    val ramUsedPercent: Int
)

@Immutable
data class AiSuggestedAction(
    val commandId: String,
    val label: String
)

sealed interface KiraAiUiState {
    data object Idle : KiraAiUiState
    data object Loading : KiraAiUiState
    data class Streaming(val text: String) : KiraAiUiState
    data class Success(val text: String, val suggestedAction: AiSuggestedAction? = null) : KiraAiUiState
    data class Error(val message: String) : KiraAiUiState
}

@Immutable
data class GamingAiAdvice(
    val headline: String,
    val recommendedProfile: String,
    val tips: List<String>
)

