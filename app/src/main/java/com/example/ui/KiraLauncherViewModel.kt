package com.example.ui

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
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
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.model.SpotlightResult
import com.example.model.ThemeStyle
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Clean-slate Kira Launcher 4.0 ViewModel.
 * - Local-First Instant Boot: Home renders on Frame 1 (<50ms) with zero loading spinner.
 * - Silent Cloud Sync: Firestore syncs in background whenever signed in with Google.
 * - 2-Tier Icon Pre-warming: Priority Home/Dock icons decoded immediately; remaining Drawer icons decoded in background batches.
 */
class KiraLauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val appsRepository = InstalledAppsRepository(appContext)
    val iconPackManager = IconPackManager(appContext)
    val widgetController = KiraAppWidgetController(appContext)
    val localPrefs = LocalLauncherPrefs(appContext)
    private val telemetryProvider = DeviceTelemetryProvider(appContext)
    private val firestoreRepository: KiraFirestoreRepository? = runCatching {
        KiraFirestoreRepository(appContext)
    }.getOrNull()

    private val _isSignedIn = MutableStateFlow(Firebase.auth.currentUser != null)
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    private val _userDisplayName = MutableStateFlow(Firebase.auth.currentUser?.displayName ?: "")
    val userDisplayName: StateFlow<String> = _userDisplayName.asStateFlow()

    private val _userEmail = MutableStateFlow(Firebase.auth.currentUser?.email ?: "")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    // Instant non-null config hydrated from Local DataStore first, then silently synced with Firestore
    private val _config = MutableStateFlow(defaultStarterConfig())
    val config: StateFlow<LauncherConfig> = _config.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _folders = MutableStateFlow<List<AppFolder>>(emptyList())
    val folders: StateFlow<List<AppFolder>> = _folders.asStateFlow()

    private val _quickNotes = MutableStateFlow<List<QuickNote>>(emptyList())
    val quickNotes: StateFlow<List<QuickNote>> = _quickNotes.asStateFlow()

    private val _iconPacks = MutableStateFlow<List<InstalledIconPack>>(emptyList())
    val iconPacks: StateFlow<List<InstalledIconPack>> = _iconPacks.asStateFlow()

    private val _telemetry = MutableStateFlow(telemetryProvider.readNow())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _spotlightQuery = MutableStateFlow("")
    val spotlightQuery: StateFlow<String> = _spotlightQuery.asStateFlow()

    private val _drawerSearchQuery = MutableStateFlow("")
    val drawerSearchQuery: StateFlow<String> = _drawerSearchQuery.asStateFlow()

    private val _selectedDrawerCategory = MutableStateFlow(AppCategory.ALL)
    val selectedDrawerCategory: StateFlow<AppCategory> = _selectedDrawerCategory.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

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

    // Derived visible apps (excluding hidden apps)
    val visibleApps: StateFlow<List<InstalledAppInfo>> = combine(_installedApps, _config) { apps, cfg ->
        val hiddenSet = cfg.hiddenPackages.toHashSet()
        if (hiddenSet.isEmpty()) apps else apps.filterNot { it.packageName in hiddenSet }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Derived Spotlight results
    val spotlightResults: StateFlow<List<SpotlightResult>> = combine(_spotlightQuery, visibleApps) { q, apps ->
        SpotlightEngine.search(q, apps)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Derived Games list (auto-detected + user pinned)
    val gameApps: StateFlow<List<InstalledAppInfo>> = combine(visibleApps, _config) { apps, cfg ->
        val pinnedGames = cfg.gamePackages.toHashSet()
        apps.filter { it.isDetectedGame || it.packageName in pinnedGames }
            .sortedBy { it.label.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var firestoreSyncJobs: List<Job> = emptyList()
    private var prewarmJob: Job? = null
    private var lastMonochromeTintArgb: Int = 0xFFFFFFFF.toInt()
    private var lastMonochromeBgArgb: Int = 0xFF1F2430.toInt()

    init {
        // 1. Hydrate local config immediately so Frame 1 reflects user's layout with ZERO spinner
        viewModelScope.launch {
            localPrefs.readCachedConfig()?.let { cached ->
                _config.value = cached
            }
        }

        // 2. Observe installed apps + auto-seed default Home/Dock + 2-tier icon pre-warm
        viewModelScope.launch {
            appsRepository.observeInstalledApps().collect { apps ->
                _installedApps.value = apps
                ensureHomeAndDockSeeded(apps)
                triggerIconPrewarm(apps)
            }
        }

        // 3. Observe live device telemetry (Clock, Battery °C, RAM, Display Hz, Thermal)
        viewModelScope.launch {
            telemetryProvider.observeTelemetry().collect { snap ->
                _telemetry.value = snap
            }
        }

        // 4. Discover installed Play Store Icon Packs in background
        viewModelScope.launch {
            _iconPacks.value = iconPackManager.discoverIconPacks()
        }

        // 5. Re-prewarm icons whenever icon pack or monochrome toggle changes
        viewModelScope.launch {
            combine(selectedIconPack, monochromeIcons) { pack, mono -> pack to mono }.collect {
                val apps = _installedApps.value
                if (apps.isNotEmpty()) {
                    triggerIconPrewarm(apps)
                }
            }
        }

        // 6. Start silent Firestore sync if user is already signed in
        if (Firebase.auth.currentUser != null) {
            onUserAuthenticated()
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
        val defaultPinned = apps
            .filterNot { it.packageName in dockSet }
            .take(12)
            .map { it.packageName }

        val updated = current.copy(
            dockPackages = preferredDock,
            pinnedHomePackages = defaultPinned
        )
        _config.value = updated
        viewModelScope.launch {
            localPrefs.saveCachedConfig(updated)
        }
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
            if (monochromeIcons.value && _installedApps.value.isNotEmpty()) {
                triggerIconPrewarm(_installedApps.value)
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
            repo.ensureDefaultConfig(
                defaultDock = current.dockPackages,
                defaultPinned = current.pinnedHomePackages
            )
            repo.observeLauncherConfig()
                .catch { /* Silent offline tolerance — local cache stays active */ }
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
            repo.observeFolders()
                .catch { /* Offline tolerance */ }
                .collect { list -> _folders.value = list }
        }

        val notesJob = viewModelScope.launch {
            repo.observeQuickNotes()
                .catch { /* Offline tolerance */ }
                .collect { list -> _quickNotes.value = list }
        }

        firestoreSyncJobs = listOf(cfgJob, folderJob, notesJob)
    }

    // ---- Optimistic Config Mutation (Local + Silent Cloud Sync) ----

    private fun mutateConfig(
        cloudUpdates: Map<String, Any>,
        transform: (LauncherConfig) -> LauncherConfig
    ) {
        val next = transform(_config.value)
        _config.value = next
        viewModelScope.launch {
            localPrefs.saveCachedConfig(next)
            if (_isSignedIn.value) {
                firestoreRepository?.updateConfig(cloudUpdates)
            }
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

    fun setThemeStyle(style: ThemeStyle) {
        mutateConfig(mapOf("themeStyle" to style.name)) { it.copy(themeStyle = style.name) }
    }

    fun setDarkMode(mode: DarkModeOption) {
        mutateConfig(mapOf("darkMode" to mode.name)) { it.copy(darkMode = mode.name) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        mutateConfig(mapOf("useDynamicColor" to enabled)) { it.copy(useDynamicColor = enabled) }
    }

    fun setGridColumns(columns: Int) {
        val safe = columns.coerceIn(4, 5)
        mutateConfig(mapOf("gridColumns" to safe)) { it.copy(gridColumns = safe) }
    }

    fun setIconShape(shape: IconShapeStyle) {
        mutateConfig(mapOf("iconShape" to shape.name)) { it.copy(iconShape = shape.name) }
    }

    fun setIconScale(scale: Float) {
        val safe = scale.toDouble().coerceIn(0.85, 1.2)
        mutateConfig(mapOf("iconScale" to safe)) { it.copy(iconScale = safe) }
    }

    fun setShowLabels(show: Boolean) {
        mutateConfig(mapOf("showLabels" to show)) { it.copy(showLabels = show) }
    }

    fun setWallpaperId(id: String) {
        mutateConfig(mapOf("wallpaperId" to id, "customWallpaperUri" to "")) {
            it.copy(wallpaperId = id, customWallpaperUri = "")
        }
    }

    fun setCustomWallpaperUri(uriString: String) {
        mutateConfig(mapOf("wallpaperId" to "custom", "customWallpaperUri" to uriString)) {
            it.copy(wallpaperId = "custom", customWallpaperUri = uriString)
        }
        showBanner("Đã cập nhật hình nền từ thư viện")
    }

    fun setDoubleTapAction(action: GestureAction) {
        mutateConfig(mapOf("doubleTapAction" to action.name)) { it.copy(doubleTapAction = action.name) }
    }

    fun toggleDarkModeQuick() {
        val next = when (_config.value.resolvedDarkMode()) {
            DarkModeOption.DARK -> DarkModeOption.LIGHT
            else -> DarkModeOption.DARK
        }
        setDarkMode(next)
    }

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
        val sourceApp = _installedApps.value.firstOrNull { it.packageName == sourcePkg }
        val targetApp = _installedApps.value.firstOrNull { it.packageName == targetPkg }
        val folderName = targetApp?.category?.displayName ?: "Thư mục"
        val packages = listOf(targetPkg, sourcePkg).distinct()

        // Remove merged apps from standalone pinned list
        val remainingPinned = _config.value.pinnedHomePackages
            .filterNot { it == sourcePkg || it == targetPkg }
        mutateConfig(mapOf("pinnedHomePackages" to remainingPinned)) {
            it.copy(pinnedHomePackages = remainingPinned)
        }

        // Optimistic folder creation + Firestore persistence
        val tempId = "local_${System.currentTimeMillis()}"
        val optimistic = AppFolder(
            id = tempId,
            name = folderName,
            accentTag = NoteAccentTag.SORA.name,
            packages = packages
        )
        _folders.value = _folders.value + optimistic

        viewModelScope.launch {
            if (_isSignedIn.value) {
                firestoreRepository?.createFolder(folderName, NoteAccentTag.SORA, packages)
            }
        }
        showBanner("Đã gộp ${sourceApp?.label ?: "ứng dụng"} vào thư mục $folderName")
    }

    fun addAppToFolder(folder: AppFolder, packageName: String) {
        val updatedPkgs = (folder.packages + packageName).distinct().take(24)
        val remainingPinned = _config.value.pinnedHomePackages.filterNot { it == packageName }
        mutateConfig(mapOf("pinnedHomePackages" to remainingPinned)) {
            it.copy(pinnedHomePackages = remainingPinned)
        }
        _folders.value = _folders.value.map {
            if (it.id == folder.id) it.copy(packages = updatedPkgs) else it
        }
        viewModelScope.launch {
            if (_isSignedIn.value && !folder.id.startsWith("local_")) {
                firestoreRepository?.updateFolder(folder.id, folder.name, folder.resolvedAccent(), updatedPkgs)
            }
        }
    }

    fun removeAppFromFolder(folder: AppFolder, packageName: String) {
        val updatedPkgs = folder.packages.filterNot { it == packageName }
        if (updatedPkgs.isEmpty()) {
            deleteFolder(folder)
        } else {
            _folders.value = _folders.value.map {
                if (it.id == folder.id) it.copy(packages = updatedPkgs) else it
            }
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
        _folders.value = _folders.value.map {
            if (it.id == folder.id) it.copy(name = clean) else it
        }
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
            mapOf(
                "hiddenPackages" to nextHidden,
                "pinnedHomePackages" to nextPinned,
                "dockPackages" to nextDock
            )
        ) {
            it.copy(
                hiddenPackages = nextHidden,
                pinnedHomePackages = nextPinned,
                dockPackages = nextDock
            )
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
        showBanner("Đã thiết lập mã PIN ẩn ứng dụng")
    }

    fun verifyVaultPin(pin: String): Boolean {
        val cfg = _config.value
        if (!cfg.hasVaultPin()) return true
        return VaultSecurity.verifyPin(pin, cfg.vaultSalt, cfg.vaultPinHash)
    }

    // ---- Quick Notes (Smart Shelf) ----

    fun addQuickNote(content: String, accentTag: NoteAccentTag = NoteAccentTag.SORA) {
        val clean = content.trim().take(160)
        if (clean.isEmpty()) return
        val temp = QuickNote(
            id = "local_${System.currentTimeMillis()}",
            content = clean,
            completed = false,
            accentTag = accentTag.name
        )
        _quickNotes.value = listOf(temp) + _quickNotes.value
        viewModelScope.launch {
            if (_isSignedIn.value) {
                firestoreRepository?.addQuickNote(clean, accentTag)
            }
        }
    }

    fun toggleQuickNote(note: QuickNote) {
        val nextDone = !note.completed
        _quickNotes.value = _quickNotes.value.map {
            if (it.id == note.id) it.copy(completed = nextDone) else it
        }
        viewModelScope.launch {
            if (_isSignedIn.value && !note.id.startsWith("local_")) {
                firestoreRepository?.toggleQuickNote(note.id, nextDone)
            }
        }
    }

    fun deleteQuickNote(note: QuickNote) {
        _quickNotes.value = _quickNotes.value.filterNot { it.id == note.id }
        viewModelScope.launch {
            if (_isSignedIn.value && !note.id.startsWith("local_")) {
                firestoreRepository?.deleteQuickNote(note.id)
            }
        }
    }

    // ---- Local Device Preferences (Layout, Icon Pack, Monochrome, Widgets) ----

    fun setHomeLayoutMode(mode: HomeLayoutMode) {
        viewModelScope.launch { localPrefs.setHomeLayoutMode(mode) }
    }

    fun setSelectedIconPack(packageName: String) {
        viewModelScope.launch {
            localPrefs.setSelectedIconPack(packageName)
            iconPackManager.clearCache()
            val apps = _installedApps.value
            if (apps.isNotEmpty()) triggerIconPrewarm(apps)
        }
        showBanner(if (packageName.isBlank()) "Đã quay về biểu tượng gốc" else "Đã áp dụng gói Icon Pack")
    }

    fun setMonochromeIcons(enabled: Boolean) {
        viewModelScope.launch { localPrefs.setMonochromeIcons(enabled) }
    }

    fun refreshIconPacks() {
        viewModelScope.launch { _iconPacks.value = iconPackManager.discoverIconPacks() }
    }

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

    // ---- Game Space Pro ----

    fun togglePinnedGame(packageName: String) {
        val current = _config.value.gamePackages
        val next = if (packageName in current) current.filterNot { it == packageName } else (current + packageName).distinct()
        mutateConfig(mapOf("gamePackages" to next)) { it.copy(gamePackages = next) }
    }

    fun setGlobalGameProfile(profile: GameProfile) {
        mutateConfig(mapOf("gameProfile" to profile.name)) { it.copy(gameProfile = profile.name) }
    }

    fun setGameSpecificProfile(packageName: String, profile: GameProfile) {
        viewModelScope.launch { localPrefs.setGameSpecificProfile(packageName, profile) }
    }

    fun setAutoDndOnGame(enabled: Boolean) {
        viewModelScope.launch { localPrefs.setAutoDndOnGame(enabled) }
    }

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
        launchApp(app)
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

    fun updateSpotlightQuery(query: String) {
        _spotlightQuery.value = query
    }

    fun updateDrawerSearchQuery(query: String) {
        _drawerSearchQuery.value = query
    }

    fun selectDrawerCategory(category: AppCategory) {
        _selectedDrawerCategory.value = category
    }

    fun launchApp(app: InstalledAppInfo) {
        val ok = appsRepository.launchApp(app.packageName, app.activityName)
        if (ok) {
            val nextRecent = (listOf(app.packageName) + _config.value.recentPackages)
                .distinct()
                .take(10)
            mutateConfig(mapOf("recentPackages" to nextRecent)) { it.copy(recentPackages = nextRecent) }
        } else {
            showBanner("Không thể mở ${app.label}")
        }
    }

    fun openAppInfo(packageName: String) = appsRepository.openAppInfo(packageName)
    fun requestUninstall(packageName: String) = appsRepository.requestUninstall(packageName)
    fun openDefaultLauncherSettings() = appsRepository.openDefaultLauncherSettings()
    fun openSystemWallpaperPicker() = appsRepository.openSystemWallpaperPicker()
    fun openWebSearch(query: String) = appsRepository.openWebSearch(query)

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearBanner() {
        _statusBanner.value = null
    }
}
