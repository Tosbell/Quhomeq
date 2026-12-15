package com.example.ui.screens

import com.example.BuildConfig
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppRepository
import com.example.data.LauncherRepository
import com.example.model.AccentPalette
import com.example.model.BuiltInWidgetKind
import com.example.model.ClockDateStyle
import com.example.model.DrawerBackgroundMode
import com.example.model.DrawerScrollDirection
import com.example.model.DrawerSearchBarPosition
import com.example.model.DrawerSortOrder
import com.example.model.DrawerViewMode
import com.example.model.ExternalIconPack
import com.example.model.FocusProfileMode
import com.example.model.FontChoice
import com.example.model.GestureAction
import com.example.model.GestureTrigger
import com.example.model.HomePageTransitionEffect
import com.example.model.IconPackStyle
import com.example.model.IconShape
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.model.PerformanceMode
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import com.example.model.WallpaperMode
import android.graphics.Bitmap
import com.example.ui.components.ClockDateCustomizerDialog
import com.example.ui.components.QuickReplyTemplatesDialog
import com.example.ui.components.SystemHealthDialog
import com.example.ui.components.TipsAndGesturesDialog
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.LocalPerformanceProfile
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class SettingsPage {
    MAIN,
    ICONS,
    HIDDEN_APPS,
    GESTURES
}

