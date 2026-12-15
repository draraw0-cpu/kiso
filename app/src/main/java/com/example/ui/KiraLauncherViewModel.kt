package com.example.ui

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceTelemetryProvider
import com.example.data.HomeLayoutMode
import com.example.data.HostedWidgetSpec
import com.example.data.IconPackManager
import com.example.data.InstalledAppsRepository
import com.example.data.InstalledIconPack
import com.example.data.KiraAiEngine
import com.example.data.KiraAppWidgetController
import com.example.data.KiraFirestoreRepository
import com.example.data.LiveSystemBridge
import com.example.data.LocalLauncherPrefs
import com.example.data.SpotlightEngine
import com.example.data.VaultSecurity
import com.example.data.WidgetSizeTier
import com.example.model.ActiveMediaState
import com.example.model.AppCategory
import com.example.model.AppCustomization
import com.example.model.AppFolder
import com.example.model.BuiltInPreset
import com.example.model.BuiltInPresets
import com.example.model.DarkModeOption
import com.example.model.DeviceTelemetry
import com.example.model.GameProfile
import com.example.model.GamingAiAdvice
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.KiraAiUiState
import com.example.model.LauncherConfig
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.model.SpotlightResult
import com.example.model.TelemetrySample
import com.example.model.ThemeStyle
import com.example.model.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val VM_TAG = "KiraLauncherVM"

/**
 * Kira Launcher 5.0 ViewModel.
 * - Local-First Instant Boot + Silent Google/Firestore Cloud Sync
 * - Real Notification Badges & Live Media Capsule bridge
 * - Real Firebase AI Logic (Gemini 4 Hydrogen + 3.5 Flash-Lite failover) for Spotlight AI & Gaming Advisor
 * - Per-App Customizations, App Lock PIN Gate, Contextual Smart Suggestions & Game Telemetry History
 */
class KiraLauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val appsRepository = InstalledAppsRepository(appContext)
    val iconPackManager = IconPackManager(appContext)
    val widgetController = KiraAppWidgetController(appContext)
    val localPrefs = LocalLauncherPrefs(appContext)
    private val telemetryProvider = DeviceTelemetryProvider(appContext)
    private val aiEngine = KiraAiEngine()
    private val firestoreRepository: KiraFirestoreRepository? = runCatching {
        KiraFirestoreRepository(appContext)
    }.getOrNull()

    private val _isSignedIn = MutableStateFlow(Firebase.auth.currentUser != null)
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    private val _userDisplayName = MutableStateFlow(Firebase.auth.currentUser?.displayName ?: "")
    val userDisplayName: StateFlow<String> = _userDisplayName.asStateFlow()

    private val _userEmail = MutableStateFlow(Firebase.auth.currentUser?.email ?: "")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _config = MutableStateFlow(defaultStarterConfig())
    val config: StateFlow<LauncherConfig> = _config.asStateFlow()

    private val _rawInstalledApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())

    private val _folders = MutableStateFlow<List<AppFolder>>(emptyList())
    val folders: StateFlow<List<AppFolder>> = _folders.asStateFlow()

    private val _quickNotes = MutableStateFlow<List<QuickNote>>(emptyList())
    val quickNotes: StateFlow<List<QuickNote>> = _quickNotes.asStateFlow()

    private val _iconPacks = MutableStateFlow<List<InstalledIconPack>>(emptyList())
    val iconPacks: StateFlow<List<InstalledIconPack>> = _iconPacks.asStateFlow()

    private val _telemetry = MutableStateFlow(telemetryProvider.readNow())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    // Live hardware history ring buffer for Game Space 2.0 Canvas graph (up to 30 real samples)
    private val _telemetryHistory = MutableStateFlow<List<TelemetrySample>>(emptyList())
    val telemetryHistory: StateFlow<List<TelemetrySample>> = _telemetryHistory.asStateFlow()

    private val _spotlightQuery = MutableStateFlow("")
    val spotlightQuery: StateFlow<String> = _spotlightQuery.asStateFlow()

    private val _spotlightAiState = MutableStateFlow<KiraAiUiState>(KiraAiUiState.Idle)
    val spotlightAiState: StateFlow<KiraAiUiState> = _spotlightAiState.asStateFlow()

    private val _gamingAiState = MutableStateFlow<UiState<GamingAiAdvice>?>(null)
    val gamingAiState: StateFlow<UiState<GamingAiAdvice>?> = _gamingAiState.asStateFlow()

    private val _drawerSearchQuery = MutableStateFlow("")
    val drawerSearchQuery: StateFlow<String> = _drawerSearchQuery.asStateFlow()

    private val _selectedDrawerCategory = MutableStateFlow(AppCategory.ALL)
    val selectedDrawerCategory: StateFlow<AppCategory> = _selectedDrawerCategory.asStateFlow()

    private val _pendingUnlockApp = MutableStateFlow<InstalledAppInfo?>(null)
    val pendingUnlockApp: StateFlow<InstalledAppInfo?> = _pendingUnlockApp.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Live system notifications & active MediaSession
    val badgeCounts: StateFlow<Map<String, Int>> = LiveSystemBridge.badgeCounts
    val notificationPreviews: StateFlow<Map<String, String>> = LiveSystemBridge.latestPreviews
    val activeMedia: StateFlow<ActiveMediaState?> = LiveSystemBridge.activeMedia

    // Local device preferences (v4 + v5)
    val hostedWidgets: StateFlow<List<HostedWidgetSpec>> = localPrefs.hostedWidgets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homeLayoutMode: StateFlow<HomeLayoutMode> = localPrefs.homeLayoutMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeLayoutMode.CLASSIC_GRID)

    val selectedIconPack: StateFlow<String> = localPrefs.selectedIconPack
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val monochromeIcons: StateFlow<Boolean> = localPrefs.monochromeIcons
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val perGameProfiles: StateFlow<Map<String, GameProfile>> = localPrefs.perGameProfiles
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val autoDndOnGame: StateFlow<Boolean> = localPrefs.autoDndOnGame
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val appCustomizations: StateFlow<Map<String, AppCustomization>> = localPrefs.appCustomizations
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val glassOpacity: StateFlow<Float> = localPrefs.glassOpacity
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0.34f)

    val showNotificationBadges: StateFlow<Boolean> = localPrefs.showNotificationBadges
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val showLiveMediaCapsule: StateFlow<Boolean> = localPrefs.showLiveMediaCapsule
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val showQuickEdgeHandle: StateFlow<Boolean> = localPrefs.showQuickEdgeHandle
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val twoFingerUpAction: StateFlow<GestureAction> = localPrefs.twoFingerUpAction
        .stateIn(viewModelScope, SharingStarted.Eagerly, GestureAction.OPEN_GAMESPACE)

    val extraHomePages: StateFlow<Int> = localPrefs.extraHomePages
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    // Installed apps with user's Per-App custom labels overlaid
    val installedApps: StateFlow<List<InstalledAppInfo>> = combine(_rawInstalledApps, appCustomizations) { apps, customs ->
        if (customs.isEmpty()) apps
        else apps.map { app ->
            val customLabel = customs[app.packageName]?.customLabel.orEmpty()
            if (customLabel.isNotBlank()) app.copy(label = customLabel) else app
        }.sortedBy { it.label.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val visibleApps: StateFlow<List<InstalledAppInfo>> = combine(installedApps, _config) { apps, cfg ->
        val hiddenSet = cfg.hiddenPackages.toHashSet()
        if (hiddenSet.isEmpty()) apps else apps.filterNot { it.packageName in hiddenSet }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Smart Contextual App Suggestions (time-of-day + launch frequency + recent launches)
    val suggestedApps: StateFlow<List<InstalledAppInfo>> = combine(
        visibleApps,
        appCustomizations,
        _config,
        _telemetry
    ) { apps, customs, cfg, tel ->
        if (apps.isEmpty()) emptyList()
        else {
            val recentRank = cfg.recentPackages.withIndex().associate { it.value to (12 - it.index).coerceAtLeast(1) }
            val hour = tel.hourOfDay
            apps.sortedByDescending { app ->
                val c = customs[app.packageName]
                var score = (c?.launchCount ?: 0) * 4 + (recentRank[app.packageName] ?: 0) * 3
                // Contextual time-of-day boost
                score += when {
                    hour in 6..11 && (app.category == AppCategory.PRODUCTIVITY || app.category == AppCategory.SOCIAL) -> 5
                    hour in 12..17 && app.category == AppCategory.PRODUCTIVITY -> 4
                    hour in 18..23 && (app.category == AppCategory.ENTERTAINMENT || app.category == AppCategory.GAMES) -> 5
                    else -> 0
                }
                score
            }.take(5)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val spotlightResults: StateFlow<List<SpotlightResult>> = combine(_spotlightQuery, visibleApps) { q, apps ->
        SpotlightEngine.search(q, apps)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Games sorted by most played / recently played first
    val gameApps: StateFlow<List<InstalledAppInfo>> = combine(visibleApps, _config, appCustomizations) { apps, cfg, customs ->
        val pinnedGames = cfg.gamePackages.toHashSet()
        apps.filter { it.isDetectedGame || it.packageName in pinnedGames }
            .sortedWith(
                compareByDescending<InstalledAppInfo> { customs[it.packageName]?.lastLaunchedAtMs ?: 0L }
                    .thenByDescending { customs[it.packageName]?.launchCount ?: 0 }
                    .thenBy { it.label.lowercase() }
            )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var firestoreSyncJobs: List<Job> = emptyList()
    private var prewarmJob: Job? = null
    private var spotlightAiJob: Job? = null
    private var gamingAiJob: Job? = null
    private var telemetrySamplingJob: Job? = null
    private var lastMonochromeTintArgb: Int = 0xFFFFFFFF.toInt()
    private var lastMonochromeBgArgb: Int = 0xFF1F2430.toInt()

    init {
        viewModelScope.launch {
            localPrefs.readCachedConfig()?.let { cached -> _config.value = cached }
        }

        viewModelScope.launch {
            appsRepository.observeInstalledApps().collect { apps ->
                _rawInstalledApps.value = apps
                ensureHomeAndDockSeeded(apps)
                triggerIconPrewarm(apps)
            }
        }

        viewModelScope.launch {
            telemetryProvider.observeTelemetry().collect { snap ->
                _telemetry.value = snap
                appendTelemetrySample(snap)
            }
        }

        viewModelScope.launch {
            _iconPacks.value = iconPackManager.discoverIconPacks()
        }

        viewModelScope.launch {
            combine(selectedIconPack, monochromeIcons) { pack, mono -> pack to mono }.collect {
                val apps = _rawInstalledApps.value
                if (apps.isNotEmpty()) triggerIconPrewarm(apps)
            }
        }

        if (Firebase.auth.currentUser != null) {
            onUserAuthenticated()
        }
    }

    private fun appendTelemetrySample(snap: DeviceTelemetry) {
        val sample = TelemetrySample(
            timestampMs = System.currentTimeMillis(),
            tempC = snap.batteryTempC,
            ramUsedPercent = snap.ramUsedPercent
        )
        val current = _telemetryHistory.value
        _telemetryHistory.value = (current + sample).takeLast(30)
    }

    /**
     * Activates 2-second hardware sampling strictly while the Game Space 2.0 screen is open.
     */
    fun setGameSpaceSamplingActive(active: Boolean) {
        telemetrySamplingJob?.cancel()
        telemetrySamplingJob = null
        if (!active) return
        telemetrySamplingJob = viewModelScope.launch {
            while (isActive) {
                val snap = telemetryProvider.readNow()
                _telemetry.value = snap
                appendTelemetrySample(snap)
                delay(2_000L)
            }
        }
    }

    private fun defaultStarterConfig(): LauncherConfig {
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
            mascotEnabled = false
        )
    }

    private fun ensureHomeAndDockSeeded(apps: List<InstalledAppInfo>) {
        if (apps.isEmpty()) return
        val current = _config.value
        val appPkgs = apps.map { it.packageName }.toSet()
        val validDock = current.dockPackages.filter { it in appPkgs }
        val validPinned = current.pinnedHomePackages.filter { it in appPkgs }
        if (validDock.isNotEmpty() || validPinned.isNotEmpty()) return

        val preferredDock = pickSmartDock(apps)
        val dockSet = preferredDock.toSet()
        val defaultPinned = apps.filterNot { it.packageName in dockSet }.take(12).map { it.packageName }

        val updated = current.copy(dockPackages = preferredDock, pinnedHomePackages = defaultPinned)
        _config.value = updated
        viewModelScope.launch { localPrefs.saveCachedConfig(updated) }
    }

    private fun pickSmartDock(apps: List<InstalledAppInfo>): List<String> {
        val priorities = listOf("dialer", "phone", "messaging", "sms", "chrome", "browser", "camera", "gallery", "photos")
        val picked = mutableListOf<String>()
        for (hint in priorities) {
            val found = apps.firstOrNull { app ->
                app.packageName !in picked && app.packageName.lowercase().contains(hint)
            }
            if (found != null) picked.add(found.packageName)
            if (picked.size >= 5) break
        }
        for (app in apps) {
            if (picked.size >= 5) break
            if (app.packageName !in picked) picked.add(app.packageName)
        }
        return picked.take(5)
    }

    fun updateMonochromePalette(tintArgb: Int, bgArgb: Int) {
        if (tintArgb != lastMonochromeTintArgb || bgArgb != lastMonochromeBgArgb) {
            lastMonochromeTintArgb = tintArgb
            lastMonochromeBgArgb = bgArgb
            if (monochromeIcons.value && _rawInstalledApps.value.isNotEmpty()) {
                triggerIconPrewarm(_rawInstalledApps.value)
            }
        }
    }

    private fun triggerIconPrewarm(apps: List<InstalledAppInfo>) {
        prewarmJob?.cancel()
        val pack = selectedIconPack.value
        val mono = monochromeIcons.value
        val tint = lastMonochromeTintArgb
        val bg = lastMonochromeBgArgb
        val cfg = _config.value
        val prioritySet = (cfg.dockPackages + cfg.pinnedHomePackages).toSet()
        val priorityApps = apps.filter { it.packageName in prioritySet }.ifEmpty { apps.take(20) }
        val restApps = apps.filterNot { it.packageName in prioritySet }

        prewarmJob = viewModelScope.launch {
            iconPackManager.prewarmPriority(priorityApps, pack, mono, tint, bg)
            iconPackManager.prewarmAllInBackground(restApps, pack, mono, tint, bg)
        }
    }

    // ---- Firebase AI Logic (Spotlight AI & Gaming Thermal Advisor) ----

    fun askSpotlightAi(promptRaw: String) {
        val prompt = promptRaw.trim()
        if (prompt.isEmpty()) return
        spotlightAiJob?.cancel()
        spotlightAiJob = viewModelScope.launch {
            _spotlightAiState.value = KiraAiUiState.Loading
            try {
                val (finalText, action) = aiEngine.askSpotlightStream(prompt) { partial ->
                    if (partial.isNotBlank()) {
                        _spotlightAiState.value = KiraAiUiState.Streaming(partial)
                    }
                }
                if (finalText.isNotBlank()) {
                    _spotlightAiState.value = KiraAiUiState.Success(finalText, action)
                } else {
                    _spotlightAiState.value = KiraAiUiState.Error("Kira AI chưa trả về nội dung. Vui lòng thử lại.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Spotlight AI timed out", e)
                _spotlightAiState.value = KiraAiUiState.Error("Kết nối AI quá thời gian chờ. Vui lòng kiểm tra mạng và thử lại.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Spotlight AI failed", e)
                _spotlightAiState.value = KiraAiUiState.Error(
                    e.localizedMessage ?: "Không thể kết nối Kira AI lúc này."
                )
            }
        }
    }

    fun clearSpotlightAi() {
        spotlightAiJob?.cancel()
        _spotlightAiState.value = KiraAiUiState.Idle
    }

    fun analyzeGamingWithAi() {
        gamingAiJob?.cancel()
        gamingAiJob = viewModelScope.launch {
            _gamingAiState.value = UiState.Loading
            try {
                val snap = telemetryProvider.readNow()
                _telemetry.value = snap
                val advice = aiEngine.analyzeGamingTelemetry(snap, gameApps.value.map { it.label })
                _gamingAiState.value = UiState.Success(advice)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Gaming AI advisor timed out", e)
                _gamingAiState.value = UiState.Error("Phân tích AI quá thời gian chờ. Vui lòng thử lại.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Gaming AI advisor failed", e)
                _gamingAiState.value = UiState.Error(e.localizedMessage ?: "Không thể phân tích AI lúc này.")
            }
        }
    }

    // ---- Auth & Silent Cloud Sync ----

    fun onUserAuthenticated() {
        val user = Firebase.auth.currentUser ?: return
        _isSignedIn.value = true
        _userDisplayName.value = user.displayName ?: "Người dùng Kira"
        _userEmail.value = user.email ?: ""
        startFirestoreObservers()
    }

    fun onUserSignedOut() {
        firestoreSyncJobs.forEach { it.cancel() }
        firestoreSyncJobs = emptyList()
        _isSignedIn.value = false
        _userDisplayName.value = ""
        _userEmail.value = ""
    }

    private fun startFirestoreObservers() {
        val repo = firestoreRepository ?: return
        firestoreSyncJobs.forEach { it.cancel() }

        val cfgJob = viewModelScope.launch {
            val current = _config.value
            repo.ensureDefaultConfig(current.dockPackages, current.pinnedHomePackages)
            repo.observeLauncherConfig()
                .catch { }
                .collect { remote ->
                    if (remote != null) {
                        val merged = remote.copy(
                            wallpaperId = remote.wallpaperId.ifBlank { "system" },
                            dockPackages = remote.dockPackages.ifEmpty { _config.value.dockPackages },
                            pinnedHomePackages = remote.pinnedHomePackages.ifEmpty { _config.value.pinnedHomePackages }
                        )
                        _config.value = merged
                        localPrefs.saveCachedConfig(merged)
                    }
                }
        }

        val folderJob = viewModelScope.launch {
            repo.observeFolders().catch { }.collect { _folders.value = it }
        }

        val notesJob = viewModelScope.launch {
            repo.observeQuickNotes().catch { }.collect { _quickNotes.value = it }
        }

        firestoreSyncJobs = listOf(cfgJob, folderJob, notesJob)
    }

    private fun mutateConfig(
        cloudUpdates: Map<String, Any>,
        transform: (LauncherConfig) -> LauncherConfig
    ) {
        val next = transform(_config.value)
        _config.value = next
        viewModelScope.launch {
            localPrefs.saveCachedConfig(next)
            if (_isSignedIn.value) firestoreRepository?.updateConfig(cloudUpdates)
        }
    }

    fun applyBuiltInPreset(preset: BuiltInPreset) {
        mutateConfig(
            cloudUpdates = mapOf(
                "activePresetId" to preset.id,
                "themeStyle" to preset.themeStyle.name,
                "darkMode" to preset.darkMode.name,
                "useDynamicColor" to preset.useDynamicColor,
                "gridColumns" to preset.gridColumns,
                "gridRows" to preset.gridRows,
                "iconShape" to preset.iconShape.name,
                "iconScale" to preset.iconScale,
                "showLabels" to preset.showLabels,
                "wallpaperId" to preset.wallpaperId,
                "customWallpaperUri" to ""
            )
        ) {
            it.copy(
                activePresetId = preset.id,
                themeStyle = preset.themeStyle.name,
                darkMode = preset.darkMode.name,
                useDynamicColor = preset.useDynamicColor,
                gridColumns = preset.gridColumns,
                gridRows = preset.gridRows,
                iconShape = preset.iconShape.name,
                iconScale = preset.iconScale,
                showLabels = preset.showLabels,
                wallpaperId = preset.wallpaperId,
                customWallpaperUri = ""
            )
        }
        showBanner("Đã áp dụng phong cách ${preset.name}")
    }

    fun setThemeStyle(style: ThemeStyle) = mutateConfig(mapOf("themeStyle" to style.name)) { it.copy(themeStyle = style.name) }
    fun setDarkMode(mode: DarkModeOption) = mutateConfig(mapOf("darkMode" to mode.name)) { it.copy(darkMode = mode.name) }
    fun setUseDynamicColor(enabled: Boolean) = mutateConfig(mapOf("useDynamicColor" to enabled)) { it.copy(useDynamicColor = enabled) }
    fun setGridColumns(columns: Int) {
        val safe = columns.coerceIn(4, 5)
        mutateConfig(mapOf("gridColumns" to safe)) { it.copy(gridColumns = safe) }
    }
    fun setIconShape(shape: IconShapeStyle) = mutateConfig(mapOf("iconShape" to shape.name)) { it.copy(iconShape = shape.name) }
    fun setIconScale(scale: Float) {
        val safe = scale.toDouble().coerceIn(0.85, 1.2)
        mutateConfig(mapOf("iconScale" to safe)) { it.copy(iconScale = safe) }
    }
    fun setShowLabels(show: Boolean) = mutateConfig(mapOf("showLabels" to show)) { it.copy(showLabels = show) }
    fun setWallpaperId(id: String) = mutateConfig(mapOf("wallpaperId" to id, "customWallpaperUri" to "")) {
        it.copy(wallpaperId = id, customWallpaperUri = "")
    }
    fun setCustomWallpaperUri(uriString: String) {
        mutateConfig(mapOf("wallpaperId" to "custom", "customWallpaperUri" to uriString)) {
            it.copy(wallpaperId = "custom", customWallpaperUri = uriString)
        }
        showBanner("Đã cập nhật hình nền từ thư viện")
    }
    fun setDoubleTapAction(action: GestureAction) = mutateConfig(mapOf("doubleTapAction" to action.name)) {
        it.copy(doubleTapAction = action.name)
    }

    fun toggleDarkModeQuick() {
        val next = if (_config.value.resolvedDarkMode() == DarkModeOption.DARK) DarkModeOption.LIGHT else DarkModeOption.DARK
        setDarkMode(next)
    }

    // ---- Per-App Customizer & App Lock ----

    fun saveAppCustomization(packageName: String, customLabel: String, hideLabel: Boolean, lockedWithPin: Boolean) {
        if (lockedWithPin && !_config.value.hasVaultPin()) {
            showBanner("Hãy đặt mã PIN trong Cài đặt > Ứng dụng ẩn để bật khóa ứng dụng")
            return
        }
        viewModelScope.launch {
            localPrefs.updateAppCustomization(packageName) { prev ->
                prev.copy(
                    customLabel = customLabel.trim().take(28),
                    hideLabel = hideLabel,
                    lockedWithPin = lockedWithPin
                )
            }
        }
        showBanner("Đã lưu tùy chỉnh ứng dụng")
    }

    fun requestLaunchApp(app: InstalledAppInfo) {
        val locked = appCustomizations.value[app.packageName]?.lockedWithPin == true
        if (locked && _config.value.hasVaultPin()) {
            _pendingUnlockApp.value = app
        } else {
            launchAppDirect(app)
        }
    }

    fun unlockAndLaunchPendingApp(pin: String): Boolean {
        val target = _pendingUnlockApp.value ?: return false
        if (!verifyVaultPin(pin)) return false
        _pendingUnlockApp.value = null
        launchAppDirect(target)
        return true
    }

    fun dismissPendingUnlock() {
        _pendingUnlockApp.value = null
    }

    private fun launchAppDirect(app: InstalledAppInfo) {
        val ok = appsRepository.launchApp(app.packageName, app.activityName)
        if (ok) {
            val nowMs = System.currentTimeMillis()
            viewModelScope.launch {
                localPrefs.updateAppCustomization(app.packageName) { prev ->
                    prev.copy(launchCount = prev.launchCount + 1, lastLaunchedAtMs = nowMs)
                }
            }
            val nextRecent = (listOf(app.packageName) + _config.value.recentPackages).distinct().take(12)
            mutateConfig(mapOf("recentPackages" to nextRecent)) { it.copy(recentPackages = nextRecent) }
        } else {
            showBanner("Không thể mở ${app.label}")
        }
    }

    // ---- Liquid Glass 2.0, Badges, Media, Edge Handle, Multi-Gesture & Page Manager ----

    fun setGlassOpacity(alpha: Float) { viewModelScope.launch { localPrefs.setGlassOpacity(alpha) } }
    fun setShowNotificationBadges(enabled: Boolean) { viewModelScope.launch { localPrefs.setShowNotificationBadges(enabled) } }
    fun setShowLiveMediaCapsule(enabled: Boolean) { viewModelScope.launch { localPrefs.setShowLiveMediaCapsule(enabled) } }
    fun setShowQuickEdgeHandle(enabled: Boolean) { viewModelScope.launch { localPrefs.setShowQuickEdgeHandle(enabled) } }
    fun setTwoFingerUpAction(action: GestureAction) { viewModelScope.launch { localPrefs.setTwoFingerUpAction(action) } }

    fun addExtraHomePage() {
        val next = (extraHomePages.value + 1).coerceAtMost(3)
        viewModelScope.launch { localPrefs.setExtraHomePages(next) }
        showBanner("Đã thêm trang màn hình chính mới")
    }

    fun removeExtraHomePage() {
        val next = (extraHomePages.value - 1).coerceAtLeast(0)
        viewModelScope.launch { localPrefs.setExtraHomePages(next) }
    }

    fun isNotificationAccessEnabled(): Boolean = LiveSystemBridge.isNotificationAccessEnabled(appContext)
    fun openNotificationAccessSettings() = LiveSystemBridge.openNotificationAccessSettings(appContext)
    fun toggleMediaPlayPause() = LiveSystemBridge.toggleMediaPlayPause()
    fun skipMediaNext() = LiveSystemBridge.skipMediaNext()
    fun skipMediaPrevious() = LiveSystemBridge.skipMediaPrevious()

    // ---- Home Grid, Dock & Folder Operations ----

    fun reorderHomePackages(newOrder: List<String>) {
        val clean = newOrder.distinct().take(40)
        mutateConfig(mapOf("pinnedHomePackages" to clean)) { it.copy(pinnedHomePackages = clean) }
    }

    fun pinToHome(packageName: String) {
        val current = _config.value.pinnedHomePackages
        if (packageName in current) return
        val next = (current + packageName).distinct().take(40)
        mutateConfig(mapOf("pinnedHomePackages" to next)) { it.copy(pinnedHomePackages = next) }
        showBanner("Đã ghim ra Màn hình chính")
    }

    fun unpinFromHome(packageName: String) {
        val next = _config.value.pinnedHomePackages.filterNot { it == packageName }
        mutateConfig(mapOf("pinnedHomePackages" to next)) { it.copy(pinnedHomePackages = next) }
    }

    fun toggleDockApp(packageName: String) {
        val current = _config.value.dockPackages
        val next = if (packageName in current) {
            current.filterNot { it == packageName }
        } else {
            if (current.size >= 5) {
                showBanner("Thanh Dock tối đa 5 ứng dụng")
                return
            }
            current + packageName
        }
        mutateConfig(mapOf("dockPackages" to next)) { it.copy(dockPackages = next) }
    }

    fun mergeAppsIntoFolder(sourcePkg: String, targetPkg: String) {
        if (sourcePkg == targetPkg) return
        val sourceApp = installedApps.value.firstOrNull { it.packageName == sourcePkg }
        val targetApp = installedApps.value.firstOrNull { it.packageName == targetPkg }
        val folderName = targetApp?.category?.displayName ?: "Thư mục"
        val packages = listOf(targetPkg, sourcePkg).distinct()

        val remainingPinned = _config.value.pinnedHomePackages.filterNot { it == sourcePkg || it == targetPkg }
        mutateConfig(mapOf("pinnedHomePackages" to remainingPinned)) { it.copy(pinnedHomePackages = remainingPinned) }

        val tempId = "local_${System.currentTimeMillis()}"
        _folders.value = _folders.value + AppFolder(
            id = tempId,
            name = folderName,
            accentTag = NoteAccentTag.SORA.name,
            packages = packages
        )
        viewModelScope.launch {
            if (_isSignedIn.value) firestoreRepository?.createFolder(folderName, NoteAccentTag.SORA, packages)
        }
        showBanner("Đã gộp ${sourceApp?.label ?: "ứng dụng"} vào thư mục $folderName")
    }

    fun addAppToFolder(folder: AppFolder, packageName: String) {
        val updatedPkgs = (folder.packages + packageName).distinct().take(24)
        val remainingPinned = _config.value.pinnedHomePackages.filterNot { it == packageName }
        mutateConfig(mapOf("pinnedHomePackages" to remainingPinned)) { it.copy(pinnedHomePackages = remainingPinned) }
        _folders.value = _folders.value.map { if (it.id == folder.id) it.copy(packages = updatedPkgs) else it }
        viewModelScope.launch {
            if (_isSignedIn.value && !folder.id.startsWith("local_")) {
                firestoreRepository?.updateFolder(folder.id, folder.name, folder.resolvedAccent(), updatedPkgs)
            }
        }
    }

    fun removeAppFromFolder(folder: AppFolder, packageName: String) {
        val updatedPkgs = folder.packages.filterNot { it == packageName }
        if (updatedPkgs.isEmpty()) deleteFolder(folder)
        else {
            _folders.value = _folders.value.map { if (it.id == folder.id) it.copy(packages = updatedPkgs) else it }
            viewModelScope.launch {
                if (_isSignedIn.value && !folder.id.startsWith("local_")) {
                    firestoreRepository?.updateFolder(folder.id, folder.name, folder.resolvedAccent(), updatedPkgs)
                }
            }
        }
        pinToHome(packageName)
    }

    fun renameFolder(folder: AppFolder, newName: String) {
        val clean = newName.trim().take(28)
        if (clean.isEmpty()) return
        _folders.value = _folders.value.map { if (it.id == folder.id) it.copy(name = clean) else it }
        viewModelScope.launch {
            if (_isSignedIn.value && !folder.id.startsWith("local_")) {
                firestoreRepository?.updateFolder(folder.id, clean, folder.resolvedAccent(), folder.packages)
            }
        }
    }

    fun deleteFolder(folder: AppFolder) {
        _folders.value = _folders.value.filterNot { it.id == folder.id }
        viewModelScope.launch {
            if (_isSignedIn.value && !folder.id.startsWith("local_")) {
                firestoreRepository?.deleteFolder(folder.id)
            }
        }
    }

    // ---- Hidden Apps & Vault PIN ----

    fun toggleHiddenApp(packageName: String) {
        val current = _config.value.hiddenPackages
        val isHiding = packageName !in current
        val nextHidden = if (isHiding) (current + packageName).distinct() else current.filterNot { it == packageName }
        val nextPinned = if (isHiding) _config.value.pinnedHomePackages.filterNot { it == packageName } else _config.value.pinnedHomePackages
        val nextDock = if (isHiding) _config.value.dockPackages.filterNot { it == packageName } else _config.value.dockPackages

        mutateConfig(
            mapOf("hiddenPackages" to nextHidden, "pinnedHomePackages" to nextPinned, "dockPackages" to nextDock)
        ) {
            it.copy(hiddenPackages = nextHidden, pinnedHomePackages = nextPinned, dockPackages = nextDock)
        }
        showBanner(if (isHiding) "Đã ẩn ứng dụng" else "Đã hiện lại ứng dụng")
    }

    fun setVaultPin(pin: String) {
        if (pin.length < 4) return
        val salt = VaultSecurity.generateSalt()
        val hash = VaultSecurity.hashPin(pin, salt)
        mutateConfig(mapOf("vaultPinHash" to hash, "vaultSalt" to salt)) {
            it.copy(vaultPinHash = hash, vaultSalt = salt)
        }
        showBanner("Đã thiết lập mã PIN bảo mật")
    }

    fun verifyVaultPin(pin: String): Boolean {
        val cfg = _config.value
        if (!cfg.hasVaultPin()) return true
        return VaultSecurity.verifyPin(pin, cfg.vaultSalt, cfg.vaultPinHash)
    }

    // ---- Quick Notes ----

    fun addQuickNote(content: String, accentTag: NoteAccentTag = NoteAccentTag.SORA) {
        val clean = content.trim().take(160)
        if (clean.isEmpty()) return
        val temp = QuickNote(id = "local_${System.currentTimeMillis()}", content = clean, completed = false, accentTag = accentTag.name)
        _quickNotes.value = listOf(temp) + _quickNotes.value
        viewModelScope.launch { if (_isSignedIn.value) firestoreRepository?.addQuickNote(clean, accentTag) }
    }

    fun toggleQuickNote(note: QuickNote) {
        val nextDone = !note.completed
        _quickNotes.value = _quickNotes.value.map { if (it.id == note.id) it.copy(completed = nextDone) else it }
        viewModelScope.launch {
            if (_isSignedIn.value && !note.id.startsWith("local_")) firestoreRepository?.toggleQuickNote(note.id, nextDone)
        }
    }

    fun deleteQuickNote(note: QuickNote) {
        _quickNotes.value = _quickNotes.value.filterNot { it.id == note.id }
        viewModelScope.launch {
            if (_isSignedIn.value && !note.id.startsWith("local_")) firestoreRepository?.deleteQuickNote(note.id)
        }
    }

    // ---- Device Prefs ----

    fun setHomeLayoutMode(mode: HomeLayoutMode) { viewModelScope.launch { localPrefs.setHomeLayoutMode(mode) } }
    fun setSelectedIconPack(packageName: String) {
        viewModelScope.launch {
            localPrefs.setSelectedIconPack(packageName)
            iconPackManager.clearCache()
            val apps = _rawInstalledApps.value
            if (apps.isNotEmpty()) triggerIconPrewarm(apps)
        }
        showBanner(if (packageName.isBlank()) "Đã quay về biểu tượng gốc" else "Đã áp dụng gói Icon Pack")
    }
    fun setMonochromeIcons(enabled: Boolean) { viewModelScope.launch { localPrefs.setMonochromeIcons(enabled) } }
    fun refreshIconPacks() { viewModelScope.launch { _iconPacks.value = iconPackManager.discoverIconPacks() } }
    fun addHostedWidget(widgetId: Int) {
        viewModelScope.launch { localPrefs.addHostedWidget(widgetId, WidgetSizeTier.MEDIUM) }
        showBanner("Đã thêm Widget vào Kệ thông minh")
    }
    fun cycleHostedWidgetSize(spec: HostedWidgetSpec) {
        viewModelScope.launch { localPrefs.updateHostedWidgetTier(spec.widgetId, spec.sizeTier.next()) }
    }
    fun removeHostedWidget(widgetId: Int) {
        widgetController.deleteWidgetId(widgetId)
        viewModelScope.launch { localPrefs.removeHostedWidgetId(widgetId) }
    }

    // ---- Game Space Pro 2.0 ----

    fun togglePinnedGame(packageName: String) {
        val current = _config.value.gamePackages
        val next = if (packageName in current) current.filterNot { it == packageName } else (current + packageName).distinct()
        mutateConfig(mapOf("gamePackages" to next)) { it.copy(gamePackages = next) }
    }

    fun setGlobalGameProfile(profile: GameProfile) = mutateConfig(mapOf("gameProfile" to profile.name)) {
        it.copy(gameProfile = profile.name)
    }
    fun setGameSpecificProfile(packageName: String, profile: GameProfile) {
        viewModelScope.launch { localPrefs.setGameSpecificProfile(packageName, profile) }
    }
    fun setAutoDndOnGame(enabled: Boolean) { viewModelScope.launch { localPrefs.setAutoDndOnGame(enabled) } }

    fun measureNetworkPing() {
        viewModelScope.launch {
            telemetryProvider.measureNetworkPingMs()
            _telemetry.value = telemetryProvider.readNow()
        }
    }

    fun launchGame(app: InstalledAppInfo) {
        val profile = perGameProfiles.value[app.packageName] ?: _config.value.resolvedGameProfile()
        if (autoDndOnGame.value && profile == GameProfile.PRO_GAMER) {
            tryEnableDndQuietly()
        }
        requestLaunchApp(app)
    }

    private fun tryEnableDndQuietly() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                if (nm != null && nm.isNotificationPolicyAccessGranted) {
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                }
            }
        }
    }

    fun openDndAccessSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(intent)
            }
        }
    }

    // ---- Search, Drawer & System Actions ----

    fun updateSpotlightQuery(query: String) { _spotlightQuery.value = query }
    fun updateDrawerSearchQuery(query: String) { _drawerSearchQuery.value = query }
    fun selectDrawerCategory(category: AppCategory) { _selectedDrawerCategory.value = category }
    fun openAppInfo(packageName: String) = appsRepository.openAppInfo(packageName)
    fun requestUninstall(packageName: String) = appsRepository.requestUninstall(packageName)
    fun openDefaultLauncherSettings() = appsRepository.openDefaultLauncherSettings()
    fun openSystemWallpaperPicker() = appsRepository.openSystemWallpaperPicker()
    fun openWebSearch(query: String) = appsRepository.openWebSearch(query)
    fun showBanner(message: String) { _statusBanner.value = message }
    fun clearBanner() { _statusBanner.value = null }
}
