package com.example.viewmodel

import android.app.Application
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Rect as AndroidRect
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.LauncherRepository
import com.example.model.AccentPalette
import com.example.model.AppCategorizer
import com.example.model.AppCategory
import com.example.model.AppShortcutItem
import com.example.model.BuiltInWidgetKind
import com.example.model.ClockDateStyle
import com.example.model.ContactsDesignStyle
import com.example.model.CuratedWallpapers
import com.example.model.CustomAppIconSpec
import com.example.model.CustomUserPreset
import com.example.model.DrawerBackgroundMode
import com.example.model.DrawerCustomFolder
import com.example.model.DrawerSearchBarPosition
import com.example.model.DrawerSortOrder
import com.example.model.DrawerViewMode
import com.example.model.DynamicIslandStyle
import com.example.model.ExternalIconPack
import com.example.model.FocusProfileMode
import com.example.model.FontChoice
import com.example.model.FullSuitePreset
import com.example.model.GestureAction
import com.example.model.GestureTrigger
import com.example.model.HomeAppPlacement
import com.example.model.HomeDesignTheme
import com.example.model.HomeFolder
import com.example.model.HomeGridEngine
import com.example.model.HomePageTransitionEffect
import com.example.model.HostedWidgetRecord
import com.example.model.IconPackStyle
import com.example.model.IconShape
import com.example.model.InstalledApp
import com.example.model.LauncherDestination
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.model.QuickSystemAction
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import com.example.model.ThemePresetBlueprints
import com.example.model.WallpaperMode
import com.example.system.OemSurvivalHelper
import com.example.system.QuietLockAccessibilityService
import com.example.system.QuietNotificationListenerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DecimalFormat
import java.util.Locale
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val appRepository = AppRepository(application.applicationContext)
    private val launcherRepository = LauncherRepository(application.applicationContext)

    private val _preferences = MutableStateFlow(LauncherPreferences())
    val preferences: StateFlow<LauncherPreferences> = _preferences.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _globalSearchOpen = MutableStateFlow(false)
    val globalSearchOpen: StateFlow<Boolean> = _globalSearchOpen.asStateFlow()

    private val _activeHomePage = MutableStateFlow(0)
    val activeHomePage: StateFlow<Int> = _activeHomePage.asStateFlow()

    private val _wallpaperBitmap = MutableStateFlow<Bitmap?>(null)
    val wallpaperBitmap: StateFlow<Bitmap?> = _wallpaperBitmap.asStateFlow()

    private val _wallpaperLuminance = MutableStateFlow<Float?>(null)
    val wallpaperLuminance: StateFlow<Float?> = _wallpaperLuminance.asStateFlow()

    private val _drawerWallpaperBitmap = MutableStateFlow<Bitmap?>(null)
    val drawerWallpaperBitmap: StateFlow<Bitmap?> = _drawerWallpaperBitmap.asStateFlow()

    private val _drawerWallpaperLuminance = MutableStateFlow<Float?>(null)
    val drawerWallpaperLuminance: StateFlow<Float?> = _drawerWallpaperLuminance.asStateFlow()

    private val _nextAlarmLabel = MutableStateFlow<String?>(null)
    val nextAlarmLabel: StateFlow<String?> = _nextAlarmLabel.asStateFlow()

    private val _isDefaultHome = MutableStateFlow(false)
    val isDefaultHome: StateFlow<Boolean> = _isDefaultHome.asStateFlow()

    private val _isAccessibilityLockEnabled = MutableStateFlow(false)
    val isAccessibilityLockEnabled: StateFlow<Boolean> = _isAccessibilityLockEnabled.asStateFlow()

    private val _isNotificationListenerEnabled = MutableStateFlow(false)
    val isNotificationListenerEnabled: StateFlow<Boolean> = _isNotificationListenerEnabled.asStateFlow()

    private val _isBatteryUnrestricted = MutableStateFlow(false)
    val isBatteryUnrestricted: StateFlow<Boolean> = _isBatteryUnrestricted.asStateFlow()

    data class UndoBannerState(
        val id: Long,
        val message: String,
        val previousPreferences: LauncherPreferences
    )

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _undoBanner = MutableStateFlow<UndoBannerState?>(null)
    val undoBanner: StateFlow<UndoBannerState?> = _undoBanner.asStateFlow()

    private val _layoutSnapshots = MutableStateFlow<List<LauncherRepository.LayoutSnapshot>>(emptyList())
    val layoutSnapshots: StateFlow<List<LauncherRepository.LayoutSnapshot>> = _layoutSnapshots.asStateFlow()

    val externalIconPacks: StateFlow<List<ExternalIconPack>> = appRepository.externalPacks
    val isWorkProfilePaused: StateFlow<Boolean> = appRepository.isWorkProfilePaused
    val activeNotificationPackages: StateFlow<Set<String>> = QuietNotificationListenerService.activeBadgePackages
    val activeNotificationCounts: StateFlow<Map<String, Int>> = QuietNotificationListenerService.activeBadgeCounts

    private var pendingSaveJob: Job? = null
    private var pendingLaunchStatsSaveJob: Job? = null
    private var undoAutoDismissJob: Job? = null
    private var drawerWallpaperLoadedFile: String? = null
    private var homeWallpaperLoadedFile: String? = null
    private var externalIconPacksLoaded = false

    private data class AppProjectionKey(
        val customLabels: Map<String, String>,
        val categoryOverrides: Map<String, AppCategory>,
        val hiddenPackages: Set<String>,
        val pinnedPackages: List<String>
    )

    val allApps: StateFlow<List<InstalledApp>> = combine(
        appRepository.rawApps,
        _preferences
            .map { prefs ->
                AppProjectionKey(
                    customLabels = prefs.customLabels,
                    categoryOverrides = prefs.categoryOverrides,
                    hiddenPackages = prefs.hiddenPackages,
                    pinnedPackages = prefs.pinnedPackages
                )
            }
            .distinctUntilChanged()
    ) { raw, key ->
        val pinnedSet = key.pinnedPackages.toSet()
        raw.map { app ->
            val customLabel = key.customLabels[app.packageName]
            val effectiveLabel = customLabel?.takeIf { it.isNotBlank() } ?: app.label
            val category = AppCategorizer.classify(
                packageName = app.packageName,
                label = effectiveLabel,
                systemCategory = app.systemCategory,
                isGameFlag = app.isGameFlag,
                overrides = key.categoryOverrides
            )
            app.copy(
                customLabel = customLabel,
                category = category,
                isHidden = key.hiddenPackages.contains(app.packageName),
                isPinned = pinnedSet.contains(app.packageName)
            )
        }.sortedBy { it.displayLabel.lowercase(Locale.getDefault()) }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val visibleApps: StateFlow<List<InstalledApp>> = allApps
        .map { apps -> apps.filter { !it.isHidden } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredSearchApps: StateFlow<List<InstalledApp>> = combine(
        visibleApps,
        _searchQuery,
        _preferences.map { it.recentPackages }.distinctUntilChanged()
    ) { apps, query, recentPackages ->
        rankApps(apps, query, recentPackages)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val quickSystemActions: StateFlow<List<QuickSystemAction>> = _searchQuery
        .map { query ->
            val q = query.trim().lowercase(Locale.getDefault())
            if (q.isEmpty()) emptyList()
            else defaultQuickActions.filter { action ->
                action.title.lowercase(Locale.getDefault()).contains(q) ||
                    action.keywords.any { it.contains(q) }
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        appRepository.registerPackageListener {
            viewModelScope.launch { appRepository.refreshInstalledApps() }
        }
        viewModelScope.launch {
            coroutineScope {
                val prefsDeferred = async { sanitizeHomeDuplicates(launcherRepository.loadPreferences()) }
                val appsDeferred = async { appRepository.refreshInstalledApps() }

                val loaded = prefsDeferred.await()
                _preferences.value = loaded
                _layoutSnapshots.value = launcherRepository.loadLayoutSnapshots()
                _activeHomePage.value = loaded.defaultHomePage.coerceIn(0, (loaded.homePageCount - 1).coerceAtLeast(0))

                // Kick off icon pack sync, Home wallpaper decode (only when active), and system status checks in parallel
                val iconPacksJob = launch { syncIconPacks(loaded) }
                if (loaded.wallpaperMode == WallpaperMode.CUSTOM_PHOTO && loaded.customWallpaperFile != null) {
                    launch { ensureHomeWallpaperLoaded(loaded.customWallpaperFile) }
                }
                launch { refreshSystemStatuses() }

                appsDeferred.await()
                seedDefaultHomeAndDockIfNeeded()
                iconPacksJob.join()
                prewarmPrimaryIcons()
            }
        }
    }

    fun ensureHomeWallpaperLoaded(fileName: String? = _preferences.value.customWallpaperFile) {
        if (fileName.isNullOrBlank()) return
        if (homeWallpaperLoadedFile == fileName && _wallpaperBitmap.value != null) return
        homeWallpaperLoadedFile = fileName
        viewModelScope.launch {
            val bmp = appRepository.loadWallpaperBitmap(fileName)
            _wallpaperBitmap.value = bmp
            _wallpaperLuminance.value = appRepository.computeBitmapLuminance(bmp)
        }
    }

    fun ensureDrawerWallpaperLoaded(fileName: String? = _preferences.value.drawerCustomWallpaperFile) {
        if (fileName.isNullOrBlank()) return
        if (drawerWallpaperLoadedFile == fileName && _drawerWallpaperBitmap.value != null) return
        drawerWallpaperLoadedFile = fileName
        viewModelScope.launch {
            val drawerBmp = appRepository.loadWallpaperBitmap(fileName)
            _drawerWallpaperBitmap.value = drawerBmp
            _drawerWallpaperLuminance.value = appRepository.computeBitmapLuminance(drawerBmp)
        }
    }

    fun ensureExternalIconPacksLoaded(force: Boolean = false) {
        if (externalIconPacksLoaded && !force) return
        externalIconPacksLoaded = true
        viewModelScope.launch {
            appRepository.refreshExternalIconPacks()
        }
    }

    private fun prewarmPrimaryIcons() {
        viewModelScope.launch {
            val prefs = _preferences.value
            val apps = appRepository.rawApps.value
            if (apps.isEmpty()) return@launch
            val priorityPkgs = (prefs.dockPackages + prefs.homeAppPlacements.map { it.packageName } + prefs.recentPackages.take(12)).toSet()
            val ordered = apps.filter { it.packageName in priorityPkgs } + apps.filterNot { it.packageName in priorityPkgs }.take(24)
            val useExternal = prefs.iconPackStyle == IconPackStyle.EXTERNAL_PACK
            val monochrome = prefs.iconPackStyle == IconPackStyle.MONOCHROME_INK || prefs.iconPackStyle == IconPackStyle.MINIMAL_ADAPTIVE
            val onDark = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> {
                    val nightMask = getApplication<Application>().resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                    nightMask == Configuration.UI_MODE_NIGHT_YES
                }
            }
            appRepository.prewarmAppIcons(ordered, useExternal, monochrome, onDark)
        }
    }

    private fun sanitizeHomeDuplicates(prefs: LauncherPreferences): LauncherPreferences {
        val cleanDock = prefs.dockPackages.distinct().take(5)
        val dockSet = cleanDock.toSet()
        val folderPkgs = prefs.homeFolders.flatMap { it.packageNames }.toSet()
        val cleanPlacements = prefs.homeAppPlacements
            .distinctBy { it.packageName }
            .filterNot { dockSet.contains(it.packageName) || folderPkgs.contains(it.packageName) }
        return prefs.copy(
            dockPackages = cleanDock,
            homeAppPlacements = cleanPlacements
        )
    }

    override fun onCleared() {
        pendingSaveJob?.cancel()
        pendingLaunchStatsSaveJob?.cancel()
        undoAutoDismissJob?.cancel()
        super.onCleared()
        appRepository.unregisterPackageListener()
    }

    fun onTrimMemory(level: Int) {
        appRepository.trimMemory(level)
    }

    fun clearAppCaches(): Long {
        val freed = appRepository.clearAllCaches()
        val mb = freed / (1024f * 1024f)
        showToast(String.format(Locale.US, "Cleared %.1f MB of cached icons & wallpapers", mb))
        return freed
    }

    fun triggerUndo(message: String, snapshotBefore: LauncherPreferences) {
        val entry = UndoBannerState(
            id = System.nanoTime(),
            message = message,
            previousPreferences = snapshotBefore
        )
        _undoBanner.value = entry
        undoAutoDismissJob?.cancel()
        undoAutoDismissJob = viewModelScope.launch {
            delay(4_500L)
            if (_undoBanner.value?.id == entry.id) {
                _undoBanner.value = null
            }
        }
    }

    fun performUndo() {
        val currentBanner = _undoBanner.value ?: return
        undoAutoDismissJob?.cancel()
        _undoBanner.value = null
        val restored = sanitizeHomeDuplicates(currentBanner.previousPreferences)
        _preferences.value = restored
        viewModelScope.launch { launcherRepository.savePreferences(restored) }
        showToast("Undid change")
    }

    fun dismissUndo() {
        undoAutoDismissJob?.cancel()
        _undoBanner.value = null
    }

    fun saveLayoutSnapshot(label: String = "Manual Snapshot") {
        val current = _preferences.value
        viewModelScope.launch(Dispatchers.IO) {
            val updated = launcherRepository.saveLayoutSnapshot(label, current)
            _layoutSnapshots.value = updated
        }
        showToast("Saved layout snapshot")
    }

    private fun autoSaveLayoutSnapshot(label: String, snapshotPrefs: LauncherPreferences) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = launcherRepository.saveLayoutSnapshot(label, snapshotPrefs)
            _layoutSnapshots.value = updated
        }
    }

    fun restoreLayoutSnapshot(snapshotId: String): Boolean {
        val snap = _layoutSnapshots.value.firstOrNull { it.id == snapshotId } ?: return false
        val parsed = launcherRepository.restoreSnapshotPreferences(snap) ?: return false
        val before = _preferences.value
        val restored = sanitizeHomeDuplicates(parsed)
        _preferences.value = restored
        _activeHomePage.value = restored.defaultHomePage.coerceIn(0, (restored.homePageCount - 1).coerceAtLeast(0))
        viewModelScope.launch { launcherRepository.savePreferences(restored) }
        triggerUndo("Restored \"${snap.label}\"", before)
        return true
    }

    fun restoreLatestLayoutSnapshot(): Boolean {
        val latest = _layoutSnapshots.value.firstOrNull() ?: return false
        return restoreLayoutSnapshot(latest.id)
    }

    fun deleteLayoutSnapshot(snapshotId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _layoutSnapshots.value = launcherRepository.deleteLayoutSnapshot(snapshotId)
        }
    }

    fun refreshSystemStatuses() {
        viewModelScope.launch(Dispatchers.IO) {
            val defaultHome = appRepository.isDefaultHomeLauncher()
            val accessibilityLock = appRepository.isAccessibilityLockEnabled()
            val notifListener = appRepository.isNotificationListenerEnabled()
            val batteryUnrestricted = OemSurvivalHelper.isIgnoringBatteryOptimizations(getApplication())
            val nextAlarm = appRepository.getNextAlarmLabel()
            appRepository.refreshWorkProfileStatus()

            _isDefaultHome.value = defaultHome
            _isAccessibilityLockEnabled.value = accessibilityLock
            _isNotificationListenerEnabled.value = notifListener
            _isBatteryUnrestricted.value = batteryUnrestricted
            _nextAlarmLabel.value = nextAlarm
        }
    }

    fun completeOnboarding() {
        updatePreferences { it.copy(hasCompletedOnboarding = true, dismissedHomeSetupCard = true) }
    }

    fun dismissHomeSetupCard() {
        updatePreferences { it.copy(dismissedHomeSetupCard = true) }
    }

    fun toggleOemStepCompleted(stepId: String) {
        updatePreferences { current ->
            val next = if (current.completedOemSteps.contains(stepId)) {
                current.completedOemSteps - stepId
            } else {
                current.completedOemSteps + stepId
            }
            current.copy(completedOemSteps = next)
        }
    }

    fun toggleWorkProfilePaused() {
        val nextPaused = !appRepository.isWorkProfilePaused.value
        val ok = appRepository.setWorkProfilePaused(nextPaused)
        if (ok) {
            showToast(if (nextPaused) "Work apps paused" else "Work apps resumed")
        } else {
            showToast("Work profile toggle requires Android 9+ with default launcher permission")
        }
    }

    private fun seedDefaultHomeAndDockIfNeeded() {
        val current = _preferences.value
        if (current.hasSeededDefaults) return
        val apps = appRepository.rawApps.value
        if (apps.isEmpty()) return

        fun findByHints(vararg hints: String): InstalledApp? {
            return apps.firstOrNull { app ->
                val pkg = app.packageName.lowercase(Locale.US)
                val lbl = app.label.lowercase(Locale.US)
                hints.any { h -> pkg.contains(h) || lbl.contains(h) }
            }
        }

        val dockSeeds = linkedSetOf<String>()
        dockSeeds.add(com.example.model.BuiltInSuiteApps.PHONE_PACKAGE)
        dockSeeds.add(com.example.model.BuiltInSuiteApps.MESSAGES_PACKAGE)
        dockSeeds.add(com.example.model.BuiltInSuiteApps.CONTACTS_PACKAGE)
        listOf(
            findByHints("chrome", "browser", "firefox", "brave", "internet"),
            findByHints("camera"),
            findByHints("gallery", "photos")
        ).forEach { app ->
            if (app != null && dockSeeds.size < 5) dockSeeds.add(app.packageName)
        }
        apps.forEach { app ->
            if (dockSeeds.size < 4) dockSeeds.add(app.packageName)
        }

        val homeSeeds = mutableListOf<String>()
        listOf(
            findByHints("settings"),
            findByHints("clock", "deskclock"),
            findByHints("calendar"),
            findByHints("play", "vending", "store")
        ).forEach { app ->
            if (app != null && !dockSeeds.contains(app.packageName) && !homeSeeds.contains(app.packageName)) {
                homeSeeds.add(app.packageName)
            }
        }
        apps.forEach { app ->
            if (homeSeeds.size < current.homeGridColumns && !dockSeeds.contains(app.packageName) && !homeSeeds.contains(app.packageName)) {
                homeSeeds.add(app.packageName)
            }
        }

        val bottomRow = (current.homeGridRows - 1).coerceAtLeast(0)
        val initialPlacements = homeSeeds.take(current.homeGridColumns).mapIndexed { idx, pkg ->
            HomeAppPlacement(packageName = pkg, page = 0, gridCol = idx, gridRow = bottomRow)
        }

        updatePreferences {
            it.copy(
                dockPackages = if (it.dockPackages.isEmpty()) dockSeeds.toList() else it.dockPackages,
                homeAppPlacements = if (it.homeAppPlacements.isEmpty()) initialPlacements else it.homeAppPlacements,
                hasSeededDefaults = true
            )
        }
    }

    private fun updatePreferences(
        debounced: Boolean = false,
        transform: (LauncherPreferences) -> LauncherPreferences
    ) {
        var updated = _preferences.value
        _preferences.update { current ->
            updated = transform(current)
            updated
        }
        pendingSaveJob?.cancel()
        if (debounced) {
            pendingSaveJob = viewModelScope.launch {
                delay(220L)
                launcherRepository.savePreferences(_preferences.value)
            }
        } else {
            pendingSaveJob = viewModelScope.launch {
                launcherRepository.savePreferences(updated)
            }
        }
    }

    private fun syncIconPacks(prefs: LauncherPreferences) {
        viewModelScope.launch {
            if (prefs.iconPackStyle == IconPackStyle.EXTERNAL_PACK) {
                if (prefs.selectedImportedIconPackId != null) {
                    appRepository.loadExternalIconPackMapping(null)
                    appRepository.loadImportedIconPack(prefs.selectedImportedIconPackId)
                } else {
                    appRepository.loadImportedIconPack(null)
                    appRepository.loadExternalIconPackMapping(prefs.externalIconPackPackage)
                }
            } else {
                appRepository.loadExternalIconPackMapping(null)
                appRepository.loadImportedIconPack(null)
            }
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun setActiveHomePage(page: Int) {
        val maxPage = (_preferences.value.homePageCount - 1).coerceAtLeast(0)
        _activeHomePage.value = page.coerceIn(0, maxPage)
    }

    fun goToDefaultHomePage() {
        val prefs = _preferences.value
        _activeHomePage.value = prefs.defaultHomePage.coerceIn(0, (prefs.homePageCount - 1).coerceAtLeast(0))
    }

    fun addHomePage() {
        val current = _preferences.value
        if (current.homePageCount >= LauncherPreferences.MAX_HOME_PAGES) {
            showToast("Maximum ${LauncherPreferences.MAX_HOME_PAGES} Home pages")
            return
        }
        val newPageIndex = current.homePageCount
        updatePreferences { it.copy(homePageCount = it.homePageCount + 1) }
        _activeHomePage.value = newPageIndex
        showToast("Added Page ${newPageIndex + 1}")
    }

    fun removeHomePage(pageIndex: Int) {
        val current = _preferences.value
        if (current.homePageCount <= 1) {
            showToast("At least one Home page is required")
            return
        }
        val safePage = pageIndex.coerceIn(0, current.homePageCount - 1)
        val newCount = current.homePageCount - 1
        updatePreferences { prefs ->
            // Move any remaining items on the removed page onto the previous/first page
            val targetFallbackPage = (safePage - 1).coerceAtLeast(0)
            val shiftedPlacements = prefs.homeAppPlacements.map { item ->
                when {
                    item.page == safePage -> item.copy(page = targetFallbackPage)
                    item.page > safePage -> item.copy(page = item.page - 1)
                    else -> item
                }
            }
            val shiftedFolders = prefs.homeFolders.map { folder ->
                when {
                    folder.page == safePage -> folder.copy(page = targetFallbackPage)
                    folder.page > safePage -> folder.copy(page = folder.page - 1)
                    else -> folder
                }
            }
            val shiftedWidgets = prefs.hostedWidgets.map { widget ->
                when {
                    widget.page == safePage -> widget.copy(page = targetFallbackPage)
                    widget.page > safePage -> widget.copy(page = widget.page - 1)
                    else -> widget
                }
            }
            val nextDefault = when {
                prefs.defaultHomePage == safePage -> 0
                prefs.defaultHomePage > safePage -> prefs.defaultHomePage - 1
                else -> prefs.defaultHomePage
            }.coerceIn(0, newCount - 1)
            prefs.copy(
                homePageCount = newCount,
                defaultHomePage = nextDefault,
                homeAppPlacements = shiftedPlacements,
                homeFolders = shiftedFolders,
                hostedWidgets = shiftedWidgets
            )
        }
        _activeHomePage.value = safePage.coerceIn(0, newCount - 1)
        showToast("Removed Page ${safePage + 1}")
    }

    fun setDefaultHomePage(pageIndex: Int) {
        val safe = pageIndex.coerceIn(0, (_preferences.value.homePageCount - 1).coerceAtLeast(0))
        updatePreferences { it.copy(defaultHomePage = safe) }
        showToast("Page ${safe + 1} set as main Home")
    }

    fun setLockHomeLayout(locked: Boolean) {
        updatePreferences { it.copy(lockHomeLayout = locked) }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setGlobalSearchOpen(open: Boolean) {
        _globalSearchOpen.value = open
        if (!open) _searchQuery.value = ""
    }

    fun launchApp(app: InstalledApp, sourceBounds: AndroidRect? = null) {
        val launched = appRepository.launchApp(app, sourceBounds)
        if (launched) {
            recordAppLaunch(app.packageName)
        } else {
            showToast("Unable to open ${app.displayLabel}")
        }
    }

    fun recordAppLaunch(packageName: String) {
        val todayKey = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
        var nextRecent: List<String> = emptyList()
        var nextCounts: Map<String, Int> = emptyMap()
        _preferences.update { prefs ->
            nextRecent = (listOf(packageName) + prefs.recentPackages.filterNot { it == packageName })
                .take(LauncherPreferences.MAX_TRACKED_APPS)
            val updatedCounts = prefs.appLaunchCounts.toMutableMap()
            updatedCounts[packageName] = (updatedCounts[packageName] ?: 0) + 1
            nextCounts = updatedCounts

            val dailyMap = if (prefs.dailyLaunchDateKey == todayKey) {
                prefs.dailyAppLaunches.toMutableMap()
            } else {
                mutableMapOf()
            }
            dailyMap[packageName] = (dailyMap[packageName] ?: 0) + 1

            prefs.copy(
                recentPackages = nextRecent,
                appLaunchCounts = nextCounts,
                dailyLaunchDateKey = todayKey,
                dailyAppLaunches = dailyMap
            )
        }
        pendingLaunchStatsSaveJob?.cancel()
        pendingLaunchStatsSaveJob = viewModelScope.launch {
            delay(350L)
            launcherRepository.saveLaunchStats(nextRecent, nextCounts)
            launcherRepository.savePreferences(_preferences.value)
        }
    }

    fun launchAppShortcut(shortcut: AppShortcutItem) {
        if (appRepository.launchAppShortcut(shortcut)) {
            recordAppLaunch(shortcut.packageName)
        } else {
            showToast("Unable to open shortcut")
        }
    }

    fun executeQuickAction(action: QuickSystemAction, onNavigate: (LauncherDestination) -> Unit) {
        setGlobalSearchOpen(false)
        setSearchQuery("")
        when {
            action.destination != null -> onNavigate(action.destination)
            action.settingsAction != null -> appRepository.openSystemSetting(action.settingsAction)
        }
    }

    fun handleGesture(trigger: GestureTrigger, onNavigate: (LauncherDestination) -> Unit) {
        val prefs = _preferences.value
        val action = prefs.gestureBindings[trigger] ?: GestureAction.NONE
        when (action) {
            GestureAction.OPEN_APP_DRAWER -> onNavigate(LauncherDestination.APP_DRAWER)
            GestureAction.OPEN_SEARCH -> setGlobalSearchOpen(true)
            GestureAction.EXPAND_NOTIFICATIONS -> {
                if (!appRepository.expandNotificationShade()) {
                    showToast("Enable QuHome Accessibility Service for swipe-down notifications")
                }
            }
            GestureAction.OPEN_SETTINGS -> onNavigate(LauncherDestination.SETTINGS)
            GestureAction.LOCK_SCREEN -> {
                if (!QuietLockAccessibilityService.lockScreenNow()) {
                    showToast("Enable Double-Tap Lock in Settings → Gestures & System")
                }
            }
            GestureAction.LAUNCH_APP -> {
                val pkg = prefs.gestureAppPackages[trigger]
                val target = pkg?.let { p -> allApps.value.firstOrNull { it.packageName == p } }
                if (target != null) {
                    launchApp(target)
                } else {
                    showToast("Pick an app for ${trigger.label} in Settings → Home gestures")
                }
            }
            GestureAction.NONE -> Unit
        }
    }

    // --- Home Grid Actions (Strict 2D Grid + Dynamic Pages) ---

    private fun checkLayoutLocked(): Boolean {
        if (_preferences.value.lockHomeLayout) {
            showToast("Home screen layout is locked")
            return true
        }
        return false
    }

    fun addAppToHome(packageName: String, page: Int = _activeHomePage.value, col: Int? = null, row: Int? = null) {
        if (checkLayoutLocked()) return
        val prefs = _preferences.value
        val safePage = page.coerceIn(0, (prefs.homePageCount - 1).coerceAtLeast(0))
        if (prefs.homeAppPlacements.any { it.packageName == packageName }) {
            if (col != null && row != null) {
                moveHomeAppToCell(packageName, safePage, col, row)
            } else {
                showToast("Already on Home screen")
            }
            return
        }
        if (prefs.dockPackages.contains(packageName)) {
            if (col != null && row != null) {
                moveDockAppToHome(packageName, safePage, col, row)
            } else {
                showToast("Already in Bottom Dock")
            }
            return
        }
        if (prefs.homeFolders.any { it.packageNames.contains(packageName) }) {
            showToast("Already inside a Home folder")
            return
        }
        val targetCoord = if (col != null && row != null) {
            col.coerceIn(0, prefs.homeGridColumns - 1) to row.coerceIn(0, prefs.homeGridRows - 1)
        } else {
            val open = HomeGridEngine.findNextOpenCell(
                page = safePage,
                columns = prefs.homeGridColumns,
                rows = prefs.homeGridRows,
                placements = prefs.homeAppPlacements,
                folders = prefs.homeFolders,
                widgets = prefs.hostedWidgets,
                preferBottom = true
            )
            if (open == null) {
                showToast("Page ${safePage + 1} is full — add a new page in Edit Mode")
                return
            }
            open.col to open.row
        }
        updatePreferences { current ->
            val (newPlacements, newFolders) = HomeGridEngine.moveAppToCell(
                packageName = packageName,
                targetPage = safePage,
                targetCol = targetCoord.first,
                targetRow = targetCoord.second,
                columns = current.homeGridColumns,
                rows = current.homeGridRows,
                placements = current.homeAppPlacements,
                folders = current.homeFolders,
                widgets = current.hostedWidgets
            )
            current.copy(homeAppPlacements = newPlacements, homeFolders = newFolders)
        }
        showToast("Added to Home")
    }

    fun moveHomeAppToCell(packageName: String, page: Int, col: Int, row: Int) {
        if (checkLayoutLocked()) return
        val safePage = page.coerceIn(0, (_preferences.value.homePageCount - 1).coerceAtLeast(0))
        updatePreferences { current ->
            val (newPlacements, newFolders) = HomeGridEngine.moveAppToCell(
                packageName = packageName,
                targetPage = safePage,
                targetCol = col,
                targetRow = row,
                columns = current.homeGridColumns,
                rows = current.homeGridRows,
                placements = current.homeAppPlacements,
                folders = current.homeFolders,
                widgets = current.hostedWidgets
            )
            current.copy(homeAppPlacements = newPlacements, homeFolders = newFolders)
        }
    }

    fun removeAppFromHome(packageName: String) {
        if (checkLayoutLocked()) return
        val before = _preferences.value
        if (before.homeAppPlacements.none { it.packageName == packageName }) return
        val label = allApps.value.firstOrNull { it.packageName == packageName }?.displayLabel ?: "App"
        updatePreferences { current ->
            current.copy(
                homeAppPlacements = current.homeAppPlacements.filterNot { it.packageName == packageName }
            )
        }
        triggerUndo("Removed $label from Home", before)
    }

    fun moveFolderToCell(folderId: String, page: Int, col: Int, row: Int) {
        if (checkLayoutLocked()) return
        val safePage = page.coerceIn(0, (_preferences.value.homePageCount - 1).coerceAtLeast(0))
        updatePreferences { current ->
            val (newPlacements, newFolders) = HomeGridEngine.moveFolderToCell(
                folderId = folderId,
                targetPage = safePage,
                targetCol = col,
                targetRow = row,
                columns = current.homeGridColumns,
                rows = current.homeGridRows,
                placements = current.homeAppPlacements,
                folders = current.homeFolders,
                widgets = current.hostedWidgets
            )
            current.copy(homeAppPlacements = newPlacements, homeFolders = newFolders)
        }
    }

    fun createFolderFromApps(draggedPackage: String, targetPackage: String, page: Int) {
        if (checkLayoutLocked()) return
        if (draggedPackage == targetPackage) return
        val safePage = page.coerceIn(0, (_preferences.value.homePageCount - 1).coerceAtLeast(0))
        updatePreferences { current ->
            val targetPlacement = current.homeAppPlacements.firstOrNull { it.packageName == targetPackage }
            val col = targetPlacement?.gridCol ?: 0
            val row = targetPlacement?.gridRow ?: (current.homeGridRows - 1)
            val newFolder = HomeFolder(
                id = "fld_${UUID.randomUUID().toString().take(8)}",
                name = "Folder",
                packageNames = listOf(targetPackage, draggedPackage),
                page = targetPlacement?.page ?: safePage,
                gridCol = col,
                gridRow = row
            )
            current.copy(
                homeAppPlacements = current.homeAppPlacements.filterNot {
                    it.packageName == draggedPackage || it.packageName == targetPackage
                },
                homeFolders = current.homeFolders + newFolder
            )
        }
    }

    fun addAppToFolder(folderId: String, packageName: String) {
        if (checkLayoutLocked()) return
        addAppsToFolder(folderId, listOf(packageName))
    }

    fun addAppsToFolder(folderId: String, packages: List<String>) {
        if (packages.isEmpty()) return
        updatePreferences { current ->
            val updatedFolders = current.homeFolders.map { folder ->
                if (folder.id == folderId) {
                    val merged = (folder.packageNames + packages).distinct()
                    folder.copy(packageNames = merged)
                } else {
                    folder
                }
            }
            val pkgSet = packages.toSet()
            current.copy(
                homeAppPlacements = current.homeAppPlacements.filterNot { pkgSet.contains(it.packageName) },
                homeFolders = updatedFolders
            )
        }
    }

    fun removeAppFromFolder(folderId: String, packageName: String) {
        updatePreferences { current ->
            val folder = current.homeFolders.firstOrNull { it.id == folderId } ?: return@updatePreferences current
            val remaining = folder.packageNames.filterNot { it == packageName }
            val updatedFolders = if (remaining.size <= 1) {
                current.homeFolders.filterNot { it.id == folderId }
            } else {
                current.homeFolders.map { if (it.id == folderId) it.copy(packageNames = remaining) else it }
            }
            val restoredPlacements = current.homeAppPlacements.toMutableList()
            if (remaining.size == 1) {
                val solo = remaining.first()
                if (restoredPlacements.none { it.packageName == solo } && !current.dockPackages.contains(solo)) {
                    restoredPlacements.add(HomeAppPlacement(solo, folder.page, folder.gridCol, folder.gridRow))
                }
            }
            if (restoredPlacements.none { it.packageName == packageName } && !current.dockPackages.contains(packageName)) {
                val pagesToTry = (listOf(folder.page) + (0 until current.homePageCount).filter { it != folder.page })
                for (candidatePage in pagesToTry) {
                    val openCell = HomeGridEngine.findNextOpenCell(
                        page = candidatePage,
                        columns = current.homeGridColumns,
                        rows = current.homeGridRows,
                        placements = restoredPlacements,
                        folders = updatedFolders,
                        widgets = current.hostedWidgets
                    )
                    if (openCell != null) {
                        restoredPlacements.add(HomeAppPlacement(packageName, candidatePage, openCell.col, openCell.row))
                        break
                    }
                }
            }
            current.copy(homeAppPlacements = restoredPlacements, homeFolders = updatedFolders)
        }
    }

    fun renameFolder(folderId: String, newName: String) {
        val cleaned = newName.trim().take(24)
        updatePreferences { current ->
            current.copy(
                homeFolders = current.homeFolders.map {
                    if (it.id == folderId) it.copy(name = cleaned.ifBlank { "Folder" }) else it
                }
            )
        }
    }

    fun setFolderColor(folderId: String, colorHex: Long?) {
        updatePreferences { current ->
            current.copy(
                homeFolders = current.homeFolders.map {
                    if (it.id == folderId) it.copy(colorHex = colorHex) else it
                }
            )
        }
    }

    fun deleteFolder(folderId: String) {
        if (checkLayoutLocked()) return
        val before = _preferences.value
        val folder = before.homeFolders.firstOrNull { it.id == folderId } ?: return
        updatePreferences { current ->
            current.copy(homeFolders = current.homeFolders.filterNot { it.id == folderId })
        }
        triggerUndo("Removed folder \"${folder.name}\"", before)
    }

    // --- Batch Multi-Select Operations ---

    fun batchCreateFolder(packages: List<String>, page: Int) {
        if (checkLayoutLocked()) return
        val distinct = packages.distinct()
        if (distinct.size < 2) {
            showToast("Select at least 2 apps to create a folder")
            return
        }
        val safePage = page.coerceIn(0, (_preferences.value.homePageCount - 1).coerceAtLeast(0))
        updatePreferences { current ->
            val firstPlacement = current.homeAppPlacements.firstOrNull { it.packageName == distinct.first() }
            val col = firstPlacement?.gridCol ?: 0
            val row = firstPlacement?.gridRow ?: (current.homeGridRows - 1)
            val newFolder = HomeFolder(
                id = "fld_${UUID.randomUUID().toString().take(8)}",
                name = "Folder",
                packageNames = distinct,
                page = firstPlacement?.page ?: safePage,
                gridCol = col,
                gridRow = row
            )
            val set = distinct.toSet()
            current.copy(
                homeAppPlacements = current.homeAppPlacements.filterNot { set.contains(it.packageName) },
                homeFolders = current.homeFolders + newFolder
            )
        }
        showToast("Created folder with ${distinct.size} apps")
    }

    fun batchMoveAppsToPage(packages: List<String>, targetPage: Int) {
        if (checkLayoutLocked()) return
        val distinct = packages.distinct()
        if (distinct.isEmpty()) return
        val safePage = targetPage.coerceIn(0, (_preferences.value.homePageCount - 1).coerceAtLeast(0))
        updatePreferences { current ->
            var placements = current.homeAppPlacements
            var folders = current.homeFolders
            distinct.forEach { pkg ->
                val open = HomeGridEngine.findNextOpenCell(
                    page = safePage,
                    columns = current.homeGridColumns,
                    rows = current.homeGridRows,
                    placements = placements,
                    folders = folders,
                    widgets = current.hostedWidgets,
                    preferBottom = true
                )
                if (open != null) {
                    val res = HomeGridEngine.moveAppToCell(
                        packageName = pkg,
                        targetPage = safePage,
                        targetCol = open.col,
                        targetRow = open.row,
                        columns = current.homeGridColumns,
                        rows = current.homeGridRows,
                        placements = placements,
                        folders = folders,
                        widgets = current.hostedWidgets
                    )
                    placements = res.first
                    folders = res.second
                }
            }
            current.copy(homeAppPlacements = placements, homeFolders = folders)
        }
        _activeHomePage.value = safePage
        showToast("Moved ${distinct.size} apps to Page ${safePage + 1}")
    }

    fun batchRemoveAppsFromHome(packages: List<String>) {
        if (checkLayoutLocked()) return
        val set = packages.toSet()
        updatePreferences { current ->
            current.copy(homeAppPlacements = current.homeAppPlacements.filterNot { set.contains(it.packageName) })
        }
        showToast("Removed ${set.size} apps from Home")
    }

    fun resetHomeGridAlignment(page: Int = _activeHomePage.value) {
        if (checkLayoutLocked()) return
        val safePage = page.coerceIn(0, (_preferences.value.homePageCount - 1).coerceAtLeast(0))
        updatePreferences { current ->
            val (alignedPlacements, alignedFolders) = HomeGridEngine.alignPageToBottomRows(
                page = safePage,
                columns = current.homeGridColumns,
                rows = current.homeGridRows,
                placements = current.homeAppPlacements,
                folders = current.homeFolders,
                widgets = current.hostedWidgets
            )
            current.copy(homeAppPlacements = alignedPlacements, homeFolders = alignedFolders)
        }
        showToast("Home grid aligned")
    }

    // --- Bottom Dock ---

    fun setShowHomeBottomDock(show: Boolean) {
        updatePreferences { it.copy(showHomeBottomDock = show) }
    }

    fun addAppToDock(packageName: String, slotIndex: Int? = null) {
        if (checkLayoutLocked()) return
        updatePreferences { current ->
            val without = current.dockPackages.filterNot { it == packageName }.toMutableList()
            val insertAt = (slotIndex ?: without.size).coerceIn(0, without.size)
            without.add(insertAt, packageName)
            current.copy(
                dockPackages = without.distinct().take(5),
                homeAppPlacements = current.homeAppPlacements.filterNot { it.packageName == packageName }
            )
        }
    }

    /**
     * Atomically moves an app from the Home grid into the Bottom Dock without duplicating it.
     * If the dock already has 5 apps, swaps the displaced dock app back into the dragged app's vacated Home cell.
     */
    fun moveHomeAppToDock(packageName: String, slotIndex: Int?) {
        if (checkLayoutLocked()) return
        updatePreferences { current ->
            val oldHomePlacement = current.homeAppPlacements.firstOrNull { it.packageName == packageName }
            val nextPlacements = current.homeAppPlacements.filterNot { it.packageName == packageName }.toMutableList()
            val dock = current.dockPackages.distinct().toMutableList()

            if (dock.contains(packageName)) {
                val targetSlot = (slotIndex ?: (dock.size - 1)).coerceIn(0, (dock.size - 1).coerceAtLeast(0))
                dock.remove(packageName)
                dock.add(targetSlot.coerceIn(0, dock.size), packageName)
            } else if (dock.size >= 5) {
                val swapIdx = (slotIndex ?: (dock.size - 1)).coerceIn(0, dock.lastIndex)
                val displacedPkg = dock[swapIdx]
                dock[swapIdx] = packageName
                if (displacedPkg != packageName &&
                    nextPlacements.none { it.packageName == displacedPkg } &&
                    current.homeFolders.none { it.packageNames.contains(displacedPkg) }
                ) {
                    if (oldHomePlacement != null) {
                        nextPlacements.add(oldHomePlacement.copy(packageName = displacedPkg))
                    } else {
                        val open = HomeGridEngine.findNextOpenCell(
                            page = _activeHomePage.value.coerceIn(0, (current.homePageCount - 1).coerceAtLeast(0)),
                            columns = current.homeGridColumns,
                            rows = current.homeGridRows,
                            placements = nextPlacements,
                            folders = current.homeFolders,
                            widgets = current.hostedWidgets
                        )
                        if (open != null) {
                            nextPlacements.add(
                                HomeAppPlacement(displacedPkg, _activeHomePage.value, open.col, open.row)
                            )
                        }
                    }
                }
            } else {
                val insertAt = (slotIndex ?: dock.size).coerceIn(0, dock.size)
                dock.add(insertAt, packageName)
            }

            current.copy(
                dockPackages = dock.distinct().take(5),
                homeAppPlacements = nextPlacements.distinctBy { it.packageName }
            )
        }
    }

    /**
     * Reorders an app already inside the Bottom Dock without duplicating or dropping any icons.
     */
    fun reorderDockApp(packageName: String, targetSlotIndex: Int) {
        if (checkLayoutLocked()) return
        updatePreferences { current ->
            val dock = current.dockPackages.distinct().toMutableList()
            val fromIdx = dock.indexOf(packageName)
            if (fromIdx < 0) return@updatePreferences current
            val toIdx = targetSlotIndex.coerceIn(0, dock.lastIndex)
            if (fromIdx == toIdx) return@updatePreferences current
            dock.removeAt(fromIdx)
            dock.add(toIdx, packageName)
            current.copy(dockPackages = dock.take(5))
        }
    }

    /**
     * Atomically moves an app out of the Bottom Dock onto a Home grid cell without duplicating it.
     * If the target cell is occupied by a system widget, aborts cleanly so the icon stays in the dock.
     */
    fun moveDockAppToHome(packageName: String, page: Int, col: Int, row: Int) {
        if (checkLayoutLocked()) return
        val prefs = _preferences.value
        val safePage = page.coerceIn(0, (prefs.homePageCount - 1).coerceAtLeast(0))
        val safeCol = col.coerceIn(0, prefs.homeGridColumns - 1)
        val safeRow = row.coerceIn(0, prefs.homeGridRows - 1)
        val widgetCells = HomeGridEngine.widgetOccupiedCells(
            safePage,
            prefs.homeGridColumns,
            prefs.homeGridRows,
            prefs.hostedWidgets
        )
        if (widgetCells.contains(com.example.model.GridCoord(safeCol, safeRow))) {
            showToast("That cell is occupied by a widget")
            return
        }
        val targetOccupiedByIcon =
            prefs.homeAppPlacements.any {
                it.packageName != packageName && it.page == safePage && it.gridCol == safeCol && it.gridRow == safeRow
            } || prefs.homeFolders.any {
                it.page == safePage && it.gridCol == safeCol && it.gridRow == safeRow
            }
        if (targetOccupiedByIcon) {
            val openCell = HomeGridEngine.findNextOpenCell(
                page = safePage,
                columns = prefs.homeGridColumns,
                rows = prefs.homeGridRows,
                placements = prefs.homeAppPlacements.filterNot { it.packageName == packageName },
                folders = prefs.homeFolders,
                widgets = prefs.hostedWidgets
            )
            if (openCell == null) {
                showToast("This Home page is full")
                return
            }
        }
        updatePreferences { current ->
            val (newPlacements, newFolders) = HomeGridEngine.moveAppToCell(
                packageName = packageName,
                targetPage = safePage,
                targetCol = safeCol,
                targetRow = safeRow,
                columns = current.homeGridColumns,
                rows = current.homeGridRows,
                placements = current.homeAppPlacements.filterNot { it.packageName == packageName },
                folders = current.homeFolders,
                widgets = current.hostedWidgets
            )
            current.copy(
                dockPackages = current.dockPackages.filterNot { it == packageName },
                homeAppPlacements = newPlacements.distinctBy { it.packageName },
                homeFolders = newFolders
            )
        }
    }

    /**
     * Atomically moves an app out of the Bottom Dock into an existing Home folder.
     */
    fun moveDockAppToFolder(packageName: String, folderId: String) {
        if (checkLayoutLocked()) return
        updatePreferences { current ->
            val updatedFolders = current.homeFolders.map { folder ->
                if (folder.id == folderId) {
                    folder.copy(packageNames = (folder.packageNames + packageName).distinct())
                } else folder
            }
            current.copy(
                dockPackages = current.dockPackages.filterNot { it == packageName },
                homeAppPlacements = current.homeAppPlacements.filterNot { it.packageName == packageName },
                homeFolders = updatedFolders
            )
        }
    }

    /**
     * Atomically moves an app out of the Bottom Dock and merges it with a Home app into a new folder.
     */
    fun createFolderFromDockAndHomeApp(dockPackage: String, targetHomePackage: String, page: Int) {
        if (checkLayoutLocked()) return
        if (dockPackage == targetHomePackage) return
        val safePage = page.coerceIn(0, (_preferences.value.homePageCount - 1).coerceAtLeast(0))
        updatePreferences { current ->
            val targetPlacement = current.homeAppPlacements.firstOrNull { it.packageName == targetHomePackage }
            val col = targetPlacement?.gridCol ?: 0
            val row = targetPlacement?.gridRow ?: (current.homeGridRows - 1)
            val newFolder = HomeFolder(
                id = "fld_${UUID.randomUUID().toString().take(8)}",
                name = "Folder",
                packageNames = listOf(targetHomePackage, dockPackage),
                page = targetPlacement?.page ?: safePage,
                gridCol = col,
                gridRow = row
            )
            current.copy(
                dockPackages = current.dockPackages.filterNot { it == dockPackage },
                homeAppPlacements = current.homeAppPlacements.filterNot {
                    it.packageName == dockPackage || it.packageName == targetHomePackage
                },
                homeFolders = current.homeFolders + newFolder
            )
        }
    }

    fun removeAppFromDock(packageName: String) {
        if (checkLayoutLocked()) return
        val before = _preferences.value
        if (!before.dockPackages.contains(packageName)) return
        val label = allApps.value.firstOrNull { it.packageName == packageName }?.displayLabel ?: "App"
        updatePreferences { current ->
            current.copy(dockPackages = current.dockPackages.filterNot { it == packageName })
        }
        triggerUndo("Removed $label from dock", before)
    }

    fun replaceDockApp(oldPackage: String, newPackage: String) {
        if (checkLayoutLocked()) return
        updatePreferences { current ->
            val list = current.dockPackages.distinct().toMutableList()
            val idx = list.indexOf(oldPackage)
            if (idx >= 0) {
                list.removeAll { it == newPackage }
                val safeIdx = idx.coerceIn(0, list.size)
                if (safeIdx < list.size) list[safeIdx] = newPackage else list.add(newPackage)
            } else if (!list.contains(newPackage)) {
                list.add(newPackage)
            }
            current.copy(
                dockPackages = list.distinct().take(5),
                homeAppPlacements = current.homeAppPlacements.filterNot { it.packageName == newPackage }
            )
        }
    }

    // --- Grid-Integrated Android System App Widgets ---

    fun addHostedWidget(
        appWidgetId: Int,
        providerLabel: String,
        page: Int = _activeHomePage.value,
        heightDp: Int = 156,
        preferredColSpan: Int? = null,
        preferredRowSpan: Int? = null
    ) {
        updatePreferences { current ->
            val safePage = page.coerceIn(0, (current.homePageCount - 1).coerceAtLeast(0))
            val clean = current.hostedWidgets.filterNot { it.appWidgetId == appWidgetId }
            val colSpan = (preferredColSpan ?: current.homeGridColumns.coerceAtMost(4))
                .coerceIn(1, current.homeGridColumns)
            val rowSpan = (preferredRowSpan ?: 2)
                .coerceIn(1, current.homeGridRows)
            val origin = HomeGridEngine.findWidgetOrigin(
                page = safePage,
                columns = current.homeGridColumns,
                rows = current.homeGridRows,
                colSpan = colSpan,
                rowSpan = rowSpan,
                placements = current.homeAppPlacements,
                folders = current.homeFolders,
                widgets = clean
            )
            current.copy(
                hostedWidgets = clean + HostedWidgetRecord(
                    appWidgetId = appWidgetId,
                    providerLabel = providerLabel.ifBlank { "Widget" },
                    page = safePage,
                    gridCol = origin.col,
                    gridRow = origin.row,
                    colSpan = colSpan,
                    rowSpan = rowSpan,
                    heightDp = heightDp.coerceIn(96, 360)
                )
            )
        }
        showToast("Added $providerLabel widget")
    }

    fun removeHostedWidget(appWidgetId: Int) {
        if (checkLayoutLocked()) return
        val before = _preferences.value
        val widget = before.hostedWidgets.firstOrNull { it.appWidgetId == appWidgetId } ?: return
        updatePreferences { current ->
            val remaining = current.hostedWidgets.filterNot { it.appWidgetId == appWidgetId }
            // Normalize stacks that dropped down to a single widget
            val stackCounts = remaining.mapNotNull { it.stackId }.groupingBy { it }.eachCount()
            val normalized = remaining.map { w ->
                if (w.stackId != null && (stackCounts[w.stackId] ?: 0) <= 1) {
                    w.copy(stackId = null, stackOrder = 0)
                } else w
            }
            current.copy(hostedWidgets = normalized)
        }
        triggerUndo("Removed ${widget.providerLabel} widget", before)
    }

    /**
     * Stacks [draggedWidgetId] onto [targetWidgetId] into a One UI-style Smart Widget Stack
     * sharing the target widget's footprint.
     */
    fun stackWidgets(draggedWidgetId: Int, targetWidgetId: Int) {
        if (checkLayoutLocked()) return
        if (draggedWidgetId == targetWidgetId) return
        val prefs = _preferences.value
        val dragged = prefs.hostedWidgets.firstOrNull { it.appWidgetId == draggedWidgetId } ?: return
        val target = prefs.hostedWidgets.firstOrNull { it.appWidgetId == targetWidgetId } ?: return
        if (dragged.stackId != null && dragged.stackId == target.stackId) return

        val resolvedStackId = target.stackId ?: "wstack_${UUID.randomUUID().toString().take(8)}"
        updatePreferences { current ->
            val draggedMembers = if (dragged.stackId != null) {
                current.hostedWidgets.filter { it.stackId == dragged.stackId }.map { it.appWidgetId }.toSet()
            } else {
                setOf(draggedWidgetId)
            }
            val existingMaxOrder = current.hostedWidgets
                .filter { it.stackId == resolvedStackId || it.appWidgetId == targetWidgetId }
                .maxOfOrNull { it.stackOrder } ?: 0
            var nextOrder = existingMaxOrder + 1

            val updated = current.hostedWidgets.map { w ->
                when {
                    w.appWidgetId == targetWidgetId -> w.copy(stackId = resolvedStackId, stackOrder = w.stackOrder)
                    target.stackId != null && w.stackId == target.stackId -> w
                    draggedMembers.contains(w.appWidgetId) -> w.copy(
                        page = target.page,
                        gridCol = target.gridCol,
                        gridRow = target.gridRow,
                        colSpan = target.colSpan,
                        rowSpan = target.rowSpan,
                        stackId = resolvedStackId,
                        stackOrder = nextOrder++
                    )
                    else -> w
                }
            }
            current.copy(hostedWidgets = updated)
        }
        showToast("Stacked widgets")
    }

    /**
     * Detaches [appWidgetId] from its Smart Widget Stack onto the nearest available space.
     */
    fun unstackWidget(appWidgetId: Int) {
        if (checkLayoutLocked()) return
        val prefs = _preferences.value
        val target = prefs.hostedWidgets.firstOrNull { it.appWidgetId == appWidgetId } ?: return
        val oldStackId = target.stackId ?: return

        updatePreferences { current ->
            val others = current.hostedWidgets.filterNot { it.appWidgetId == appWidgetId }
            val origin = HomeGridEngine.findWidgetOrigin(
                page = target.page,
                columns = current.homeGridColumns,
                rows = current.homeGridRows,
                colSpan = target.colSpan,
                rowSpan = target.rowSpan,
                placements = current.homeAppPlacements,
                folders = current.homeFolders,
                widgets = others
            )
            val detached = target.copy(
                gridCol = origin.col,
                gridRow = origin.row,
                stackId = null,
                stackOrder = 0
            )
            val remainingInOldStack = others.count { it.stackId == oldStackId }
            val cleanedOthers = others.map { w ->
                if (w.stackId == oldStackId && remainingInOldStack <= 1) {
                    w.copy(stackId = null, stackOrder = 0)
                } else w
            }
            current.copy(hostedWidgets = cleanedOthers + detached)
        }
        showToast("Removed from widget stack")
    }

    fun updateHostedWidgetGrid(appWidgetId: Int, page: Int, col: Int, row: Int, colSpan: Int, rowSpan: Int) {
        if (checkLayoutLocked()) return
        val prefs = _preferences.value
        val moving = prefs.hostedWidgets.firstOrNull { it.appWidgetId == appWidgetId } ?: return
        val movingStackId = moving.stackId
        val movingIds = if (movingStackId != null) {
            prefs.hostedWidgets.filter { it.stackId == movingStackId }.map { it.appWidgetId }.toSet()
        } else {
            setOf(appWidgetId)
        }

        val safePage = page.coerceIn(0, (prefs.homePageCount - 1).coerceAtLeast(0))
        val safeCSpan = colSpan.coerceIn(1, prefs.homeGridColumns)
        val safeRSpan = rowSpan.coerceIn(1, prefs.homeGridRows)
        val safeCol = col.coerceIn(0, (prefs.homeGridColumns - safeCSpan).coerceAtLeast(0))
        val safeRow = row.coerceIn(0, (prefs.homeGridRows - safeRSpan).coerceAtLeast(0))

        val otherWidgets = prefs.hostedWidgets.filterNot { movingIds.contains(it.appWidgetId) }
        val otherWidgetCells = HomeGridEngine.widgetOccupiedCells(
            safePage,
            prefs.homeGridColumns,
            prefs.homeGridRows,
            otherWidgets
        )
        val targetCells = mutableSetOf<com.example.model.GridCoord>()
        for (r in safeRow until (safeRow + safeRSpan)) {
            for (c in safeCol until (safeCol + safeCSpan)) {
                targetCells.add(com.example.model.GridCoord(c, r))
            }
        }
        if (targetCells.any { otherWidgetCells.contains(it) }) {
            showToast("Space occupied by another widget")
            return
        }

        updatePreferences { current ->
            val updatedWidgets = current.hostedWidgets.map {
                if (movingIds.contains(it.appWidgetId)) {
                    it.copy(
                        page = safePage,
                        gridCol = safeCol,
                        gridRow = safeRow,
                        colSpan = safeCSpan,
                        rowSpan = safeRSpan
                    )
                } else it
            }

            // Displace any Home apps or folders now underneath the moved/resized widget to nearest open cells
            val occupied = HomeGridEngine.widgetOccupiedCells(
                safePage,
                current.homeGridColumns,
                current.homeGridRows,
                updatedWidgets
            ).toMutableSet()
            current.homeFolders.filter { it.page == safePage }.forEach { f ->
                val coord = com.example.model.GridCoord(f.gridCol, f.gridRow)
                if (!targetCells.contains(coord)) occupied.add(coord)
            }
            current.homeAppPlacements.filter { it.page == safePage }.forEach { p ->
                val coord = com.example.model.GridCoord(p.gridCol, p.gridRow)
                if (!targetCells.contains(coord)) occupied.add(coord)
            }

            val updatedFolders = current.homeFolders.map { folder ->
                if (folder.page == safePage && targetCells.contains(com.example.model.GridCoord(folder.gridCol, folder.gridRow))) {
                    val open = HomeGridEngine.findNearestEmptyCell(
                        targetCol = folder.gridCol,
                        targetRow = folder.gridRow,
                        columns = current.homeGridColumns,
                        rows = current.homeGridRows,
                        occupied = occupied,
                        preferBottom = true
                    )
                    if (open != null) {
                        occupied.add(open)
                        folder.copy(gridCol = open.col, gridRow = open.row)
                    } else folder
                } else folder
            }

            val updatedPlacements = current.homeAppPlacements.map { placement ->
                if (placement.page == safePage && targetCells.contains(com.example.model.GridCoord(placement.gridCol, placement.gridRow))) {
                    val open = HomeGridEngine.findNearestEmptyCell(
                        targetCol = placement.gridCol,
                        targetRow = placement.gridRow,
                        columns = current.homeGridColumns,
                        rows = current.homeGridRows,
                        occupied = occupied,
                        preferBottom = true
                    )
                    if (open != null) {
                        occupied.add(open)
                        placement.copy(gridCol = open.col, gridRow = open.row)
                    } else placement
                } else placement
            }

            current.copy(
                hostedWidgets = updatedWidgets,
                homeFolders = updatedFolders,
                homeAppPlacements = updatedPlacements
            )
        }
    }

    fun resizeHostedWidget(appWidgetId: Int, heightDp: Int) {
        if (checkLayoutLocked()) return
        updatePreferences { current ->
            current.copy(
                hostedWidgets = current.hostedWidgets.map {
                    if (it.appWidgetId == appWidgetId) it.copy(heightDp = heightDp.coerceIn(96, 360)) else it
                }
            )
        }
    }

    // --- Clock & Date Designer ---

    fun updateClockDateStyle(transform: (ClockDateStyle) -> ClockDateStyle) {
        updatePreferences(debounced = true) { current ->
            current.copy(clockDateStyle = transform(current.clockDateStyle))
        }
    }

    fun setClockDatePosition(offsetXFraction: Float, offsetYFraction: Float) {
        if (checkLayoutLocked()) return
        updateClockDateStyle {
            it.copy(
                offsetXFraction = offsetXFraction.coerceIn(0f, 1f),
                offsetYFraction = offsetYFraction.coerceIn(0f, 1f)
            )
        }
    }

    // --- Theme, Appearance & Wallpaper ---

    fun applyThemePreset(theme: HomeDesignTheme, keepCustomWallpaper: Boolean = true) {
        val bp = ThemePresetBlueprints.forTheme(theme)
        val presetClockStyle = ThemePresetBlueprints.clockStyleForBlueprint(bp)
        val hadCustomPhoto = _preferences.value.wallpaperMode == WallpaperMode.CUSTOM_PHOTO &&
            !_preferences.value.customWallpaperFile.isNullOrBlank()
        updatePreferences { current ->
            current.copy(
                homeDesignTheme = theme,
                themeMode = bp.mode,
                usePureOledBlack = bp.pureOled,
                useDynamicColor = false,
                accentPalette = bp.accent,
                displayFont = bp.displayFont,
                bodyFont = bp.bodyFont,
                clockDateStyle = presetClockStyle.copy(
                    offsetXFraction = current.clockDateStyle.offsetXFraction,
                    offsetYFraction = current.clockDateStyle.offsetYFraction,
                    showSeconds = current.clockDateStyle.showSeconds
                ),
                iconPackStyle = if (current.iconPackStyle == IconPackStyle.EXTERNAL_PACK) current.iconPackStyle else bp.iconStyle,
                iconShape = bp.iconShape,
                curatedWallpaperId = null,
                wallpaperMode = if (hadCustomPhoto && keepCustomWallpaper) {
                    WallpaperMode.CUSTOM_PHOTO
                } else if (current.wallpaperMode == WallpaperMode.SYSTEM_TRANSPARENT) {
                    WallpaperMode.SYSTEM_TRANSPARENT
                } else {
                    WallpaperMode.THEME_ARTWORK
                }
            )
        }
        showToast(
            if (hadCustomPhoto && keepCustomWallpaper) {
                "Applied ${theme.title} (kept personal wallpaper)"
            } else {
                "Applied ${theme.title}"
            }
        )
    }

    fun applyFullSuiteHomePreset(
        preset: FullSuitePreset,
        includeDrawer: Boolean = true,
        customToast: String? = null
    ) {
        val before = _preferences.value
        autoSaveLayoutSnapshot("Before ${preset.title}", before)
        updatePreferences { current ->
            current.copy(
                homeDesignTheme = preset.homeDesignTheme,
                themeMode = preset.themeMode,
                usePureOledBlack = preset.usePureOledBlack,
                useDynamicColor = false,
                accentPalette = preset.accentPalette,
                displayFont = preset.displayFont,
                bodyFont = preset.bodyFont,
                clockDateStyle = preset.clockDateStyle.copy(
                    showSeconds = current.clockDateStyle.showSeconds
                ),
                iconPackStyle = if (current.iconPackStyle == IconPackStyle.EXTERNAL_PACK) {
                    current.iconPackStyle
                } else {
                    preset.iconPackStyle
                },
                iconShape = preset.iconShape,
                wallpaperMode = WallpaperMode.THEME_ARTWORK,
                curatedWallpaperId = preset.curatedWallpaperId,
                wallpaperDimAlpha = preset.wallpaperDimAlpha,
                wallpaperBlurDp = 0f,
                dynamicIslandStyle = preset.dynamicIslandStyle,
                drawerViewMode = if (includeDrawer) preset.drawerViewMode else current.drawerViewMode,
                drawerBackgroundMode = if (includeDrawer) preset.drawerBackgroundMode else current.drawerBackgroundMode,
                drawerGridScrollDirection = if (includeDrawer && preset.drawerViewMode == DrawerViewMode.GRID) {
                    preset.drawerScrollDirection
                } else {
                    current.drawerGridScrollDirection
                },
                drawerWallpaperDimAlpha = if (includeDrawer) preset.drawerWallpaperDimAlpha else current.drawerWallpaperDimAlpha,
                drawerWallpaperBlurDp = if (includeDrawer) preset.drawerWallpaperBlurDp else current.drawerWallpaperBlurDp
            )
        }
        triggerUndo(customToast ?: "Applied \"${preset.title}\" preset", before)
    }

    fun applyCuratedWallpaper(wallpaperId: String, applyToDrawer: Boolean = false) {
        val wall = CuratedWallpapers.findById(wallpaperId) ?: return
        updatePreferences { current ->
            current.copy(
                wallpaperMode = WallpaperMode.THEME_ARTWORK,
                curatedWallpaperId = wall.id,
                wallpaperDimAlpha = if (wall.isDark) 0.14f else 0.04f,
                wallpaperBlurDp = 0f,
                drawerBackgroundMode = if (applyToDrawer) DrawerBackgroundMode.MATCH_HOME else current.drawerBackgroundMode,
                drawerWallpaperDimAlpha = if (applyToDrawer) {
                    if (wall.isDark) 0.44f else 0.22f
                } else {
                    current.drawerWallpaperDimAlpha
                },
                drawerWallpaperBlurDp = if (applyToDrawer) 10f else current.drawerWallpaperBlurDp
            )
        }
        showToast(
            if (applyToDrawer) {
                "Applied \"${wall.title}\" to Home & Drawer"
            } else {
                "Applied \"${wall.title}\" wallpaper"
            }
        )
    }

    fun setThemeMode(mode: ThemeMode) = updatePreferences { it.copy(themeMode = mode) }
    fun setUsePureOledBlack(enabled: Boolean) = updatePreferences { it.copy(usePureOledBlack = enabled) }
    fun setUseDynamicColor(enabled: Boolean) = updatePreferences { it.copy(useDynamicColor = enabled) }
    fun setAccentPalette(palette: AccentPalette) = updatePreferences { it.copy(accentPalette = palette) }
    fun setDisplayFont(font: FontChoice) = updatePreferences { it.copy(displayFont = font) }
    fun setBodyFont(font: FontChoice) = updatePreferences { it.copy(bodyFont = font) }
    fun setTextScale(scale: Float) = updatePreferences { it.copy(textScale = scale.coerceIn(0.85f, 1.3f)) }

    fun setWallpaperMode(mode: WallpaperMode) {
        updatePreferences { it.copy(wallpaperMode = mode) }
        if (mode == WallpaperMode.CUSTOM_PHOTO) {
            ensureHomeWallpaperLoaded()
        }
    }
    fun setWallpaperDimAlpha(alpha: Float) = updatePreferences(debounced = true) { it.copy(wallpaperDimAlpha = alpha.coerceIn(0f, 0.85f)) }
    fun setWallpaperBlurDp(blur: Float) = updatePreferences(debounced = true) { it.copy(wallpaperBlurDp = blur.coerceIn(0f, 24f)) }

    fun setPersonalWallpaperFromUri(uri: Uri) {
        viewModelScope.launch {
            val saved = appRepository.saveWallpaperFromUri(uri)
            if (saved != null) {
                val oldFile = _preferences.value.customWallpaperFile
                if (oldFile != null && oldFile != saved.first) {
                    appRepository.deleteWallpaperFile(oldFile)
                }
                _wallpaperBitmap.value = saved.second
                _wallpaperLuminance.value = appRepository.computeBitmapLuminance(saved.second)
                updatePreferences {
                    it.copy(
                        wallpaperMode = WallpaperMode.CUSTOM_PHOTO,
                        curatedWallpaperId = null,
                        customWallpaperFile = saved.first
                    )
                }
                showToast("Wallpaper updated")
            } else {
                showToast("Could not load selected image")
            }
        }
    }

    fun clearPersonalWallpaper() {
        val old = _preferences.value.customWallpaperFile
        appRepository.deleteWallpaperFile(old)
        _wallpaperBitmap.value = null
        _wallpaperLuminance.value = null
        updatePreferences { it.copy(wallpaperMode = WallpaperMode.THEME_ARTWORK, customWallpaperFile = null) }
    }

    // --- Home Grid & Icons ---

    fun setHomeGrid(columns: Int, rows: Int) {
        val safeCols = columns.coerceIn(4, 5)
        val safeRows = rows.coerceIn(5, 6)
        updatePreferences { current ->
            val clampedPlacements = current.homeAppPlacements.map {
                it.copy(
                    gridCol = it.gridCol.coerceIn(0, safeCols - 1),
                    gridRow = it.gridRow.coerceIn(0, safeRows - 1)
                )
            }
            val clampedFolders = current.homeFolders.map {
                it.copy(
                    gridCol = it.gridCol.coerceIn(0, safeCols - 1),
                    gridRow = it.gridRow.coerceIn(0, safeRows - 1)
                )
            }
            val clampedWidgets = current.hostedWidgets.map { w ->
                val cSpan = w.colSpan.coerceIn(1, safeCols)
                val rSpan = w.rowSpan.coerceIn(1, safeRows.coerceAtMost(4))
                w.copy(
                    gridCol = w.gridCol.coerceIn(0, (safeCols - cSpan).coerceAtLeast(0)),
                    gridRow = w.gridRow.coerceIn(0, (safeRows - rSpan).coerceAtLeast(0)),
                    colSpan = cSpan,
                    rowSpan = rSpan
                )
            }
            current.copy(
                homeGridColumns = safeCols,
                homeGridRows = safeRows,
                homeAppPlacements = clampedPlacements,
                homeFolders = clampedFolders,
                hostedWidgets = clampedWidgets
            )
        }
    }

    fun setIconPackStyle(style: IconPackStyle) {
        updatePreferences { it.copy(iconPackStyle = style) }
        syncIconPacks(_preferences.value.copy(iconPackStyle = style))
    }

    fun setIconShape(shape: IconShape) = updatePreferences { it.copy(iconShape = shape) }
    fun setIconSizeDp(sizeDp: Int) = updatePreferences(debounced = true) { it.copy(iconSizeDp = sizeDp.coerceIn(36, 58)) }
    fun setShowHomeIconLabels(show: Boolean) = updatePreferences { it.copy(showHomeIconLabels = show) }
    fun setShowClockHeader(show: Boolean) = updatePreferences { it.copy(showClockHeader = show) }
    fun setClock24Hour(use24h: Boolean) = updatePreferences { it.copy(clock24Hour = use24h) }
    fun setShowDateOnHome(show: Boolean) = updatePreferences { it.copy(showDateOnHome = show) }
    fun setSearchBarPosition(pos: SearchBarPosition) = updatePreferences { it.copy(searchBarPosition = pos) }

    fun selectExternalIconPack(packPackage: String) {
        val next = _preferences.value.copy(
            iconPackStyle = IconPackStyle.EXTERNAL_PACK,
            externalIconPackPackage = packPackage,
            selectedImportedIconPackId = null
        )
        updatePreferences { next }
        syncIconPacks(next)
    }

    fun selectImportedIconPack(packId: String) {
        val next = _preferences.value.copy(
            iconPackStyle = IconPackStyle.EXTERNAL_PACK,
            selectedImportedIconPackId = packId
        )
        updatePreferences { next }
        syncIconPacks(next)
    }

    fun importIconPackFromUri(uri: Uri) {
        viewModelScope.launch {
            val imported = appRepository.importIconPackFromUri(uri)
            if (imported != null) {
                val next = _preferences.value.copy(
                    importedIconPacks = _preferences.value.importedIconPacks + imported,
                    selectedImportedIconPackId = imported.id,
                    iconPackStyle = IconPackStyle.EXTERNAL_PACK
                )
                updatePreferences { next }
                syncIconPacks(next)
                showToast("Imported ${imported.label} (${imported.iconCount} icons)")
            } else {
                showToast("No valid icons found in archive")
            }
        }
    }

    fun deleteImportedIconPack(packId: String) {
        appRepository.deleteImportedIconPackFiles(packId)
        updatePreferences { current ->
            val remaining = current.importedIconPacks.filterNot { it.id == packId }
            val clearedSel = if (current.selectedImportedIconPackId == packId) null else current.selectedImportedIconPackId
            current.copy(
                importedIconPacks = remaining,
                selectedImportedIconPackId = clearedSel,
                iconPackStyle = if (clearedSel == null && current.externalIconPackPackage == null && current.iconPackStyle == IconPackStyle.EXTERNAL_PACK) {
                    IconPackStyle.SYSTEM
                } else {
                    current.iconPackStyle
                }
            )
        }
    }

    fun saveCustomAppIcon(packageName: String, newLabel: String?, spec: CustomAppIconSpec?) {
        val oldFile = _preferences.value.customAppIcons[packageName]?.customImageFile
        if (oldFile != null && oldFile != spec?.customImageFile) {
            appRepository.deleteCustomIconFile(oldFile)
        }
        updatePreferences { current ->
            val nextLabels = current.customLabels.toMutableMap()
            val clean = newLabel?.trim()
            if (clean.isNullOrBlank()) nextLabels.remove(packageName) else nextLabels[packageName] = clean
            val nextIcons = current.customAppIcons.toMutableMap()
            if (spec == null) nextIcons.remove(packageName) else nextIcons[packageName] = spec
            current.copy(customLabels = nextLabels, customAppIcons = nextIcons)
        }
    }

    fun setCustomAppIconPhotoFromUri(packageName: String, uri: Uri) {
        viewModelScope.launch {
            val saved = appRepository.saveCustomAppIconBitmap(packageName, uri)
            if (saved != null) {
                val existing = _preferences.value.customAppIcons[packageName] ?: CustomAppIconSpec()
                saveCustomAppIcon(
                    packageName = packageName,
                    newLabel = _preferences.value.customLabels[packageName],
                    spec = existing.copy(customImageFile = saved.first)
                )
                showToast("Updated app icon")
            }
        }
    }

    // --- App Drawer & Apps (Full Show/Hide + Top 30 Recents & Frequent) ---

    fun setDrawerViewMode(mode: DrawerViewMode) = updatePreferences { it.copy(drawerViewMode = mode) }
    fun setDrawerGridScrollDirection(direction: com.example.model.DrawerScrollDirection) =
        updatePreferences { it.copy(drawerGridScrollDirection = direction) }
    fun setDrawerListScrollDirection(direction: com.example.model.DrawerScrollDirection) =
        updatePreferences { it.copy(drawerListScrollDirection = direction) }
    fun setDrawerFoldersScrollDirection(direction: com.example.model.DrawerScrollDirection) =
        updatePreferences { it.copy(drawerFoldersScrollDirection = direction) }
    fun setDrawerShowLayoutSwitcher(show: Boolean) = updatePreferences { it.copy(drawerShowLayoutSwitcher = show) }
    fun setDrawerShowMainApps(show: Boolean) = updatePreferences { it.copy(drawerShowMainApps = show) }
    fun setDrawerGrid(columns: Int, rows: Int) = updatePreferences {
        it.copy(drawerGridColumns = columns.coerceIn(3, 5), drawerGridRows = rows.coerceIn(4, 7))
    }
    fun setDrawerSearchBarPosition(pos: DrawerSearchBarPosition) = updatePreferences { it.copy(drawerSearchBarPosition = pos) }
    fun setDrawerShowRecentApps(show: Boolean) = updatePreferences { it.copy(drawerShowRecentApps = show) }
    fun setDrawerRecentCount(count: Int) = updatePreferences(debounced = true) {
        it.copy(drawerRecentCount = count.coerceIn(1, LauncherPreferences.MAX_TRACKED_APPS))
    }
    fun setDrawerRecentColumns(cols: Int) = updatePreferences { it.copy(drawerRecentColumns = cols.coerceIn(3, 6)) }
    fun setDrawerShowFrequentApps(show: Boolean) = updatePreferences { it.copy(drawerShowFrequentApps = show) }
    fun setDrawerFrequentCount(count: Int) = updatePreferences(debounced = true) {
        it.copy(drawerFrequentCount = count.coerceIn(1, LauncherPreferences.MAX_TRACKED_APPS))
    }
    fun setDrawerFrequentColumns(cols: Int) = updatePreferences { it.copy(drawerFrequentColumns = cols.coerceIn(3, 6)) }
    fun setDrawerAutoOpenKeyboard(enabled: Boolean) = updatePreferences { it.copy(drawerAutoOpenKeyboard = enabled) }
    fun setDrawerBackgroundMode(mode: DrawerBackgroundMode) {
        updatePreferences { it.copy(drawerBackgroundMode = mode) }
        if (mode == DrawerBackgroundMode.CUSTOM_PHOTO) {
            ensureDrawerWallpaperLoaded()
        } else if (mode == DrawerBackgroundMode.MATCH_HOME) {
            ensureHomeWallpaperLoaded()
        }
    }
    fun setDrawerWallpaperDimAlpha(alpha: Float) =
        updatePreferences(debounced = true) { it.copy(drawerWallpaperDimAlpha = alpha.coerceIn(0f, 0.88f)) }
    fun setDrawerWallpaperBlurDp(blur: Float) =
        updatePreferences(debounced = true) { it.copy(drawerWallpaperBlurDp = blur.coerceIn(0f, 24f)) }
    fun setDrawerSortOrder(order: DrawerSortOrder) =
        updatePreferences { it.copy(drawerSortOrder = order) }
    fun setRequireBiometricForHiddenApps(enabled: Boolean) =
        updatePreferences { it.copy(requireBiometricForHiddenApps = enabled) }

    fun createDrawerCustomFolder(name: String, packageNames: List<String>, colorHex: Long? = null) {
        val cleanName = name.trim().ifBlank { "Folder" }
        val cleanPkgs = packageNames.distinct()
        if (cleanPkgs.isEmpty()) return
        val folder = DrawerCustomFolder(
            id = "dfld_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            packageNames = cleanPkgs,
            colorHex = colorHex
        )
        updatePreferences { current ->
            current.copy(drawerCustomFolders = current.drawerCustomFolders + folder)
        }
        showToast("Created folder \"$cleanName\"")
    }

    fun updateDrawerCustomFolder(folderId: String, name: String, packageNames: List<String>, colorHex: Long? = null) {
        val cleanName = name.trim().ifBlank { "Folder" }
        val cleanPkgs = packageNames.distinct()
        updatePreferences { current ->
            current.copy(
                drawerCustomFolders = current.drawerCustomFolders.mapNotNull { folder ->
                    if (folder.id == folderId) {
                        if (cleanPkgs.isEmpty()) null
                        else folder.copy(name = cleanName, packageNames = cleanPkgs, colorHex = colorHex ?: folder.colorHex)
                    } else folder
                }
            )
        }
    }

    fun deleteDrawerCustomFolder(folderId: String) {
        updatePreferences { current ->
            current.copy(drawerCustomFolders = current.drawerCustomFolders.filterNot { it.id == folderId })
        }
    }

    fun exportBackupToUri(
        uri: Uri,
        communicationThemes: org.json.JSONObject? = null
    ) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val json = launcherRepository.exportBackupJson(_preferences.value, communicationThemes)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: return@withContext false
                    true
                } catch (_: Exception) {
                    false
                }
            }
            if (ok) {
                updatePreferences { it.copy(lastBackupTimestampMs = System.currentTimeMillis()) }
            }
            showToast(if (ok) "Full backup exported successfully" else "Failed to export backup")
        }
    }

    // --- All-Rounder Suite: Built-in Widgets, Focus Profiles, Wellbeing, App Lock, Motion, Custom Setups ---

    fun toggleBuiltInWidget(kind: BuiltInWidgetKind) {
        updatePreferences { current ->
            val next = if (kind in current.builtInWidgets) {
                current.builtInWidgets.filterNot { it == kind }
            } else {
                current.builtInWidgets + kind
            }
            current.copy(builtInWidgets = next)
        }
    }

    fun updateQuickNoteText(text: String) {
        updatePreferences(debounced = true) { it.copy(quickNoteText = text.take(400)) }
    }

    fun setFocusProfileMode(mode: FocusProfileMode) {
        updatePreferences { it.copy(focusProfileMode = mode) }
        showToast("Focus Mode: ${mode.label}")
    }

    fun setAutoScheduleFocusMode(enabled: Boolean) {
        updatePreferences { it.copy(autoScheduleFocusMode = enabled) }
        if (enabled) evaluateScheduledFocusProfileIfEnabled()
    }

    fun evaluateScheduledFocusProfileIfEnabled() {
        val current = _preferences.value
        if (!current.autoScheduleFocusMode) return
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val target = when {
            hour in 9..16 -> FocusProfileMode.WORK
            hour >= 22 || hour < 7 -> FocusProfileMode.EVENING
            else -> FocusProfileMode.STANDARD
        }
        if (current.focusProfileMode != target) {
            updatePreferences { it.copy(focusProfileMode = target) }
        }
    }

    fun toggleMindfulPausePackage(packageName: String) {
        updatePreferences { current ->
            val next = if (packageName in current.mindfulPausePackages) {
                current.mindfulPausePackages - packageName
            } else {
                current.mindfulPausePackages + packageName
            }
            current.copy(mindfulPausePackages = next)
        }
    }

    fun toggleLockedPackage(packageName: String) {
        updatePreferences { current ->
            val next = if (packageName in current.lockedPackages) {
                current.lockedPackages - packageName
            } else {
                current.lockedPackages + packageName
            }
            current.copy(lockedPackages = next)
        }
    }

    fun setHomePageTransition(effect: HomePageTransitionEffect) {
        updatePreferences { it.copy(homePageTransition = effect) }
    }

    fun setTimeOfDayWallpaperTint(enabled: Boolean) {
        updatePreferences { it.copy(timeOfDayWallpaperTint = enabled) }
    }

    fun setWallpaperParallaxEnabled(enabled: Boolean) {
        updatePreferences { it.copy(wallpaperParallaxEnabled = enabled) }
    }

    fun setHighContrastMode(enabled: Boolean) {
        updatePreferences { it.copy(highContrastMode = enabled) }
    }

    fun setBackupReminderEnabled(enabled: Boolean) {
        updatePreferences { it.copy(backupReminderEnabled = enabled) }
    }

    fun setAppLanguageTag(tag: String) {
        updatePreferences { it.copy(appLanguageTag = tag.trim()) }
    }

    fun setPerformanceMode(mode: com.example.model.PerformanceMode) {
        updatePreferences { it.copy(performanceMode = mode) }
        val profile = com.example.system.DevicePerformanceHelper.resolveProfile(getApplication(), mode)
        showToast(
            when (mode) {
                com.example.model.PerformanceMode.ULTRA_LITE -> "Ultra-Fast Lite Mode active"
                com.example.model.PerformanceMode.BALANCED -> "Full Visuals enabled"
                com.example.model.PerformanceMode.AUTO -> if (profile.isLiteActive) {
                    "Auto Performance: Lite Mode enabled for this device"
                } else {
                    "Auto Performance: Full speed enabled"
                }
            }
        )
    }

    fun saveCurrentSetupAsCustomPreset(
        name: String,
        phoneDesignId: String,
        messagingDesignId: String,
        contactDesignId: String,
        contactsDesignStyle: ContactsDesignStyle
    ): CustomUserPreset {
        val p = _preferences.value
        val preset = CustomUserPreset(
            id = "custom_${System.currentTimeMillis()}",
            name = name.trim().ifBlank { "My Setup ${p.customUserPresets.size + 1}" },
            createdAtMillis = System.currentTimeMillis(),
            homeDesignTheme = p.homeDesignTheme,
            themeMode = p.themeMode,
            usePureOledBlack = p.usePureOledBlack,
            accentPalette = p.accentPalette,
            displayFont = p.displayFont,
            bodyFont = p.bodyFont,
            iconPackStyle = p.iconPackStyle,
            iconShape = p.iconShape,
            curatedWallpaperId = p.curatedWallpaperId,
            wallpaperDimAlpha = p.wallpaperDimAlpha,
            drawerViewMode = p.drawerViewMode,
            drawerBackgroundMode = p.drawerBackgroundMode,
            dynamicIslandStyle = p.dynamicIslandStyle,
            phoneDesignId = phoneDesignId,
            messagingDesignId = messagingDesignId,
            contactDesignId = contactDesignId,
            contactsDesignStyle = contactsDesignStyle
        )
        updatePreferences { current ->
            current.copy(customUserPresets = (listOf(preset) + current.customUserPresets).take(16))
        }
        showToast("Saved \"${preset.name}\" to My Setups")
        return preset
    }

    fun applyCustomUserPreset(preset: CustomUserPreset) {
        val before = _preferences.value
        autoSaveLayoutSnapshot("Before ${preset.name}", before)
        updatePreferences { current ->
            current.copy(
                homeDesignTheme = preset.homeDesignTheme,
                themeMode = preset.themeMode,
                usePureOledBlack = preset.usePureOledBlack,
                useDynamicColor = false,
                accentPalette = preset.accentPalette,
                displayFont = preset.displayFont,
                bodyFont = preset.bodyFont,
                iconPackStyle = preset.iconPackStyle,
                iconShape = preset.iconShape,
                wallpaperMode = WallpaperMode.THEME_ARTWORK,
                curatedWallpaperId = preset.curatedWallpaperId,
                wallpaperDimAlpha = preset.wallpaperDimAlpha,
                drawerViewMode = preset.drawerViewMode,
                drawerBackgroundMode = preset.drawerBackgroundMode,
                dynamicIslandStyle = preset.dynamicIslandStyle
            )
        }
        triggerUndo("Applied \"${preset.name}\"", before)
    }

    fun importCustomUserPreset(preset: CustomUserPreset, applyImmediately: Boolean) {
        updatePreferences { current ->
            val deduped = current.customUserPresets.filterNot { it.id == preset.id }
            current.copy(customUserPresets = (listOf(preset) + deduped).take(16))
        }
        if (applyImmediately) {
            applyCustomUserPreset(preset)
        } else {
            showToast("Imported \"${preset.name}\" to My Setups")
        }
    }

    fun deleteCustomUserPreset(id: String) {
        val before = _preferences.value
        updatePreferences { current ->
            current.copy(customUserPresets = current.customUserPresets.filterNot { it.id == id })
        }
        triggerUndo("Removed custom setup", before)
    }

    fun buildShareableSetupText(preset: CustomUserPreset): String {
        val wallName = CuratedWallpapers.findById(preset.curatedWallpaperId)?.title ?: preset.homeDesignTheme.title
        val code = com.example.model.PresetShareCodec.encodeCustomPreset(preset)
        return buildString {
            appendLine("QuHome Setup: ${preset.name}")
            appendLine("• Theme: ${preset.homeDesignTheme.title} (${preset.themeMode.label})")
            appendLine("• Wallpaper: $wallName")
            appendLine("• Accent: ${preset.accentPalette.label}")
            appendLine("• Fonts: ${preset.displayFont.label} / ${preset.bodyFont.label}")
            appendLine("• Icons: ${preset.iconPackStyle.label} · ${preset.iconShape.label}")
            appendLine("• Drawer: ${preset.drawerViewMode.label} · Dynamic Island: ${preset.dynamicIslandStyle.label}")
            appendLine()
            appendLine("Import in QuHome → Inspiration Wall → Import:")
            append(code)
        }
    }

    fun importBackupFromUri(
        uri: Uri,
        onCommunicationThemesRestored: ((org.json.JSONObject) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: return@withContext null
                    val prefs = launcherRepository.importBackupJson(raw) ?: return@withContext null
                    val comm = launcherRepository.extractCommunicationThemesFromBackup(raw)
                    prefs to comm
                } catch (_: Exception) {
                    null
                }
            }
            if (result != null) {
                val (imported, commThemes) = result
                val sanitized = sanitizeHomeDuplicates(imported)
                _preferences.value = sanitized
                _activeHomePage.value = sanitized.defaultHomePage.coerceIn(0, (sanitized.homePageCount - 1).coerceAtLeast(0))
                launcherRepository.savePreferences(sanitized)
                syncIconPacks(sanitized)
                if (commThemes != null) {
                    onCommunicationThemesRestored?.invoke(commThemes)
                }
                showToast(if (commThemes != null) "Launcher & communication themes restored" else "Backup restored")
            } else {
                showToast("Invalid QuHome backup file")
            }
        }
    }

    fun setDrawerWallpaperFromUri(uri: Uri) {
        viewModelScope.launch {
            val saved = appRepository.saveWallpaperFromUri(uri)
            if (saved != null) {
                val oldFile = _preferences.value.drawerCustomWallpaperFile
                if (oldFile != null && oldFile != saved.first && oldFile != _preferences.value.customWallpaperFile) {
                    appRepository.deleteWallpaperFile(oldFile)
                }
                _drawerWallpaperBitmap.value = saved.second
                _drawerWallpaperLuminance.value = appRepository.computeBitmapLuminance(saved.second)
                updatePreferences {
                    it.copy(
                        drawerBackgroundMode = com.example.model.DrawerBackgroundMode.CUSTOM_PHOTO,
                        drawerCustomWallpaperFile = saved.first
                    )
                }
                showToast("App drawer wallpaper updated")
            } else {
                showToast("Could not load selected image")
            }
        }
    }

    fun clearDrawerWallpaper() {
        val old = _preferences.value.drawerCustomWallpaperFile
        if (old != null && old != _preferences.value.customWallpaperFile) {
            appRepository.deleteWallpaperFile(old)
        }
        _drawerWallpaperBitmap.value = null
        _drawerWallpaperLuminance.value = null
        updatePreferences {
            it.copy(
                drawerBackgroundMode = com.example.model.DrawerBackgroundMode.THEME_SURFACE,
                drawerCustomWallpaperFile = null
            )
        }
    }

    fun toggleAppHidden(packageName: String) {
        updatePreferences { current ->
            val next = current.hiddenPackages.toMutableSet()
            if (!next.add(packageName)) next.remove(packageName)
            current.copy(hiddenPackages = next)
        }
    }

    fun renameApp(packageName: String, newLabel: String) {
        val clean = newLabel.trim()
        updatePreferences { current ->
            val map = current.customLabels.toMutableMap()
            if (clean.isBlank()) map.remove(packageName) else map[packageName] = clean
            current.copy(customLabels = map)
        }
    }

    fun setAppCategory(packageName: String, category: AppCategory) {
        updatePreferences { current ->
            current.copy(categoryOverrides = current.categoryOverrides + (packageName to category))
        }
    }

    // --- Gestures & System ---

    fun setGestureBinding(trigger: GestureTrigger, action: GestureAction) {
        updatePreferences { current ->
            current.copy(gestureBindings = current.gestureBindings + (trigger to action))
        }
    }

    fun setGestureAppPackage(trigger: GestureTrigger, packageName: String) {
        updatePreferences { current ->
            current.copy(
                gestureBindings = current.gestureBindings + (trigger to GestureAction.LAUNCH_APP),
                gestureAppPackages = current.gestureAppPackages + (trigger to packageName)
            )
        }
    }

    fun setSwipeSensitivity(value: Float) = updatePreferences(debounced = true) { it.copy(swipeSensitivity = value.coerceIn(0.6f, 1.5f)) }
    fun setHapticsEnabled(enabled: Boolean) = updatePreferences { it.copy(hapticsEnabled = enabled) }
    fun setShowNotificationDots(enabled: Boolean) = updatePreferences {
        it.copy(
            showNotificationDots = enabled,
            notificationBadgeStyle = if (!enabled) NotificationBadgeStyle.OFF
            else if (it.notificationBadgeStyle == NotificationBadgeStyle.OFF) NotificationBadgeStyle.NUMBER
            else it.notificationBadgeStyle
        )
    }
    fun setNotificationBadgeStyle(style: NotificationBadgeStyle) = updatePreferences {
        it.copy(notificationBadgeStyle = style, showNotificationDots = style != NotificationBadgeStyle.OFF)
    }

    fun setDynamicIslandEnabled(enabled: Boolean) = updatePreferences {
        it.copy(dynamicIslandEnabled = enabled)
    }

    fun setDynamicIslandShowWhenIdle(show: Boolean) = updatePreferences {
        it.copy(dynamicIslandShowWhenIdle = show)
    }

    fun setDynamicIslandStyle(style: DynamicIslandStyle) = updatePreferences {
        it.copy(dynamicIslandStyle = style)
    }

    fun setDynamicIslandTopOffsetDp(offsetDp: Int) = updatePreferences(debounced = true) {
        it.copy(dynamicIslandTopOffsetDp = offsetDp.coerceIn(0, 28))
    }

    fun resetAllSettings() {
        val current = _preferences.value
        autoSaveLayoutSnapshot("Before Reset", current)
        appRepository.deleteWallpaperFile(current.customWallpaperFile)
        appRepository.deleteWallpaperFile(current.drawerCustomWallpaperFile)
        current.customAppIcons.values.forEach { appRepository.deleteCustomIconFile(it.customImageFile) }
        _wallpaperBitmap.value = null
        _wallpaperLuminance.value = null
        _drawerWallpaperBitmap.value = null
        _drawerWallpaperLuminance.value = null
        viewModelScope.launch {
            launcherRepository.clearAll()
            _preferences.value = LauncherPreferences()
            _activeHomePage.value = 0
            seedDefaultHomeAndDockIfNeeded()
            showToast("Launcher reset to defaults")
        }
    }

    companion object {
        private val UNIT_CONVERSION_REGEX = Regex(
            """^\s*(-?\d+(?:\.\d+)?)\s*([a-zA-Z°]+)\s+(?:to|in)\s+([a-zA-Z°]+)\s*$""",
            RegexOption.IGNORE_CASE
        )

        private val defaultQuickActions = listOf(
            QuickSystemAction(
                id = "wifi",
                title = "Wi-Fi Settings",
                subtitle = "System settings",
                keywords = listOf("wifi", "wi-fi", "network", "internet"),
                settingsAction = Settings.ACTION_WIFI_SETTINGS
            ),
            QuickSystemAction(
                id = "bluetooth",
                title = "Bluetooth",
                subtitle = "Connected devices",
                keywords = listOf("bluetooth", "bt", "headphones"),
                settingsAction = Settings.ACTION_BLUETOOTH_SETTINGS
            ),
            QuickSystemAction(
                id = "display",
                title = "Display & Brightness",
                subtitle = "System settings",
                keywords = listOf("display", "brightness", "screen"),
                settingsAction = Settings.ACTION_DISPLAY_SETTINGS
            ),
            QuickSystemAction(
                id = "themes",
                title = "Wallpaper & Themes",
                subtitle = "QuHome",
                keywords = listOf("theme", "wallpaper", "style"),
                destination = LauncherDestination.THEME_GALLERY
            ),
            QuickSystemAction(
                id = "quhome_phone",
                title = "QuHome Phone & Call Designs",
                subtitle = "Dialer & custom incoming call themes",
                keywords = listOf("phone", "call", "dialer", "keypad", "ring"),
                destination = LauncherDestination.PHONE
            ),
            QuickSystemAction(
                id = "quhome_messages",
                title = "QuHome Messages",
                subtitle = "SMS & custom messaging themes",
                keywords = listOf("messages", "sms", "chat", "text"),
                destination = LauncherDestination.MESSAGES
            ),
            QuickSystemAction(
                id = "quhome_contacts",
                title = "QuHome Contacts",
                subtitle = "Contacts & caller profiles",
                keywords = listOf("contacts", "people", "address"),
                destination = LauncherDestination.CONTACTS
            ),
            QuickSystemAction(
                id = "guided_setup",
                title = "Guided Setup Wizard",
                subtitle = "Defaults, theme preset & privacy setup",
                keywords = listOf("setup", "onboarding", "wizard", "start", "default", "welcome"),
                destination = LauncherDestination.ONBOARDING
            ),
            QuickSystemAction(
                id = "dynamic_island",
                title = "Dynamic Island Studio",
                subtitle = "Music, calls, maps, timers, charging & live activities",
                keywords = listOf("dynamic", "island", "pill", "notch", "music", "timer", "stopwatch", "charging", "face id", "live"),
                destination = LauncherDestination.DYNAMIC_ISLAND
            ),
            QuickSystemAction(
                id = "oem_survival",
                title = "OEM Battery & Autostart Helper",
                subtitle = "Infinix, Tecno, Xiaomi & Android keep-alive",
                keywords = listOf("infinix", "tecno", "xiaomi", "redmi", "poco", "itel", "battery", "autostart", "xos", "hios", "miui", "hyperos", "keep alive"),
                destination = LauncherDestination.OEM_SURVIVAL
            ),
            QuickSystemAction(
                id = "launcher_settings",
                title = "Home Screen Settings",
                subtitle = "QuHome",
                keywords = listOf("settings", "launcher", "grid", "dock", "gestures", "clock"),
                destination = LauncherDestination.SETTINGS
            )
        )

        fun rankApps(
            apps: List<InstalledApp>,
            query: String,
            recentPackages: List<String>
        ): List<InstalledApp> {
            val q = query.trim().lowercase(Locale.getDefault())
            val recentRank = recentPackages.withIndex().associate { it.value to it.index }
            if (q.isEmpty()) {
                return apps.sortedWith(
                    compareBy<InstalledApp> { recentRank[it.packageName] ?: Int.MAX_VALUE }
                        .thenBy { it.displayLabel.lowercase(Locale.getDefault()) }
                )
            }
            return apps.mapNotNull { app ->
                val label = app.displayLabel.lowercase(Locale.getDefault())
                val initials = AppCategorizer.buildInitials(app.displayLabel)
                val pkg = app.packageName.lowercase(Locale.US)
                val score = when {
                    label == q -> 0
                    label.startsWith(q) -> 1
                    initials.startsWith(q) -> 2
                    label.split(' ').any { it.startsWith(q) } -> 3
                    label.contains(q) -> 4
                    pkg.contains(q) -> 5
                    else -> null
                }
                score?.let { app to it }
            }.sortedWith(
                compareBy<Pair<InstalledApp, Int>> { it.second }
                    .thenBy { recentRank[it.first.packageName] ?: Int.MAX_VALUE }
                    .thenBy { it.first.displayLabel.lowercase(Locale.getDefault()) }
            ).map { it.first }
        }

        /**
         * Evaluates offline arithmetic expressions AND quick unit conversions (e.g. "10 km to mi", "72 f to c").
         */
        fun evaluateQuickMath(input: String): String? {
            evaluateUnitConversion(input)?.let { return it }
            val expr = input.trim().replace("×", "*").replace("÷", "/").replace(" ", "")
            if (expr.length < 3 || !expr.any { it == '+' || it == '-' || it == '*' || it == '/' }) return null
            if (!expr.all { it.isDigit() || it in "+-*/.()" }) return null
            return try {
                val value = SimpleMathParser(expr).parse() ?: return null
                if (value.isNaN() || value.isInfinite()) return null
                formatNumber(value)
            } catch (_: Exception) {
                null
            }
        }

        private fun evaluateUnitConversion(input: String): String? {
            val match = UNIT_CONVERSION_REGEX.matchEntire(input) ?: return null
            val amount = match.groupValues[1].toDoubleOrNull() ?: return null
            val from = match.groupValues[2].lowercase(Locale.US).removePrefix("°")
            val to = match.groupValues[3].lowercase(Locale.US).removePrefix("°")

            val result: Pair<Double, String>? = when (from to to) {
                "km" to "mi", "km" to "miles" -> (amount * 0.621371) to "mi"
                "mi" to "km", "miles" to "km" -> (amount * 1.60934) to "km"
                "m" to "ft", "meters" to "ft" -> (amount * 3.28084) to "ft"
                "ft" to "m", "feet" to "m" -> (amount * 0.3048) to "m"
                "cm" to "in", "cm" to "inch" -> (amount / 2.54) to "in"
                "in" to "cm", "inch" to "cm" -> (amount * 2.54) to "cm"
                "kg" to "lb", "kg" to "lbs" -> (amount * 2.20462) to "lb"
                "lb" to "kg", "lbs" to "kg" -> (amount * 0.453592) to "kg"
                "g" to "oz" -> (amount * 0.035274) to "oz"
                "oz" to "g" -> (amount * 28.3495) to "g"
                "l" to "gal", "liters" to "gal" -> (amount * 0.264172) to "gal"
                "gal" to "l" -> (amount * 3.78541) to "L"
                "c" to "f", "celsius" to "f" -> (amount * 9.0 / 5.0 + 32.0) to "°F"
                "f" to "c", "fahrenheit" to "c" -> ((amount - 32.0) * 5.0 / 9.0) to "°C"
                else -> null
            }
            return result?.let { (v, unit) -> "${formatNumber(v)} $unit" }
        }

        private fun formatNumber(value: Double): String {
            return if (value == value.toLong().toDouble()) {
                value.toLong().toString()
            } else {
                DecimalFormat("#.##").format(value)
            }
        }
    }
}

private class SimpleMathParser(private val s: String) {
    private var pos = 0

    fun parse(): Double? {
        val result = parseExpression() ?: return null
        return if (pos == s.length) result else null
    }

    private fun parseExpression(): Double? {
        var left = parseTerm() ?: return null
        while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
            val op = s[pos++]
            val right = parseTerm() ?: return null
            left = if (op == '+') left + right else left - right
        }
        return left
    }

    private fun parseTerm(): Double? {
        var left = parseFactor() ?: return null
        while (pos < s.length && (s[pos] == '*' || s[pos] == '/')) {
            val op = s[pos++]
            val right = parseFactor() ?: return null
            if (op == '/' && right == 0.0) return null
            left = if (op == '*') left * right else left / right
        }
        return left
    }

    private fun parseFactor(): Double? {
        if (pos >= s.length) return null
        if (s[pos] == '-') {
            pos++
            return parseFactor()?.unaryMinus()
        }
        if (s[pos] == '(') {
            pos++
            val inner = parseExpression() ?: return null
            if (pos >= s.length || s[pos] != ')') return null
            pos++
            return inner
        }
        val start = pos
        while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
        if (pos == start) return null
        return s.substring(start, pos).toDoubleOrNull()
    }
}
