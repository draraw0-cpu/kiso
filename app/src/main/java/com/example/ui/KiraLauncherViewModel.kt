package com.example.ui

import android.content.Context
import android.view.KeyEvent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceTelemetryProvider
import com.example.data.InstalledAppsRepository
import com.example.data.KiraFirestoreRepository
import com.example.data.SpotlightEngine
import com.example.data.VaultSecurity
import com.example.model.BuiltInPreset
import com.example.model.BuiltInPresets
import com.example.model.DarkModeOption
import com.example.model.DeviceTelemetry
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.LauncherConfig
import com.example.model.MascotMoodStyle
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.model.SpotlightResult
import com.example.model.ThemeStyle
import com.example.model.UiState
import com.example.model.UserPreset
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LauncherOverlay {
    NONE,
    DRAWER,
    SPOTLIGHT,
    PRESETS,
    CUSTOMIZER,
    VAULT
}

enum class GestureSlot {
    SWIPE_UP,
    SWIPE_DOWN,
    DOUBLE_TAP
}

class KiraLauncherViewModel(
    context: Context,
    private val firestoreRepository: KiraFirestoreRepository = KiraFirestoreRepository(context),
    private val appsRepository: InstalledAppsRepository = InstalledAppsRepository(context),
    private val telemetryProvider: DeviceTelemetryProvider = DeviceTelemetryProvider(context)
) : ViewModel() {

    private val _activeOverlay = MutableStateFlow(LauncherOverlay.NONE)
    val activeOverlay: StateFlow<LauncherOverlay> = _activeOverlay.asStateFlow()

    private val _minimalMode = MutableStateFlow(false)
    val minimalMode: StateFlow<Boolean> = _minimalMode.asStateFlow()

    private val _editMode = MutableStateFlow(false)
    val editMode: StateFlow<Boolean> = _editMode.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    val installedApps: StateFlow<List<InstalledAppInfo>> = appsRepository.observeInstalledApps()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val telemetry: StateFlow<DeviceTelemetry> = telemetryProvider.observeTelemetry()
        .catch { emit(DeviceTelemetry()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DeviceTelemetry())

    val configState: StateFlow<UiState<LauncherConfig>> = firestoreRepository.observeLauncherConfig()
        .map<LauncherConfig?, UiState<LauncherConfig>> { config ->
            if (config == null) {
                UiState.Success(defaultFallbackConfig())
            } else {
                UiState.Success(config)
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Không thể đồng bộ cấu hình launcher."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val userPresets: StateFlow<List<UserPreset>> = firestoreRepository.observeUserPresets()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val quickNotes: StateFlow<List<QuickNote>> = firestoreRepository.observeQuickNotes()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val visibleApps: StateFlow<List<InstalledAppInfo>> = combine(installedApps, configState) { apps, cfgState ->
        val hidden = (cfgState as? UiState.Success)?.data?.hiddenPackages?.toSet().orEmpty()
        apps.filterNot { it.packageName in hidden }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val hiddenApps: StateFlow<List<InstalledAppInfo>> = combine(installedApps, configState) { apps, cfgState ->
        val hidden = (cfgState as? UiState.Success)?.data?.hiddenPackages?.toSet().orEmpty()
        apps.filter { it.packageName in hidden }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val apps = appsRepository.loadInstalledApps()
            val defaultDock = apps.take(4).map { it.packageName }
            val defaultPinned = apps.drop(4).take(12).map { it.packageName }
            firestoreRepository.ensureDefaultConfig(defaultDock, defaultPinned)
        }
    }

    private fun currentConfig(): LauncherConfig =
        (configState.value as? UiState.Success)?.data ?: defaultFallbackConfig()

    private fun defaultFallbackConfig(): LauncherConfig {
        val starter = BuiltInPresets.all.first()
        return LauncherConfig(
            activePresetId = starter.id,
            themeStyle = starter.themeStyle.name,
            darkMode = starter.darkMode.name,
            useDynamicColor = starter.useDynamicColor,
            gridColumns = starter.gridColumns,
            gridRows = starter.gridRows,
            iconShape = starter.iconShape.name,
            iconScale = starter.iconScale,
            showLabels = starter.showLabels,
            glassBlurAlpha = starter.glassBlurAlpha,
            wallpaperId = starter.wallpaperId,
            enabledWidgets = starter.enabledWidgets,
            mascotEnabled = starter.mascotEnabled,
            mascotMoodStyle = starter.mascotMoodStyle.name
        )
    }

    fun openOverlay(overlay: LauncherOverlay) {
        _editMode.value = false
        if (overlay != LauncherOverlay.VAULT) {
            _vaultUnlocked.value = false
        }
        _activeOverlay.value = overlay
    }

    fun closeOverlay() {
        _activeOverlay.value = LauncherOverlay.NONE
        _vaultUnlocked.value = false
    }

    fun toggleEditMode(enabled: Boolean = !_editMode.value) {
        _editMode.value = enabled
    }

    fun toggleMinimalMode() {
        _minimalMode.value = !_minimalMode.value
        showSnackbar(if (_minimalMode.value) "Đã bật chế độ tối giản" else "Đã hiện lại toàn bộ giao diện")
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun executeGesture(action: GestureAction) {
        when (action) {
            GestureAction.OPEN_DRAWER -> openOverlay(LauncherOverlay.DRAWER)
            GestureAction.OPEN_SPOTLIGHT -> openOverlay(LauncherOverlay.SPOTLIGHT)
            GestureAction.OPEN_PRESETS -> openOverlay(LauncherOverlay.PRESETS)
            GestureAction.OPEN_VAULT -> openOverlay(LauncherOverlay.VAULT)
            GestureAction.TOGGLE_MINIMAL -> toggleMinimalMode()
        }
    }

    private fun commitConfigUpdate(updates: Map<String, Any>, successToast: String? = null) {
        viewModelScope.launch {
            val result = firestoreRepository.updateConfig(updates)
            result.onSuccess {
                if (successToast != null) showSnackbar(successToast)
            }.onFailure { err ->
                showSnackbar("Chưa thể đồng bộ: ${err.localizedMessage ?: "Lỗi kết nối"}")
            }
        }
    }

    // ---- Presets ----
    fun applyBuiltInPreset(preset: BuiltInPreset) {
        commitConfigUpdate(
            updates = mapOf(
                "activePresetId" to preset.id,
                "themeStyle" to preset.themeStyle.name,
                "darkMode" to preset.darkMode.name,
                "useDynamicColor" to preset.useDynamicColor,
                "gridColumns" to preset.gridColumns,
                "gridRows" to preset.gridRows,
                "iconShape" to preset.iconShape.name,
                "iconScale" to preset.iconScale,
                "showLabels" to preset.showLabels,
                "glassBlurAlpha" to preset.glassBlurAlpha,
                "wallpaperId" to preset.wallpaperId,
                "enabledWidgets" to preset.enabledWidgets,
                "mascotEnabled" to preset.mascotEnabled,
                "mascotMoodStyle" to preset.mascotMoodStyle.name
            ),
            successToast = "Đã áp dụng Preset ${preset.name} ✨"
        )
    }

    fun applyUserPreset(preset: UserPreset) {
        commitConfigUpdate(
            updates = mapOf(
                "activePresetId" to preset.id.ifBlank { "custom" },
                "themeStyle" to preset.themeStyle,
                "darkMode" to preset.darkMode,
                "useDynamicColor" to preset.useDynamicColor,
                "gridColumns" to preset.gridColumns.coerceIn(4, 5),
                "gridRows" to preset.gridRows.coerceIn(4, 7),
                "iconShape" to preset.iconShape,
                "iconScale" to preset.iconScale.coerceIn(0.8, 1.3),
                "showLabels" to preset.showLabels,
                "glassBlurAlpha" to preset.glassBlurAlpha.coerceIn(0.1, 0.95),
                "wallpaperId" to preset.wallpaperId.ifBlank { "sakura" },
                "enabledWidgets" to preset.enabledWidgets.take(10),
                "mascotEnabled" to preset.mascotEnabled,
                "mascotMoodStyle" to preset.mascotMoodStyle
            ),
            successToast = "Đã áp dụng Preset ${preset.name} ✨"
        )
    }

    fun saveCurrentAsCustomPreset(name: String, tagline: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            showSnackbar("Vui lòng nhập tên cho Preset")
            return
        }
        viewModelScope.launch {
            val result = firestoreRepository.saveCustomPreset(cleanName, tagline.trim(), currentConfig())
            result.onSuccess {
                showSnackbar("Đã lưu Preset \"$cleanName\" lên đám mây ☁️")
            }.onFailure { err ->
                showSnackbar("Lưu Preset thất bại: ${err.localizedMessage ?: "Lỗi"}")
            }
        }
    }

    fun deleteUserPreset(presetId: String) {
        viewModelScope.launch {
            firestoreRepository.deleteCustomPreset(presetId)
                .onSuccess { showSnackbar("Đã xóa Preset") }
                .onFailure { showSnackbar("Không thể xóa Preset") }
        }
    }

    // ---- Customizer Controls ----
    fun updateThemeStyle(style: ThemeStyle) {
        commitConfigUpdate(
            mapOf(
                "themeStyle" to style.name,
                "useDynamicColor" to (style == ThemeStyle.MATERIAL_YOU),
                "activePresetId" to "custom"
            )
        )
    }

    fun updateDarkMode(mode: DarkModeOption) {
        commitConfigUpdate(mapOf("darkMode" to mode.name))
    }

    fun toggleQuickDarkMode() {
        val next = when (currentConfig().resolvedDarkMode()) {
            DarkModeOption.DARK -> DarkModeOption.LIGHT
            else -> DarkModeOption.DARK
        }
        updateDarkMode(next)
        showSnackbar(if (next == DarkModeOption.DARK) "Đã chuyển sang Chế độ Tối 🌙" else "Đã chuyển sang Chế độ Sáng ☀️")
    }

    fun updateDynamicColor(enabled: Boolean) {
        commitConfigUpdate(mapOf("useDynamicColor" to enabled))
    }

    fun updateGrid(columns: Int, rows: Int) {
        commitConfigUpdate(
            mapOf(
                "gridColumns" to columns.coerceIn(4, 5),
                "gridRows" to rows.coerceIn(4, 7)
            )
        )
    }

    fun updateIconShape(shape: IconShapeStyle) {
        commitConfigUpdate(mapOf("iconShape" to shape.name))
    }

    fun updateIconScale(scale: Float) {
        commitConfigUpdate(mapOf("iconScale" to scale.toDouble().coerceIn(0.8, 1.3)))
    }

    fun updateShowLabels(show: Boolean) {
        commitConfigUpdate(mapOf("showLabels" to show))
    }

    fun updateGlassAlpha(alpha: Float) {
        commitConfigUpdate(mapOf("glassBlurAlpha" to alpha.toDouble().coerceIn(0.1, 0.95)))
    }

    fun updateWallpaper(wallpaperId: String) {
        commitConfigUpdate(
            mapOf(
                "wallpaperId" to wallpaperId,
                "activePresetId" to "custom"
            )
        )
    }

    fun setCustomWallpaperUri(uriString: String) {
        commitConfigUpdate(
            mapOf(
                "wallpaperId" to "custom",
                "customWallpaperUri" to uriString.take(500)
            ),
            successToast = "Đã đổi hình nền từ thư viện ảnh 🖼️"
        )
    }

    fun toggleWidget(widgetId: String) {
        val current = currentConfig().enabledWidgets.toMutableList()
        if (widgetId in current) {
            current.remove(widgetId)
        } else if (current.size < 10) {
            current.add(widgetId)
        }
        commitConfigUpdate(mapOf("enabledWidgets" to current))
    }

    fun toggleMascot(enabled: Boolean) {
        commitConfigUpdate(mapOf("mascotEnabled" to enabled))
    }

    fun updateMascotMood(mood: MascotMoodStyle) {
        commitConfigUpdate(mapOf("mascotMoodStyle" to mood.name))
    }

    fun updateMascotPosition(normX: Float, normY: Float) {
        commitConfigUpdate(
            mapOf(
                "mascotPosX" to normX.toDouble().coerceIn(0.05, 0.92),
                "mascotPosY" to normY.toDouble().coerceIn(0.08, 0.78)
            )
        )
    }

    fun updateGesture(slot: GestureSlot, action: GestureAction) {
        val key = when (slot) {
            GestureSlot.SWIPE_UP -> "swipeUpAction"
            GestureSlot.SWIPE_DOWN -> "swipeDownAction"
            GestureSlot.DOUBLE_TAP -> "doubleTapAction"
        }
        commitConfigUpdate(mapOf(key to action.name))
    }

    // ---- Home & Dock App Pinning ----
    fun pinAppToHome(packageName: String) {
        val current = currentConfig().pinnedHomePackages.toMutableList()
        if (packageName !in current) {
            if (current.size >= 40) {
                showSnackbar("Màn hình chính đã đạt tối đa 40 ứng dụng ghim")
                return
            }
            current.add(packageName)
            commitConfigUpdate(mapOf("pinnedHomePackages" to current), "Đã ghim lên màn hình chính")
        } else {
            showSnackbar("Ứng dụng đã có trên màn hình chính")
        }
    }

    fun unpinAppFromHome(packageName: String) {
        val current = currentConfig().pinnedHomePackages.filterNot { it == packageName }
        commitConfigUpdate(mapOf("pinnedHomePackages" to current), "Đã gỡ khỏi màn hình chính")
    }

    fun toggleDockApp(packageName: String) {
        val current = currentConfig().dockPackages.toMutableList()
        if (packageName in current) {
            current.remove(packageName)
            commitConfigUpdate(mapOf("dockPackages" to current), "Đã gỡ khỏi thanh Dock")
        } else {
            if (current.size >= 5) {
                showSnackbar("Thanh Dock nổi chứa tối đa 5 ứng dụng")
                return
            }
            current.add(packageName)
            commitConfigUpdate(mapOf("dockPackages" to current), "Đã thêm vào thanh Dock")
        }
    }

    // ---- Private App Vault ----
    fun setVaultPin(pin: String): Boolean {
        if (pin.length !in 4..6 || !pin.all { it.isDigit() }) {
            showSnackbar("Mã PIN cần từ 4 đến 6 chữ số")
            return false
        }
        val salt = VaultSecurity.generateSalt()
        val hash = VaultSecurity.hashPin(pin, salt)
        commitConfigUpdate(
            mapOf("vaultPinHash" to hash, "vaultSalt" to salt),
            successToast = "Đã thiết lập mã PIN Két riêng tư 🔒"
        )
        _vaultUnlocked.value = true
        return true
    }

    fun attemptUnlockVault(pin: String): Boolean {
        val cfg = currentConfig()
        val valid = VaultSecurity.verifyPin(pin, cfg.vaultSalt, cfg.vaultPinHash)
        if (valid) {
            _vaultUnlocked.value = true
        }
        return valid
    }

    fun hideAppInVault(packageName: String) {
        val cfg = currentConfig()
        val hidden = (cfg.hiddenPackages + packageName).distinct().take(60)
        val pinned = cfg.pinnedHomePackages.filterNot { it == packageName }
        val dock = cfg.dockPackages.filterNot { it == packageName }
        commitConfigUpdate(
            mapOf(
                "hiddenPackages" to hidden,
                "pinnedHomePackages" to pinned,
                "dockPackages" to dock
            ),
            successToast = "Đã ẩn ứng dụng vào Két riêng tư 🔒"
        )
    }

    fun unhideAppFromVault(packageName: String) {
        val hidden = currentConfig().hiddenPackages.filterNot { it == packageName }
        commitConfigUpdate(mapOf("hiddenPackages" to hidden), "Đã bỏ ẩn ứng dụng")
    }

    // ---- Quick Notes Widget ----
    fun addQuickNote(content: String, accentTag: NoteAccentTag) {
        if (content.isBlank()) return
        viewModelScope.launch {
            firestoreRepository.addQuickNote(content, accentTag)
                .onFailure { showSnackbar("Chưa thể thêm ghi chú") }
        }
    }

    fun toggleQuickNote(noteId: String, completed: Boolean) {
        viewModelScope.launch {
            firestoreRepository.toggleQuickNote(noteId, completed)
        }
    }

    fun deleteQuickNote(noteId: String) {
        viewModelScope.launch {
            firestoreRepository.deleteQuickNote(noteId)
        }
    }

    // ---- Spotlight & System Actions ----
    fun searchSpotlight(query: String): List<SpotlightResult> =
        SpotlightEngine.search(query, visibleApps.value)

    fun launchApp(packageName: String) {
        val ok = appsRepository.launchApp(packageName)
        if (!ok) {
            showSnackbar("Không thể khởi chạy ứng dụng này")
        }
    }

    fun openAppInfo(packageName: String) = appsRepository.openAppInfo(packageName)
    fun openHomeLauncherSettings() = appsRepository.openHomeLauncherSettings()
    fun openClockApp() = appsRepository.openClockApp()
    fun openWebSearch(query: String) = appsRepository.openWebSearch(query)
    fun mediaPlayPause() = appsRepository.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun mediaNext() = appsRepository.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    fun mediaPrevious() = appsRepository.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
}
