package com.example

import android.Manifest
import android.app.Activity
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.model.AppShortcutItem
import com.example.model.BuiltInSuiteApps
import com.example.model.ContactRecord
import com.example.model.CuratedWallpapers
import com.example.model.CustomUserPreset
import com.example.model.DrawerBackgroundMode
import com.example.model.InstalledApp
import com.example.model.LauncherDestination
import com.example.model.LauncherPreferences
import com.example.model.MessageHeaderStyle
import com.example.model.WallpaperMode
import com.example.system.BiometricAuthHelper
import com.example.system.CrashRecoveryGuard
import com.example.system.CrashRecoveryState
import com.example.system.OemBrand
import com.example.system.OemSurvivalHelper
import com.example.ui.components.CrashRecoveryBanner
import com.example.ui.components.DynamicIslandOverlay
import com.example.ui.components.LocalIconPackGeneration
import com.example.ui.components.MindfulPauseDialog
import com.example.ui.components.MiniThemeEditorTab
import com.example.ui.components.PostCallSummaryDialog
import com.example.ui.components.ThemeMiniEditorDialog
import com.example.ui.components.UndoActionSnackbarPill
import com.example.ui.components.rememberDesignIsLight
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.DynamicIslandSettingsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InCallOverlayScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.OemSurvivalScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PhoneDialerScreen
import com.example.ui.screens.RecentCallsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThemeGalleryScreen
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.QuietHomeTheme
import com.example.ui.theme.isLauncherDarkTheme
import com.example.viewmodel.CommunicationViewModel
import com.example.viewmodel.DynamicIslandViewModel
import com.example.viewmodel.LauncherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : ComponentActivity() {

    private enum class CommPhotoTarget {
        PHONE_DESIGN_BG,
        PHONE_DESIGN_AVATAR,
        MSG_DESIGN_BG,
        CONTACT_AVATAR,
        CONTACT_CALL_BG,
        LIVE_CALL_BG,
        LIVE_CALL_AVATAR
    }

    private val viewModel: LauncherViewModel by viewModels()
    private val commViewModel: CommunicationViewModel by viewModels()
    private val dynamicIslandViewModel: DynamicIslandViewModel by viewModels()

    private val appWidgetHostState = mutableStateOf<AppWidgetHost?>(null)
    private val appWidgetManagerState = mutableStateOf<AppWidgetManager?>(null)
    private var isWidgetHostListening: Boolean = false
    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingCustomIconPackage: String? = null
    private var pendingCommPhotoTarget: CommPhotoTarget? = null
    private var pendingCommDesignId: String? = null
    private var pendingCommContact: ContactRecord? = null

    private val currentDestination = mutableStateOf(LauncherDestination.HOME)
    private val systemWallpaperIsBright = mutableStateOf(false)
    private val pendingMindfulPauseLaunch = mutableStateOf<Pair<InstalledApp, Boolean>?>(null)
    private val crashRecoveryState = mutableStateOf(CrashRecoveryState())

    private lateinit var defaultHomeLauncher: ActivityResultLauncher<Intent>
    private lateinit var defaultDialerLauncher: ActivityResultLauncher<Intent>
    private lateinit var commPermissionsLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var commPhotoPicker: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var widgetPickLauncher: ActivityResultLauncher<Intent>
    private lateinit var widgetConfigureLauncher: ActivityResultLauncher<Intent>
    private lateinit var wallpaperPhotoPicker: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var drawerWallpaperPhotoPicker: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var customIconPhotoPicker: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var iconPackImportPicker: ActivityResultLauncher<Array<String>>
    private lateinit var backupExportLauncher: ActivityResultLauncher<String>
    private lateinit var backupImportLauncher: ActivityResultLauncher<Array<String>>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bootRecovery = CrashRecoveryGuard.onActivityStartBoot(this)
        crashRecoveryState.value = bootRecovery
        if (bootRecovery.isSafeModeActive) {
            viewModel.appRepository.clearAllCaches()
        }
        handleIncomingDialIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        registerLaunchers()

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val iconPackGen by viewModel.appRepository.iconPackGeneration.collectAsStateWithLifecycle()
            val detectedBrand = remember { OemSurvivalHelper.detectBrand() }
            val deviceDisplayLabel = remember { OemSurvivalHelper.deviceDisplayLabel() }

            var miniThemeEditorTab by remember { mutableStateOf<MiniThemeEditorTab?>(null) }
            var oemReturnDestination by remember { mutableStateOf(LauncherDestination.SETTINGS) }

            // Narrow clearance flow: only emits when pill visibility or top offset changes,
            // so 1-second timer/stopwatch ticks never recompose HomeScreen or AppDrawerScreen.
            val islandTopClearanceDpFlow = remember {
                combine(dynamicIslandViewModel.uiState, commViewModel.callManager) { di, cm ->
                    val visible = di.isEnabled &&
                        (di.primaryActivity != null || di.showWhenIdle) &&
                        !(cm.isInCall && !di.isCallMinimizedToIsland)
                    if (visible) di.topOffsetDp + 40 else 0
                }.distinctUntilChanged()
            }
            val islandTopClearanceDp by islandTopClearanceDpFlow.collectAsStateWithLifecycle(initialValue = 0)

            LaunchedEffect(
                prefs.dynamicIslandEnabled,
                prefs.dynamicIslandShowWhenIdle,
                prefs.dynamicIslandStyle,
                prefs.dynamicIslandTopOffsetDp
            ) {
                dynamicIslandViewModel.syncPreferences(prefs)
            }

            // Lazily initialize & start AppWidgetHost only when the user actually has widgets on Home
            LaunchedEffect(prefs.hostedWidgets.isNotEmpty()) {
                if (prefs.hostedWidgets.isNotEmpty()) {
                    ensureAppWidgetHost(startListening = true)
                }
            }

            // Query system WallpaperColors asynchronously only when transparent system wallpaper is active
            LaunchedEffect(prefs.wallpaperMode) {
                if (prefs.wallpaperMode == WallpaperMode.SYSTEM_TRANSPARENT) {
                    refreshSystemWallpaperBrightnessAsync()
                }
            }

            // Apply in-app language locale when selected
            LaunchedEffect(prefs.appLanguageTag) {
                applyAppLanguageTag(prefs.appLanguageTag)
            }

            // Evaluate scheduled focus mode on launch
            LaunchedEffect(prefs.autoScheduleFocusMode) {
                viewModel.evaluateScheduledFocusProfileIfEnabled()
            }

            // Mark startup healthy once the UI stays stable for 6 seconds
            LaunchedEffect(Unit) {
                delay(6_000L)
                CrashRecoveryGuard.markLaunchHealthy(this@MainActivity)
            }

            val undoBanner by viewModel.undoBanner.collectAsStateWithLifecycle()
            val layoutSnapshots by viewModel.layoutSnapshots.collectAsStateWithLifecycle()

            ToastCollectorHost()

            QuietHomeTheme(preferences = prefs) {
                val isDark = isLauncherDarkTheme(prefs)
                val destination = currentDestination.value
                val layoutDir = if (prefs.appLanguageTag == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

                StatusBarContrastEffect(
                    destination = destination,
                    prefs = prefs,
                    isDark = isDark
                )

                CompositionLocalProvider(
                    LocalDynamicIslandTopClearance provides islandTopClearanceDp.dp,
                    LocalIconPackGeneration provides iconPackGen,
                    LocalLayoutDirection provides layoutDir
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ActiveDestinationContent(
                            destination = destination,
                            prefs = prefs,
                            detectedBrand = detectedBrand,
                            deviceDisplayLabel = deviceDisplayLabel,
                            oemReturnDestination = oemReturnDestination,
                            onSetOemReturnDestination = { oemReturnDestination = it },
                            onOpenMiniThemeEditor = { miniThemeEditorTab = it }
                        )

                        if (miniThemeEditorTab != null) {
                            MiniThemeEditorHost(
                                startTab = miniThemeEditorTab!!,
                                onDismiss = { miniThemeEditorTab = null }
                            )
                        }

                        pendingMindfulPauseLaunch.value?.let { (app, fromDrawer) ->
                            MindfulPauseDialog(
                                appLabel = app.displayLabel,
                                dailyOpens = prefs.dailyAppLaunches[app.packageName] ?: 0,
                                onProceed = {
                                    pendingMindfulPauseLaunch.value = null
                                    executeDirectLaunch(
                                        app = app,
                                        interceptSystemComm = commViewModel.suiteState.value.interceptSystemPhoneIcons,
                                        fromDrawer = fromDrawer
                                    )
                                },
                                onCancel = { pendingMindfulPauseLaunch.value = null }
                            )
                        }

                        // Non-destructive Crash-Safe Recovery Banner (only visible after repeated rapid startup crashes)
                        CrashRecoveryBanner(
                            state = crashRecoveryState.value,
                            hasSnapshots = layoutSnapshots.isNotEmpty(),
                            onRestoreLatestSnapshot = {
                                viewModel.restoreLatestLayoutSnapshot()
                                CrashRecoveryGuard.clearSafeMode(this@MainActivity)
                                crashRecoveryState.value = CrashRecoveryState()
                            },
                            onClearCacheAndDismiss = {
                                viewModel.clearAppCaches()
                                CrashRecoveryGuard.clearSafeMode(this@MainActivity)
                                crashRecoveryState.value = CrashRecoveryState()
                            },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = islandTopClearanceDp.dp)
                        )

                        // Global 4.5-second Undo pill for Home/Dock/Widget/Preset changes
                        AnimatedVisibility(
                            visible = undoBanner != null,
                            enter = fadeIn() + slideInVertically { it / 2 },
                            exit = fadeOut() + slideOutVertically { it / 2 },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 18.dp)
                        ) {
                            undoBanner?.let { banner ->
                                UndoActionSnackbarPill(
                                    message = banner.message,
                                    onUndo = viewModel::performUndo,
                                    onDismiss = viewModel::dismissUndo
                                )
                            }
                        }

                        DynamicIslandAndCallOverlayHost()
                    }
                }
            }
        }
    }

    @Composable
    private fun ToastCollectorHost() {
        val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
        val commToast by commViewModel.toastMessage.collectAsStateWithLifecycle()

        LaunchedEffect(toastMessage) {
            toastMessage?.let { msg ->
                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                viewModel.consumeToast()
            }
        }
        LaunchedEffect(commToast) {
            commToast?.let { msg ->
                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                commViewModel.consumeToast()
            }
        }
    }

    @Composable
    private fun StatusBarContrastEffect(
        destination: LauncherDestination,
        prefs: LauncherPreferences,
        isDark: Boolean
    ) {
        val useLightIconsOnStatusBar = when (destination) {
            LauncherDestination.HOME -> {
                when (prefs.wallpaperMode) {
                    WallpaperMode.CUSTOM_PHOTO -> {
                        val wallpaperBitmap by viewModel.wallpaperBitmap.collectAsStateWithLifecycle()
                        val wallpaperLuminance by viewModel.wallpaperLuminance.collectAsStateWithLifecycle()
                        if (wallpaperBitmap != null) {
                            val effectiveLum = (wallpaperLuminance ?: 0.35f) * (1f - prefs.wallpaperDimAlpha * 0.7f)
                            effectiveLum <= 0.62f
                        } else {
                            isDark
                        }
                    }
                    WallpaperMode.SYSTEM_TRANSPARENT -> !systemWallpaperIsBright.value
                    WallpaperMode.THEME_ARTWORK -> {
                        CuratedWallpapers.findById(prefs.curatedWallpaperId)?.isDark ?: isDark
                    }
                }
            }
            LauncherDestination.APP_DRAWER -> {
                when (prefs.drawerBackgroundMode) {
                    DrawerBackgroundMode.CUSTOM_PHOTO -> {
                        val drawerBmp by viewModel.drawerWallpaperBitmap.collectAsStateWithLifecycle()
                        val drawerLum by viewModel.drawerWallpaperLuminance.collectAsStateWithLifecycle()
                        if (drawerBmp != null) {
                            val effectiveLum = (drawerLum ?: 0.35f) * (1f - prefs.drawerWallpaperDimAlpha * 0.7f)
                            effectiveLum <= 0.62f
                        } else {
                            isDark
                        }
                    }
                    DrawerBackgroundMode.MATCH_HOME -> when (prefs.wallpaperMode) {
                        WallpaperMode.CUSTOM_PHOTO -> {
                            val wallpaperBitmap by viewModel.wallpaperBitmap.collectAsStateWithLifecycle()
                            val wallpaperLuminance by viewModel.wallpaperLuminance.collectAsStateWithLifecycle()
                            if (wallpaperBitmap != null) {
                                val effectiveLum = (wallpaperLuminance ?: 0.35f) * (1f - prefs.wallpaperDimAlpha * 0.7f)
                                effectiveLum <= 0.62f
                            } else {
                                isDark
                            }
                        }
                        WallpaperMode.SYSTEM_TRANSPARENT -> !systemWallpaperIsBright.value
                        WallpaperMode.THEME_ARTWORK -> {
                            CuratedWallpapers.findById(prefs.curatedWallpaperId)?.isDark ?: isDark
                        }
                    }
                    else -> isDark
                }
            }
            LauncherDestination.PHONE, LauncherDestination.RECENT_CALLS -> {
                val activePhoneDesign by commViewModel.activePhoneDesign.collectAsStateWithLifecycle()
                !rememberDesignIsLight(
                    repository = commViewModel.repository,
                    mode = activePhoneDesign.backgroundMode,
                    primaryColorHex = activePhoneDesign.backgroundColorHex,
                    imageFile = activePhoneDesign.backgroundImageFile,
                    dimAlpha = activePhoneDesign.backgroundDimAlpha
                )
            }
            LauncherDestination.MESSAGES -> {
                val activeMsgDesign by commViewModel.activeMessagingDesign.collectAsStateWithLifecycle()
                val msgCanvasIsLight = rememberDesignIsLight(
                    repository = commViewModel.repository,
                    mode = activeMsgDesign.backgroundMode,
                    primaryColorHex = activeMsgDesign.canvasColorHex,
                    imageFile = activeMsgDesign.backgroundImageFile,
                    dimAlpha = activeMsgDesign.backgroundDimAlpha
                )
                val msgHeaderIsLight = if (activeMsgDesign.headerStyle == MessageHeaderStyle.MINIMAL_LINE) {
                    msgCanvasIsLight
                } else {
                    Color(activeMsgDesign.headerColorHex).luminance() > 0.52f
                }
                !msgHeaderIsLight
            }
            LauncherDestination.CONTACTS -> {
                val activeContactDesign by commViewModel.activeContactDesign.collectAsStateWithLifecycle()
                !(Color(activeContactDesign.headerColorHex).luminance() > 0.52f)
            }
            else -> isDark
        }

        LaunchedEffect(useLightIconsOnStatusBar) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = !useLightIconsOnStatusBar
            controller.isAppearanceLightNavigationBars = !useLightIconsOnStatusBar
        }
    }

    @Composable
    private fun ActiveDestinationContent(
        destination: LauncherDestination,
        prefs: LauncherPreferences,
        detectedBrand: OemBrand,
        deviceDisplayLabel: String,
        oemReturnDestination: LauncherDestination,
        onSetOemReturnDestination: (LauncherDestination) -> Unit,
        onOpenMiniThemeEditor: (MiniThemeEditorTab) -> Unit
    ) {
        when (destination) {
            LauncherDestination.HOME -> {
                val allApps by viewModel.allApps.collectAsStateWithLifecycle()
                val filteredSearchApps by viewModel.filteredSearchApps.collectAsStateWithLifecycle()
                val quickActions by viewModel.quickSystemActions.collectAsStateWithLifecycle()
                val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                val globalSearchOpen by viewModel.globalSearchOpen.collectAsStateWithLifecycle()
                val activePage by viewModel.activeHomePage.collectAsStateWithLifecycle()
                val wallpaperBitmap by viewModel.wallpaperBitmap.collectAsStateWithLifecycle()
                val wallpaperLuminance by viewModel.wallpaperLuminance.collectAsStateWithLifecycle()
                val nextAlarmLabel by viewModel.nextAlarmLabel.collectAsStateWithLifecycle()
                val activeNotificationCounts by viewModel.activeNotificationCounts.collectAsStateWithLifecycle()
                val searchContacts by commViewModel.contacts.collectAsStateWithLifecycle()
                val searchThreads by commViewModel.threads.collectAsStateWithLifecycle()

                LaunchedEffect(globalSearchOpen) {
                    if (globalSearchOpen) commViewModel.ensureLoaded()
                }

                HomeScreen(
                    preferences = prefs,
                    allApps = allApps,
                    filteredSearchApps = filteredSearchApps,
                    quickActions = quickActions,
                    searchQuery = searchQuery,
                    globalSearchOpen = globalSearchOpen,
                    activePage = activePage,
                    wallpaperBitmap = wallpaperBitmap,
                    wallpaperLuminance = wallpaperLuminance,
                    systemWallpaperIsBright = systemWallpaperIsBright.value,
                    nextAlarmLabel = nextAlarmLabel,
                    notificationCounts = activeNotificationCounts,
                    appRepository = viewModel.appRepository,
                    appWidgetHost = appWidgetHostState.value,
                    appWidgetManager = appWidgetManagerState.value,
                    onActivePageChange = viewModel::setActiveHomePage,
                    onAddHomePage = viewModel::addHomePage,
                    onRemoveHomePage = viewModel::removeHomePage,
                    onSetDefaultHomePage = viewModel::setDefaultHomePage,
                    onSearchQueryChange = viewModel::setSearchQuery,
                    onGlobalSearchOpenChange = viewModel::setGlobalSearchOpen,
                    onLaunchApp = { app ->
                        handleLaunchApp(app, commViewModel.suiteState.value.interceptSystemPhoneIcons)
                    },
                    onLaunchAppShortcut = ::handleLaunchAppShortcut,
                    onExecuteQuickAction = { action ->
                        viewModel.executeQuickAction(action) { dest -> currentDestination.value = dest }
                    },
                    onGesture = { trigger ->
                        viewModel.handleGesture(trigger) { dest -> currentDestination.value = dest }
                    },
                    onNavigate = { dest -> currentDestination.value = dest },
                    onPickWallpaperPhoto = ::launchWallpaperPhotoPicker,
                    onRequestAddSystemWidget = ::requestAddSystemWidget,
                    onRemoveSystemWidget = ::removeSystemWidget,
                    onUpdateSystemWidgetGrid = viewModel::updateHostedWidgetGrid,
                    onMoveHomeAppToCell = viewModel::moveHomeAppToCell,
                    onRemoveAppFromHome = viewModel::removeAppFromHome,
                    onMoveFolderToCell = viewModel::moveFolderToCell,
                    onCreateFolderFromApps = viewModel::createFolderFromApps,
                    onAddAppToFolder = viewModel::addAppToFolder,
                    onAddAppsToFolder = viewModel::addAppsToFolder,
                    onRemoveAppFromFolder = viewModel::removeAppFromFolder,
                    onRenameFolder = viewModel::renameFolder,
                    onSetFolderColor = viewModel::setFolderColor,
                    onDeleteFolder = viewModel::deleteFolder,
                    onBatchCreateFolder = viewModel::batchCreateFolder,
                    onBatchMoveAppsToPage = viewModel::batchMoveAppsToPage,
                    onBatchRemoveAppsFromHome = viewModel::batchRemoveAppsFromHome,
                    onResetHomeGridAlignment = viewModel::resetHomeGridAlignment,
                    onAddAppToDock = viewModel::addAppToDock,
                    onMoveHomeAppToDock = viewModel::moveHomeAppToDock,
                    onReorderDockApp = viewModel::reorderDockApp,
                    onMoveDockAppToHome = viewModel::moveDockAppToHome,
                    onMoveDockAppToFolder = viewModel::moveDockAppToFolder,
                    onCreateFolderFromDockAndHomeApp = viewModel::createFolderFromDockAndHomeApp,
                    onRemoveAppFromDock = viewModel::removeAppFromDock,
                    onReplaceDockApp = viewModel::replaceDockApp,
                    onUpdateClockDateStyle = viewModel::updateClockDateStyle,
                    onSetClockDatePosition = viewModel::setClockDatePosition,
                    onSetShowClockHeader = viewModel::setShowClockHeader,
                    onSetClock24Hour = viewModel::setClock24Hour,
                    onSetShowDateOnHome = viewModel::setShowDateOnHome,
                    onPickCustomAppIconPhoto = ::launchCustomAppIconPicker,
                    onSaveCustomAppIcon = viewModel::saveCustomAppIcon,
                    onOpenAppInfo = viewModel.appRepository::openAppInfo,
                    onUninstallApp = viewModel.appRepository::uninstallApp,
                    onLaunchClock = viewModel.appRepository::launchClockApp,
                    onLaunchCalendar = viewModel.appRepository::launchCalendarApp,
                    onNotifyLocked = {
                        viewModel.showToast("Home screen layout is locked. Unlock in Settings.")
                    },
                    onStackWidgets = viewModel::stackWidgets,
                    onUnstackWidget = viewModel::unstackWidget,
                    onConfigureWidget = ::reconfigureSystemWidget,
                    detectedBrandShortName = detectedBrand.shortName,
                    onOpenGuidedSetup = { currentDestination.value = LauncherDestination.ONBOARDING },
                    onDismissSetupBanner = viewModel::dismissHomeSetupCard,
                    contacts = searchContacts,
                    messageThreads = searchThreads,
                    onCallContact = { c ->
                        viewModel.setGlobalSearchOpen(false)
                        commViewModel.startOutgoingCall(c.phoneNumber, c.name, c.id)
                    },
                    onMessageContact = { c ->
                        viewModel.setGlobalSearchOpen(false)
                        commViewModel.setPendingThreadAddress(c.phoneNumber)
                        currentDestination.value = LauncherDestination.MESSAGES
                    },
                    onOpenMessageThread = { thread ->
                        viewModel.setGlobalSearchOpen(false)
                        commViewModel.setPendingThreadAddress(thread.address)
                        currentDestination.value = LauncherDestination.MESSAGES
                    },
                    onUpdateQuickNote = viewModel::updateQuickNoteText,
                    onSelectFocusMode = viewModel::setFocusProfileMode
                )
            }

            LauncherDestination.APP_DRAWER -> {
                LaunchedEffect(Unit) {
                    viewModel.ensureDrawerWallpaperLoaded()
                }
                val allApps by viewModel.allApps.collectAsStateWithLifecycle()
                val activeNotificationCounts by viewModel.activeNotificationCounts.collectAsStateWithLifecycle()
                val wallpaperBitmap by viewModel.wallpaperBitmap.collectAsStateWithLifecycle()
                val wallpaperLuminance by viewModel.wallpaperLuminance.collectAsStateWithLifecycle()
                val drawerWallpaperBitmap by viewModel.drawerWallpaperBitmap.collectAsStateWithLifecycle()
                val drawerWallpaperLuminance by viewModel.drawerWallpaperLuminance.collectAsStateWithLifecycle()
                val isWorkProfilePaused by viewModel.isWorkProfilePaused.collectAsStateWithLifecycle()

                AppDrawerScreen(
                    allApps = allApps,
                    preferences = prefs,
                    notificationCounts = activeNotificationCounts,
                    appRepository = viewModel.appRepository,
                    homeWallpaperBitmap = wallpaperBitmap,
                    homeWallpaperLuminance = wallpaperLuminance,
                    drawerWallpaperBitmap = drawerWallpaperBitmap,
                    drawerWallpaperLuminance = drawerWallpaperLuminance,
                    onBack = { currentDestination.value = LauncherDestination.HOME },
                    onOpenSettings = { currentDestination.value = LauncherDestination.SETTINGS },
                    onLaunchApp = { app ->
                        handleLaunchApp(
                            app = app,
                            interceptSystemComm = commViewModel.suiteState.value.interceptSystemPhoneIcons,
                            fromDrawer = true
                        )
                    },
                    onLaunchAppShortcut = { shortcut ->
                        if (!handleLaunchAppShortcut(shortcut)) {
                            currentDestination.value = LauncherDestination.HOME
                        }
                    },
                    onAddAppToHome = { pkg -> viewModel.addAppToHome(pkg) },
                    onRemoveAppFromHome = viewModel::removeAppFromHome,
                    onToggleHideApp = viewModel::toggleAppHidden,
                    onSetDrawerViewMode = viewModel::setDrawerViewMode,
                    onOpenAppInfo = viewModel.appRepository::openAppInfo,
                    onUninstallApp = viewModel.appRepository::uninstallApp,
                    onPickCustomAppIconPhoto = ::launchCustomAppIconPicker,
                    onSaveCustomAppIcon = viewModel::saveCustomAppIcon,
                    isWorkProfilePaused = isWorkProfilePaused,
                    onToggleWorkProfilePaused = viewModel::toggleWorkProfilePaused,
                    onSetDrawerSortOrder = viewModel::setDrawerSortOrder,
                    onCreateDrawerCustomFolder = viewModel::createDrawerCustomFolder,
                    onUpdateDrawerCustomFolder = viewModel::updateDrawerCustomFolder,
                    onDeleteDrawerCustomFolder = viewModel::deleteDrawerCustomFolder,
                    onRequestBiometricUnlock = ::authenticateForHiddenApps
                )
            }

            LauncherDestination.THEME_GALLERY -> {
                LaunchedEffect(Unit) {
                    viewModel.ensureHomeWallpaperLoaded()
                    commViewModel.ensureSuiteStateLoaded()
                }
                ThemeGalleryScreen(
                    preferences = prefs,
                    onSelectTheme = viewModel::applyThemePreset,
                    onSetWallpaperMode = viewModel::setWallpaperMode,
                    onPickWallpaperPhoto = ::launchWallpaperPhotoPicker,
                    onClearPersonalWallpaper = viewModel::clearPersonalWallpaper,
                    onBack = { currentDestination.value = LauncherDestination.HOME },
                    onApplyFullSuitePreset = { preset ->
                        viewModel.applyFullSuiteHomePreset(
                            preset = preset,
                            includeDrawer = true,
                            customToast = "Applied \"${preset.title}\" across all screens"
                        )
                        commViewModel.applyPresetCommDesigns(
                            phoneDesignId = preset.phoneDesignId,
                            messagingDesignId = preset.messagingDesignId,
                            contactDesignId = preset.contactDesignId,
                            contactsStyle = preset.contactsDesignStyle
                        )
                    },
                    onApplyHomePresetOnly = { preset ->
                        viewModel.applyFullSuiteHomePreset(
                            preset = preset,
                            includeDrawer = true,
                            customToast = "Applied \"${preset.title}\" to Home & Drawer"
                        )
                    },
                    onApplyCommPresetOnly = { preset ->
                        commViewModel.applyPresetCommDesigns(
                            phoneDesignId = preset.phoneDesignId,
                            messagingDesignId = preset.messagingDesignId,
                            contactDesignId = preset.contactDesignId,
                            contactsStyle = preset.contactsDesignStyle,
                            toastMessage = "Applied \"${preset.title}\" to Phone, Messages & Contacts"
                        )
                    },
                    onApplyCuratedWallpaper = viewModel::applyCuratedWallpaper,
                    onSaveCustomPreset = { setupName ->
                        val comm = commViewModel.suiteState.value
                        viewModel.saveCurrentSetupAsCustomPreset(
                            name = setupName,
                            phoneDesignId = comm.activePhoneDesignId,
                            messagingDesignId = comm.activeMessagingDesignId,
                            contactDesignId = comm.activeContactDesignId,
                            contactsDesignStyle = comm.contactsDesignStyle
                        )
                    },
                    onApplyCustomPreset = { preset ->
                        viewModel.applyCustomUserPreset(preset)
                        commViewModel.applyPresetCommDesigns(
                            phoneDesignId = preset.phoneDesignId,
                            messagingDesignId = preset.messagingDesignId,
                            contactDesignId = preset.contactDesignId,
                            contactsStyle = preset.contactsDesignStyle
                        )
                    },
                    onDeleteCustomPreset = viewModel::deleteCustomUserPreset,
                    onShareCustomPreset = ::shareCustomPresetText,
                    onImportCustomPreset = { preset, applyNow ->
                        viewModel.importCustomUserPreset(preset, applyNow)
                        if (applyNow) {
                            commViewModel.applyPresetCommDesigns(
                                phoneDesignId = preset.phoneDesignId,
                                messagingDesignId = preset.messagingDesignId,
                                contactDesignId = preset.contactDesignId,
                                contactsStyle = preset.contactsDesignStyle
                            )
                        }
                    },
                    onSystemSharePresetCode = ::shareRawPresetCode
                )
            }

            LauncherDestination.SETTINGS -> {
                LaunchedEffect(Unit) {
                    viewModel.ensureExternalIconPacksLoaded()
                    viewModel.ensureDrawerWallpaperLoaded()
                    commViewModel.ensureSuiteStateLoaded()
                }
                val allApps by viewModel.allApps.collectAsStateWithLifecycle()
                val externalIconPacks by viewModel.externalIconPacks.collectAsStateWithLifecycle()
                val isDefaultHome by viewModel.isDefaultHome.collectAsStateWithLifecycle()
                val isAccessibilityLockEnabled by viewModel.isAccessibilityLockEnabled.collectAsStateWithLifecycle()
                val isNotificationListenerEnabled by viewModel.isNotificationListenerEnabled.collectAsStateWithLifecycle()
                val isBatteryUnrestricted by viewModel.isBatteryUnrestricted.collectAsStateWithLifecycle()
                val isDefaultDialer by commViewModel.isDefaultDialer.collectAsStateWithLifecycle()
                val commSuite by commViewModel.suiteState.collectAsStateWithLifecycle()
                val wallpaperBitmap by viewModel.wallpaperBitmap.collectAsStateWithLifecycle()
                val layoutSnapshots by viewModel.layoutSnapshots.collectAsStateWithLifecycle()

                SettingsScreen(
                    preferences = prefs,
                    allApps = allApps,
                    externalIconPacks = externalIconPacks,
                    appRepository = viewModel.appRepository,
                    isDefaultHome = isDefaultHome,
                    isAccessibilityLockEnabled = isAccessibilityLockEnabled,
                    isNotificationListenerEnabled = isNotificationListenerEnabled,
                    onBack = { currentDestination.value = LauncherDestination.HOME },
                    onRequestDefaultHome = ::requestDefaultHomePicker,
                    onOpenThemeGallery = { currentDestination.value = LauncherDestination.THEME_GALLERY },
                    onSetHomeGrid = viewModel::setHomeGrid,
                    onSetLockHomeLayout = viewModel::setLockHomeLayout,
                    onSetIconPackStyle = viewModel::setIconPackStyle,
                    onSetIconShape = viewModel::setIconShape,
                    onSetIconSizeDp = viewModel::setIconSizeDp,
                    onSetShowHomeIconLabels = viewModel::setShowHomeIconLabels,
                    onSetShowClockHeader = viewModel::setShowClockHeader,
                    onSetClock24Hour = viewModel::setClock24Hour,
                    onSetShowDateOnHome = viewModel::setShowDateOnHome,
                    onUpdateClockDateStyle = viewModel::updateClockDateStyle,
                    onSetClockDatePosition = viewModel::setClockDatePosition,
                    onSetShowHomeBottomDock = viewModel::setShowHomeBottomDock,
                    onSetSearchBarPosition = viewModel::setSearchBarPosition,
                    onSelectExternalIconPack = viewModel::selectExternalIconPack,
                    onSelectImportedIconPack = viewModel::selectImportedIconPack,
                    onImportIconPack = ::launchIconPackPicker,
                    onDeleteImportedIconPack = viewModel::deleteImportedIconPack,
                    onSetDrawerViewMode = viewModel::setDrawerViewMode,
                    onSetDrawerGridScrollDirection = viewModel::setDrawerGridScrollDirection,
                    onSetDrawerListScrollDirection = viewModel::setDrawerListScrollDirection,
                    onSetDrawerFoldersScrollDirection = viewModel::setDrawerFoldersScrollDirection,
                    onSetDrawerShowLayoutSwitcher = viewModel::setDrawerShowLayoutSwitcher,
                    onSetDrawerShowMainApps = viewModel::setDrawerShowMainApps,
                    onSetDrawerGrid = viewModel::setDrawerGrid,
                    onSetDrawerSearchBarPosition = viewModel::setDrawerSearchBarPosition,
                    onSetDrawerShowRecentApps = viewModel::setDrawerShowRecentApps,
                    onSetDrawerRecentCount = viewModel::setDrawerRecentCount,
                    onSetDrawerRecentColumns = viewModel::setDrawerRecentColumns,
                    onSetDrawerShowFrequentApps = viewModel::setDrawerShowFrequentApps,
                    onSetDrawerFrequentCount = viewModel::setDrawerFrequentCount,
                    onSetDrawerFrequentColumns = viewModel::setDrawerFrequentColumns,
                    onSetDrawerAutoOpenKeyboard = viewModel::setDrawerAutoOpenKeyboard,
                    onSetDrawerBackgroundMode = viewModel::setDrawerBackgroundMode,
                    onPickDrawerWallpaperPhoto = ::launchDrawerWallpaperPicker,
                    onClearDrawerWallpaper = viewModel::clearDrawerWallpaper,
                    onSetDrawerWallpaperDimAlpha = viewModel::setDrawerWallpaperDimAlpha,
                    onSetDrawerWallpaperBlurDp = viewModel::setDrawerWallpaperBlurDp,
                    onToggleAppHidden = viewModel::toggleAppHidden,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetUsePureOledBlack = viewModel::setUsePureOledBlack,
                    onSetUseDynamicColor = viewModel::setUseDynamicColor,
                    onSetAccentPalette = viewModel::setAccentPalette,
                    onSetDisplayFont = viewModel::setDisplayFont,
                    onSetWallpaperDimAlpha = viewModel::setWallpaperDimAlpha,
                    onSetWallpaperBlurDp = viewModel::setWallpaperBlurDp,
                    onSetGestureBinding = viewModel::setGestureBinding,
                    onSetGestureAppPackage = viewModel::setGestureAppPackage,
                    onSetSwipeSensitivity = viewModel::setSwipeSensitivity,
                    onSetHapticsEnabled = viewModel::setHapticsEnabled,
                    onSetNotificationBadgeStyle = viewModel::setNotificationBadgeStyle,
                    onOpenNotificationAccessSettings = viewModel.appRepository::openNotificationListenerSettings,
                    onOpenAccessibilitySettings = viewModel.appRepository::openAccessibilitySettings,
                    onAlignHomeGrid = { viewModel.resetHomeGridAlignment() },
                    onResetAllSettings = viewModel::resetAllSettings,
                    onSetDrawerSortOrder = viewModel::setDrawerSortOrder,
                    onSetRequireBiometricForHiddenApps = viewModel::setRequireBiometricForHiddenApps,
                    onRequestBiometricUnlock = ::authenticateForHiddenApps,
                    onExportBackup = ::launchBackupExport,
                    onImportBackup = ::launchBackupImport,
                    isDefaultDialer = isDefaultDialer,
                    interceptSystemPhoneIcons = commSuite.interceptSystemPhoneIcons,
                    onRequestDefaultDialer = ::requestDefaultDialerRole,
                    onSetInterceptSystemPhoneIcons = commViewModel::setInterceptSystemPhoneIcons,
                    onOpenPhoneSuite = { currentDestination.value = LauncherDestination.PHONE },
                    onOpenRecentCallsSuite = { currentDestination.value = LauncherDestination.RECENT_CALLS },
                    onOpenMessagesSuite = { currentDestination.value = LauncherDestination.MESSAGES },
                    onOpenContactsSuite = { currentDestination.value = LauncherDestination.CONTACTS },
                    onOpenMiniThemeEditor = { onOpenMiniThemeEditor(MiniThemeEditorTab.INCOMING_CALL) },
                    onClearLocalCommLogs = commViewModel::clearAllLocalInteractionLogs,
                    isBatteryUnrestricted = isBatteryUnrestricted,
                    detectedBrandShortName = detectedBrand.shortName,
                    onOpenOnboarding = { currentDestination.value = LauncherDestination.ONBOARDING },
                    onOpenOemSurvival = {
                        onSetOemReturnDestination(LauncherDestination.SETTINGS)
                        currentDestination.value = LauncherDestination.OEM_SURVIVAL
                    },
                    onOpenDynamicIsland = { currentDestination.value = LauncherDestination.DYNAMIC_ISLAND },
                    onSetDynamicIslandEnabled = viewModel::setDynamicIslandEnabled,
                    onSetBodyFont = viewModel::setBodyFont,
                    onSetTextScale = viewModel::setTextScale,
                    wallpaperBitmap = wallpaperBitmap,
                    onToggleBuiltInWidget = viewModel::toggleBuiltInWidget,
                    onSetFocusProfileMode = viewModel::setFocusProfileMode,
                    onSetAutoScheduleFocusMode = viewModel::setAutoScheduleFocusMode,
                    onToggleMindfulPausePackage = viewModel::toggleMindfulPausePackage,
                    onToggleLockedPackage = viewModel::toggleLockedPackage,
                    onSetHomePageTransition = viewModel::setHomePageTransition,
                    onSetTimeOfDayWallpaperTint = viewModel::setTimeOfDayWallpaperTint,
                    onSetWallpaperParallaxEnabled = viewModel::setWallpaperParallaxEnabled,
                    onSetHighContrastMode = viewModel::setHighContrastMode,
                    onSetBackupReminderEnabled = viewModel::setBackupReminderEnabled,
                    onSetAppLanguageTag = { tag ->
                        viewModel.setAppLanguageTag(tag)
                        applyAppLanguageTag(tag)
                    },
                    onSetPerformanceMode = viewModel::setPerformanceMode,
                    layoutSnapshots = layoutSnapshots,
                    onClearCaches = { viewModel.clearAppCaches() },
                    onSaveLayoutSnapshot = { viewModel.saveLayoutSnapshot("Saved Setup") },
                    onRestoreLayoutSnapshot = { id -> viewModel.restoreLayoutSnapshot(id) },
                    onDeleteLayoutSnapshot = viewModel::deleteLayoutSnapshot,
                    quickDeclineMessages = commSuite.quickDeclineMessages,
                    onAddQuickDeclineMessage = commViewModel::addQuickDeclineMessage,
                    onRemoveQuickDeclineMessage = commViewModel::removeQuickDeclineMessage,
                    onResetQuickDeclineMessages = commViewModel::resetQuickDeclineMessages
                )
            }

            LauncherDestination.PHONE -> {
                LaunchedEffect(Unit) { commViewModel.ensureLoaded() }
                val commSuite by commViewModel.suiteState.collectAsStateWithLifecycle()
                val activePhoneDesign by commViewModel.activePhoneDesign.collectAsStateWithLifecycle()
                val contacts by commViewModel.contacts.collectAsStateWithLifecycle()
                val callLogs by commViewModel.callLogs.collectAsStateWithLifecycle()
                val isDefaultDialer by commViewModel.isDefaultDialer.collectAsStateWithLifecycle()
                val hasCallLogPerm by commViewModel.hasCallLogPermission.collectAsStateWithLifecycle()
                val pendingDialerNum by commViewModel.pendingDialerNumber.collectAsStateWithLifecycle()

                PhoneDialerScreen(
                    design = activePhoneDesign,
                    allDesigns = commSuite.phoneDesigns,
                    contacts = contacts,
                    callLogs = callLogs,
                    repository = commViewModel.repository,
                    isDefaultDialer = isDefaultDialer,
                    hasCallLogPermission = hasCallLogPerm,
                    initialNumber = pendingDialerNum,
                    onConsumeInitialNumber = { commViewModel.setPendingDialerNumber(null) },
                    onBack = { currentDestination.value = LauncherDestination.HOME },
                    onPlaceCall = { number, name, cid -> commViewModel.startOutgoingCall(number, name, cid) },
                    onPreviewIncomingCall = { c -> commViewModel.triggerIncomingCallPreview(c) },
                    onOpenContacts = { currentDestination.value = LauncherDestination.CONTACTS },
                    onOpenMessagesForNumber = { number ->
                        commViewModel.setPendingThreadAddress(number)
                        currentDestination.value = LauncherDestination.MESSAGES
                    },
                    onSaveQuickContact = { number ->
                        commViewModel.saveContact(null, number, number, "", "Saved from Dialer", false)
                        currentDestination.value = LauncherDestination.CONTACTS
                    },
                    onRequestDefaultDialer = ::requestDefaultDialerRole,
                    onRequestPhonePermissions = ::requestPhonePermissions,
                    onSelectDesign = commViewModel::selectPhoneDesign,
                    onSaveDesign = { d -> commViewModel.savePhoneDesign(d) },
                    onCreateDesign = { tpl -> commViewModel.createNewPhoneDesignFrom(tpl) },
                    onDeleteDesign = commViewModel::deletePhoneDesign,
                    onRestoreDefaultDesigns = commViewModel::restoreDefaultPhoneDesigns,
                    onPickDesignBackground = { id -> launchCommPhotoPicker(CommPhotoTarget.PHONE_DESIGN_BG, designId = id) },
                    onPickDesignAvatar = { id -> launchCommPhotoPicker(CommPhotoTarget.PHONE_DESIGN_AVATAR, designId = id) },
                    onOpenRecentCallsScreen = { currentDestination.value = LauncherDestination.RECENT_CALLS },
                    onOpenMiniThemeEditor = { onOpenMiniThemeEditor(MiniThemeEditorTab.INCOMING_CALL) },
                    speedDialMap = commSuite.speedDialMap,
                    selectedSimSlot = commSuite.selectedSimSlot,
                    onSetSpeedDial = commViewModel::setSpeedDial,
                    onSelectSimSlot = commViewModel::setSelectedSimSlot
                )
            }

            LauncherDestination.RECENT_CALLS -> {
                LaunchedEffect(Unit) { commViewModel.ensureLoaded() }
                val commSuite by commViewModel.suiteState.collectAsStateWithLifecycle()
                val activePhoneDesign by commViewModel.activePhoneDesign.collectAsStateWithLifecycle()
                val contacts by commViewModel.contacts.collectAsStateWithLifecycle()
                val callLogs by commViewModel.callLogs.collectAsStateWithLifecycle()
                val hasCallLogPerm by commViewModel.hasCallLogPermission.collectAsStateWithLifecycle()

                RecentCallsScreen(
                    callLogs = callLogs,
                    contacts = contacts,
                    activePhoneDesign = activePhoneDesign,
                    allPhoneDesigns = commSuite.phoneDesigns,
                    repository = commViewModel.repository,
                    hasCallLogPermission = hasCallLogPerm,
                    onBack = { currentDestination.value = LauncherDestination.PHONE },
                    onTriggerCall = { number, name, cid -> commViewModel.startOutgoingCall(number, name, cid) },
                    onPreviewIncomingCall = { contact, designOverride ->
                        commViewModel.triggerIncomingCallPreview(contact, designOverride)
                    },
                    onOpenMessage = { number ->
                        commViewModel.setPendingThreadAddress(number)
                        currentDestination.value = LauncherDestination.MESSAGES
                    },
                    onOpenDialer = { currentDestination.value = LauncherDestination.PHONE },
                    onOpenMiniThemeEditor = { onOpenMiniThemeEditor(MiniThemeEditorTab.INCOMING_CALL) },
                    onDeleteLocalLog = commViewModel::deleteCallLog,
                    onClearLocalLogs = commViewModel::clearLocalCallLogs,
                    onRequestCallLogPermission = ::requestPhonePermissions,
                    blockedNumbers = commSuite.blockedNumbers,
                    silenceUnknownCallers = commSuite.silenceUnknownCallers,
                    onToggleBlockNumber = commViewModel::toggleBlockNumber,
                    onSetSilenceUnknownCallers = commViewModel::setSilenceUnknownCallers
                )
            }

            LauncherDestination.MESSAGES -> {
                LaunchedEffect(Unit) { commViewModel.ensureLoaded() }
                val commSuite by commViewModel.suiteState.collectAsStateWithLifecycle()
                val activeMsgDesign by commViewModel.activeMessagingDesign.collectAsStateWithLifecycle()
                val msgThreads by commViewModel.threads.collectAsStateWithLifecycle()
                val msgsByThread by commViewModel.messagesByThread.collectAsStateWithLifecycle()
                val contacts by commViewModel.contacts.collectAsStateWithLifecycle()
                val hasSmsPerm by commViewModel.hasSmsPermission.collectAsStateWithLifecycle()
                val pendingThreadAddress by commViewModel.pendingOpenThreadAddress.collectAsStateWithLifecycle()

                MessagesScreen(
                    design = activeMsgDesign,
                    allDesigns = commSuite.messagingDesigns,
                    threads = msgThreads,
                    messagesByThread = msgsByThread,
                    contacts = contacts,
                    repository = commViewModel.repository,
                    hasSmsPermission = hasSmsPerm,
                    initialThreadAddress = pendingThreadAddress,
                    onConsumeInitialThreadAddress = { commViewModel.setPendingThreadAddress(null) },
                    onBack = { currentDestination.value = LauncherDestination.HOME },
                    onOpenPhone = { currentDestination.value = LauncherDestination.PHONE },
                    onOpenContacts = { currentDestination.value = LauncherDestination.CONTACTS },
                    onCallContact = { num, name, cid -> commViewModel.startOutgoingCall(num, name, cid) },
                    onSendMessage = commViewModel::sendMessage,
                    onDeleteThread = commViewModel::deleteThread,
                    onRequestSmsPermission = ::requestSmsPermissions,
                    onSelectDesign = commViewModel::selectMessagingDesign,
                    onSaveDesign = { d -> commViewModel.saveMessagingDesign(d) },
                    onCreateDesign = { tpl -> commViewModel.createNewMessagingDesignFrom(tpl) },
                    onDeleteDesign = commViewModel::deleteMessagingDesign,
                    onRestoreDefaultDesigns = commViewModel::restoreDefaultMessagingDesigns,
                    onPickDesignBackground = { id -> launchCommPhotoPicker(CommPhotoTarget.MSG_DESIGN_BG, designId = id) },
                    scheduledMessages = commSuite.scheduledMessages,
                    onTogglePinThread = commViewModel::togglePinThread,
                    onScheduleMessage = commViewModel::scheduleMessage,
                    onCancelScheduledMessage = commViewModel::cancelScheduledMessage,
                    onSendScheduledNow = commViewModel::sendScheduledMessageNow
                )
            }

            LauncherDestination.CONTACTS -> {
                LaunchedEffect(Unit) { commViewModel.ensureLoaded() }
                val commSuite by commViewModel.suiteState.collectAsStateWithLifecycle()
                val activeContactDesign by commViewModel.activeContactDesign.collectAsStateWithLifecycle()
                val contacts by commViewModel.contacts.collectAsStateWithLifecycle()
                val hasContactsPerm by commViewModel.hasContactsPermission.collectAsStateWithLifecycle()

                ContactsScreen(
                    contacts = contacts,
                    style = commSuite.contactsDesignStyle,
                    phoneDesigns = commSuite.phoneDesigns,
                    repository = commViewModel.repository,
                    hasContactsPermission = hasContactsPerm,
                    onBack = { currentDestination.value = LauncherDestination.HOME },
                    onSelectStyle = commViewModel::setContactsDesignStyle,
                    onCallContact = { c -> commViewModel.startOutgoingCall(c.phoneNumber, c.name, c.id) },
                    onPreviewIncomingCall = { c -> commViewModel.triggerIncomingCallPreview(c) },
                    onMessageContact = { c ->
                        commViewModel.setPendingThreadAddress(c.phoneNumber)
                        currentDestination.value = LauncherDestination.MESSAGES
                    },
                    onSaveContact = { id, n, p, e, s, fav ->
                        commViewModel.saveContact(id, n, p, e, s, fav)
                    },
                    onToggleFavorite = commViewModel::toggleFavoriteContact,
                    onPickContactAvatar = { c -> launchCommPhotoPicker(CommPhotoTarget.CONTACT_AVATAR, contact = c) },
                    onPickContactCallBackground = { c -> launchCommPhotoPicker(CommPhotoTarget.CONTACT_CALL_BG, contact = c) },
                    onSetContactCallDesign = commViewModel::setContactCallDesign,
                    onDeleteContact = commViewModel::deleteContact,
                    onRequestContactsPermission = ::requestContactsPermissions,
                    activeContactDesign = activeContactDesign,
                    allContactDesigns = commSuite.contactDisplayDesigns,
                    messagingDesigns = commSuite.messagingDesigns,
                    onSelectContactDesign = commViewModel::selectContactDesign,
                    onSaveContactDesign = { d -> commViewModel.saveContactDesign(d) },
                    onCreateContactDesign = { tpl -> commViewModel.createNewContactDesignFrom(tpl) },
                    onDeleteContactDesign = commViewModel::deleteContactDesign,
                    onRestoreDefaultContactDesigns = commViewModel::restoreDefaultContactDesigns,
                    onSetContactMessageDesign = commViewModel::setContactMessageDesign,
                    onSetContactDisplayDesign = commViewModel::setContactDisplayDesign
                )
            }

            LauncherDestination.ONBOARDING -> {
                LaunchedEffect(Unit) { commViewModel.ensureLoaded() }
                val commSuite by commViewModel.suiteState.collectAsStateWithLifecycle()
                val isDefaultHome by viewModel.isDefaultHome.collectAsStateWithLifecycle()
                val isDefaultDialer by commViewModel.isDefaultDialer.collectAsStateWithLifecycle()
                val isBatteryUnrestricted by viewModel.isBatteryUnrestricted.collectAsStateWithLifecycle()
                val hasContactsPerm by commViewModel.hasContactsPermission.collectAsStateWithLifecycle()
                val hasCallLogPerm by commViewModel.hasCallLogPermission.collectAsStateWithLifecycle()
                val hasSmsPerm by commViewModel.hasSmsPermission.collectAsStateWithLifecycle()
                val isNotificationListenerEnabled by viewModel.isNotificationListenerEnabled.collectAsStateWithLifecycle()

                OnboardingScreen(
                    selectedHomeTheme = prefs.homeDesignTheme,
                    phoneDesigns = commSuite.phoneDesigns,
                    activePhoneDesignId = commSuite.activePhoneDesignId,
                    detectedBrand = detectedBrand,
                    deviceDisplayLabel = deviceDisplayLabel,
                    isDefaultHome = isDefaultHome,
                    isDefaultDialer = isDefaultDialer,
                    isBatteryUnrestricted = isBatteryUnrestricted,
                    hasContactsPermission = hasContactsPerm,
                    hasCallLogPermission = hasCallLogPerm,
                    hasSmsPermission = hasSmsPerm,
                    isNotificationListenerEnabled = isNotificationListenerEnabled,
                    onSelectHomeTheme = viewModel::applyThemePreset,
                    onSelectPhoneDesign = commViewModel::selectPhoneDesign,
                    onRequestDefaultHome = ::requestDefaultHomePicker,
                    onRequestDefaultDialer = ::requestDefaultDialerRole,
                    onOpenOemSurvivalHelper = {
                        onSetOemReturnDestination(LauncherDestination.ONBOARDING)
                        currentDestination.value = LauncherDestination.OEM_SURVIVAL
                    },
                    onOpenBatterySettings = {
                        OemSurvivalHelper.openBatteryOptimizationSettings(this@MainActivity)
                    },
                    onOpenOemAutostart = {
                        OemSurvivalHelper.openOemAutostartSettings(this@MainActivity, detectedBrand)
                    },
                    onRequestPhonePermissions = ::requestPhonePermissions,
                    onRequestContactsPermissions = ::requestContactsPermissions,
                    onRequestSmsPermissions = ::requestSmsPermissions,
                    onOpenNotificationAccessSettings = viewModel.appRepository::openNotificationListenerSettings,
                    onComplete = {
                        viewModel.completeOnboarding()
                        currentDestination.value = LauncherDestination.HOME
                    },
                    onSkip = {
                        viewModel.dismissHomeSetupCard()
                        currentDestination.value = LauncherDestination.HOME
                    }
                )
            }

            LauncherDestination.OEM_SURVIVAL -> {
                LaunchedEffect(Unit) { commViewModel.ensureLoaded() }
                val isDefaultHome by viewModel.isDefaultHome.collectAsStateWithLifecycle()
                val isDefaultDialer by commViewModel.isDefaultDialer.collectAsStateWithLifecycle()
                val isBatteryUnrestricted by viewModel.isBatteryUnrestricted.collectAsStateWithLifecycle()

                OemSurvivalScreen(
                    detectedBrand = detectedBrand,
                    deviceDisplayLabel = deviceDisplayLabel,
                    isDefaultHome = isDefaultHome,
                    isDefaultDialer = isDefaultDialer,
                    isBatteryUnrestricted = isBatteryUnrestricted,
                    completedSteps = prefs.completedOemSteps,
                    onToggleStepCompleted = viewModel::toggleOemStepCompleted,
                    onRequestDefaultHome = ::requestDefaultHomePicker,
                    onRequestDefaultDialer = ::requestDefaultDialerRole,
                    onOpenOemAutostart = { brand ->
                        OemSurvivalHelper.openOemAutostartSettings(this@MainActivity, brand)
                    },
                    onOpenBatterySettings = {
                        OemSurvivalHelper.openBatteryOptimizationSettings(this@MainActivity)
                    },
                    onOpenAppInfo = {
                        OemSurvivalHelper.openAppInfoSettings(this@MainActivity)
                    },
                    onPreviewIncomingCall = {
                        commViewModel.triggerIncomingCallPreview(commViewModel.contacts.value.firstOrNull())
                    },
                    onBack = { currentDestination.value = oemReturnDestination }
                )
            }

            LauncherDestination.DYNAMIC_ISLAND -> {
                val dynamicIslandState by dynamicIslandViewModel.uiState.collectAsStateWithLifecycle()

                DynamicIslandSettingsScreen(
                    state = dynamicIslandState,
                    onBack = { currentDestination.value = LauncherDestination.SETTINGS },
                    onSetEnabled = viewModel::setDynamicIslandEnabled,
                    onSetShowWhenIdle = viewModel::setDynamicIslandShowWhenIdle,
                    onSetStyle = viewModel::setDynamicIslandStyle,
                    onSetTopOffsetDp = viewModel::setDynamicIslandTopOffsetDp,
                    onOpenNotificationAccessSettings = viewModel.appRepository::openNotificationListenerSettings,
                    onStartTimerMinutes = { mins -> dynamicIslandViewModel.startCountdownTimer(mins) },
                    onStartStopwatch = dynamicIslandViewModel::startStopwatch,
                    onTogglePreviewMusic = dynamicIslandViewModel::togglePreviewMusic,
                    onTriggerCallPreviewToIsland = {
                        commViewModel.ensureSuiteStateLoaded()
                        commViewModel.triggerIncomingCallPreview(commViewModel.contacts.value.firstOrNull())
                        commViewModel.answerActiveCall()
                        dynamicIslandViewModel.minimizeCallToIsland()
                    },
                    onTogglePreviewNavigation = dynamicIslandViewModel::togglePreviewNavigation,
                    onTriggerChargingPreview = dynamicIslandViewModel::triggerChargingBannerPreview,
                    onTriggerFaceIdPreview = dynamicIslandViewModel::triggerFaceIdPreview,
                    onTogglePreviewLiveActivity = dynamicIslandViewModel::togglePreviewLiveActivity,
                    onActivateDualActivityShowcase = dynamicIslandViewModel::activateDualActivityShowcase,
                    onClearAllPreviews = dynamicIslandViewModel::clearAllPreviews
                )
            }
        }
    }

    @Composable
    private fun MiniThemeEditorHost(
        startTab: MiniThemeEditorTab,
        onDismiss: () -> Unit
    ) {
        LaunchedEffect(Unit) { commViewModel.ensureSuiteStateLoaded() }
        val activePhoneDesign by commViewModel.activePhoneDesign.collectAsStateWithLifecycle()
        val activeMsgDesign by commViewModel.activeMessagingDesign.collectAsStateWithLifecycle()

        ThemeMiniEditorDialog(
            initialTab = startTab,
            baseCallDesign = activePhoneDesign,
            baseMessagingDesign = activeMsgDesign,
            repository = commViewModel.repository,
            onDismiss = onDismiss,
            onSaveCallTheme = { d -> commViewModel.savePhoneDesign(d, setActive = true) },
            onSaveMessagingTheme = { d -> commViewModel.saveMessagingDesign(d, setActive = true) },
            onPreviewCallTheme = { d ->
                commViewModel.triggerIncomingCallPreview(commViewModel.contacts.value.firstOrNull(), designIdOverride = d.id)
            }
        )
    }

    @Composable
    private fun DynamicIslandAndCallOverlayHost() {
        val dynamicIslandState by dynamicIslandViewModel.uiState.collectAsStateWithLifecycle()
        val callManager by commViewModel.callManager.collectAsStateWithLifecycle()
        val commSuite by commViewModel.suiteState.collectAsStateWithLifecycle()
        val postCallSummary by commViewModel.postCallSummary.collectAsStateWithLifecycle()

        LaunchedEffect(callManager.activeCall) {
            dynamicIslandViewModel.syncActiveCall(callManager.activeCall)
        }

        // Persistent Floating Dynamic Island Overlay (hidden only while full-screen call UI is open)
        if (!(callManager.isInCall && !dynamicIslandState.isCallMinimizedToIsland)) {
            DynamicIslandOverlay(
                state = dynamicIslandState,
                onTapIdle = dynamicIslandViewModel::onTapIdlePill,
                onTapPrimary = dynamicIslandViewModel::onTapPrimaryPill,
                onLongPressPrimary = dynamicIslandViewModel::onLongPressPrimaryPill,
                onTapSecondary = dynamicIslandViewModel::onTapSecondaryBubble,
                onLongPressSecondary = dynamicIslandViewModel::onLongPressSecondaryBubble,
                onCollapse = dynamicIslandViewModel::collapseIsland,
                onSelectActivity = dynamicIslandViewModel::selectExpandedActivity,
                onDismissActivity = dynamicIslandViewModel::dismissActivity,
                onOpenSourceApp = { act ->
                    if (!dynamicIslandViewModel.openSourceApp(act)) {
                        viewModel.showToast("Activity app is not installed on this device")
                    }
                },
                onMusicTogglePlayPause = dynamicIslandViewModel::toggleMusicPlayPause,
                onMusicNext = dynamicIslandViewModel::skipMusicNext,
                onMusicPrevious = dynamicIslandViewModel::skipMusicPrevious,
                onReturnToCall = dynamicIslandViewModel::restoreCallFromIsland,
                onToggleCallMute = commViewModel::toggleCallMute,
                onToggleCallSpeaker = commViewModel::toggleCallSpeaker,
                onEndCall = commViewModel::declineOrEndActiveCall,
                onStartTimerMinutes = { mins -> dynamicIslandViewModel.startCountdownTimer(mins) },
                onStartStopwatch = dynamicIslandViewModel::startStopwatch,
                onToggleTimerRunning = dynamicIslandViewModel::toggleTimerRunning,
                onAddOneMinuteTimer = dynamicIslandViewModel::addOneMinuteToTimer,
                onRecordStopwatchLap = dynamicIslandViewModel::recordStopwatchLap,
                onStopTimer = dynamicIslandViewModel::stopBuiltInTimer,
                onOpenIslandStudio = { currentDestination.value = LauncherDestination.DYNAMIC_ISLAND }
            )
        }

        // Full-screen Incoming / Active Call Screen Overlay powered by CallManager
        if (callManager.isInCall && !dynamicIslandState.isCallMinimizedToIsland) {
            InCallOverlayScreen(
                callManager = callManager,
                repository = commViewModel.repository,
                onAnswer = commViewModel::answerActiveCall,
                onDeclineOrEnd = commViewModel::declineOrEndActiveCall,
                onToggleMute = commViewModel::toggleCallMute,
                onToggleSpeaker = commViewModel::toggleCallSpeaker,
                onToggleHold = commViewModel::toggleCallHold,
                onToggleRecord = commViewModel::toggleCallRecord,
                onToggleKeypad = commViewModel::toggleCallKeypad,
                onPressDtmf = commViewModel::pressCallDtmf,
                onPickLiveBackground = { launchCommPhotoPicker(CommPhotoTarget.LIVE_CALL_BG) },
                onPickLiveAvatar = { launchCommPhotoPicker(CommPhotoTarget.LIVE_CALL_AVATAR) },
                onSwitchDesign = commViewModel::switchActiveCallDesign,
                onMinimizeToIsland = dynamicIslandViewModel::minimizeCallToIsland,
                quickDeclineMessages = commSuite.quickDeclineMessages,
                onDeclineWithSms = commViewModel::declineCallWithQuickSms
            )
        }

        // Dismissible Post-Call Summary Card after call ends
        postCallSummary?.let { summary ->
            val normNum = commViewModel.repository.normalizePhoneKey(summary.phoneNumber)
            val isBlocked = normNum.isNotBlank() && commSuite.blockedNumbers.contains(normNum)
            PostCallSummaryDialog(
                summary = summary,
                isBlocked = isBlocked,
                onSaveContact = { name, phone ->
                    commViewModel.saveContact(null, name, phone, "", "Saved after call", false)
                    currentDestination.value = LauncherDestination.CONTACTS
                },
                onSendFollowUpSms = { phone, _ ->
                    commViewModel.setPendingThreadAddress(phone)
                    currentDestination.value = LauncherDestination.MESSAGES
                },
                onSaveQuickNote = { note ->
                    commViewModel.saveQuickPostCallNote(summary, note)
                },
                onToggleBlock = commViewModel::toggleBlockNumber,
                onDismiss = commViewModel::dismissPostCallSummary
            )
        }
    }

    private fun ensureAppWidgetHost(startListening: Boolean = true): AppWidgetHost? {
        if (appWidgetHostState.value == null) {
            try {
                appWidgetManagerState.value = AppWidgetManager.getInstance(this)
                appWidgetHostState.value = AppWidgetHost(this, APPWIDGET_HOST_ID)
            } catch (_: Throwable) {
                appWidgetManagerState.value = null
                appWidgetHostState.value = null
            }
        }
        val host = appWidgetHostState.value
        if (startListening && host != null && !isWidgetHostListening) {
            try {
                host.startListening()
                isWidgetHostListening = true
            } catch (_: Throwable) {
            }
        }
        return host
    }

    private fun registerLaunchers() {
        defaultHomeLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            viewModel.refreshSystemStatuses()
        }

        defaultDialerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            commViewModel.refreshPermissionsAndData()
            if (commViewModel.isDefaultDialer.value) {
                commViewModel.showToast("QuHome is now your Default Phone App")
            }
        }

        commPermissionsLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            commViewModel.refreshPermissionsAndData()
        }

        commPhotoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            val target = pendingCommPhotoTarget
            val designId = pendingCommDesignId
            val contact = pendingCommContact
            pendingCommPhotoTarget = null
            pendingCommDesignId = null
            pendingCommContact = null
            if (uri == null || target == null) return@registerForActivityResult
            when (target) {
                CommPhotoTarget.PHONE_DESIGN_BG -> designId?.let { commViewModel.setPhoneDesignBackgroundFromUri(it, uri) }
                CommPhotoTarget.PHONE_DESIGN_AVATAR -> designId?.let { commViewModel.setPhoneDesignAvatarFromUri(it, uri) }
                CommPhotoTarget.MSG_DESIGN_BG -> designId?.let { commViewModel.setMessagingDesignBackgroundFromUri(it, uri) }
                CommPhotoTarget.CONTACT_AVATAR -> contact?.let { commViewModel.setContactAvatarFromUri(it, uri) }
                CommPhotoTarget.CONTACT_CALL_BG -> contact?.let { commViewModel.setContactCallBackgroundFromUri(it, uri) }
                CommPhotoTarget.LIVE_CALL_BG -> commViewModel.updateActiveCallBackgroundFromUri(uri)
                CommPhotoTarget.LIVE_CALL_AVATAR -> commViewModel.updateActiveCallAvatarFromUri(uri)
            }
        }

        widgetPickLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            val widgetId = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
            if (res.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val info = try {
                    appWidgetManagerState.value?.getAppWidgetInfo(widgetId)
                } catch (_: Exception) {
                    null
                }
                if (info?.configure != null) {
                    pendingWidgetId = widgetId
                    try {
                        val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                            component = info.configure
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        }
                        widgetConfigureLauncher.launch(cfgIntent)
                    } catch (_: Exception) {
                        val label = info.loadLabel(packageManager) ?: "Widget"
                        val (cSpan, rSpan) = estimateWidgetSpan(info)
                        viewModel.addHostedWidget(widgetId, label, preferredColSpan = cSpan, preferredRowSpan = rSpan)
                    }
                } else {
                    val label = info?.loadLabel(packageManager) ?: "Widget"
                    val (cSpan, rSpan) = estimateWidgetSpan(info)
                    viewModel.addHostedWidget(widgetId, label, preferredColSpan = cSpan, preferredRowSpan = rSpan)
                }
            } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                try {
                    appWidgetHostState.value?.deleteAppWidgetId(widgetId)
                } catch (_: Exception) {
                }
            }
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }

        widgetConfigureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            val widgetId = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
            if (res.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val info = try {
                    appWidgetManagerState.value?.getAppWidgetInfo(widgetId)
                } catch (_: Exception) {
                    null
                }
                val label = info?.loadLabel(packageManager) ?: "Widget"
                val (cSpan, rSpan) = estimateWidgetSpan(info)
                viewModel.addHostedWidget(widgetId, label, preferredColSpan = cSpan, preferredRowSpan = rSpan)
            } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                try {
                    appWidgetHostState.value?.deleteAppWidgetId(widgetId)
                } catch (_: Exception) {
                }
            }
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }

        wallpaperPhotoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) viewModel.setPersonalWallpaperFromUri(uri)
        }

        drawerWallpaperPhotoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) viewModel.setDrawerWallpaperFromUri(uri)
        }

        customIconPhotoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            val pkg = pendingCustomIconPackage
            pendingCustomIconPackage = null
            if (uri != null && !pkg.isNullOrBlank()) {
                viewModel.setCustomAppIconPhotoFromUri(pkg, uri)
            }
        }

        iconPackImportPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.importIconPackFromUri(uri)
        }

        backupExportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                viewModel.exportBackupToUri(uri, commViewModel.exportThemesBackupJson())
            }
        }

        backupImportLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                viewModel.importBackupFromUri(uri) { commThemes ->
                    commViewModel.importThemesBackupJson(commThemes)
                }
            }
        }
    }

    private fun requestDefaultHomePicker() {
        try {
            defaultHomeLauncher.launch(viewModel.appRepository.buildRequestDefaultHomeIntent())
        } catch (_: Exception) {
            viewModel.showToast("Open Android Settings → Apps → Default Home App")
        }
    }

    private fun handleLaunchApp(
        app: InstalledApp,
        interceptSystemComm: Boolean,
        fromDrawer: Boolean = false
    ) {
        val prefs = viewModel.preferences.value
        val proceedAfterLock = {
            if (prefs.mindfulPausePackages.contains(app.packageName)) {
                pendingMindfulPauseLaunch.value = app to fromDrawer
            } else {
                executeDirectLaunch(app, interceptSystemComm, fromDrawer)
            }
        }
        if (prefs.lockedPackages.contains(app.packageName)) {
            BiometricAuthHelper.authenticate(
                context = this,
                title = "Unlock ${app.displayLabel}",
                subtitle = "Verify your identity to open ${app.displayLabel}",
                onSuccess = proceedAfterLock,
                onError = { msg -> viewModel.showToast(msg) }
            )
        } else {
            proceedAfterLock()
        }
    }

    private fun executeDirectLaunch(
        app: InstalledApp,
        interceptSystemComm: Boolean,
        fromDrawer: Boolean
    ) {
        val routed = routeSuiteAppIfMatched(app, interceptSystemComm)
        if (!routed) {
            viewModel.launchApp(app)
            if (fromDrawer) {
                currentDestination.value = LauncherDestination.HOME
            }
        }
    }

    private fun handleLaunchAppShortcut(shortcut: AppShortcutItem): Boolean {
        val suiteDest = when (shortcut.id) {
            "quhome_sc_dial" -> LauncherDestination.PHONE
            "quhome_sc_recents" -> LauncherDestination.RECENT_CALLS
            "quhome_sc_messages" -> LauncherDestination.MESSAGES
            "quhome_sc_contacts" -> LauncherDestination.CONTACTS
            else -> null
        }
        if (suiteDest != null) {
            currentDestination.value = suiteDest
            return true
        }
        viewModel.launchAppShortcut(shortcut)
        return false
    }

    private fun shareCustomPresetText(preset: CustomUserPreset) {
        try {
            val text = viewModel.buildShareableSetupText(preset)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "QuHome Setup: ${preset.name}")
                putExtra(Intent.EXTRA_TEXT, text)
            }
            startActivity(Intent.createChooser(intent, "Share ${preset.name}"))
        } catch (_: Exception) {
            viewModel.showToast("Unable to open share sheet")
        }
    }

    private fun shareRawPresetCode(title: String, code: String) {
        try {
            val payload = "QuHome Setup: $title\nImport in QuHome → Inspiration Wall → Import:\n$code"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "QuHome Setup: $title")
                putExtra(Intent.EXTRA_TEXT, payload)
            }
            startActivity(Intent.createChooser(intent, "Share $title"))
        } catch (_: Exception) {
            viewModel.showToast("Unable to open share sheet")
        }
    }

    @Suppress("DEPRECATION")
    private fun applyAppLanguageTag(tag: String) {
        try {
            val locale = if (tag.isBlank()) {
                Locale.getDefault()
            } else {
                Locale.forLanguageTag(tag)
            }
            val config = android.content.res.Configuration(resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            resources.updateConfiguration(config, resources.displayMetrics)
        } catch (_: Throwable) {
        }
    }

    private fun routeSuiteAppIfMatched(app: InstalledApp, interceptSystemComm: Boolean): Boolean {
        val direct = BuiltInSuiteApps.destinationForPackage(app.packageName)
        if (direct != null) {
            viewModel.recordAppLaunch(app.packageName)
            currentDestination.value = direct
            return true
        }
        if (interceptSystemComm) {
            val matched = BuiltInSuiteApps.matchSystemCommDestination(app.packageName, app.displayLabel)
            if (matched != null) {
                viewModel.recordAppLaunch(app.packageName)
                currentDestination.value = matched
                return true
            }
        }
        return false
    }

    private fun requestDefaultDialerRole() {
        val roleIntent = commViewModel.buildDefaultDialerIntent()
        if (roleIntent != null) {
            try {
                defaultDialerLauncher.launch(roleIntent)
                return
            } catch (_: Exception) {
            }
        }
        commViewModel.showToast("Open Android Settings → Apps → Default Phone App → QuHome")
    }

    private fun requestPhonePermissions() {
        try {
            commPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.CALL_PHONE,
                    Manifest.permission.READ_CALL_LOG,
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.READ_CONTACTS
                )
            )
        } catch (_: Exception) {
        }
    }

    private fun requestContactsPermissions() {
        try {
            commPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.WRITE_CONTACTS
                )
            )
        } catch (_: Exception) {
        }
    }

    private fun requestSmsPermissions() {
        try {
            commPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_SMS,
                    Manifest.permission.SEND_SMS,
                    Manifest.permission.READ_CONTACTS
                )
            )
        } catch (_: Exception) {
        }
    }

    private fun launchCommPhotoPicker(
        target: CommPhotoTarget,
        designId: String? = null,
        contact: ContactRecord? = null
    ) {
        pendingCommPhotoTarget = target
        pendingCommDesignId = designId
        pendingCommContact = contact
        try {
            commPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: Exception) {
            pendingCommPhotoTarget = null
            pendingCommDesignId = null
            pendingCommContact = null
            commViewModel.showToast("Photo picker unavailable")
        }
    }

    private fun handleIncomingDialIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_DIAL || (action == Intent.ACTION_VIEW && intent.data?.scheme == "tel")) {
            val number = intent.data?.schemeSpecificPart?.trim()
            if (!number.isNullOrBlank()) {
                commViewModel.setPendingDialerNumber(number)
            }
            currentDestination.value = LauncherDestination.PHONE
        }
    }

    private fun launchWallpaperPhotoPicker() {
        try {
            wallpaperPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: Exception) {
            viewModel.showToast("Photo picker unavailable")
        }
    }

    private fun launchDrawerWallpaperPicker() {
        try {
            drawerWallpaperPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: Exception) {
            viewModel.showToast("Photo picker unavailable")
        }
    }

    private fun launchCustomAppIconPicker(packageName: String) {
        pendingCustomIconPackage = packageName
        try {
            customIconPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: Exception) {
            pendingCustomIconPackage = null
            viewModel.showToast("Photo picker unavailable")
        }
    }

    private fun launchIconPackPicker() {
        try {
            iconPackImportPicker.launch(arrayOf("application/zip", "application/vnd.android.package-archive", "*/*"))
        } catch (_: Exception) {
            viewModel.showToast("File picker unavailable")
        }
    }

    private fun requestAddSystemWidget() {
        val host = ensureAppWidgetHost(startListening = true) ?: return
        try {
            val widgetId = host.allocateAppWidgetId()
            pendingWidgetId = widgetId
            val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            widgetPickLauncher.launch(pickIntent)
        } catch (_: Exception) {
            viewModel.showToast("System widget picker unavailable")
        }
    }

    private fun removeSystemWidget(widgetId: Int) {
        try {
            appWidgetHostState.value?.deleteAppWidgetId(widgetId)
        } catch (_: Exception) {
        }
        viewModel.removeHostedWidget(widgetId)
    }

    private fun reconfigureSystemWidget(widgetId: Int) {
        val host = ensureAppWidgetHost(startListening = true) ?: return
        try {
            host.startAppWidgetConfigureActivityForResult(
                this,
                widgetId,
                0,
                REQ_RECONFIGURE_WIDGET,
                null
            )
        } catch (_: Throwable) {
            viewModel.showToast("This widget does not support reconfiguration")
        }
    }

    private fun launchBackupExport() {
        try {
            backupExportLauncher.launch("quhome_backup.json")
        } catch (_: Exception) {
            viewModel.showToast("File saver unavailable")
        }
    }

    private fun launchBackupImport() {
        try {
            backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        } catch (_: Exception) {
            viewModel.showToast("File picker unavailable")
        }
    }

    private fun authenticateForHiddenApps(onSuccess: () -> Unit) {
        BiometricAuthHelper.authenticate(
            context = this,
            title = "Unlock hidden apps",
            subtitle = "Verify your identity to access hidden apps",
            onSuccess = onSuccess,
            onError = { msg -> viewModel.showToast(msg) }
        )
    }

    private fun estimateWidgetSpan(info: android.appwidget.AppWidgetProviderInfo?): Pair<Int, Int> {
        if (info == null) return 4 to 2
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cw = info.targetCellWidth
            val ch = info.targetCellHeight
            if (cw > 0 && ch > 0) {
                return cw.coerceIn(1, 5) to ch.coerceIn(1, 5)
            }
        }
        val cols = ((info.minWidth + 30) / 70).coerceIn(1, 4)
        val rows = ((info.minHeight + 30) / 70).coerceIn(1, 4)
        return cols to rows
    }

    override fun onStart() {
        super.onStart()
        commViewModel.setAppInForeground(true)
        if (viewModel.preferences.value.hostedWidgets.isNotEmpty() || appWidgetHostState.value != null) {
            ensureAppWidgetHost(startListening = true)
        }
    }

    override fun onStop() {
        super.onStop()
        commViewModel.setAppInForeground(false)
        if (isWidgetHostListening) {
            try {
                appWidgetHostState.value?.stopListening()
            } catch (_: Throwable) {
            }
            isWidgetHostListening = false
        }
    }

    private fun refreshSystemWallpaperBrightnessAsync() {
        lifecycleScope.launch(Dispatchers.IO) {
            val isBright = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    val wm = WallpaperManager.getInstance(this@MainActivity)
                    val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                    if (colors != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
                        } else {
                            val primary = colors.primaryColor
                            (0.2126f * primary.red() + 0.7152f * primary.green() + 0.0722f * primary.blue()) > 0.62f
                        }
                    } else {
                        false
                    }
                } else {
                    false
                }
            } catch (_: Throwable) {
                false
            }
            withContext(Dispatchers.Main) {
                if (systemWallpaperIsBright.value != isBright) {
                    systemWallpaperIsBright.value = isBright
                }
            }
        }
    }

    private fun isCommOrSetupDestination(dest: LauncherDestination): Boolean = when (dest) {
        LauncherDestination.PHONE,
        LauncherDestination.RECENT_CALLS,
        LauncherDestination.MESSAGES,
        LauncherDestination.CONTACTS,
        LauncherDestination.ONBOARDING,
        LauncherDestination.OEM_SURVIVAL -> true
        else -> false
    }

    override fun onResume() {
        super.onResume()
        if (viewModel.preferences.value.wallpaperMode == WallpaperMode.SYSTEM_TRANSPARENT) {
            refreshSystemWallpaperBrightnessAsync()
        }
        viewModel.refreshSystemStatuses()
        viewModel.evaluateScheduledFocusProfileIfEnabled()
        if (isCommOrSetupDestination(currentDestination.value) || commViewModel.callManager.value.isInCall) {
            commViewModel.refreshPermissionsAndData()
        }
        dynamicIslandViewModel.refreshSystemStatus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_DIAL || (intent.action == Intent.ACTION_VIEW && intent.data?.scheme == "tel")) {
            handleIncomingDialIntent(intent)
        } else if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            currentDestination.value = LauncherDestination.HOME
            viewModel.setGlobalSearchOpen(false)
            viewModel.goToDefaultHomePage()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        viewModel.onTrimMemory(level)
        commViewModel.onTrimMemory(level)
    }

    companion object {
        private const val APPWIDGET_HOST_ID = 1024
        private const val REQ_RECONFIGURE_WIDGET = 1025
    }
}
