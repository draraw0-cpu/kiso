package com.example.ui

import android.content.Context
import android.view.KeyEvent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceTelemetryProvider
import com.example.data.HomeLayoutMode
import com.example.data.HostedWidgetSpec
import com.example.data.IconPackManager
import com.example.data.InstalledAppsRepository
import com.example.data.InstalledIconPack
import com.example.data.KiraAppWidgetController
import com.example.data.KiraFirestoreRepository
import com.example.data.LocalLauncherPrefs
import com.example.data.SpotlightEngine
import com.example.data.VaultSecurity
import com.example.data.WidgetSizeTier
import com.example.model.AppCategory
import com.example.model.AppFolder
import com.example.model.BuiltInPreset
import com.example.model.BuiltInPresets
import com.example.model.DarkModeOption
import com.example.model.DeviceTelemetry
import com.example.model.GameProfile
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LauncherOverlay {
    NONE,
    DRAWER,
    SPOTLIGHT,
    PRESETS,
    CUSTOMIZER,
    VAULT,
    GAMESPACE
}

enum class GestureSlot {
    SWIPE_UP,
    SWIPE_DOWN,
    DOUBLE_TAP
}

class KiraLauncherViewModel(
    context: Context,
    val iconPackManager: IconPackManager = IconPackManager(context),
    private val firestoreRepository: KiraFirestoreRepository = KiraFirestoreRepository(context),
    private val appsRepository: InstalledAppsRepository = InstalledAppsRepository(context, iconPackManager),
    private val telemetryProvider: DeviceTelemetryProvider = DeviceTelemetryProvider(context),
    private val localPrefs: LocalLauncherPrefs = LocalLauncherPrefs(context),
    val appWidgetController: KiraAppWidgetController = KiraAppWidgetController(context)
) : ViewModel() {

    private val _activeOverlay = MutableStateFlow(LauncherOverlay.NONE)
    val activeOverlay: StateFlow<LauncherOverlay> = _activeOverlay.asStateFlow()

    private val _edgePanelOpen = MutableStateFlow(false)
    val edgePanelOpen: StateFlow<Boolean> = _edgePanelOpen.asStateFlow()

    private val _minimalMode = MutableStateFlow(false)
    val minimalMode: StateFlow<Boolean> = _minimalMode.asStateFlow()

    private val _editMode = MutableStateFlow(false)
    val editMode: StateFlow<Boolean> = _editMode.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _flashlightOn = MutableStateFlow(false)
    val flashlightOn: StateFlow<Boolean> = _flashlightOn.asStateFlow()

    private val _mediaVolume = MutableStateFlow(appsRepository.getMediaVolumeFraction())
    val mediaVolume: StateFlow<Float> = _mediaVolume.asStateFlow()

    private val _ramBoostInProgress = MutableStateFlow(false)
    val ramBoostInProgress: StateFlow<Boolean> = _ramBoostInProgress.asStateFlow()

    private val _installedIconPacks = MutableStateFlow<List<InstalledIconPack>>(emptyList())
    val installedIconPacks: StateFlow<List<InstalledIconPack>> = _installedIconPacks.asStateFlow()

    private val _livePingMs = MutableStateFlow(-1)
    val livePingMs: StateFlow<Int> = _livePingMs.asStateFlow()

    private val _manualTelemetry = MutableStateFlow<DeviceTelemetry?>(null)

    // Local-first optimistic override for instant 0ms drag-and-drop reordering
    private val _optimisticPinnedOverride = MutableStateFlow<List<String>?>(null)
    private var reorderSyncJob: Job? = null

    val hostedWidgets: StateFlow<List<HostedWidgetSpec>> = localPrefs.hostedWidgets
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val homeLayoutMode: StateFlow<HomeLayoutMode> = localPrefs.homeLayoutMode
        .catch { emit(HomeLayoutMode.CLASSIC_GRID) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), HomeLayoutMode.CLASSIC_GRID)

    val showDynamicIsland: StateFlow<Boolean> = localPrefs.showDynamicIsland
        .catch { emit(true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val selectedIconPack: StateFlow<String> = localPrefs.selectedIconPack
        .catch { emit("") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    val monochromeIcons: StateFlow<Boolean> = localPrefs.monochromeIcons
        .catch { emit(false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val perGameProfiles: StateFlow<Map<String, GameProfile>> = localPrefs.perGameProfiles
        .catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val autoDndOnGame: StateFlow<Boolean> = localPrefs.autoDndOnGame
        .catch { emit(false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val installedApps: StateFlow<List<InstalledAppInfo>> = appsRepository.observeInstalledApps()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val telemetry: StateFlow<DeviceTelemetry> = combine(
        telemetryProvider.observeTelemetry().catch { emit(DeviceTelemetry()) },
        _manualTelemetry,
        _livePingMs
    ) { streamVal, overrideVal, pingMs ->
        val base = overrideVal ?: streamVal
        if (pingMs > 0) base.copy(networkPingMs = pingMs) else base
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), telemetryProvider.readNow())

    private val rawConfigState: StateFlow<UiState<LauncherConfig>> = firestoreRepository.observeLauncherConfig()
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

    val configState: StateFlow<UiState<LauncherConfig>> = combine(
        rawConfigState,
        _optimisticPinnedOverride
    ) { state, overridePinned ->
        if (state is UiState.Success && overridePinned != null) {
            UiState.Success(state.data.copy(pinnedHomePackages = overridePinned))
        } else {
            state
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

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

    val folders: StateFlow<List<AppFolder>> = firestoreRepository.observeFolders()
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

    val gameApps: StateFlow<List<InstalledAppInfo>> = combine(visibleApps, configState) { apps, cfgState ->
        val manualGames = (cfgState as? UiState.Success)?.data?.gamePackages?.toSet().orEmpty()
        apps.filter { it.isDetectedGame || it.packageName in manualGames }
            .sortedWith(
                compareByDescending<InstalledAppInfo> { it.packageName in manualGames }
                    .thenBy { it.label.lowercase() }
            )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentApps: StateFlow<List<InstalledAppInfo>> = combine(visibleApps, configState) { apps, cfgState ->
        val recents = (cfgState as? UiState.Success)?.data?.recentPackages.orEmpty()
        if (recents.isEmpty()) emptyList()
        else {
            val byPkg = apps.associateBy { it.packageName }
            recents.mapNotNull { byPkg[it] }.take(8)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val apps = installedApps.first { it.isNotEmpty() }
            val defaultDock = apps.take(4).map { it.packageName }
            val defaultPinned = apps.drop(4).take(12).map { it.packageName }
            firestoreRepository.ensureDefaultConfig(defaultDock, defaultPinned)
        }
        refreshInstalledIconPacks()
    }

    // ---- Real Icon Pack & Material You Monochrome Engine ----
    fun refreshInstalledIconPacks() {
        viewModelScope.launch {
            _installedIconPacks.value = iconPackManager.discoverIconPacks()
        }
    }

    fun selectIconPack(packageName: String) {
        viewModelScope.launch {
            iconPackManager.clearCache()
            localPrefs.setSelectedIconPack(packageName)
            val label = if (packageName.isBlank()) "Icon gốc hệ thống"
            else _installedIconPacks.value.firstOrNull { it.packageName == packageName }?.label ?: packageName
            showSnackbar("Đã áp dụng: $label")
        }
    }

    fun setMonochromeIcons(enabled: Boolean) {
        viewModelScope.launch {
            iconPackManager.clearCache()
            localPrefs.setMonochromeIcons(enabled)
            showSnackbar(if (enabled) "Đã bật Icon đơn sắc Material You" else "Đã tắt Icon đơn sắc")
        }
    }

    // ---- Resizable Real Android AppWidgets ----
    fun onSystemWidgetBound(widgetId: Int) {
        viewModelScope.launch {
            localPrefs.addHostedWidget(widgetId, WidgetSizeTier.MEDIUM)
            appWidgetController.updateWidgetSizeOptions(widgetId, 340, WidgetSizeTier.MEDIUM.heightDp)
            showSnackbar("Đã thêm Widget Android vào Kệ tiện ích")
        }
    }

    fun cycleSystemWidgetSize(widgetId: Int) {
        val current = hostedWidgets.value.firstOrNull { it.widgetId == widgetId } ?: return
        val next = current.sizeTier.next()
        viewModelScope.launch {
            localPrefs.updateHostedWidgetTier(widgetId, next)
            appWidgetController.updateWidgetSizeOptions(widgetId, 340, next.heightDp)
            showSnackbar("Đã đổi cỡ Widget sang ${next.displayName}")
        }
    }

    fun removeSystemWidget(widgetId: Int) {
        viewModelScope.launch {
            appWidgetController.deleteWidgetId(widgetId)
            localPrefs.removeHostedWidgetId(widgetId)
            showSnackbar("Đã gỡ Widget")
        }
    }

    // ---- Direct Drag-and-Drop Reorder & Folder Merge (Local-First 0ms) ----
    fun reorderHomeApps(newHeroOrder: List<String>) {
        val cfg = currentConfig()
        val currentPinned = cfg.pinnedHomePackages.ifEmpty {
            val dockSet = cfg.dockPackages.toSet()
            visibleApps.value.filterNot { it.packageName in dockSet }.take(12).map { it.packageName }
        }
        val heroSet = newHeroOrder.toSet()
        val remaining = currentPinned.filterNot { it in heroSet }
        val merged = (newHeroOrder + remaining).distinct().take(40)

        // Instant local-first UI update
        _optimisticPinnedOverride.value = merged
        reorderSyncJob?.cancel()
        reorderSyncJob = viewModelScope.launch {
            delay(350L)
            firestoreRepository.updateConfig(mapOf("pinnedHomePackages" to merged))
            delay(400L)
            _optimisticPinnedOverride.value = null
        }
    }

    fun mergeAppsIntoFolder(sourcePkg: String, targetPkg: String) {
        if (sourcePkg == targetPkg) return
        val appsByPkg = visibleApps.value.associateBy { it.packageName }
        val sourceApp = appsByPkg[sourcePkg]
        val targetApp = appsByPkg[targetPkg]

        val suggestedName = when {
            sourceApp != null && targetApp != null && sourceApp.category == targetApp.category && sourceApp.category != AppCategory.ALL ->
                sourceApp.category.displayName
            sourceApp?.isDetectedGame == true || targetApp?.isDetectedGame == true -> "Trò chơi"
            else -> "Thư mục mới"
        }

        val currentPinned = currentConfig().pinnedHomePackages
        val updatedPinned = currentPinned.filterNot { it == sourcePkg || it == targetPkg }
        _optimisticPinnedOverride.value = updatedPinned

        viewModelScope.launch {
            firestoreRepository.createFolder(
                name = suggestedName,
                accentTag = NoteAccentTag.SAKURA,
                packages = listOf(targetPkg, sourcePkg)
            ).onSuccess {
                firestoreRepository.updateConfig(mapOf("pinnedHomePackages" to updatedPinned))
                showSnackbar("Đã gộp thành thư mục \"$suggestedName\"")
            }.onFailure {
                showSnackbar("Chưa thể gộp thư mục")
            }
            delay(300L)
            _optimisticPinnedOverride.value = null
        }
    }

    fun setHomeLayoutMode(mode: HomeLayoutMode) {
        viewModelScope.launch {
            localPrefs.setHomeLayoutMode(mode)
            showSnackbar("Đã chuyển sang ${mode.displayName}")
        }
    }

    fun toggleHomeLayoutMode() {
        val next = if (homeLayoutMode.value == HomeLayoutMode.CLASSIC_GRID) {
            HomeLayoutMode.KIRA_FLOW
        } else {
            HomeLayoutMode.CLASSIC_GRID
        }
        setHomeLayoutMode(next)
    }

    fun setShowDynamicIsland(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setShowDynamicIsland(enabled)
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
        _edgePanelOpen.value = false
        if (overlay != LauncherOverlay.VAULT) {
            _vaultUnlocked.value = false
        }
        if (overlay == LauncherOverlay.GAMESPACE) {
            refreshNetworkPing()
        }
        if (overlay == LauncherOverlay.CUSTOMIZER) {
            refreshInstalledIconPacks()
        }
        _activeOverlay.value = overlay
    }

    fun closeOverlay() {
        _activeOverlay.value = LauncherOverlay.NONE
        _vaultUnlocked.value = false
    }

    fun openEdgePanel() {
        _mediaVolume.value = appsRepository.getMediaVolumeFraction()
        _edgePanelOpen.value = true
    }

    fun closeEdgePanel() {
        _edgePanelOpen.value = false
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
            GestureAction.OPEN_GAMESPACE -> openOverlay(LauncherOverlay.GAMESPACE)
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

    // ---- Pro Game Space ----
    fun refreshNetworkPing() {
        viewModelScope.launch {
            val ms = telemetryProvider.measureNetworkPingMs()
            _livePingMs.value = ms
        }
    }

    fun setGameProfile(profile: GameProfile) {
        val updates = mutableMapOf<String, Any>("gameProfile" to profile.name)
        if (profile == GameProfile.PRO_GAMER) {
            updates["mascotEnabled"] = false
        }
        commitConfigUpdate(
            updates = updates,
            successToast = "Đã chuyển chế độ ${profile.displayName} (${profile.badge})"
        )
    }

    fun setPerGameProfile(packageName: String, profile: GameProfile) {
        viewModelScope.launch {
            localPrefs.setGameSpecificProfile(packageName, profile)
            showSnackbar("Đã đặt hồ sơ riêng: ${profile.displayName}")
        }
    }

    fun setAutoDndOnGame(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setAutoDndOnGame(enabled)
            if (enabled && !appsRepository.isDndPolicyGranted()) {
                showSnackbar("Mở cài đặt Không làm phiền để cấp quyền tự động bật khi vào game")
            }
        }
    }

    fun addGamePackage(packageName: String) {
        val current = currentConfig().gamePackages.toMutableList()
        if (packageName !in current) {
            if (current.size >= 40) {
                showSnackbar("Không gian Trò chơi hỗ trợ tối đa 40 game ghim tay")
                return
            }
            current.add(packageName)
            commitConfigUpdate(mapOf("gamePackages" to current), "Đã thêm vào Không gian Trò chơi")
        }
    }

    fun removeGamePackage(packageName: String) {
        val current = currentConfig().gamePackages.filterNot { it == packageName }
        commitConfigUpdate(mapOf("gamePackages" to current), "Đã bỏ ghim khỏi Không gian Trò chơi")
    }

    fun boostGameMemory() {
        if (_ramBoostInProgress.value) return
        viewModelScope.launch {
            _ramBoostInProgress.value = true
            val beforeAvail = telemetryProvider.readNow().ramAvailableGb
            withContext(Dispatchers.Default) {
                appsRepository.triggerMemoryTrim()
                delay(450L)
            }
            val ping = telemetryProvider.measureNetworkPingMs()
            _livePingMs.value = ping
            val after = telemetryProvider.readNow().copy(networkPingMs = ping)
            _manualTelemetry.value = after
            _ramBoostInProgress.value = false
            val freedMb = (((after.ramAvailableGb - beforeAvail).coerceAtLeast(0f)) * 1024f).toInt()
            val msg = if (freedMb >= 20) {
                "Đã tối ưu bộ nhớ • Giải phóng ~${freedMb} MB • RAM trống ${after.ramAvailableGb} GB"
            } else {
                "Hệ thống đã sẵn sàng chiến game • RAM trống ${after.ramAvailableGb} GB (${after.refreshRateHz}Hz)"
            }
            showSnackbar(msg)
            delay(3000L)
            _manualTelemetry.value = null
        }
    }

    fun launchGame(packageName: String) {
        val effectiveProfile = perGameProfiles.value[packageName] ?: currentConfig().resolvedGameProfile()
        if (effectiveProfile == GameProfile.PRO_GAMER) {
            appsRepository.triggerMemoryTrim()
        }
        if (autoDndOnGame.value) {
            appsRepository.tryEnablePriorityDnd()
        }
        launchApp(packageName)
    }

    // ---- Edge Panel Hardware Controls ----
    fun toggleFlashlight() {
        val target = !_flashlightOn.value
        val ok = appsRepository.toggleFlashlight(target)
        if (ok) {
            _flashlightOn.value = target
            showSnackbar(if (target) "Đã bật đèn pin" else "Đã tắt đèn pin")
        } else {
            showSnackbar("Thiết bị không hỗ trợ bật đèn pin nhanh")
        }
    }

    fun setMediaVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _mediaVolume.value = clamped
        appsRepository.setMediaVolumeFraction(clamped)
    }

    fun openWifiSettings() = appsRepository.openWifiSettings()
    fun openBluetoothSettings() = appsRepository.openBluetoothSettings()
    fun openDisplaySettings() = appsRepository.openDisplaySettings()
    fun openDndSettings() = appsRepository.openDndSettings()
    fun openCameraApp() = appsRepository.openCameraApp()

    // ---- Home App Folders ----
    fun createFolder(name: String, accentTag: NoteAccentTag, packages: List<String>) {
        if (name.isBlank()) {
            showSnackbar("Vui lòng nhập tên thư mục")
            return
        }
        viewModelScope.launch {
            firestoreRepository.createFolder(name, accentTag, packages)
                .onSuccess { showSnackbar("Đã tạo thư mục \"$name\"") }
                .onFailure { showSnackbar("Chưa thể tạo thư mục") }
        }
    }

    fun updateFolder(folderId: String, name: String, accentTag: NoteAccentTag, packages: List<String>) {
        if (name.isBlank()) return
        viewModelScope.launch {
            firestoreRepository.updateFolder(folderId, name, accentTag, packages)
                .onSuccess { showSnackbar("Đã cập nhật thư mục \"$name\"") }
                .onFailure { showSnackbar("Chưa thể cập nhật thư mục") }
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            firestoreRepository.deleteFolder(folderId)
                .onSuccess { showSnackbar("Đã xóa thư mục") }
                .onFailure { showSnackbar("Chưa thể xóa thư mục") }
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
            successToast = "Đã áp dụng Preset ${preset.name}"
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
            successToast = "Đã áp dụng Preset ${preset.name}"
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
                showSnackbar("Đã lưu Preset \"$cleanName\" lên đám mây")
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
        showSnackbar(if (next == DarkModeOption.DARK) "Đã chuyển sang Chế độ Tối" else "Đã chuyển sang Chế độ Sáng")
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
            successToast = "Đã đổi hình nền từ thư viện ảnh"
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
            successToast = "Đã thiết lập mã PIN Két riêng tư"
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
        val recents = cfg.recentPackages.filterNot { it == packageName }
        commitConfigUpdate(
            mapOf(
                "hiddenPackages" to hidden,
                "pinnedHomePackages" to pinned,
                "dockPackages" to dock,
                "recentPackages" to recents
            ),
            successToast = "Đã ẩn ứng dụng vào Két riêng tư"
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
            return
        }
        val cfg = currentConfig()
        if (packageName !in cfg.hiddenPackages && cfg.recentPackages.firstOrNull() != packageName) {
            val updatedRecents = (listOf(packageName) + cfg.recentPackages.filterNot { it == packageName }).take(8)
            viewModelScope.launch {
                firestoreRepository.updateConfig(mapOf("recentPackages" to updatedRecents))
            }
        }
    }

    fun uninstallApp(packageName: String) = appsRepository.uninstallApp(packageName)
    fun openAppInfo(packageName: String) = appsRepository.openAppInfo(packageName)
    fun openHomeLauncherSettings() = appsRepository.openHomeLauncherSettings()
    fun openClockApp() = appsRepository.openClockApp()
    fun openWebSearch(query: String) = appsRepository.openWebSearch(query)
    fun mediaPlayPause() = appsRepository.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun mediaNext() = appsRepository.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    fun mediaPrevious() = appsRepository.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
}