@Composable
fun SettingsScreen(
    preferences: LauncherPreferences,
    allApps: List<InstalledApp>,
    externalIconPacks: List<ExternalIconPack>,
    appRepository: AppRepository,
    isDefaultHome: Boolean,
    isAccessibilityLockEnabled: Boolean,
    isNotificationListenerEnabled: Boolean,
    onBack: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenThemeGallery: () -> Unit,
    onSetHomeGrid: (Int, Int) -> Unit,
    onSetLockHomeLayout: (Boolean) -> Unit,
    onSetIconPackStyle: (IconPackStyle) -> Unit,
    onSetIconShape: (IconShape) -> Unit,
    onSetIconSizeDp: (Int) -> Unit,
    onSetShowHomeIconLabels: (Boolean) -> Unit,
    onSetShowClockHeader: (Boolean) -> Unit,
    onSetClock24Hour: (Boolean) -> Unit,
    onSetShowDateOnHome: (Boolean) -> Unit,
    onUpdateClockDateStyle: ((ClockDateStyle) -> ClockDateStyle) -> Unit,
    onSetClockDatePosition: (Float, Float) -> Unit,
    onSetShowHomeBottomDock: (Boolean) -> Unit,
    onSetSearchBarPosition: (SearchBarPosition) -> Unit,
    onSelectExternalIconPack: (String) -> Unit,
    onSelectImportedIconPack: (String) -> Unit,
    onImportIconPack: () -> Unit,
    onDeleteImportedIconPack: (String) -> Unit,
    onSetDrawerViewMode: (DrawerViewMode) -> Unit,
    onSetDrawerGridScrollDirection: (DrawerScrollDirection) -> Unit,
    onSetDrawerListScrollDirection: (DrawerScrollDirection) -> Unit,
    onSetDrawerFoldersScrollDirection: (DrawerScrollDirection) -> Unit,
    onSetDrawerShowLayoutSwitcher: (Boolean) -> Unit,
    onSetDrawerShowMainApps: (Boolean) -> Unit,
    onSetDrawerGrid: (Int, Int) -> Unit,
    onSetDrawerSearchBarPosition: (DrawerSearchBarPosition) -> Unit,
    onSetDrawerShowRecentApps: (Boolean) -> Unit,
    onSetDrawerRecentCount: (Int) -> Unit,
    onSetDrawerRecentColumns: (Int) -> Unit,
    onSetDrawerShowFrequentApps: (Boolean) -> Unit,
    onSetDrawerFrequentCount: (Int) -> Unit,
    onSetDrawerFrequentColumns: (Int) -> Unit,
    onSetDrawerAutoOpenKeyboard: (Boolean) -> Unit,
    onSetDrawerBackgroundMode: (DrawerBackgroundMode) -> Unit = {},
    onPickDrawerWallpaperPhoto: () -> Unit = {},
    onClearDrawerWallpaper: () -> Unit = {},
    onSetDrawerWallpaperDimAlpha: (Float) -> Unit = {},
    onSetDrawerWallpaperBlurDp: (Float) -> Unit = {},
    onToggleAppHidden: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetUsePureOledBlack: (Boolean) -> Unit,
    onSetUseDynamicColor: (Boolean) -> Unit,
    onSetAccentPalette: (AccentPalette) -> Unit,
    onSetDisplayFont: (FontChoice) -> Unit,
    onSetBodyFont: (FontChoice) -> Unit = {},
    onSetTextScale: (Float) -> Unit = {},
    wallpaperBitmap: Bitmap? = null,
    onSetWallpaperDimAlpha: (Float) -> Unit,
    onSetWallpaperBlurDp: (Float) -> Unit,
    onSetGestureBinding: (GestureTrigger, GestureAction) -> Unit,
    onSetGestureAppPackage: (GestureTrigger, String) -> Unit,
    onSetSwipeSensitivity: (Float) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSetNotificationBadgeStyle: (NotificationBadgeStyle) -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onAlignHomeGrid: () -> Unit,
    onResetAllSettings: () -> Unit,
    onSetDrawerSortOrder: (DrawerSortOrder) -> Unit = {},
    onSetRequireBiometricForHiddenApps: (Boolean) -> Unit = {},
    onRequestBiometricUnlock: (() -> Unit) -> Unit = { it() },
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    isDefaultDialer: Boolean = false,
    interceptSystemPhoneIcons: Boolean = true,
    onRequestDefaultDialer: () -> Unit = {},
    onSetInterceptSystemPhoneIcons: (Boolean) -> Unit = {},
    onOpenPhoneSuite: () -> Unit = {},
    onOpenRecentCallsSuite: () -> Unit = {},
    onOpenMessagesSuite: () -> Unit = {},
    onOpenContactsSuite: () -> Unit = {},
    onOpenMiniThemeEditor: () -> Unit = {},
    onClearLocalCommLogs: () -> Unit = {},
    isBatteryUnrestricted: Boolean = false,
    detectedBrandShortName: String = "Android",
    onOpenOnboarding: () -> Unit = {},
    onOpenOemSurvival: () -> Unit = {},
    onOpenDynamicIsland: () -> Unit = {},
    onSetDynamicIslandEnabled: (Boolean) -> Unit = {},
    onToggleBuiltInWidget: (BuiltInWidgetKind) -> Unit = {},
    onSetFocusProfileMode: (FocusProfileMode) -> Unit = {},
    onSetAutoScheduleFocusMode: (Boolean) -> Unit = {},
    onToggleMindfulPausePackage: (String) -> Unit = {},
    onToggleLockedPackage: (String) -> Unit = {},
    onSetHomePageTransition: (HomePageTransitionEffect) -> Unit = {},
    onSetTimeOfDayWallpaperTint: (Boolean) -> Unit = {},
    onSetWallpaperParallaxEnabled: (Boolean) -> Unit = {},
    onSetHighContrastMode: (Boolean) -> Unit = {},
    onSetBackupReminderEnabled: (Boolean) -> Unit = {},
    onSetAppLanguageTag: (String) -> Unit = {},
    onSetPerformanceMode: (PerformanceMode) -> Unit = {},
    layoutSnapshots: List<LauncherRepository.LayoutSnapshot> = emptyList(),
    onClearCaches: () -> Unit = {},
    onSaveLayoutSnapshot: () -> Unit = {},
    onRestoreLayoutSnapshot: (String) -> Unit = {},
    onDeleteLayoutSnapshot: (String) -> Unit = {},
    quickDeclineMessages: List<String> = emptyList(),
    onAddQuickDeclineMessage: (String) -> Unit = {},
    onRemoveQuickDeclineMessage: (Int) -> Unit = {},
    onResetQuickDeclineMessages: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var activeRailSection by remember { mutableIntStateOf(0) }
    var activeSubPage by remember { mutableStateOf(SettingsPage.MAIN) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClockCustomizer by remember { mutableStateOf(false) }
    var showMindfulAppsDialog by remember { mutableStateOf(false) }
    var showLockedAppsDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showTipsDialog by remember { mutableStateOf(false) }
    var showSystemHealthDialog by remember { mutableStateOf(false) }
    var showQuickRepliesDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (activeSubPage != SettingsPage.MAIN) {
            activeSubPage = SettingsPage.MAIN
        } else {
            onBack()
        }
    }

    when (activeSubPage) {
        SettingsPage.ICONS -> {
            SettingsIconsSubScreen(
                preferences = preferences,
                externalIconPacks = externalIconPacks,
                onSetIconPackStyle = onSetIconPackStyle,
                onSetIconShape = onSetIconShape,
                onSetIconSizeDp = onSetIconSizeDp,
                onSelectExternalIconPack = onSelectExternalIconPack,
                onSelectImportedIconPack = onSelectImportedIconPack,
                onImportIconPack = onImportIconPack,
                onDeleteImportedIconPack = onDeleteImportedIconPack,
                onBack = { activeSubPage = SettingsPage.MAIN }
            )
            return
        }
        SettingsPage.HIDDEN_APPS -> {
            SettingsHiddenAppsSubScreen(
                allApps = allApps,
                preferences = preferences,
                appRepository = appRepository,
                onToggleAppHidden = onToggleAppHidden,
                onBack = { activeSubPage = SettingsPage.MAIN }
            )
            return
        }
        SettingsPage.GESTURES -> {
            SettingsGesturesSubScreen(
                preferences = preferences,
                allApps = allApps,
                appRepository = appRepository,
                onSetGestureBinding = onSetGestureBinding,
                onSetGestureAppPackage = onSetGestureAppPackage,
                onSetSwipeSensitivity = onSetSwipeSensitivity,
                onBack = { activeSubPage = SettingsPage.MAIN }
            )
            return
        }
        SettingsPage.MAIN -> Unit
    }

    val islandTopClearance = LocalDynamicIslandTopClearance.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(top = islandTopClearance)
            .navigationBarsPadding()
            .testTag("settings_screen")
    ) {
        val isWideScreen = maxWidth >= 760.dp

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center
        ) {
            if (isWideScreen) {
                NavigationRail(
                    modifier = Modifier.testTag("settings_navigation_rail")
                ) {
                    val railItems = listOf(
                        Triple("Home", Icons.Rounded.Home, 1),
                        Triple("Apps", Icons.AutoMirrored.Rounded.List, 2),
                        Triple("Style", Icons.Rounded.Star, 3),
                        Triple("System", Icons.Rounded.Settings, 4),
                        Triple("Backup", Icons.Rounded.Refresh, 5)
                    )
                    railItems.forEachIndexed { idx, (label, icon, targetItemIndex) ->
                        NavigationRailItem(
                            selected = activeRailSection == idx,
                            onClick = {
                                activeRailSection = idx
                                scope.launch { listState.animateScrollToItem(targetItemIndex) }
                            },
                            icon = { Icon(imageVector = icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .weight(1f, fill = !isWideScreen)
                    .fillMaxSize()
            ) {
                // Samsung One UI clean top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "Home screen settings",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("settings_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                // 1. Default Home App
                item(key = "default_home") {
                    OneUiSettingsCard {
                        OneUiNavRow(
                            title = "Default home app",
                            subtitle = if (isDefaultHome) "QuHome is active" else "Tap to set QuHome as default launcher",
                            testTag = "settings_default_home_row",
                            onClick = onRequestDefaultHome
                        )
                    }
                }

                // 2. Home Screen Layout
                item(key = "home_layout") {
                    OneUiSectionLabel("Home screen")
                    OneUiSettingsCard {
                        OneUiChipGroupRow(
                            title = "Home screen grid",
                            subtitle = "${preferences.homeGridColumns} × ${preferences.homeGridRows}",
                            options = listOf("4×5" to (4 to 5), "4×6" to (4 to 6), "5×5" to (5 to 5), "5×6" to (5 to 6)),
                            isSelected = { (_, pair) ->
                                preferences.homeGridColumns == pair.first && preferences.homeGridRows == pair.second
                            },
                            onSelect = { (_, pair) -> onSetHomeGrid(pair.first, pair.second) },
                            tagPrefix = "settings_home_grid"
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Lock Home screen layout",
                            subtitle = "Prevent items from being moved or removed accidentally",
                            checked = preferences.lockHomeLayout,
                            testTag = "settings_toggle_lock_home_layout",
                            onCheckedChange = onSetLockHomeLayout
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Icons & icon packs",
                            subtitle = "${preferences.iconPackStyle.label} · ${preferences.iconShape.label} · ${preferences.iconSizeDp}dp",
                            testTag = "settings_open_icons_row",
                            onClick = { activeSubPage = SettingsPage.ICONS }
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Show app labels",
                            subtitle = "Display app names under Home icons",
                            checked = preferences.showHomeIconLabels,
                            testTag = "settings_toggle_home_labels",
                            onCheckedChange = onSetShowHomeIconLabels
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Show clock & date",
                            subtitle = "Display customizable Time & Date on Page 1",
                            checked = preferences.showClockHeader,
                            testTag = "settings_toggle_clock_header",
                            onCheckedChange = onSetShowClockHeader
                        )
                        if (preferences.showClockHeader) {
                            OneUiDivider()
                            OneUiNavRow(
                                title = "Design & position Time & Date",
                                subtitle = "${preferences.clockDateStyle.layoutStyle.label} · ${preferences.clockDateStyle.timeFont.label.substringBefore(' ')} / ${preferences.clockDateStyle.dateFont.label.substringBefore(' ')}",
                                testTag = "settings_design_clock_row",
                                onClick = { showClockCustomizer = true }
                            )
                            OneUiDivider()
                            OneUiSwitchRow(
                                title = "24-hour clock",
                                subtitle = "Use 24-hour time format",
                                checked = preferences.clock24Hour,
                                testTag = "settings_toggle_24h_clock",
                                onCheckedChange = onSetClock24Hour
                            )
                            OneUiDivider()
                            OneUiSwitchRow(
                                title = "Show date",
                                subtitle = "Show date and next alarm with clock",
                                checked = preferences.showDateOnHome,
                                testTag = "settings_toggle_show_date",
                                onCheckedChange = onSetShowDateOnHome
                            )
                        }
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Bottom dock",
                            subtitle = "Show quick favorites bar at the bottom",
                            checked = preferences.showHomeBottomDock,
                            testTag = "settings_toggle_bottom_dock",
                            onCheckedChange = onSetShowHomeBottomDock
                        )
                        OneUiDivider()
                        OneUiChipGroupRow(
                            title = "Home search bar",
                            subtitle = preferences.searchBarPosition.label,
                            options = SearchBarPosition.entries.map { it.label to it },
                            isSelected = { (_, pos) -> preferences.searchBarPosition == pos },
                            onSelect = { (_, pos) -> onSetSearchBarPosition(pos) },
                            tagPrefix = "settings_home_search"
                        )
                    }
                }

                // 2b. Built-in Phone, Messages & Contacts Suite
                item(key = "comm_suite") {
                    OneUiSectionLabel("Phone, Messages & Contacts")
                    OneUiSettingsCard {
                        OneUiNavRow(
                            title = "Default phone app",
                            subtitle = if (isDefaultDialer) "QuHome handles incoming & outgoing calls" else "Set QuHome as Default Phone for custom call screens",
                            testTag = "settings_default_dialer_row",
                            onClick = onRequestDefaultDialer
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Replace system phone, messages & contacts",
                            subtitle = "Open QuHome's customizable suite when tapping dialer, SMS, or contact icons",
                            checked = interceptSystemPhoneIcons,
                            onCheckedChange = onSetInterceptSystemPhoneIcons,
                            testTag = "settings_intercept_comm_switch"
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Phone & Call Designs",
                            subtitle = "Customize dialpad themes, incoming call backgrounds & caller photos",
                            testTag = "settings_open_phone_suite",
                            onClick = onOpenPhoneSuite
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Recent Calls",
                            subtitle = "Private on-device call history",
                            testTag = "settings_open_recent_calls_suite",
                            onClick = onOpenRecentCallsSuite
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Messaging Designs",
                            subtitle = "Create, customize, and manage chat & SMS themes",
                            testTag = "settings_open_messages_suite",
                            onClick = onOpenMessagesSuite
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Contacts & Display Designs",
                            subtitle = "Manage contacts, avatars, display layouts & per-contact themes",
                            testTag = "settings_open_contacts_suite",
                            onClick = onOpenContactsSuite
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Reject-Call Quick SMS Replies",
                            subtitle = "${quickDeclineMessages.size} templates · Customize 1-tap decline messages",
                            testTag = "settings_quick_replies_row",
                            onClick = { showQuickRepliesDialog = true }
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Clear local call & message history",
                            subtitle = "Erase private call and message logs stored on this device",
                            testTag = "settings_clear_local_comm_logs",
                            onClick = onClearLocalCommLogs
                        )
                    }
                }

                // 2c. First-Run Setup & OEM Keep-Alive
                item(key = "oem_setup") {
                    OneUiSectionLabel("Setup & Reliability")
                    OneUiSettingsCard {
                        OneUiNavRow(
                            title = "Guided Setup Wizard",
                            subtitle = "Pick a preset, set defaults & review privacy permissions",
                            testTag = "settings_open_onboarding_row",
                            onClick = onOpenOnboarding
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Battery & Background Helper",
                            subtitle = "$detectedBrandShortName · " + if (isBatteryUnrestricted) {
                                "Battery unrestricted ✓"
                            } else {
                                "Keep QuHome running smoothly on $detectedBrandShortName"
                            },
                            testTag = "settings_open_oem_survival_row",
                            onClick = onOpenOemSurvival
                        )
                        OneUiDivider()
                        val perfProfile = LocalPerformanceProfile.current
                        OneUiChipGroupRow(
                            title = "Performance & Speed",
                            subtitle = perfProfile.summaryBadge,
                            options = PerformanceMode.entries.map { it.label to it },
                            isSelected = { (_, mode) -> preferences.performanceMode == mode },
                            onSelect = { (_, mode) -> onSetPerformanceMode(mode) },
                            tagPrefix = "settings_performance_mode"
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "System Health, Cache & Snapshots",
                            subtitle = "${layoutSnapshots.size}/3 layout snapshots · Check RAM & clear cache",
                            testTag = "settings_system_health_row",
                            onClick = { showSystemHealthDialog = true }
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Dynamic Island",
                            subtitle = "Live pill for music, calls, navigation, timers, charging & live updates",
                            checked = preferences.dynamicIslandEnabled,
                            testTag = "settings_toggle_dynamic_island",
                            onCheckedChange = onSetDynamicIslandEnabled
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Dynamic Island & Timers",
                            subtitle = "${preferences.dynamicIslandStyle.label} · Customize pill style, position & timers",
                            testTag = "settings_open_dynamic_island_row",
                            onClick = onOpenDynamicIsland
                        )
                    }
                }

                // 2d. Built-in Widgets, Focus Modes & Digital Wellbeing
                item(key = "widgets_focus_wellbeing") {
                    OneUiSectionLabel("Widgets, Focus & Wellbeing")
                    OneUiSettingsCard {
                        OneUiChipGroupRow(
                            title = "Built-in Home widgets",
                            subtitle = if (preferences.builtInWidgets.isEmpty()) "None" else "${preferences.builtInWidgets.size} active",
                            options = BuiltInWidgetKind.entries.map { it.label to it },
                            isSelected = { (_, kind) -> preferences.builtInWidgets.contains(kind) },
                            onSelect = { (_, kind) -> onToggleBuiltInWidget(kind) },
                            tagPrefix = "settings_builtin_widget"
                        )
                        OneUiDivider()
                        OneUiChipGroupRow(
                            title = "Focus profile",
                            subtitle = preferences.focusProfileMode.label,
                            options = FocusProfileMode.entries.map { it.label to it },
                            isSelected = { (_, mode) -> preferences.focusProfileMode == mode },
                            onSelect = { (_, mode) -> onSetFocusProfileMode(mode) },
                            tagPrefix = "settings_focus_mode"
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Auto-schedule focus modes",
                            subtitle = "Work Focus 9:00–17:00 · Evening Wind-Down 21:00–07:00",
                            checked = preferences.autoScheduleFocusMode,
                            testTag = "settings_toggle_auto_focus",
                            onCheckedChange = onSetAutoScheduleFocusMode
                        )
                        OneUiDivider()
                        val todayOpens = preferences.dailyAppLaunches.values.sum()
                        OneUiNavRow(
                            title = "Mindful Pause apps",
                            subtitle = "${preferences.mindfulPausePackages.size} guarded · $todayOpens app opens today",
                            testTag = "settings_mindful_pause_row",
                            onClick = { showMindfulAppsDialog = true }
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Biometric App Locker",
                            subtitle = if (preferences.lockedPackages.isEmpty()) {
                                "Protect individual apps with fingerprint, face, or PIN"
                            } else {
                                "${preferences.lockedPackages.size} apps locked with biometrics"
                            },
                            testTag = "settings_app_locker_row",
                            onClick = {
                                if (preferences.lockedPackages.isNotEmpty()) {
                                    onRequestBiometricUnlock { showLockedAppsDialog = true }
                                } else {
                                    showLockedAppsDialog = true
                                }
                            }
                        )
                    }
                }

                // 3. App Drawer (Full visibility & Top 30 Recent/Frequent customization)
                item(key = "app_drawer") {
                    OneUiSectionLabel("Apps screen")
                    OneUiSettingsCard {
                        OneUiSwitchRow(
                            title = "Show drawer layout tabs",
                            subtitle = "Show or hide Grid / Folders / A–Z tabs in Apps screen",
                            checked = preferences.drawerShowLayoutSwitcher,
                            testTag = "settings_toggle_drawer_layout_switcher",
                            onCheckedChange = onSetDrawerShowLayoutSwitcher
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Show apps screen grid / list",
                            subtitle = "Show or hide the main all-apps grid/list in Apps screen",
                            checked = preferences.drawerShowMainApps,
                            testTag = "settings_toggle_drawer_main_apps",
                            onCheckedChange = onSetDrawerShowMainApps
                        )
                        if (preferences.drawerShowMainApps) {
                            OneUiDivider()
                            OneUiChipGroupRow(
                                title = "Drawer layout",
                                subtitle = preferences.drawerViewMode.label,
                                options = DrawerViewMode.entries.map { it.label to it },
                                isSelected = { (_, mode) -> preferences.drawerViewMode == mode },
                                onSelect = { (_, mode) -> onSetDrawerViewMode(mode) },
                                tagPrefix = "settings_drawer_mode"
                            )
                            OneUiDivider()
                            OneUiChipGroupRow(
                                title = "Apps screen grid",
                                subtitle = "${preferences.drawerGridColumns} × ${preferences.drawerGridRows}",
                                options = listOf("4×5" to (4 to 5), "4×6" to (4 to 6), "5×6" to (5 to 6)),
                                isSelected = { (_, pair) ->
                                    preferences.drawerGridColumns == pair.first && preferences.drawerGridRows == pair.second
                                },
                                onSelect = { (_, pair) -> onSetDrawerGrid(pair.first, pair.second) },
                                tagPrefix = "settings_drawer_grid"
                            )
                            OneUiDivider()
                            OneUiChipGroupRow(
                                title = "Grid scroll direction",
                                subtitle = preferences.drawerGridScrollDirection.label,
                                options = DrawerScrollDirection.entries.map { it.label to it },
                                isSelected = { (_, dir) -> preferences.drawerGridScrollDirection == dir },
                                onSelect = { (_, dir) -> onSetDrawerGridScrollDirection(dir) },
                                tagPrefix = "settings_drawer_grid_scroll"
                            )
                            OneUiDivider()
                            OneUiChipGroupRow(
                                title = "List scroll direction",
                                subtitle = preferences.drawerListScrollDirection.label,
                                options = DrawerScrollDirection.entries.map { it.label to it },
                                isSelected = { (_, dir) -> preferences.drawerListScrollDirection == dir },
                                onSelect = { (_, dir) -> onSetDrawerListScrollDirection(dir) },
                                tagPrefix = "settings_drawer_list_scroll"
                            )
                            OneUiDivider()
                            OneUiChipGroupRow(
                                title = "Apps sort order",
                                subtitle = preferences.drawerSortOrder.label,
                                options = DrawerSortOrder.entries.map { it.label to it },
                                isSelected = { (_, sort) -> preferences.drawerSortOrder == sort },
                                onSelect = { (_, sort) -> onSetDrawerSortOrder(sort) },
                                tagPrefix = "settings_drawer_sort"
                            )
                            OneUiDivider()
                            OneUiChipGroupRow(
                                title = "Folders scroll direction",
                                subtitle = preferences.drawerFoldersScrollDirection.label,
                                options = DrawerScrollDirection.entries.map { it.label to it },
                                isSelected = { (_, dir) -> preferences.drawerFoldersScrollDirection == dir },
                                onSelect = { (_, dir) -> onSetDrawerFoldersScrollDirection(dir) },
                                tagPrefix = "settings_drawer_folders_scroll"
                            )
                        }
                        OneUiDivider()
                        OneUiChipGroupRow(
                            title = "Search bar position",
                            subtitle = preferences.drawerSearchBarPosition.label,
                            options = DrawerSearchBarPosition.entries.map { it.label.substringBefore(' ') to it },
                            isSelected = { (_, pos) -> preferences.drawerSearchBarPosition == pos },
                            onSelect = { (_, pos) -> onSetDrawerSearchBarPosition(pos) },
                            tagPrefix = "settings_drawer_search_pos"
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Recent apps",
                            subtitle = "Show up to 30 recently opened apps in custom rows & columns",
                            checked = preferences.drawerShowRecentApps,
                            testTag = "settings_toggle_recent_apps",
                            onCheckedChange = onSetDrawerShowRecentApps
                        )
                        if (preferences.drawerShowRecentApps) {
                            OneUiCountAndColumnsBlock(
                                countLabel = "Recent apps count",
                                count = preferences.drawerRecentCount,
                                onCountChange = onSetDrawerRecentCount,
                                columnsLabel = "Recent apps columns",
                                columns = preferences.drawerRecentColumns,
                                onColumnsChange = onSetDrawerRecentColumns,
                                tagPrefix = "settings_recent"
                            )
                        }
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Frequently used apps",
                            subtitle = "Show up to 30 most-launched apps in custom rows & columns",
                            checked = preferences.drawerShowFrequentApps,
                            testTag = "settings_toggle_frequent_apps",
                            onCheckedChange = onSetDrawerShowFrequentApps
                        )
                        if (preferences.drawerShowFrequentApps) {
                            OneUiCountAndColumnsBlock(
                                countLabel = "Frequent apps count",
                                count = preferences.drawerFrequentCount,
                                onCountChange = onSetDrawerFrequentCount,
                                columnsLabel = "Frequent apps columns",
                                columns = preferences.drawerFrequentColumns,
                                onColumnsChange = onSetDrawerFrequentColumns,
                                tagPrefix = "settings_frequent"
                            )
                        }
                        OneUiDivider()
                        OneUiChipGroupRow(
                            title = "Apps screen wallpaper",
                            subtitle = preferences.drawerBackgroundMode.label,
                            options = DrawerBackgroundMode.entries.map { it.label to it },
                            isSelected = { (_, mode) -> preferences.drawerBackgroundMode == mode },
                            onSelect = { (_, mode) ->
                                onSetDrawerBackgroundMode(mode)
                                if (mode == DrawerBackgroundMode.CUSTOM_PHOTO && preferences.drawerCustomWallpaperFile == null) {
                                    onPickDrawerWallpaperPhoto()
                                }
                            },
                            tagPrefix = "settings_drawer_bg"
                        )
                        if (preferences.drawerBackgroundMode == DrawerBackgroundMode.CUSTOM_PHOTO) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = onPickDrawerWallpaperPhoto,
                                    modifier = Modifier.testTag("settings_pick_drawer_wallpaper")
                                ) {
                                    Text(
                                        if (preferences.drawerCustomWallpaperFile != null) "Change photo"
                                        else "Choose wallpaper"
                                    )
                                }
                                if (preferences.drawerCustomWallpaperFile != null) {
                                    TextButton(
                                        onClick = onClearDrawerWallpaper,
                                        modifier = Modifier.testTag("settings_clear_drawer_wallpaper")
                                    ) {
                                        Text("Remove")
                                    }
                                }
                            }
                        }
                        if (preferences.drawerBackgroundMode != DrawerBackgroundMode.THEME_SURFACE) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                            ) {
                                Text(
                                    text = "Drawer wallpaper dim (${(preferences.drawerWallpaperDimAlpha * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = preferences.drawerWallpaperDimAlpha,
                                    onValueChange = onSetDrawerWallpaperDimAlpha,
                                    valueRange = 0f..0.88f,
                                    modifier = Modifier.testTag("settings_drawer_wallpaper_dim_slider")
                                )
                                if (preferences.drawerBackgroundMode != DrawerBackgroundMode.SYSTEM_TRANSPARENT) {
                                    Text(
                                        text = "Drawer wallpaper blur (${preferences.drawerWallpaperBlurDp.roundToInt()}dp)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Slider(
                                        value = preferences.drawerWallpaperBlurDp,
                                        onValueChange = onSetDrawerWallpaperBlurDp,
                                        valueRange = 0f..24f,
                                        modifier = Modifier.testTag("settings_drawer_wallpaper_blur_slider")
                                    )
                                }
                            }
                        }
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Auto-open keyboard",
                            subtitle = "Focus search when opening Apps screen",
                            checked = preferences.drawerAutoOpenKeyboard,
                            testTag = "settings_toggle_auto_keyboard",
                            onCheckedChange = onSetDrawerAutoOpenKeyboard
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Lock hidden apps with Biometrics",
                            subtitle = "Require fingerprint, face, or device PIN to view hidden apps",
                            checked = preferences.requireBiometricForHiddenApps,
                            testTag = "settings_toggle_biometric_hidden",
                            onCheckedChange = onSetRequireBiometricForHiddenApps
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Hide apps",
                            subtitle = "${preferences.hiddenPackages.size} hidden",
                            testTag = "settings_hidden_apps_row",
                            onClick = {
                                if (preferences.requireBiometricForHiddenApps) {
                                    onRequestBiometricUnlock { activeSubPage = SettingsPage.HIDDEN_APPS }
                                } else {
                                    activeSubPage = SettingsPage.HIDDEN_APPS
                                }
                            }
                        )
                    }
                }

                // 4. Appearance & Wallpaper
                item(key = "appearance") {
                    OneUiSectionLabel("Appearance")
                    OneUiSettingsCard {
                        OneUiNavRow(
                            title = "Wallpaper & themes",
                            subtitle = "${preferences.homeDesignTheme.title} · ${preferences.wallpaperMode.label}",
                            testTag = "settings_themes_row",
                            onClick = onOpenThemeGallery
                        )
                        OneUiDivider()
                        OneUiChipGroupRow(
                            title = "Theme mode",
                            subtitle = preferences.themeMode.label,
                            options = ThemeMode.entries.map { it.label to it },
                            isSelected = { (_, m) -> preferences.themeMode == m },
                            onSelect = { (_, m) -> onSetThemeMode(m) },
                            tagPrefix = "settings_theme_mode"
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Pure AMOLED black",
                            subtitle = "Use true #000000 background in dark mode",
                            checked = preferences.usePureOledBlack,
                            testTag = "settings_toggle_oled_black",
                            onCheckedChange = onSetUsePureOledBlack
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Dynamic color (Material You)",
                            subtitle = "Match system wallpaper palette on Android 12+",
                            checked = preferences.useDynamicColor,
                            testTag = "settings_toggle_dynamic_color",
                            onCheckedChange = onSetUseDynamicColor
                        )
                        if (!preferences.useDynamicColor) {
                            OneUiDivider()
                            OneUiChipGroupRow(
                                title = "Accent color",
                                subtitle = preferences.accentPalette.label,
                                options = AccentPalette.entries.map { it.label.substringBefore(' ') to it },
                                isSelected = { (_, a) -> preferences.accentPalette == a },
                                onSelect = { (_, a) -> onSetAccentPalette(a) },
                                tagPrefix = "settings_accent"
                            )
                        }
                        OneUiDivider()
                        OneUiChipGroupRow(
                            title = "Global heading font",
                            subtitle = preferences.displayFont.label,
                            options = FontChoice.entries.map { it.label.substringBefore(' ') to it },
                            isSelected = { (_, f) -> preferences.displayFont == f },
                            onSelect = { (_, f) -> onSetDisplayFont(f) },
                            tagPrefix = "settings_font"
                        )
                        OneUiDivider()
                        OneUiChipGroupRow(
                            title = "Global body font",
                            subtitle = preferences.bodyFont.label,
                            options = FontChoice.entries.map { it.label.substringBefore(' ') to it },
                            isSelected = { (_, f) -> preferences.bodyFont == f },
                            onSelect = { (_, f) -> onSetBodyFont(f) },
                            tagPrefix = "settings_body_font"
                        )
                        OneUiDivider()
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Global text size",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${(preferences.textScale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = preferences.textScale.coerceIn(0.85f, 1.3f),
                                onValueChange = onSetTextScale,
                                valueRange = 0.85f..1.3f,
                                steps = 8,
                                modifier = Modifier.testTag("settings_text_scale_slider")
                            )
                        }
                        if (preferences.wallpaperMode == WallpaperMode.CUSTOM_PHOTO && preferences.customWallpaperFile != null) {
                            OneUiDivider()
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(
                                    text = "Wallpaper dim (${(preferences.wallpaperDimAlpha * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = preferences.wallpaperDimAlpha,
                                    onValueChange = onSetWallpaperDimAlpha,
                                    valueRange = 0f..0.85f,
                                    modifier = Modifier.testTag("settings_wallpaper_dim_slider")
                                )
                                Text(
                                    text = "Wallpaper blur (${preferences.wallpaperBlurDp.roundToInt()}dp)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = preferences.wallpaperBlurDp,
                                    onValueChange = onSetWallpaperBlurDp,
                                    valueRange = 0f..24f,
                                    modifier = Modifier.testTag("settings_wallpaper_blur_slider")
                                )
                            }
                        }
                        OneUiDivider()
                        OneUiChipGroupRow(
                            title = "Home page transition",
                            subtitle = preferences.homePageTransition.label,
                            options = HomePageTransitionEffect.entries.map { it.label to it },
                            isSelected = { (_, eff) -> preferences.homePageTransition == eff },
                            onSelect = { (_, eff) -> onSetHomePageTransition(eff) },
                            tagPrefix = "settings_home_transition"
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Time-of-day wallpaper tint",
                            subtitle = "Subtle dawn, dusk, and night atmosphere over Home wallpaper",
                            checked = preferences.timeOfDayWallpaperTint,
                            testTag = "settings_toggle_tod_tint",
                            onCheckedChange = onSetTimeOfDayWallpaperTint
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Wallpaper parallax motion",
                            subtitle = "Gentle depth shift as you swipe across Home pages",
                            checked = preferences.wallpaperParallaxEnabled,
                            testTag = "settings_toggle_wallpaper_parallax",
                            onCheckedChange = onSetWallpaperParallaxEnabled
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "High-contrast accessibility",
                            subtitle = "Stronger outlines and elevated text legibility across screens",
                            checked = preferences.highContrastMode,
                            testTag = "settings_toggle_high_contrast",
                            onCheckedChange = onSetHighContrastMode
                        )
                    }
                }

                // 5. Gestures & System
                item(key = "gestures_system") {
                    OneUiSectionLabel("Gestures & system")
                    OneUiSettingsCard {
                        OneUiNavRow(
                            title = "Home gestures",
                            subtitle = "Swipe directions, double tap & launch any app",
                            testTag = "settings_gestures_row",
                            onClick = { activeSubPage = SettingsPage.GESTURES }
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Haptic feedback",
                            subtitle = "Subtle vibration on long-press and gestures",
                            checked = preferences.hapticsEnabled,
                            testTag = "settings_toggle_haptics",
                            onCheckedChange = onSetHapticsEnabled
                        )
                        OneUiDivider()
                        val effectiveBadgeStyle = if (preferences.showNotificationDots) {
                            preferences.notificationBadgeStyle
                        } else {
                            NotificationBadgeStyle.OFF
                        }
                        OneUiChipGroupRow(
                            title = "App icon badges",
                            subtitle = effectiveBadgeStyle.label,
                            options = NotificationBadgeStyle.entries.map { it.label to it },
                            isSelected = { (_, s) -> effectiveBadgeStyle == s },
                            onSelect = { (_, s) -> onSetNotificationBadgeStyle(s) },
                            tagPrefix = "settings_badge_style"
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Notification access",
                            subtitle = if (isNotificationListenerEnabled) "Enabled" else "Off · Required for icon badges",
                            testTag = "settings_notification_access_row",
                            onClick = onOpenNotificationAccessSettings
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Double-tap lock service",
                            subtitle = if (isAccessibilityLockEnabled) "Enabled" else "Off · Required for double-tap lock",
                            testTag = "settings_accessibility_lock_row",
                            onClick = onOpenAccessibilitySettings
                        )
                    }
                }

                // 6. Backup, Language & Tips
                item(key = "backup_restore") {
                    val backupAgeDays = if (preferences.lastBackupTimestampMs > 0L) {
                        ((System.currentTimeMillis() - preferences.lastBackupTimestampMs) / 86_400_000L).coerceAtLeast(0L)
                    } else null
                    val needsBackupReminder = preferences.backupReminderEnabled &&
                        (backupAgeDays == null || backupAgeDays >= 14L)
                    val backupStatusLine = when {
                        backupAgeDays == null && needsBackupReminder -> "Not backed up yet · Recommended to save a copy"
                        backupAgeDays == null -> "Save Home layout, themes, Call/SMS/Contacts designs & settings"
                        backupAgeDays == 0L -> "Backed up today ✓"
                        needsBackupReminder -> "Last backup $backupAgeDays days ago · Time for a fresh copy"
                        else -> "Last backup $backupAgeDays day${if (backupAgeDays == 1L) "" else "s"} ago"
                    }

                    OneUiSectionLabel("Backup, language & tips")
                    OneUiSettingsCard {
                        OneUiNavRow(
                            title = "Export full backup",
                            subtitle = backupStatusLine,
                            testTag = "settings_export_backup",
                            onClick = onExportBackup
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Restore from backup",
                            subtitle = "Import a QuHome JSON backup including custom theme studio designs",
                            testTag = "settings_import_backup",
                            onClick = onImportBackup
                        )
                        OneUiDivider()
                        OneUiSwitchRow(
                            title = "Backup reminder",
                            subtitle = "Gentle reminder if your last export is over 14 days old",
                            checked = preferences.backupReminderEnabled,
                            testTag = "settings_toggle_backup_reminder",
                            onCheckedChange = onSetBackupReminderEnabled
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "App language",
                            subtitle = languageLabelForTag(preferences.appLanguageTag),
                            testTag = "settings_language_row",
                            onClick = { showLanguageDialog = true }
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Tips & hidden gestures",
                            subtitle = "Calculator search, T9 speed dial, OTP copy, QR cards & Focus",
                            testTag = "settings_tips_row",
                            onClick = { showTipsDialog = true }
                        )
                    }
                }

                // 7. Reset
                item(key = "reset") {
                    OneUiSectionLabel("Reset")
                    OneUiSettingsCard {
                        OneUiNavRow(
                            title = "Align Home screen grid",
                            subtitle = "Tidy all Home icons into aligned bottom rows",
                            testTag = "settings_align_grid_row",
                            onClick = onAlignHomeGrid
                        )
                        OneUiDivider()
                        OneUiNavRow(
                            title = "Reset all settings",
                            subtitle = "Restore default One UI layout and preferences",
                            isDestructive = true,
                            testTag = "settings_reset_all_row",
                            onClick = { showResetConfirm = true }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // 8. About & Privacy footer
                item(key = "about_footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("settings_about_footer"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "QuHome · Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "100% On-Device · Zero Ads · Zero Tracking",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
            }
        }
    }

    if (showClockCustomizer) {
        ClockDateCustomizerDialog(
            preferences = preferences,
            nextAlarmLabel = null,
            wallpaperBitmap = wallpaperBitmap,
            onUpdateStyle = onUpdateClockDateStyle,
            onSetShowClockHeader = onSetShowClockHeader,
            onSetClock24Hour = onSetClock24Hour,
            onSetShowDateOnHome = onSetShowDateOnHome,
            onDismiss = { showClockCustomizer = false }
        )
    }

    if (showSystemHealthDialog) {
        SystemHealthDialog(
            appRepository = appRepository,
            isDefaultHome = isDefaultHome,
            isDefaultDialer = isDefaultDialer,
            isBatteryUnrestricted = isBatteryUnrestricted,
            snapshots = layoutSnapshots,
            onClearCaches = onClearCaches,
            onSaveSnapshotNow = onSaveLayoutSnapshot,
            onRestoreSnapshot = onRestoreLayoutSnapshot,
            onDeleteSnapshot = onDeleteLayoutSnapshot,
            onOpenOemHelper = onOpenOemSurvival,
            onDismiss = { showSystemHealthDialog = false }
        )
    }

    if (showQuickRepliesDialog) {
        QuickReplyTemplatesDialog(
            messages = quickDeclineMessages,
            onAddMessage = onAddQuickDeclineMessage,
            onRemoveMessage = onRemoveQuickDeclineMessage,
            onResetDefaults = onResetQuickDeclineMessages,
            onDismiss = { showQuickRepliesDialog = false }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset all settings?") },
            text = { Text("This restores QuHome to its default Home grid, dock, theme, and gesture settings.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showResetConfirm = false
                        onResetAllSettings()
                    },
                    modifier = Modifier.testTag("settings_confirm_reset")
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showMindfulAppsDialog) {
        AppMultiSelectDialog(
            title = "Mindful Pause Apps",
            subtitle = "Add a calm 5-second breathing pause before opening selected apps.",
            allApps = allApps,
            selectedPackages = preferences.mindfulPausePackages,
            onTogglePackage = onToggleMindfulPausePackage,
            onDismiss = { showMindfulAppsDialog = false }
        )
    }

    if (showLockedAppsDialog) {
        AppMultiSelectDialog(
            title = "Biometric App Locker",
            subtitle = "Require fingerprint, face unlock, or device PIN before launching selected apps.",
            allApps = allApps,
            selectedPackages = preferences.lockedPackages,
            onTogglePackage = onToggleLockedPackage,
            onDismiss = { showLockedAppsDialog = false }
        )
    }

    if (showLanguageDialog) {
        val languageOptions = remember {
            listOf(
                "" to "System Default",
                "en" to "English",
                "es" to "Español",
                "fr" to "Français",
                "ar" to "العربية (Arabic RTL)",
                "hi" to "हिन्दी (Hindi)",
                "pt" to "Português",
                "in" to "Bahasa Indonesia"
            )
        }
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("App Language") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                    items(languageOptions, key = { it.first }) { (tag, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetAppLanguageTag(tag)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.appLanguageTag == tag,
                                onClick = {
                                    onSetAppLanguageTag(tag)
                                    showLanguageDialog = false
                                }
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showTipsDialog) {
        TipsAndGesturesDialog(onDismiss = { showTipsDialog = false })
    }
}

private fun languageLabelForTag(tag: String): String = when (tag) {
    "en" -> "English"
    "es" -> "Español"
    "fr" -> "Français"
    "ar" -> "العربية (RTL)"
    "hi" -> "हिन्दी"
    "pt" -> "Português"
    "in", "id" -> "Bahasa Indonesia"
    else -> "System Default"
}

@Composable
private fun AppMultiSelectDialog(
    title: String,
    subtitle: String,
    allApps: List<InstalledApp>,
    selectedPackages: Set<String>,
    onTogglePackage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query, selectedPackages) {
        val q = query.trim().lowercase()
        allApps
            .filter { q.isBlank() || it.displayLabel.lowercase().contains(q) }
            .sortedWith(
                compareByDescending<InstalledApp> { selectedPackages.contains(it.packageName) }
                    .thenBy { it.displayLabel.lowercase() }
            )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter apps…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = selectedPackages.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTogglePackage(app.packageName) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onTogglePackage(app.packageName) }
                            )
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun OneUiCountAndColumnsBlock(
    countLabel: String,
    count: Int,
    onCountChange: (Int) -> Unit,
    columnsLabel: String,
    columns: Int,
    onColumnsChange: (Int) -> Unit,
    tagPrefix: String
) {
    val safeCount = count.coerceIn(1, 30)
    val safeCols = columns.coerceIn(3, 6)
    val rowsPreview = ((safeCount + safeCols - 1) / safeCols).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = countLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Top $safeCount ($rowsPreview row${if (rowsPreview > 1) "s" else ""} × $safeCols cols)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = safeCount.toFloat(),
            onValueChange = { onCountChange(it.roundToInt().coerceIn(1, 30)) },
            valueRange = 1f..30f,
            steps = 28,
            modifier = Modifier.testTag("${tagPrefix}_count_slider")
        )
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(5, 10, 15, 20, 30).forEach { preset ->
                FilterChip(
                    selected = safeCount == preset,
                    onClick = { onCountChange(preset) },
                    label = { Text("Top $preset") },
                    modifier = Modifier.testTag("${tagPrefix}_preset_$preset")
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = columnsLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$safeCols per row",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(3, 4, 5, 6).forEach { col ->
                FilterChip(
                    selected = safeCols == col,
                    onClick = { onColumnsChange(col) },
                    label = { Text("$col cols") },
                    modifier = Modifier.testTag("${tagPrefix}_cols_$col")
                )
            }
        }
    }
}

@Composable
internal fun OneUiSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
    )
}

@Composable
internal fun OneUiSettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
internal fun OneUiDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
internal fun OneUiNavRow(
    title: String,
    subtitle: String,
    testTag: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun OneUiSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .minimumInteractiveComponentSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun <T> OneUiChipGroupRow(
    title: String,
    subtitle: String,
    options: List<Pair<String, T>>,
    isSelected: (Pair<String, T>) -> Boolean,
    onSelect: (Pair<String, T>) -> Unit,
    tagPrefix: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = isSelected(option),
                    onClick = { onSelect(option) },
                    label = { Text(option.first) },
                    modifier = Modifier.testTag("${tagPrefix}_${option.first}")
                )
            }
        }
    }
}
