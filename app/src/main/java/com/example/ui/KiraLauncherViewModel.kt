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
import com.example.data.AppShortcutManager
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
import com.example.data.SystemQuickControlManager
import com.example.data.VaultSecurity
import com.example.data.WallpaperIntelligence
import com.example.data.WidgetSizeTier
import com.example.model.ActiveMediaState
import com.example.model.ActiveNotificationItem
import com.example.model.AiHomeOrganizationPlan
import com.example.model.AppCategory
import com.example.model.AppCustomization
import com.example.model.AppFolder
import com.example.model.AppShortcutItem
import com.example.model.BuiltInPreset
import com.example.model.BuiltInPresets
import com.example.model.BuiltInWidgetType
import com.example.model.CloudLayoutBackup
import com.example.model.CountdownEvent
import com.example.model.DarkModeOption
import com.example.model.DeviceTelemetry
import com.example.model.FreeCellGridEngine
import com.example.model.GameProfile
import com.example.model.GameSessionRecord
import com.example.model.GamingAiAdvice
import com.example.model.GestureAction
import com.example.model.HomeGridSlot
import com.example.model.HomeSlotKind
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.KiraAiUiState
import com.example.model.KiraVisualSkin
import com.example.model.LauncherConfig
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.model.SmartShelfBriefing
import com.example.model.SpotlightResult
import com.example.model.TelemetrySample
import com.example.model.ThemeStyle
import com.example.model.UiState
import com.example.model.WallpaperContrastState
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
    val shortcutManager = AppShortcutManager(appContext)
    val localPrefs = LocalLauncherPrefs(appContext)
    val quickControl = SystemQuickControlManager(appContext)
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

    private val _cloudLayoutBackups = MutableStateFlow<List<CloudLayoutBackup>>(emptyList())
    val cloudLayoutBackups: StateFlow<List<CloudLayoutBackup>> = _cloudLayoutBackups.asStateFlow()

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

    private val _shelfBriefingState = MutableStateFlow<UiState<SmartShelfBriefing>?>(null)
    val shelfBriefingState: StateFlow<UiState<SmartShelfBriefing>?> = _shelfBriefingState.asStateFlow()

    private val _aiOrganizerState = MutableStateFlow<UiState<AiHomeOrganizationPlan>?>(null)
    val aiOrganizerState: StateFlow<UiState<AiHomeOrganizationPlan>?> = _aiOrganizerState.asStateFlow()

    private val _drawerSearchQuery = MutableStateFlow("")
    val drawerSearchQuery: StateFlow<String> = _drawerSearchQuery.asStateFlow()

    private val _selectedDrawerCategory = MutableStateFlow(AppCategory.ALL)
    val selectedDrawerCategory: StateFlow<AppCategory> = _selectedDrawerCategory.asStateFlow()

    private val _pendingUnlockApp = MutableStateFlow<InstalledAppInfo?>(null)
    val pendingUnlockApp: StateFlow<InstalledAppInfo?> = _pendingUnlockApp.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Live system notifications, active MediaSession & hardware Quick Toggles
    val badgeCounts: StateFlow<Map<String, Int>> = LiveSystemBridge.badgeCounts
    val notificationPreviews: StateFlow<Map<String, String>> = LiveSystemBridge.latestPreviews
    val notificationsByPackage: StateFlow<Map<String, List<ActiveNotificationItem>>> =
        LiveSystemBridge.notificationsByPackage
    val activeMedia: StateFlow<ActiveMediaState?> = LiveSystemBridge.activeMedia
    val isFlashlightOn: StateFlow<Boolean> = quickControl.isFlashlightOn
    val isWifiConnected: StateFlow<Boolean> = quickControl.isWifiConnected
    val networkLabel: StateFlow<String> = quickControl.networkLabel

    // Local device preferences (v4 + v5 + v6 + v6.5)
    val gameSessions: StateFlow<List<GameSessionRecord>> = localPrefs.gameSessions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val countdownEvents: StateFlow<List<CountdownEvent>> = localPrefs.countdownEvents
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val worldClockPresetIndex: StateFlow<Int> = localPrefs.worldClockPresetIndex
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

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
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val twoFingerUpAction: StateFlow<GestureAction> = localPrefs.twoFingerUpAction
        .stateIn(viewModelScope, SharingStarted.Eagerly, GestureAction.OPEN_GAMESPACE)

    val extraHomePages: StateFlow<Int> = localPrefs.extraHomePages
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    // Kira 6.0 Phase 1 Flows: 4 Visual Skins, Wallpaper Auto-Contrast & Free-Cell Grid
    val visualSkin: StateFlow<KiraVisualSkin> = localPrefs.visualSkin
        .stateIn(viewModelScope, SharingStarted.Eagerly, KiraVisualSkin.LIQUID_GLASS)

    val showHomeSearchPill: StateFlow<Boolean> = localPrefs.showHomeSearchPill
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val wallpaperContrast: StateFlow<WallpaperContrastState> = WallpaperIntelligence
        .observeWallpaperContrast(appContext)
        .stateIn(viewModelScope, SharingStarted.Eagerly, WallpaperContrastState())

    private val _homeGridSlots = MutableStateFlow<List<HomeGridSlot>>(emptyList())
    val homeGridSlots: StateFlow<List<HomeGridSlot>> = _homeGridSlots.asStateFlow()
    private var slotsLoadedFromDisk = false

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

    private data class PendingGameSession(
        val packageName: String,
        val label: String,
        val startedAtMs: Long,
        val startTempC: Float,
        val startBattery: Int
    )

    private var firestoreSyncJobs: List<Job> = emptyList()
    private var prewarmJob: Job? = null
    private var spotlightAiJob: Job? = null
    private var gamingAiJob: Job? = null
    private var shelfBriefingJob: Job? = null
    private var aiOrganizerJob: Job? = null
    private var telemetrySamplingJob: Job? = null
    private var activeGameSession: PendingGameSession? = null
    private var lastMonochromeTintArgb: Int = 0xFFFFFFFF.toInt()
    private var lastMonochromeBgArgb: Int = 0xFF1F2430.toInt()

    init {
        viewModelScope.launch {
            localPrefs.readCachedConfig()?.let { cached -> _config.value = cached }
        }

        viewModelScope.launch {
            localPrefs.homeGridSlots.collect { saved ->
                slotsLoadedFromDisk = true
                if (saved.isNotEmpty() || _homeGridSlots.value.isEmpty()) {
                    _homeGridSlots.value = saved
                }
                val apps = _rawInstalledApps.value
                if (apps.isNotEmpty() && _homeGridSlots.value.isEmpty()) {
                    seedDefaultFreeCellGrid(apps)
                }
            }
        }

        viewModelScope.launch {
            appsRepository.observeInstalledApps().collect { apps ->
                _rawInstalledApps.value = apps
                ensureHomeAndDockSeeded(apps)
                if (slotsLoadedFromDisk && _homeGridSlots.value.isEmpty()) {
                    seedDefaultFreeCellGrid(apps)
                }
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
            wallpaperId = "wp_amber_silk",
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

    // ---- Firebase AI Logic (Kira Intelligence 2.0: Spotlight, Smart Shelf Briefing & Gaming Advisor) ----

    fun askSpotlightAi(promptRaw: String) {
        val prompt = promptRaw.trim()
        if (prompt.isEmpty()) return
        spotlightAiJob?.cancel()
        spotlightAiJob = viewModelScope.launch {
            _spotlightAiState.value = KiraAiUiState.Loading
            try {
                val (finalText, action) = aiEngine.askSpotlightStream(
                    query = prompt,
                    installedApps = visibleApps.value,
                    activeSkin = visualSkin.value
                ) { partial ->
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

    fun generateSmartShelfBriefing() {
        shelfBriefingJob?.cancel()
        shelfBriefingJob = viewModelScope.launch {
            _shelfBriefingState.value = UiState.Loading
            try {
                val snap = telemetryProvider.readNow()
                _telemetry.value = snap
                val unreadTotal = badgeCounts.value.values.sum()
                val pendingNotes = _quickNotes.value.count { !it.completed }
                val briefing = aiEngine.generateSmartShelfBriefing(
                    telemetry = snap,
                    unreadNotifications = unreadTotal,
                    pendingNotesCount = pendingNotes,
                    activeSkin = visualSkin.value
                )
                _shelfBriefingState.value = UiState.Success(briefing)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Smart Shelf AI briefing timed out", e)
                _shelfBriefingState.value = UiState.Error("Kira AI phản hồi quá thời gian chờ. Vui lòng thử lại.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Smart Shelf AI briefing failed", e)
                _shelfBriefingState.value = UiState.Error(
                    e.localizedMessage ?: "Không thể tạo tóm tắt ngữ cảnh lúc này."
                )
            }
        }
    }

    fun analyzeGamingWithAi() {
        gamingAiJob?.cancel()
        gamingAiJob = viewModelScope.launch {
            _gamingAiState.value = UiState.Loading
            try {
                val snap = telemetryProvider.readNow()
                _telemetry.value = snap
                val advice = aiEngine.analyzeGamingTelemetry(
                    telemetry = snap,
                    gameNames = gameApps.value.map { it.label },
                    recentSessions = gameSessions.value
                )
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

        val backupsJob = viewModelScope.launch {
            repo.observeLayoutBackups().catch { }.collect { _cloudLayoutBackups.value = it }
        }

        firestoreSyncJobs = listOf(cfgJob, folderJob, notesJob, backupsJob)
    }

    // ---- Kira 6.5 Ultimate: Cloud Layout Backup & Restore (Firestore) ----

    fun saveCloudLayoutBackup(name: String) {
        val cleanName = name.trim().take(48)
        if (cleanName.isEmpty()) {
            showBanner("Hãy nhập tên cho bản sao lưu bố cục")
            return
        }
        val repo = firestoreRepository
        if (!_isSignedIn.value || repo == null) {
            showBanner("Vui lòng đăng nhập Google để sao lưu lên Đám mây")
            return
        }
        val currentSlots = _homeGridSlots.value
        val slotsJson = FreeCellGridEngine.serializeSlots(currentSlots)
        viewModelScope.launch {
            val result = repo.saveLayoutBackup(
                name = cleanName,
                visualSkin = visualSkin.value,
                config = _config.value,
                glassOpacity = glassOpacity.value,
                slotsJson = slotsJson,
                slotCount = currentSlots.size
            )
            if (result.isSuccess) {
                showBanner("Đã sao lưu \"$cleanName\" lên Đám mây")
            } else {
                showBanner("Không thể lưu bản sao lưu: ${result.exceptionOrNull()?.localizedMessage ?: "Lỗi đồng bộ"}")
            }
        }
    }

    fun restoreCloudLayoutBackup(backup: CloudLayoutBackup) {
        val restoredSkin = backup.resolvedSkin()
        val restoredSlots = FreeCellGridEngine.deserializeSlots(backup.slotsJson)
        val maxPage = restoredSlots.maxOfOrNull { it.page } ?: 1
        viewModelScope.launch {
            localPrefs.setVisualSkin(restoredSkin)
            localPrefs.setHomeLayoutMode(
                if (restoredSkin == KiraVisualSkin.NIAGARA_FLOW) HomeLayoutMode.KIRA_FLOW
                else HomeLayoutMode.CLASSIC_GRID
            )
            localPrefs.setGlassOpacity(backup.glassOpacity.toFloat())
            localPrefs.setExtraHomePages((maxPage - 1).coerceIn(0, 3))
            if (restoredSlots.isNotEmpty()) {
                _homeGridSlots.value = restoredSlots
                localPrefs.saveHomeGridSlots(restoredSlots)
            }
        }
        val validDock = backup.dockPackages.filter { pkg ->
            installedApps.value.isEmpty() || installedApps.value.any { it.packageName == pkg }
        }.take(5)
        mutateConfig(
            cloudUpdates = mapOf(
                "gridColumns" to backup.gridColumns.coerceIn(4, 5),
                "iconShape" to backup.iconShape,
                "iconScale" to backup.iconScale.coerceIn(0.85, 1.2),
                "showLabels" to backup.showLabels,
                "wallpaperId" to backup.wallpaperId.ifBlank { "system" },
                "dockPackages" to validDock
            )
        ) {
            it.copy(
                gridColumns = backup.gridColumns.coerceIn(4, 5),
                iconShape = backup.iconShape,
                iconScale = backup.iconScale.coerceIn(0.85, 1.2),
                showLabels = backup.showLabels,
                wallpaperId = backup.wallpaperId.ifBlank { "system" },
                dockPackages = validDock.ifEmpty { it.dockPackages }
            )
        }
        showBanner("Đã khôi phục bố cục \"${backup.name}\" (${restoredSkin.displayName})")
    }

    fun deleteCloudLayoutBackup(backupId: String) {
        val repo = firestoreRepository ?: return
        viewModelScope.launch {
            val res = repo.deleteLayoutBackup(backupId)
            if (res.isSuccess) showBanner("Đã xóa bản sao lưu đám mây")
        }
    }

    // ---- Kira 6.5 Ultimate: Kira AI Home Auto-Organizer ----

    fun generateAiHomeOrganization() {
        val apps = visibleApps.value
        if (apps.size < 4) {
            _aiOrganizerState.value = UiState.Error("Cần ít nhất 4 ứng dụng trên máy để Kira AI gom nhóm.")
            return
        }
        aiOrganizerJob?.cancel()
        aiOrganizerJob = viewModelScope.launch {
            _aiOrganizerState.value = UiState.Loading
            try {
                val plan = aiEngine.organizeHomeLayout(apps, appCustomizations.value)
                _aiOrganizerState.value = UiState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI Home Organizer timed out", e)
                _aiOrganizerState.value = UiState.Error("Kira AI phản hồi quá thời gian chờ. Vui lòng thử lại.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI Home Organizer failed", e)
                _aiOrganizerState.value = UiState.Error(
                    e.localizedMessage ?: "Không thể tạo bố cục AI lúc này."
                )
            }
        }
    }

    fun clearAiOrganizer() {
        aiOrganizerJob?.cancel()
        _aiOrganizerState.value = null
    }

    fun applyAiHomeOrganization(plan: AiHomeOrganizationPlan) {
        val cols = _config.value.gridColumns.coerceIn(4, 5)
        if (plan.dockPackages.isNotEmpty()) {
            val cleanDock = plan.dockPackages.distinct().take(5)
            mutateConfig(mapOf("dockPackages" to cleanDock)) { it.copy(dockPackages = cleanDock) }
        }

        val accents = listOf(NoteAccentTag.SORA, NoteAccentTag.SAKURA, NoteAccentTag.MATCHA, NoteAccentTag.GOLD)
        val createdFolders = mutableListOf<AppFolder>()
        val existingWidgets = _homeGridSlots.value.filter { it.kind == HomeSlotKind.WIDGET }
        val nextSlots = mutableListOf<HomeGridSlot>()

        if (existingWidgets.isNotEmpty()) {
            nextSlots.addAll(existingWidgets)
        } else {
            nextSlots.add(
                HomeGridSlot(
                    id = "widget_clock_hero",
                    page = 1,
                    col = 0,
                    row = 0,
                    colSpan = cols,
                    rowSpan = 2,
                    kind = HomeSlotKind.WIDGET,
                    refId = BuiltInWidgetType.CLOCK_HERO.name
                )
            )
        }

        plan.folders.forEachIndexed { index, proposed ->
            val accent = accents[index % accents.size]
            val localId = "ai_folder_${System.currentTimeMillis()}_$index"
            val folder = AppFolder(
                id = localId,
                name = proposed.name.take(28),
                accentTag = accent.name,
                packages = proposed.packages.distinct().take(24)
            )
            createdFolders.add(folder)

            val preferredRow = 4 + (index / cols)
            val preferredCol = index % cols
            val placement = if (
                preferredRow < FreeCellGridEngine.DEFAULT_ROWS &&
                FreeCellGridEngine.isAreaFree(nextSlots, 1, preferredCol, preferredRow, 1, 1, cols)
            ) {
                1 to (preferredCol to preferredRow)
            } else {
                val p1 = FreeCellGridEngine.findFirstFreeCell(nextSlots, 1, 1, 1, cols)
                if (p1 != null) 1 to p1
                else {
                    val p2 = FreeCellGridEngine.findFirstFreeCell(nextSlots, 2, 1, 1, cols)
                    if (p2 != null) 2 to p2 else null
                }
            }
            if (placement != null) {
                val (targetPage, coord) = placement
                if (targetPage >= 2 && extraHomePages.value < targetPage - 1) {
                    viewModelScope.launch { localPrefs.setExtraHomePages((targetPage - 1).coerceAtMost(3)) }
                }
                nextSlots.add(
                    HomeGridSlot(
                        id = "folder_$localId",
                        page = targetPage,
                        col = coord.first,
                        row = coord.second,
                        colSpan = 1,
                        rowSpan = 1,
                        kind = HomeSlotKind.FOLDER,
                        refId = localId
                    )
                )
            }
        }

        if (createdFolders.isNotEmpty()) {
            _folders.value = createdFolders + _folders.value
            viewModelScope.launch {
                if (_isSignedIn.value) {
                    createdFolders.forEach { f ->
                        firestoreRepository?.createFolder(f.name, f.resolvedAccent(), f.packages)
                    }
                }
            }
        }
        persistGridSlots(nextSlots)
        _aiOrganizerState.value = null
        showBanner("Kira AI đã sắp xếp ${createdFolders.size} thư mục gọn gàng lên Home")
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

    // ---- Per-App Customizer, Icon Swipe-Up Gestures & App Lock ----

    fun saveAppCustomization(
        packageName: String,
        customLabel: String,
        hideLabel: Boolean,
        lockedWithPin: Boolean,
        swipeUpTarget: String = ""
    ) {
        if (lockedWithPin && !_config.value.hasVaultPin()) {
            showBanner("Hãy đặt mã PIN trong Cài đặt > Ứng dụng ẩn để bật khóa ứng dụng")
            return
        }
        viewModelScope.launch {
            localPrefs.updateAppCustomization(packageName) { prev ->
                prev.copy(
                    customLabel = customLabel.trim().take(28),
                    hideLabel = hideLabel,
                    lockedWithPin = lockedWithPin,
                    swipeUpTarget = swipeUpTarget.trim()
                )
            }
        }
        showBanner("Đã lưu tùy chỉnh ứng dụng")
    }

    fun launchPackageByName(packageName: String) {
        val found = installedApps.value.firstOrNull { it.packageName == packageName }
        if (found != null) {
            requestLaunchApp(found)
        } else {
            val ok = appsRepository.launchApp(packageName)
            if (!ok) showBanner("Không tìm thấy ứng dụng để khởi chạy")
        }
    }

    fun requestLaunchApp(
        app: InstalledAppInfo,
        sourceView: android.view.View? = null,
        sourceRect: android.graphics.Rect? = null
    ) {
        val locked = appCustomizations.value[app.packageName]?.lockedWithPin == true
        if (locked && _config.value.hasVaultPin()) {
            _pendingUnlockApp.value = app
        } else {
            launchAppDirect(app, sourceView, sourceRect)
        }
    }

    fun unlockAndLaunchPendingApp(pin: String): Boolean {
        val target = _pendingUnlockApp.value ?: return false
        if (!verifyVaultPin(pin)) return false
        _pendingUnlockApp.value = null
        launchAppDirect(target, null, null)
        return true
    }

    fun dismissPendingUnlock() {
        _pendingUnlockApp.value = null
    }

    private fun launchAppDirect(
        app: InstalledAppInfo,
        sourceView: android.view.View?,
        sourceRect: android.graphics.Rect?
    ) {
        val ok = appsRepository.launchApp(app.packageName, app.activityName, sourceView, sourceRect)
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

    // ---- Kira 6.0 Visual Skins & Free-Cell Grid Management ----

    fun setVisualSkin(skin: KiraVisualSkin) {
        val pairedWallpaper = com.example.ui.theme.atelierSpecFor(skin).defaultWallpaperId
        viewModelScope.launch {
            localPrefs.setVisualSkin(skin)
            val targetMode = if (skin == KiraVisualSkin.NIAGARA_FLOW) {
                HomeLayoutMode.KIRA_FLOW
            } else {
                HomeLayoutMode.CLASSIC_GRID
            }
            localPrefs.setHomeLayoutMode(targetMode)
        }
        val currentWp = _config.value.wallpaperId
        if (currentWp != "custom") {
            setWallpaperId(pairedWallpaper)
        }
        when (skin) {
            KiraVisualSkin.MATERIAL_PURE -> setDarkMode(DarkModeOption.LIGHT)
            KiraVisualSkin.CYBER_MONO, KiraVisualSkin.NIAGARA_FLOW -> setDarkMode(DarkModeOption.DARK)
            else -> Unit
        }
        showBanner("Đã chuyển sang ${skin.displayName}")
    }

    fun setShowHomeSearchPill(show: Boolean) {
        viewModelScope.launch { localPrefs.setShowHomeSearchPill(show) }
    }

    private fun seedDefaultFreeCellGrid(apps: List<InstalledAppInfo>) {
        if (apps.isEmpty()) return
        val cols = _config.value.gridColumns.coerceIn(4, 5)
        val dockSet = _config.value.dockPackages.toHashSet()
        val pinned = _config.value.pinnedHomePackages.ifEmpty {
            apps.filterNot { it.packageName in dockSet }.take(cols * 2).map { it.packageName }
        }
        val seeded = mutableListOf<HomeGridSlot>()
        // Page 1 — Row 0..1: Sculptural Clock Hero (Rows 2..3 stay open for wallpaper breathing room)
        seeded.add(
            HomeGridSlot(
                id = "widget_clock_hero",
                page = 1,
                col = 0,
                row = 0,
                colSpan = cols,
                rowSpan = 2,
                kind = HomeSlotKind.WIDGET,
                refId = BuiltInWidgetType.CLOCK_HERO.name
            )
        )
        // Page 1 — Rows 4..5: Balanced thumb-zone apps directly above the floating Dock
        pinned.take(cols * 2).forEachIndexed { idx, pkg ->
            val targetRow = if (idx < cols) 4 else 5
            val targetCol = idx % cols
            seeded.add(
                HomeGridSlot(
                    id = "app_$pkg",
                    page = 1,
                    col = targetCol,
                    row = targetRow,
                    colSpan = 1,
                    rowSpan = 1,
                    kind = HomeSlotKind.APP,
                    refId = pkg
                )
            )
        }
        // Page 2 — Interactive Instruments (Battery Gauge, Quick Toggles, Vinyl Media Player)
        seeded.add(
            HomeGridSlot(
                id = "widget_battery_ring",
                page = 2,
                col = 0,
                row = 0,
                colSpan = 2,
                rowSpan = 2,
                kind = HomeSlotKind.WIDGET,
                refId = BuiltInWidgetType.BATTERY_RING.name
            )
        )
        seeded.add(
            HomeGridSlot(
                id = "widget_quick_toggles",
                page = 2,
                col = 0,
                row = 2,
                colSpan = cols,
                rowSpan = 1,
                kind = HomeSlotKind.WIDGET,
                refId = BuiltInWidgetType.QUICK_TOGGLES.name
            )
        )
        seeded.add(
            HomeGridSlot(
                id = "widget_live_media",
                page = 2,
                col = 0,
                row = 3,
                colSpan = cols,
                rowSpan = 1,
                kind = HomeSlotKind.WIDGET,
                refId = BuiltInWidgetType.LIVE_MEDIA.name
            )
        )
        pinned.drop(cols * 2).take(cols).forEachIndexed { idx, pkg ->
            seeded.add(
                HomeGridSlot(
                    id = "app_p2_$pkg",
                    page = 2,
                    col = idx,
                    row = 5,
                    colSpan = 1,
                    rowSpan = 1,
                    kind = HomeSlotKind.APP,
                    refId = pkg
                )
            )
        }
        persistGridSlots(seeded)
    }

    private fun persistGridSlots(next: List<HomeGridSlot>) {
        _homeGridSlots.value = next
        viewModelScope.launch { localPrefs.saveHomeGridSlots(next) }
    }

    private fun isAreaFree(
        slots: List<HomeGridSlot>,
        page: Int,
        col: Int,
        row: Int,
        colSpan: Int,
        rowSpan: Int,
        gridCols: Int,
        gridRows: Int = 6,
        ignoreSlotId: String? = null
    ): Boolean {
        if (col < 0 || row < 0 || col + colSpan > gridCols || row + rowSpan > gridRows) return false
        return slots.none { other ->
            other.id != ignoreSlotId &&
                other.page == page &&
                col < other.col + other.colSpan &&
                col + colSpan > other.col &&
                row < other.row + other.rowSpan &&
                row + rowSpan > other.row
        }
    }

    fun moveGridSlot(slotId: String, targetCol: Int, targetRow: Int, gridCols: Int, gridRows: Int = 6) {
        val current = _homeGridSlots.value
        val moving = current.firstOrNull { it.id == slotId } ?: return
        val clampedCol = targetCol.coerceIn(0, (gridCols - moving.colSpan).coerceAtLeast(0))
        val clampedRow = targetRow.coerceIn(0, (gridRows - moving.rowSpan).coerceAtLeast(0))
        if (moving.col == clampedCol && moving.row == clampedRow) return

        // If area is completely free, drop directly there (true Free-Cell placement!)
        if (isAreaFree(current, moving.page, clampedCol, clampedRow, moving.colSpan, moving.rowSpan, gridCols, gridRows, ignoreSlotId = moving.id)) {
            val next = current.map {
                if (it.id == moving.id) it.copy(col = clampedCol, row = clampedRow) else it
            }
            persistGridSlots(next)
            return
        }

        // If 1x1 slot dropped on another 1x1 slot, swap positions cleanly
        if (moving.colSpan == 1 && moving.rowSpan == 1) {
            val occupant = current.firstOrNull {
                it.id != moving.id &&
                    it.page == moving.page &&
                    it.colSpan == 1 &&
                    it.rowSpan == 1 &&
                    it.col == clampedCol &&
                    it.row == clampedRow
            }
            if (occupant != null) {
                val next = current.map {
                    when (it.id) {
                        moving.id -> it.copy(col = occupant.col, row = occupant.row)
                        occupant.id -> it.copy(col = moving.col, row = moving.row)
                        else -> it
                    }
                }
                persistGridSlots(next)
            }
        }
    }

    fun addBuiltInWidget(type: BuiltInWidgetType, preferredPage: Int = 1) {
        val cols = _config.value.gridColumns.coerceIn(4, 5)
        val colSpan = type.defaultColSpan.coerceAtMost(cols)
        val rowSpan = type.defaultRowSpan
        val current = _homeGridSlots.value
        val candidatePages = listOf(preferredPage.coerceAtLeast(1), 1, 2, 3).distinct()

        for (page in candidatePages) {
            for (r in 0..(6 - rowSpan)) {
                for (c in 0..(cols - colSpan)) {
                    if (isAreaFree(current, page, c, r, colSpan, rowSpan, cols, 6)) {
                        val slot = HomeGridSlot(
                            id = "widget_${type.name}_${System.currentTimeMillis()}",
                            page = page,
                            col = c,
                            row = r,
                            colSpan = colSpan,
                            rowSpan = rowSpan,
                            kind = HomeSlotKind.WIDGET,
                            refId = type.name
                        )
                        if (page >= 2 && extraHomePages.value < page - 1) {
                            viewModelScope.launch { localPrefs.setExtraHomePages((page - 1).coerceAtMost(3)) }
                        }
                        persistGridSlots(current + slot)
                        showBanner("Đã thêm Widget ${type.displayName} vào Trang $page")
                        return
                    }
                }
            }
        }
        showBanner("Không còn khoảng trống trên trang, hãy thêm trang mới hoặc gỡ bớt mục cũ")
    }

    fun resizeGridSlot(slotId: String, gridCols: Int): Boolean {
        val next = FreeCellGridEngine.resizeWidgetSlot(_homeGridSlots.value, slotId, gridCols)
            ?: run {
                showBanner("Không đủ khoảng trống xung quanh để đổi kích thước Widget này")
                return false
            }
        val resized = next.firstOrNull { it.id == slotId }
        persistGridSlots(next)
        if (resized != null) {
            showBanner("Đã đổi kích thước Widget thành ${resized.colSpan}×${resized.rowSpan}")
        }
        return true
    }

    fun moveGridSlotToPage(slotId: String, targetPage: Int, gridCols: Int): Boolean {
        val clamped = targetPage.coerceIn(FreeCellGridEngine.MIN_PAGE, FreeCellGridEngine.MAX_PAGE)
        val next = FreeCellGridEngine.moveSlotToPage(_homeGridSlots.value, slotId, clamped, gridCols)
            ?: run {
                showBanner("Trang $clamped hiện không đủ khoảng trống để chuyển mục này")
                return false
            }
        if (clamped >= 2 && extraHomePages.value < clamped - 1) {
            viewModelScope.launch { localPrefs.setExtraHomePages((clamped - 1).coerceAtMost(3)) }
        }
        persistGridSlots(next)
        showBanner("Đã chuyển sang Trang $clamped")
        return true
    }

    fun removeGridSlot(slotId: String) {
        val target = _homeGridSlots.value.firstOrNull { it.id == slotId } ?: return
        val next = _homeGridSlots.value.filterNot { it.id == slotId }
        persistGridSlots(next)
        if (target.kind == HomeSlotKind.APP) {
            val nextPinned = _config.value.pinnedHomePackages.filterNot { it == target.refId }
            mutateConfig(mapOf("pinnedHomePackages" to nextPinned)) { it.copy(pinnedHomePackages = nextPinned) }
        }
    }

    fun resetDefaultHomeLayout() {
        val apps = _rawInstalledApps.value
        if (apps.isNotEmpty()) {
            seedDefaultFreeCellGrid(apps)
            showBanner("Đã khôi phục bố cục lưới chuẩn thoáng đẹp")
        }
    }

    // ---- Kira 6.5 Ultimate: Hardware Quick Toggles, Countdown Events & World Clock ----

    fun toggleFlashlight() {
        val res = quickControl.toggleFlashlight()
        res.onSuccess { enabled ->
            showBanner(if (enabled) "Đã bật Đèn pin" else "Đã tắt Đèn pin")
        }.onFailure { err ->
            showBanner(err.localizedMessage ?: "Không thể bật đèn pin trên thiết bị này")
        }
    }

    fun openInternetPanel() {
        quickControl.refreshConnectivity()
        if (!quickControl.openInternetPanel()) {
            showBanner("Không thể mở bảng cài đặt Wi-Fi / Internet")
        }
    }

    fun openBluetoothSettings() {
        if (!quickControl.openBluetoothSettings()) {
            showBanner("Không thể mở cài đặt Bluetooth")
        }
    }

    fun refreshConnectivity() {
        quickControl.refreshConnectivity()
    }

    fun addCountdownEvent(title: String, targetEpochDay: Long) {
        val clean = title.trim().take(40)
        if (clean.isEmpty()) return
        val item = CountdownEvent(
            id = "cd_${System.currentTimeMillis()}",
            title = clean,
            targetEpochDay = targetEpochDay
        )
        val next = (countdownEvents.value + item).sortedBy { it.targetEpochDay }.take(12)
        viewModelScope.launch { localPrefs.saveCountdownEvents(next) }
        showBanner("Đã thêm sự kiện \"$clean\"")
    }

    fun deleteCountdownEvent(id: String) {
        val next = countdownEvents.value.filterNot { it.id == id }
        viewModelScope.launch { localPrefs.saveCountdownEvents(next) }
    }

    fun cycleWorldClockPreset(totalPresets: Int = 6) {
        viewModelScope.launch { localPrefs.cycleWorldClockPreset(totalPresets) }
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
    fun openActiveNotification(key: String) = LiveSystemBridge.openNotification(key)
    fun dismissActiveNotification(key: String) = LiveSystemBridge.dismissNotification(key)
    fun toggleMediaPlayPause() = LiveSystemBridge.toggleMediaPlayPause()
    fun skipMediaNext() = LiveSystemBridge.skipMediaNext()
    fun skipMediaPrevious() = LiveSystemBridge.skipMediaPrevious()
    fun seekMediaTo(positionMs: Long) = LiveSystemBridge.seekMediaTo(positionMs)

    fun hasShortcutPermission(): Boolean = shortcutManager.hasShortcutPermission()
    suspend fun loadAppShortcuts(packageName: String): List<AppShortcutItem> =
        shortcutManager.loadShortcutsForPackage(packageName)
    fun launchAppShortcut(shortcut: AppShortcutItem) {
        val ok = shortcutManager.launchShortcut(shortcut.packageName, shortcut.id)
        if (!ok) showBanner("Không thể mở lối tắt ${shortcut.shortLabel}")
    }

    // ---- Home Grid, Dock & Folder Operations ----

    fun reorderHomePackages(newOrder: List<String>) {
        val clean = newOrder.distinct().take(40)
        mutateConfig(mapOf("pinnedHomePackages" to clean)) { it.copy(pinnedHomePackages = clean) }
    }

    fun pinToHome(packageName: String) {
        val current = _config.value.pinnedHomePackages
        if (packageName !in current) {
            val next = (current + packageName).distinct().take(40)
            mutateConfig(mapOf("pinnedHomePackages" to next)) { it.copy(pinnedHomePackages = next) }
        }
        val slots = _homeGridSlots.value
        if (slots.none { it.kind == HomeSlotKind.APP && it.refId == packageName }) {
            val cols = _config.value.gridColumns.coerceIn(4, 5)
            // Find nearest free thumb-friendly cell (bottom rows first on Page 1, then Page 2)
            var placed: HomeGridSlot? = null
            outer@ for (page in listOf(1, 2)) {
                for (r in 5 downTo 0) {
                    for (c in 0 until cols) {
                        if (isAreaFree(slots, page, c, r, 1, 1, cols, 6)) {
                            placed = HomeGridSlot(
                                id = "app_$packageName",
                                page = page,
                                col = c,
                                row = r,
                                colSpan = 1,
                                rowSpan = 1,
                                kind = HomeSlotKind.APP,
                                refId = packageName
                            )
                            break@outer
                        }
                    }
                }
            }
            if (placed != null) {
                if (placed.page >= 2 && extraHomePages.value < 1) {
                    viewModelScope.launch { localPrefs.setExtraHomePages(1) }
                }
                persistGridSlots(slots + placed)
            }
        }
        showBanner("Đã ghim ra Màn hình chính")
    }

    fun unpinFromHome(packageName: String) {
        val next = _config.value.pinnedHomePackages.filterNot { it == packageName }
        mutateConfig(mapOf("pinnedHomePackages" to next)) { it.copy(pinnedHomePackages = next) }
        val nextSlots = _homeGridSlots.value.filterNot { it.kind == HomeSlotKind.APP && it.refId == packageName }
        if (nextSlots.size != _homeGridSlots.value.size) {
            persistGridSlots(nextSlots)
        }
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

        // Update Free-Cell Grid slots: replace target app slot with folder slot & remove source slot
        val currentSlots = _homeGridSlots.value
        val targetSlot = currentSlots.firstOrNull { it.kind == HomeSlotKind.APP && it.refId == targetPkg }
        val nextSlots = currentSlots
            .filterNot { it.kind == HomeSlotKind.APP && (it.refId == sourcePkg || it.refId == targetPkg) }
            .let { list ->
                if (targetSlot != null) {
                    list + targetSlot.copy(id = "folder_$tempId", kind = HomeSlotKind.FOLDER, refId = tempId)
                } else list
            }
        persistGridSlots(nextSlots)

        viewModelScope.launch {
            if (_isSignedIn.value) firestoreRepository?.createFolder(folderName, NoteAccentTag.SORA, packages)
        }
        showBanner("Đã gộp ${sourceApp?.label ?: "ứng dụng"} vào thư mục $folderName")
    }

    fun addAppToFolder(folder: AppFolder, packageName: String) {
        val updatedPkgs = (folder.packages + packageName).distinct().take(24)
        val remainingPinned = _config.value.pinnedHomePackages.filterNot { it == packageName }
        mutateConfig(mapOf("pinnedHomePackages" to remainingPinned)) { it.copy(pinnedHomePackages = remainingPinned) }
        val nextSlots = _homeGridSlots.value.filterNot { it.kind == HomeSlotKind.APP && it.refId == packageName }
        if (nextSlots.size != _homeGridSlots.value.size) persistGridSlots(nextSlots)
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
        val nextSlots = _homeGridSlots.value.filterNot { it.kind == HomeSlotKind.FOLDER && it.refId == folder.id }
        if (nextSlots.size != _homeGridSlots.value.size) persistGridSlots(nextSlots)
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
        val snap = telemetryProvider.readNow()
        _telemetry.value = snap
        activeGameSession = PendingGameSession(
            packageName = app.packageName,
            label = app.label,
            startedAtMs = System.currentTimeMillis(),
            startTempC = snap.batteryTempC,
            startBattery = snap.batteryPercent
        )
        requestLaunchApp(app)
    }

    /**
     * Called when the launcher activity resumes from another app.
     * If a game was launched via Game Space Pro 3.0, records real Before -> After thermal & battery deltas.
     */
    fun onLauncherResumed() {
        quickControl.refreshConnectivity()
        val session = activeGameSession ?: return
        activeGameSession = null
        val nowMs = System.currentTimeMillis()
        val elapsedMs = nowMs - session.startedAtMs
        if (elapsedMs < 8_000L) return

        val afterSnap = telemetryProvider.readNow()
        _telemetry.value = afterSnap
        appendTelemetrySample(afterSnap)

        val record = GameSessionRecord(
            id = "gs_${nowMs}",
            packageName = session.packageName,
            gameLabel = session.label,
            startedAtMs = session.startedAtMs,
            durationMinutes = (elapsedMs / 60_000L).toInt().coerceAtLeast(1),
            startTempC = session.startTempC,
            endTempC = afterSnap.batteryTempC,
            startBatteryPercent = session.startBattery,
            endBatteryPercent = afterSnap.batteryPercent
        )
        viewModelScope.launch {
            localPrefs.appendGameSession(record)
        }
        val tempDeltaText = if (record.tempDeltaC >= 0f) "+${String.format("%.1f", record.tempDeltaC)}°C"
        else "${String.format("%.1f", record.tempDeltaC)}°C"
        showBanner("Game Space: ${record.gameLabel} (${record.durationMinutes}p • $tempDeltaText)")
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

    override fun onCleared() {
        super.onCleared()
        quickControl.release()
    }
}
