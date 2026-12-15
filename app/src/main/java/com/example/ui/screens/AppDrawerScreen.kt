package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppRepository
import com.example.model.AppCategory
import com.example.model.AppShortcutItem
import com.example.model.CustomAppIconSpec
import com.example.model.DrawerBackgroundMode
import com.example.model.DrawerCustomFolder
import com.example.model.DrawerScrollDirection
import com.example.model.DrawerSearchBarPosition
import com.example.model.DrawerSortOrder
import com.example.model.DrawerViewMode
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.model.ThemeMode
import com.example.model.WallpaperMode
import com.example.model.computeDuplicateAppTags
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.AppIconEditorDialog
import com.example.ui.components.DrawerCustomAppsGridCard
import com.example.ui.components.DrawerCustomFolderDialog
import com.example.ui.components.DrawerGridAppTile
import com.example.ui.components.DrawerGridPager
import com.example.ui.components.DrawerPageIndicatorBar
import com.example.ui.components.DrawerSectionPageContent
import com.example.ui.components.MinimalistThemeBackdrop
import com.example.ui.components.OneUiNotificationBadge
import com.example.ui.components.buildRecentFrequentHorizontalPages
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.isLauncherDarkTheme
import com.example.viewmodel.LauncherViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun AppDrawerScreen(
    allApps: List<InstalledApp>,
    preferences: LauncherPreferences,
    notificationCounts: Map<String, Int>,
    appRepository: AppRepository,
    homeWallpaperBitmap: Bitmap? = null,
    homeWallpaperLuminance: Float? = null,
    drawerWallpaperBitmap: Bitmap? = null,
    drawerWallpaperLuminance: Float? = null,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchAppShortcut: (AppShortcutItem) -> Unit,
    onAddAppToHome: (String) -> Unit,
    onRemoveAppFromHome: (String) -> Unit,
    onToggleHideApp: (String) -> Unit,
    onSetDrawerViewMode: (DrawerViewMode) -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    onUninstallApp: (String) -> Unit,
    onPickCustomAppIconPhoto: (String) -> Unit,
    onSaveCustomAppIcon: (String, String?, CustomAppIconSpec?) -> Unit,
    isWorkProfilePaused: Boolean = false,
    onToggleWorkProfilePaused: () -> Unit = {},
    onSetDrawerSortOrder: (DrawerSortOrder) -> Unit = {},
    onCreateDrawerCustomFolder: (String, List<String>, Long?) -> Unit = { _, _, _ -> },
    onUpdateDrawerCustomFolder: (String, String, List<String>, Long?) -> Unit = { _, _, _, _ -> },
    onDeleteDrawerCustomFolder: (String) -> Unit = {},
    onRequestBiometricUnlock: (() -> Unit) -> Unit = { it() }
) {
    BackHandler { onBack() }

    val isDark = isLauncherDarkTheme(preferences)
    val islandTopClearance = LocalDynamicIslandTopClearance.current
    val isWallpaperBackdropActive = when (preferences.drawerBackgroundMode) {
        DrawerBackgroundMode.THEME_SURFACE -> false
        DrawerBackgroundMode.CUSTOM_PHOTO -> drawerWallpaperBitmap != null
        DrawerBackgroundMode.MATCH_HOME -> true
        DrawerBackgroundMode.SYSTEM_TRANSPARENT -> true
    }
    val curatedHomeWallpaper = remember(preferences.curatedWallpaperId) {
        com.example.model.CuratedWallpapers.findById(preferences.curatedWallpaperId)
    }
    val useLightInkOnWallpaper = when (preferences.drawerBackgroundMode) {
        DrawerBackgroundMode.CUSTOM_PHOTO -> {
            val lum = drawerWallpaperLuminance ?: 0.35f
            (lum * (1f - preferences.drawerWallpaperDimAlpha * 0.85f)) < 0.56f
        }
        DrawerBackgroundMode.MATCH_HOME -> when {
            preferences.wallpaperMode == WallpaperMode.CUSTOM_PHOTO && homeWallpaperBitmap != null -> {
                val lum = homeWallpaperLuminance ?: 0.35f
                (lum * (1f - preferences.drawerWallpaperDimAlpha * 0.85f)) < 0.56f
            }
            preferences.wallpaperMode == WallpaperMode.SYSTEM_TRANSPARENT -> true
            preferences.wallpaperMode == WallpaperMode.THEME_ARTWORK && curatedHomeWallpaper != null -> {
                curatedHomeWallpaper.isDark
            }
            else -> isDark
        }
        DrawerBackgroundMode.SYSTEM_TRANSPARENT -> isDark || preferences.drawerWallpaperDimAlpha >= 0.22f
        DrawerBackgroundMode.THEME_SURFACE -> isDark
    }
    val drawerInkColor = if (isWallpaperBackdropActive) {
        if (useLightInkOnWallpaper) Color(0xFFF6F7F9) else Color(0xFF14181F)
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    val drawerSecondaryInkColor = if (isWallpaperBackdropActive) {
        drawerInkColor.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val cardSurfaceAlpha = if (isWallpaperBackdropActive) 0.82f else 1f
    val drawerChipColors = if (isWallpaperBackdropActive) {
        FilterChipDefaults.filterChipColors(
            containerColor = if (useLightInkOnWallpaper) Color(0xFF0E1117).copy(alpha = 0.52f) else Color.White.copy(alpha = 0.74f),
            labelColor = drawerInkColor,
            iconColor = drawerInkColor,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    } else {
        FilterChipDefaults.filterChipColors()
    }
    val drawerChipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = if (isWallpaperBackdropActive) drawerInkColor.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant,
        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    )

    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var searchQuery by remember { mutableStateOf("") }
    var effectiveSearchQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            effectiveSearchQuery = ""
        } else {
            delay(120L)
            effectiveSearchQuery = searchQuery
        }
    }
    var showHiddenApps by remember { mutableStateOf(false) }
    var selectedWorkTab by remember { mutableStateOf(false) }
    var actionTargetApp by remember { mutableStateOf<InstalledApp?>(null) }
    var iconEditTargetApp by remember { mutableStateOf<InstalledApp?>(null) }
    var draggingApp by remember { mutableStateOf<InstalledApp?>(null) }
    var showCreateCustomFolderDialog by remember { mutableStateOf(false) }
    var editingCustomFolder by remember { mutableStateOf<DrawerCustomFolder?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

    val hasWorkProfileApps = remember(allApps) { allApps.any { it.isWorkProfile } }
    LaunchedEffect(hasWorkProfileApps) {
        if (!hasWorkProfileApps && selectedWorkTab) selectedWorkTab = false
    }

    // Auto-dismiss soft keyboard the moment the user scrolls/swipes the app drawer
    val dismissKeyboardOnScroll = remember(keyboardController, focusManager) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && (available.y != 0f || available.x != 0f)) {
                    keyboardController?.hide()
                    focusManager.clearFocus(force = false)
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(preferences.drawerAutoOpenKeyboard) {
        if (preferences.drawerAutoOpenKeyboard) {
            try {
                searchFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    val badgeStyle = if (preferences.showNotificationDots) preferences.notificationBadgeStyle else NotificationBadgeStyle.OFF
    val baseApps = remember(
        allApps,
        showHiddenApps,
        hasWorkProfileApps,
        selectedWorkTab,
        preferences.drawerSortOrder,
        preferences.appLaunchCounts
    ) {
        val visibilityFiltered = if (showHiddenApps) allApps else allApps.filter { !it.isHidden }
        val profileFiltered = if (hasWorkProfileApps) {
            visibilityFiltered.filter { it.isWorkProfile == selectedWorkTab }
        } else {
            visibilityFiltered
        }
        when (preferences.drawerSortOrder) {
            DrawerSortOrder.ALPHABETICAL_AZ -> profileFiltered.sortedBy { it.displayLabel.lowercase(Locale.getDefault()) }
            DrawerSortOrder.ALPHABETICAL_ZA -> profileFiltered.sortedByDescending { it.displayLabel.lowercase(Locale.getDefault()) }
            DrawerSortOrder.MOST_USED -> profileFiltered.sortedWith(
                compareByDescending<InstalledApp> { preferences.appLaunchCounts[it.packageName] ?: 0 }
                    .thenBy { it.displayLabel.lowercase(Locale.getDefault()) }
            )
            DrawerSortOrder.RECENTLY_INSTALLED -> profileFiltered.sortedWith(
                compareByDescending<InstalledApp> { it.firstInstallTime }
                    .thenBy { it.displayLabel.lowercase(Locale.getDefault()) }
            )
        }
    }
    val filteredApps = remember(baseApps, effectiveSearchQuery, preferences.recentPackages) {
        if (effectiveSearchQuery.isBlank()) baseApps
        else LauncherViewModel.rankApps(baseApps, effectiveSearchQuery, preferences.recentPackages)
    }
    val visibleByPkg = remember(allApps, hasWorkProfileApps, selectedWorkTab) {
        allApps
            .filter { !it.isHidden && (!hasWorkProfileApps || it.isWorkProfile == selectedWorkTab) }
            .associateBy { it.packageName }
    }
    val recentApps = remember(visibleByPkg, preferences.recentPackages, preferences.drawerRecentCount) {
        val limit = preferences.drawerRecentCount.coerceIn(1, LauncherPreferences.MAX_TRACKED_APPS)
        preferences.recentPackages.mapNotNull { visibleByPkg[it] }.distinctBy { it.packageName }.take(limit)
    }
    val frequentApps = remember(visibleByPkg, preferences.appLaunchCounts, preferences.recentPackages, preferences.drawerFrequentCount) {
        val limit = preferences.drawerFrequentCount.coerceIn(1, LauncherPreferences.MAX_TRACKED_APPS)
        val recentRank = preferences.recentPackages.withIndex().associate { it.value to it.index }
        val ranked = preferences.appLaunchCounts
            .entries
            .filter { it.value > 0 && visibleByPkg.containsKey(it.key) }
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { recentRank[it.key] ?: Int.MAX_VALUE }
                    .thenBy { visibleByPkg[it.key]?.displayLabel?.lowercase(Locale.getDefault()) ?: "" }
            )
            .mapNotNull { visibleByPkg[it.key] }
            .take(limit)
        if (ranked.isNotEmpty()) ranked else recentApps.take(limit)
    }
    val duplicateTags = remember(filteredApps) { computeDuplicateAppTags(filteredApps) }
    val hiddenCount = remember(allApps) { allApps.count { it.isHidden } }

    @Composable
    fun DrawerSearchBar() {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = cardSurfaceAlpha),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("drawer_search_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search apps",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search apps",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                val target = if (searchQuery == effectiveSearchQuery) {
                                    filteredApps.firstOrNull()
                                } else {
                                    LauncherViewModel.rankApps(baseApps, searchQuery, preferences.recentPackages).firstOrNull()
                                }
                                target?.let(onLaunchApp)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                            .testTag("drawer_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("drawer_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_drawer_screen")
    ) {
        // Edge-to-edge App Drawer Background / Wallpaper Layer
        when (preferences.drawerBackgroundMode) {
            DrawerBackgroundMode.THEME_SURFACE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            }
            DrawerBackgroundMode.MATCH_HOME -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("drawer_wallpaper_backdrop")
                ) {
                    MinimalistThemeBackdrop(
                        theme = preferences.homeDesignTheme,
                        isDark = isDark,
                        wallpaperMode = preferences.wallpaperMode,
                        wallpaperBitmap = homeWallpaperBitmap,
                        curatedWallpaperId = preferences.curatedWallpaperId,
                        wallpaperDimAlpha = preferences.drawerWallpaperDimAlpha,
                        wallpaperBlurDp = preferences.drawerWallpaperBlurDp
                    )
                    if (preferences.wallpaperMode == WallpaperMode.THEME_ARTWORK &&
                        curatedHomeWallpaper == null &&
                        preferences.drawerWallpaperDimAlpha > 0.01f
                    ) {
                        val artworkScrim = if (isDark) {
                            Color.Black.copy(alpha = (preferences.drawerWallpaperDimAlpha * 0.65f).coerceIn(0f, 0.72f))
                        } else {
                            Color.White.copy(alpha = (preferences.drawerWallpaperDimAlpha * 0.45f).coerceIn(0f, 0.48f))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(artworkScrim)
                        )
                    }
                }
            }
            DrawerBackgroundMode.CUSTOM_PHOTO -> {
                if (drawerWallpaperBitmap != null) {
                    MinimalistThemeBackdrop(
                        theme = preferences.homeDesignTheme,
                        isDark = isDark,
                        wallpaperMode = WallpaperMode.CUSTOM_PHOTO,
                        wallpaperBitmap = drawerWallpaperBitmap,
                        wallpaperDimAlpha = preferences.drawerWallpaperDimAlpha,
                        wallpaperBlurDp = preferences.drawerWallpaperBlurDp,
                        modifier = Modifier.testTag("drawer_wallpaper_backdrop")
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                }
            }
            DrawerBackgroundMode.SYSTEM_TRANSPARENT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = preferences.drawerWallpaperDimAlpha.coerceIn(0f, 0.88f)))
                        .testTag("drawer_wallpaper_backdrop")
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = islandTopClearance)
                .navigationBarsPadding()
                .imePadding()
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Clean One UI Drawer Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("drawer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = drawerInkColor
                        )
                    }
                    Text(
                        text = "Apps",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = drawerInkColor
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hiddenCount > 0) {
                        FilterChip(
                            selected = showHiddenApps,
                            onClick = {
                                if (!showHiddenApps && preferences.requireBiometricForHiddenApps) {
                                    onRequestBiometricUnlock { showHiddenApps = true }
                                } else {
                                    showHiddenApps = !showHiddenApps
                                }
                            },
                            colors = drawerChipColors,
                            border = drawerChipBorder,
                            label = { Text(if (showHiddenApps) "Showing Hidden" else "Hidden ($hiddenCount)") },
                            modifier = Modifier.testTag("drawer_hidden_toggle")
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("drawer_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Home screen settings",
                            tint = drawerInkColor
                        )
                    }
                }
            }

            // Dedicated Personal / Work Profile tabs (automatically shown when Work Profile apps exist)
            if (hasWorkProfileApps) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_profile_tabs"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !selectedWorkTab,
                        onClick = { selectedWorkTab = false },
                        colors = drawerChipColors,
                        border = drawerChipBorder,
                        label = { Text("Personal") },
                        modifier = Modifier.testTag("drawer_tab_personal")
                    )
                    FilterChip(
                        selected = selectedWorkTab,
                        onClick = { selectedWorkTab = true },
                        colors = drawerChipColors,
                        border = drawerChipBorder,
                        label = { Text("Work") },
                        modifier = Modifier.testTag("drawer_tab_work")
                    )
                    Spacer(Modifier.weight(1f))
                    if (selectedWorkTab) {
                        FilterChip(
                            selected = isWorkProfilePaused,
                            onClick = onToggleWorkProfilePaused,
                            colors = drawerChipColors,
                            border = drawerChipBorder,
                            label = { Text(if (isWorkProfilePaused) "Resume work" else "Pause work") },
                            modifier = Modifier.testTag("drawer_work_pause_toggle")
                        )
                    }
                }
            }

            // Optional View Mode Switcher (Grid / Folders / A-Z) + Sort Order chip
            if (preferences.drawerShowLayoutSwitcher && preferences.drawerShowMainApps) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_layout_switcher"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrawerViewMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.drawerViewMode == mode,
                            onClick = { onSetDrawerViewMode(mode) },
                            colors = drawerChipColors,
                            border = drawerChipBorder,
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("drawer_mode_${mode.name}")
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    FilterChip(
                        selected = preferences.drawerSortOrder != DrawerSortOrder.ALPHABETICAL_AZ,
                        onClick = {
                            val entries = DrawerSortOrder.entries
                            val nextIdx = (entries.indexOf(preferences.drawerSortOrder) + 1) % entries.size
                            onSetDrawerSortOrder(entries[nextIdx])
                        },
                        colors = drawerChipColors,
                        border = drawerChipBorder,
                        label = { Text(preferences.drawerSortOrder.label) },
                        modifier = Modifier.testTag("drawer_sort_button")
                    )
                }
            }

            if (preferences.drawerSearchBarPosition == DrawerSearchBarPosition.TOP) {
                DrawerSearchBar()
            }

            // Main Drawer Content Area (Dynamic container-based pagination, adaptive columns & auto-dismiss keyboard on scroll)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(dismissKeyboardOnScroll)
            ) {
                val viewportHeightDp = maxHeight.value
                val adaptiveExtraCols = when {
                    maxWidth >= 840.dp -> 2
                    maxWidth >= 600.dp -> 1
                    else -> 0
                }
                val effectiveDrawerCols = (preferences.drawerGridColumns + adaptiveExtraCols).coerceIn(3, 7)
                val showRecent = preferences.drawerShowRecentApps && searchQuery.isBlank() && recentApps.isNotEmpty()
                val showFrequent = preferences.drawerShowFrequentApps && searchQuery.isBlank() && frequentApps.isNotEmpty()

                val maxRecentFreqRowsPerPage = ((viewportHeightDp - 88f) / 82f).toInt().coerceIn(3, 6)
                val leadingHorizontalPages = remember(
                    showRecent,
                    recentApps,
                    preferences.drawerRecentColumns,
                    showFrequent,
                    frequentApps,
                    preferences.drawerFrequentColumns,
                    maxRecentFreqRowsPerPage
                ) {
                    buildRecentFrequentHorizontalPages(
                        showRecent = showRecent,
                        recentApps = recentApps,
                        recentCols = preferences.drawerRecentColumns,
                        showFrequent = showFrequent,
                        frequentApps = frequentApps,
                        frequentCols = preferences.drawerFrequentColumns,
                        maxRowsPerPage = maxRecentFreqRowsPerPage
                    )
                }

                when {
                    searchQuery.isNotBlank() -> {
                        if (filteredApps.isEmpty()) {
                            DrawerEmptyState("No apps found", textColor = drawerSecondaryInkColor)
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("app_drawer_list"),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(
                                    items = filteredApps,
                                    key = { it.componentKey },
                                    contentType = { "app_row" }
                                ) { app ->
                                    DrawerListRow(
                                        app = app,
                                        preferences = preferences,
                                        appRepository = appRepository,
                                        duplicateTag = duplicateTags[app.componentKey],
                                        notificationCount = notificationCounts[app.packageName] ?: 0,
                                        badgeStyle = badgeStyle,
                                        labelColor = drawerInkColor,
                                        highlightQuery = effectiveSearchQuery.ifBlank { searchQuery },
                                        onLaunch = { onLaunchApp(app) },
                                        onLongPress = { actionTargetApp = app }
                                    )
                                }
                            }
                        }
                    }

                    !preferences.drawerShowMainApps -> {
                        if (!showRecent && !showFrequent) {
                            DrawerEmptyState(
                                "Apps grid is hidden. Search above or enable sections in Settings.",
                                textColor = drawerSecondaryInkColor
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("drawer_compact_sections_list"),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 8.dp)
                            ) {
                                if (showRecent) {
                                    item(key = "recent_full_section", contentType = "section_card") {
                                        DrawerCustomAppsGridCard(
                                            title = "Recent apps",
                                            subtitle = "Top ${recentApps.size}",
                                            apps = recentApps,
                                            columns = preferences.drawerRecentColumns,
                                            preferences = preferences,
                                            appRepository = appRepository,
                                            notificationCounts = notificationCounts,
                                            badgeStyle = badgeStyle,
                                            sectionTestTag = "drawer_recent_row",
                                            itemTagPrefix = "drawer_recent_",
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = { actionTargetApp = it },
                                            cardSurfaceAlpha = cardSurfaceAlpha
                                        )
                                    }
                                }
                                if (showFrequent) {
                                    item(key = "frequent_full_section", contentType = "section_card") {
                                        DrawerCustomAppsGridCard(
                                            title = "Frequently used",
                                            subtitle = "Top ${frequentApps.size}",
                                            apps = frequentApps,
                                            columns = preferences.drawerFrequentColumns,
                                            preferences = preferences,
                                            appRepository = appRepository,
                                            notificationCounts = notificationCounts,
                                            badgeStyle = badgeStyle,
                                            sectionTestTag = "drawer_frequent_section",
                                            itemTagPrefix = "drawer_frequent_",
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = { actionTargetApp = it },
                                            cardSurfaceAlpha = cardSurfaceAlpha
                                        )
                                    }
                                }
                            }
                        }
                    }

                    filteredApps.isEmpty() -> {
                        DrawerEmptyState("No apps found", textColor = drawerSecondaryInkColor)
                    }

                    // --- MENU LIST (A–Z) MODE: Vertical OR Horizontal Paged ---
                    preferences.drawerViewMode == DrawerViewMode.ALPHABETICAL -> {
                        if (preferences.drawerListScrollDirection == DrawerScrollDirection.HORIZONTAL) {
                            val listItemsPerPage = ((viewportHeightDp - 58f) / 56f).toInt().coerceIn(5, 14)
                            val listAppPages = remember(filteredApps, listItemsPerPage) {
                                filteredApps.chunked(listItemsPerPage)
                            }
                            val totalPages = (leadingHorizontalPages.size + listAppPages.size).coerceAtLeast(1)
                            val listPager = rememberPagerState(pageCount = { totalPages })

                            val pageLabel = remember(listPager.currentPage, leadingHorizontalPages, listAppPages) {
                                if (listPager.currentPage < leadingHorizontalPages.size) {
                                    leadingHorizontalPages[listPager.currentPage].label
                                } else {
                                    val appPageIdx = listPager.currentPage - leadingHorizontalPages.size
                                    val itemsOnPage = listAppPages.getOrNull(appPageIdx).orEmpty()
                                    val firstChar = itemsOnPage.firstOrNull()?.displayLabel?.trim()?.firstOrNull()?.uppercaseChar()
                                    val lastChar = itemsOnPage.lastOrNull()?.displayLabel?.trim()?.firstOrNull()?.uppercaseChar()
                                    val range = if (firstChar != null && lastChar != null) {
                                        if (firstChar == lastChar) "$firstChar" else "$firstChar – $lastChar"
                                    } else "Apps"
                                    "$range · ${appPageIdx + 1}/${listAppPages.size.coerceAtLeast(1)}"
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                HorizontalPager(
                                    state = listPager,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .testTag("app_drawer_list")
                                ) { pageIdx ->
                                    if (pageIdx < leadingHorizontalPages.size) {
                                        DrawerSectionPageContent(
                                            page = leadingHorizontalPages[pageIdx],
                                            preferences = preferences,
                                            appRepository = appRepository,
                                            notificationCounts = notificationCounts,
                                            badgeStyle = badgeStyle,
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = { actionTargetApp = it },
                                            cardSurfaceAlpha = cardSurfaceAlpha
                                        )
                                    } else {
                                        val itemsOnPage = listAppPages.getOrElse(pageIdx - leadingHorizontalPages.size) { emptyList() }
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            items(
                                                items = itemsOnPage,
                                                key = { it.componentKey },
                                                contentType = { "app_row" }
                                            ) { app ->
                                                DrawerListRow(
                                                    app = app,
                                                    preferences = preferences,
                                                    appRepository = appRepository,
                                                    duplicateTag = duplicateTags[app.componentKey],
                                                    notificationCount = notificationCounts[app.packageName] ?: 0,
                                                    badgeStyle = badgeStyle,
                                                    labelColor = drawerInkColor,
                                                    onLaunch = { onLaunchApp(app) },
                                                    onLongPress = { actionTargetApp = app }
                                                )
                                            }
                                        }
                                    }
                                }
                                DrawerPageIndicatorBar(
                                    pageCount = totalPages,
                                    currentPage = listPager.currentPage,
                                    currentLabel = pageLabel,
                                    onSelectPage = { target -> scope.launch { listPager.animateScrollToPage(target) } },
                                    labelColor = drawerSecondaryInkColor
                                )
                            }
                        } else {
                            // Vertical A-Z List with integrated Recent / Frequent + One UI Fast Scroller
                            val listState = rememberLazyListState()
                            val headerCount = (if (showRecent) 1 else 0) + (if (showFrequent) 1 else 0)
                            val letterIndexMap = remember(filteredApps, headerCount) {
                                val map = linkedMapOf<Char, Int>()
                                filteredApps.forEachIndexed { idx, app ->
                                    val first = app.displayLabel.trim().firstOrNull()?.uppercaseChar() ?: '#'
                                    val key = if (first in 'A'..'Z') first else '#'
                                    if (!map.containsKey(key)) {
                                        map[key] = headerCount + idx
                                    }
                                }
                                map
                            }
                            val indexLetters = remember(letterIndexMap) {
                                val all = mutableListOf<Char>()
                                if (letterIndexMap.containsKey('#')) all.add('#')
                                for (c in 'A'..'Z') {
                                    if (letterIndexMap.containsKey(c)) all.add(c)
                                }
                                all
                            }
                            var activeScrubLetter by remember { mutableStateOf<Char?>(null) }

                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(end = if (indexLetters.size >= 4) 26.dp else 0.dp)
                                        .testTag("app_drawer_list"),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (showRecent) {
                                        item(key = "az_recent_section", contentType = "section_card") {
                                            DrawerCustomAppsGridCard(
                                                title = "Recent apps",
                                                subtitle = "Top ${recentApps.size}",
                                                apps = recentApps,
                                                columns = preferences.drawerRecentColumns,
                                                preferences = preferences,
                                                appRepository = appRepository,
                                                notificationCounts = notificationCounts,
                                                badgeStyle = badgeStyle,
                                                sectionTestTag = "drawer_recent_row",
                                                itemTagPrefix = "drawer_recent_",
                                                onLaunchApp = onLaunchApp,
                                                onLongPressApp = { actionTargetApp = it },
                                                cardSurfaceAlpha = cardSurfaceAlpha,
                                                modifier = Modifier.padding(bottom = 8.dp)
                                            )
                                        }
                                    }
                                    if (showFrequent) {
                                        item(key = "az_frequent_section", contentType = "section_card") {
                                            DrawerCustomAppsGridCard(
                                                title = "Frequently used",
                                                subtitle = "Top ${frequentApps.size}",
                                                apps = frequentApps,
                                                columns = preferences.drawerFrequentColumns,
                                                preferences = preferences,
                                                appRepository = appRepository,
                                                notificationCounts = notificationCounts,
                                                badgeStyle = badgeStyle,
                                                sectionTestTag = "drawer_frequent_section",
                                                itemTagPrefix = "drawer_frequent_",
                                                onLaunchApp = onLaunchApp,
                                                onLongPressApp = { actionTargetApp = it },
                                                cardSurfaceAlpha = cardSurfaceAlpha,
                                                modifier = Modifier.padding(bottom = 8.dp)
                                            )
                                        }
                                    }
                                    items(
                                        items = filteredApps,
                                        key = { it.componentKey },
                                        contentType = { "app_row" }
                                    ) { app ->
                                        DrawerListRow(
                                            app = app,
                                            preferences = preferences,
                                            appRepository = appRepository,
                                            duplicateTag = duplicateTags[app.componentKey],
                                            notificationCount = notificationCounts[app.packageName] ?: 0,
                                            badgeStyle = badgeStyle,
                                            labelColor = drawerInkColor,
                                            onLaunch = { onLaunchApp(app) },
                                            onLongPress = { actionTargetApp = app }
                                        )
                                    }
                                }

                                // A-Z Fast Scroller Rail
                                if (indexLetters.size >= 4) {
                                    var railHeightPx by remember { mutableIntStateOf(1) }
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .fillMaxHeight()
                                            .width(24.dp)
                                            .padding(vertical = 8.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                MaterialTheme.colorScheme.surface.copy(
                                                    alpha = if (isWallpaperBackdropActive) 0.72f else 0.45f
                                                )
                                            )
                                            .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                                            .pointerInput(indexLetters, letterIndexMap) {
                                                fun jumpToY(y: Float) {
                                                    val frac = (y / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                                                    val idx = (frac * indexLetters.size).toInt().coerceIn(0, indexLetters.lastIndex)
                                                    val letter = indexLetters[idx]
                                                    if (activeScrubLetter != letter) {
                                                        activeScrubLetter = letter
                                                        if (preferences.hapticsEnabled) {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                        letterIndexMap[letter]?.let { targetIdx ->
                                                            scope.launch { listState.scrollToItem(targetIdx) }
                                                        }
                                                    }
                                                }
                                                detectTapGestures(
                                                    onPress = { offset ->
                                                        jumpToY(offset.y)
                                                        tryAwaitRelease()
                                                        activeScrubLetter = null
                                                    }
                                                )
                                            }
                                            .pointerInput(indexLetters, letterIndexMap) {
                                                fun jumpToY(y: Float) {
                                                    val frac = (y / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                                                    val idx = (frac * indexLetters.size).toInt().coerceIn(0, indexLetters.lastIndex)
                                                    val letter = indexLetters[idx]
                                                    if (activeScrubLetter != letter) {
                                                        activeScrubLetter = letter
                                                        if (preferences.hapticsEnabled) {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                        letterIndexMap[letter]?.let { targetIdx ->
                                                            scope.launch { listState.scrollToItem(targetIdx) }
                                                        }
                                                    }
                                                }
                                                detectVerticalDragGestures(
                                                    onDragStart = { offset -> jumpToY(offset.y) },
                                                    onVerticalDrag = { change, _ ->
                                                        change.consume()
                                                        jumpToY(change.position.y)
                                                    },
                                                    onDragEnd = { activeScrubLetter = null },
                                                    onDragCancel = { activeScrubLetter = null }
                                                )
                                            }
                                            .testTag("drawer_fast_scroller"),
                                        verticalArrangement = Arrangement.SpaceEvenly,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        indexLetters.forEach { letter ->
                                            val highlighted = activeScrubLetter == letter
                                            Text(
                                                text = letter.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (highlighted) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    // Floating letter preview bubble
                                    activeScrubLetter?.let { letter ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            shadowElevation = 8.dp,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(64.dp)
                                                .testTag("drawer_fast_scroll_bubble")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = letter.toString(),
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // --- FOLDERS MODE: Custom User Folders + Auto Category Folders (Vertical OR Horizontal Paged) ---
                    preferences.drawerViewMode == DrawerViewMode.FOLDERS -> {
                        val appsMap = remember(filteredApps) { filteredApps.associateBy { it.packageName } }
                        val resolvedCustomFolders = remember(preferences.drawerCustomFolders, appsMap) {
                            preferences.drawerCustomFolders.mapNotNull { folder ->
                                val members = folder.packageNames.mapNotNull { appsMap[it] }
                                if (members.isEmpty()) null else folder to members
                            }
                        }
                        val grouped = remember(filteredApps) {
                            AppCategory.entries.mapNotNull { cat ->
                                val list = filteredApps.filter { it.category == cat }
                                if (list.isEmpty()) null else cat to list
                            }
                        }

                        if (preferences.drawerFoldersScrollDirection == DrawerScrollDirection.HORIZONTAL) {
                            val folderPages = remember(grouped, viewportHeightDp, maxWidth.value) {
                                val colsPerCard = ((maxWidth.value - 36f) / 78f).toInt().coerceIn(3, 6)
                                val budgetDp = (viewportHeightDp - 52f).coerceAtLeast(240f)
                                val packed = mutableListOf<List<Pair<AppCategory, List<InstalledApp>>>>()
                                var currentBucket = mutableListOf<Pair<AppCategory, List<InstalledApp>>>()
                                var usedDp = 0f
                                grouped.forEach { entry ->
                                    val rowCnt = (entry.second.size + colsPerCard - 1) / colsPerCard
                                    val estCardHeight = 68f + rowCnt * 78f + 12f
                                    if (currentBucket.isNotEmpty() && usedDp + estCardHeight > budgetDp) {
                                        packed.add(currentBucket.toList())
                                        currentBucket = mutableListOf(entry)
                                        usedDp = estCardHeight
                                    } else {
                                        currentBucket.add(entry)
                                        usedDp += estCardHeight
                                    }
                                }
                                if (currentBucket.isNotEmpty()) packed.add(currentBucket.toList())
                                packed.toList()
                            }
                            val hasCustomPage = resolvedCustomFolders.isNotEmpty()
                            val customPageCount = if (hasCustomPage) 1 else 0
                            val totalPages = (leadingHorizontalPages.size + customPageCount + folderPages.size).coerceAtLeast(1)
                            val folderPager = rememberPagerState(pageCount = { totalPages })
                            val pageLabel = remember(folderPager.currentPage, leadingHorizontalPages, customPageCount, folderPages) {
                                when {
                                    folderPager.currentPage < leadingHorizontalPages.size -> {
                                        leadingHorizontalPages[folderPager.currentPage].label
                                    }
                                    hasCustomPage && folderPager.currentPage == leadingHorizontalPages.size -> {
                                        "My folders (${resolvedCustomFolders.size})"
                                    }
                                    else -> {
                                        val fIdx = folderPager.currentPage - leadingHorizontalPages.size - customPageCount
                                        val cats = folderPages.getOrNull(fIdx).orEmpty().map { it.first.title }
                                        val title = cats.joinToString(" · ").ifBlank { "Folders" }
                                        "$title · ${fIdx + 1}/${folderPages.size.coerceAtLeast(1)}"
                                    }
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { showCreateCustomFolderDialog = true },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("New folder") },
                                        modifier = Modifier.testTag("drawer_new_custom_folder")
                                    )
                                }
                                HorizontalPager(
                                    state = folderPager,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .testTag("app_drawer_folders")
                                ) { pageIdx ->
                                    when {
                                        pageIdx < leadingHorizontalPages.size -> {
                                            DrawerSectionPageContent(
                                                page = leadingHorizontalPages[pageIdx],
                                                preferences = preferences,
                                                appRepository = appRepository,
                                                notificationCounts = notificationCounts,
                                                badgeStyle = badgeStyle,
                                                onLaunchApp = onLaunchApp,
                                                onLongPressApp = { actionTargetApp = it },
                                                cardSurfaceAlpha = cardSurfaceAlpha
                                            )
                                        }
                                        hasCustomPage && pageIdx == leadingHorizontalPages.size -> {
                                            LazyColumn(
                                                modifier = Modifier.fillMaxSize(),
                                                contentPadding = PaddingValues(vertical = 4.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                items(
                                                    items = resolvedCustomFolders,
                                                    key = { "h_custom_${it.first.id}" },
                                                    contentType = { "custom_folder_card" }
                                                ) { (customFolder, members) ->
                                                    DrawerCustomFolderCard(
                                                        folder = customFolder,
                                                        appsInFolder = members,
                                                        preferences = preferences,
                                                        appRepository = appRepository,
                                                        notificationCounts = notificationCounts,
                                                        badgeStyle = badgeStyle,
                                                        cardSurfaceAlpha = cardSurfaceAlpha,
                                                        onLaunchApp = onLaunchApp,
                                                        onLongPressApp = { actionTargetApp = it },
                                                        onEditFolder = { editingCustomFolder = customFolder },
                                                        onDeleteFolder = { onDeleteDrawerCustomFolder(customFolder.id) }
                                                    )
                                                }
                                            }
                                        }
                                        else -> {
                                            val bucket = folderPages.getOrElse(pageIdx - leadingHorizontalPages.size - customPageCount) { emptyList() }
                                            LazyColumn(
                                                modifier = Modifier.fillMaxSize(),
                                                contentPadding = PaddingValues(vertical = 4.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                items(
                                                    items = bucket,
                                                    key = { "h_cat_${it.first.name}" },
                                                    contentType = { "category_folder_card" }
                                                ) { (category, appsInCat) ->
                                                    DrawerCategoryFolderCard(
                                                        category = category,
                                                        appsInCat = appsInCat,
                                                        preferences = preferences,
                                                        appRepository = appRepository,
                                                        notificationCounts = notificationCounts,
                                                        badgeStyle = badgeStyle,
                                                        cardSurfaceAlpha = cardSurfaceAlpha,
                                                        onLaunchApp = onLaunchApp,
                                                        onLongPressApp = { actionTargetApp = it }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                DrawerPageIndicatorBar(
                                    pageCount = totalPages,
                                    currentPage = folderPager.currentPage,
                                    currentLabel = pageLabel,
                                    onSelectPage = { target -> scope.launch { folderPager.animateScrollToPage(target) } },
                                    labelColor = drawerSecondaryInkColor
                                )
                            }
                        } else {
                            // Vertical Folders scroll with Custom User Folders + Auto Category Folders
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("app_drawer_folders"),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 8.dp)
                            ) {
                                if (showRecent) {
                                    item(key = "folders_recent_section", contentType = "section_card") {
                                        DrawerCustomAppsGridCard(
                                            title = "Recent apps",
                                            subtitle = "Top ${recentApps.size}",
                                            apps = recentApps,
                                            columns = preferences.drawerRecentColumns,
                                            preferences = preferences,
                                            appRepository = appRepository,
                                            notificationCounts = notificationCounts,
                                            badgeStyle = badgeStyle,
                                            sectionTestTag = "drawer_recent_row",
                                            itemTagPrefix = "drawer_recent_",
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = { actionTargetApp = it },
                                            cardSurfaceAlpha = cardSurfaceAlpha
                                        )
                                    }
                                }
                                if (showFrequent) {
                                    item(key = "folders_frequent_section", contentType = "section_card") {
                                        DrawerCustomAppsGridCard(
                                            title = "Frequently used",
                                            subtitle = "Top ${frequentApps.size}",
                                            apps = frequentApps,
                                            columns = preferences.drawerFrequentColumns,
                                            preferences = preferences,
                                            appRepository = appRepository,
                                            notificationCounts = notificationCounts,
                                            badgeStyle = badgeStyle,
                                            sectionTestTag = "drawer_frequent_section",
                                            itemTagPrefix = "drawer_frequent_",
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = { actionTargetApp = it },
                                            cardSurfaceAlpha = cardSurfaceAlpha
                                        )
                                    }
                                }
                                item(key = "folders_custom_header", contentType = "section_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (resolvedCustomFolders.isNotEmpty()) "My folders" else "Custom folders",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = drawerSecondaryInkColor,
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                        FilterChip(
                                            selected = false,
                                            onClick = { showCreateCustomFolderDialog = true },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text("New folder") },
                                            modifier = Modifier.testTag("drawer_new_custom_folder")
                                        )
                                    }
                                }
                                items(
                                    items = resolvedCustomFolders,
                                    key = { "custom_${it.first.id}" },
                                    contentType = { "custom_folder_card" }
                                ) { (customFolder, members) ->
                                    DrawerCustomFolderCard(
                                        folder = customFolder,
                                        appsInFolder = members,
                                        preferences = preferences,
                                        appRepository = appRepository,
                                        notificationCounts = notificationCounts,
                                        badgeStyle = badgeStyle,
                                        cardSurfaceAlpha = cardSurfaceAlpha,
                                        onLaunchApp = onLaunchApp,
                                        onLongPressApp = { actionTargetApp = it },
                                        onEditFolder = { editingCustomFolder = customFolder },
                                        onDeleteFolder = { onDeleteDrawerCustomFolder(customFolder.id) }
                                    )
                                }
                                items(
                                    items = grouped,
                                    key = { it.first.name },
                                    contentType = { "category_folder_card" }
                                ) { (category, appsInCat) ->
                                    DrawerCategoryFolderCard(
                                        category = category,
                                        appsInCat = appsInCat,
                                        preferences = preferences,
                                        appRepository = appRepository,
                                        notificationCounts = notificationCounts,
                                        badgeStyle = badgeStyle,
                                        cardSurfaceAlpha = cardSurfaceAlpha,
                                        onLaunchApp = onLaunchApp,
                                        onLongPressApp = { actionTargetApp = it }
                                    )
                                }
                            }
                        }
                    }

                    // --- GRID MODE: Horizontal Paged (Zero-Squeeze) OR Vertical Scroll ---
                    else -> {
                        if (preferences.drawerGridScrollDirection == DrawerScrollDirection.VERTICAL) {
                            val cols = effectiveDrawerCols
                            val gridRows = remember(filteredApps, cols) { filteredApps.chunked(cols) }
                            val iconSize = when {
                                cols >= 5 -> 44.dp
                                cols <= 3 -> 52.dp
                                else -> 48.dp
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("app_drawer_grid"),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 12.dp)
                            ) {
                                if (showRecent) {
                                    item(key = "grid_v_recent_section", contentType = "section_card") {
                                        DrawerCustomAppsGridCard(
                                            title = "Recent apps",
                                            subtitle = "Top ${recentApps.size}",
                                            apps = recentApps,
                                            columns = preferences.drawerRecentColumns,
                                            preferences = preferences,
                                            appRepository = appRepository,
                                            notificationCounts = notificationCounts,
                                            badgeStyle = badgeStyle,
                                            sectionTestTag = "drawer_recent_row",
                                            itemTagPrefix = "drawer_recent_",
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = { actionTargetApp = it },
                                            cardSurfaceAlpha = cardSurfaceAlpha
                                        )
                                    }
                                }
                                if (showFrequent) {
                                    item(key = "grid_v_frequent_section", contentType = "section_card") {
                                        DrawerCustomAppsGridCard(
                                            title = "Frequently used",
                                            subtitle = "Top ${frequentApps.size}",
                                            apps = frequentApps,
                                            columns = preferences.drawerFrequentColumns,
                                            preferences = preferences,
                                            appRepository = appRepository,
                                            notificationCounts = notificationCounts,
                                            badgeStyle = badgeStyle,
                                            sectionTestTag = "drawer_frequent_section",
                                            itemTagPrefix = "drawer_frequent_",
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = { actionTargetApp = it },
                                            cardSurfaceAlpha = cardSurfaceAlpha
                                        )
                                    }
                                }
                                if (showRecent || showFrequent) {
                                    item(key = "grid_v_all_apps_header", contentType = "section_header") {
                                        Text(
                                            text = "All apps",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = drawerSecondaryInkColor,
                                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                        )
                                    }
                                }
                                itemsIndexed(
                                    items = gridRows,
                                    key = { idx, rowApps -> "grid_row_${idx}_${rowApps.firstOrNull()?.componentKey ?: idx}" },
                                    contentType = { _, _ -> "grid_row" }
                                ) { _, rowApps ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        for (colIdx in 0 until cols) {
                                            val app = rowApps.getOrNull(colIdx)
                                            if (app != null) {
                                                DrawerGridAppTile(
                                                    app = app,
                                                    preferences = preferences,
                                                    appRepository = appRepository,
                                                    iconSize = iconSize,
                                                    labelColor = drawerInkColor,
                                                    duplicateTag = duplicateTags[app.componentKey],
                                                    notificationCount = notificationCounts[app.packageName] ?: 0,
                                                    badgeStyle = badgeStyle,
                                                    onLaunch = { onLaunchApp(app) },
                                                    onLongPress = { actionTargetApp = app },
                                                    onStartDragToHome = { dragged, _ -> draggingApp = dragged },
                                                    onUpdateDragToHome = { _ -> },
                                                    onEndDragToHome = { dragged, _ ->
                                                        draggingApp = null
                                                        onAddAppToHome(dragged.packageName)
                                                        onBack()
                                                    },
                                                    onCancelDragToHome = { draggingApp = null },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Horizontal Paged Grid: Recent & Frequent flow onto leading pages so All Apps pages NEVER squeeze
                            DrawerGridPager(
                                apps = filteredApps,
                                leadingPages = leadingHorizontalPages,
                                preferences = preferences,
                                appRepository = appRepository,
                                notificationCounts = notificationCounts,
                                onLaunchApp = onLaunchApp,
                                onLongPressApp = { actionTargetApp = it },
                                onStartDragToHome = { app, _ -> draggingApp = app },
                                onUpdateDragToHome = { _ -> },
                                onEndDragToHome = { app, _ ->
                                    draggingApp = null
                                    onAddAppToHome(app.packageName)
                                    onBack()
                                },
                                onCancelDragToHome = { draggingApp = null },
                                labelColor = drawerInkColor,
                                secondaryLabelColor = drawerSecondaryInkColor,
                                cardSurfaceAlpha = cardSurfaceAlpha,
                                columnsOverride = effectiveDrawerCols,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            if (preferences.drawerSearchBarPosition == DrawerSearchBarPosition.BOTTOM) {
                DrawerSearchBar()
            }
        }

        // Crisp drag-to-Home indicator pill
        draggingApp?.let { dragged ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .testTag("drawer_drag_to_home_pill")
            ) {
                Text(
                    text = "Release to add \"${dragged.displayLabel}\" to Home",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
        }
    }

    actionTargetApp?.let { target ->
        val shortcuts = remember(target.componentKey) { appRepository.getAppShortcuts(target) }
        AlertDialog(
            onDismissRequest = { actionTargetApp = null },
            modifier = Modifier.testTag("drawer_app_menu_dialog"),
            title = { Text(target.displayLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (shortcuts.isNotEmpty()) {
                        shortcuts.forEachIndexed { idx, shortcut ->
                            var scBitmap by remember(shortcut.packageName, shortcut.id) {
                                mutableStateOf<android.graphics.Bitmap?>(null)
                            }
                            LaunchedEffect(shortcut.packageName, shortcut.id) {
                                scBitmap = appRepository.loadShortcutIconBitmap(shortcut)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        actionTargetApp = null
                                        onLaunchAppShortcut(shortcut)
                                    }
                                    .minimumInteractiveComponentSize()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("drawer_menu_shortcut_$idx"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val bmp = scBitmap
                                if (bmp != null && !bmp.isRecycled) {
                                    androidx.compose.foundation.Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = shortcut.shortLabel,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = shortcut.shortLabel,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = shortcut.shortLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    DrawerMenuActionRow(
                        icon = Icons.Rounded.Home,
                        label = if (target.isPinned) "Remove from Home" else "Add to Home",
                        testTag = "drawer_menu_pin",
                        onClick = {
                            if (target.isPinned) onRemoveAppFromHome(target.packageName) else onAddAppToHome(target.packageName)
                            actionTargetApp = null
                        }
                    )
                    DrawerMenuActionRow(
                        icon = Icons.Rounded.Edit,
                        label = "Edit icon & name",
                        testTag = "drawer_menu_edit_icon",
                        onClick = {
                            actionTargetApp = null
                            iconEditTargetApp = target
                        }
                    )
                    DrawerMenuActionRow(
                        icon = if (target.isHidden) Icons.Rounded.Check else Icons.Rounded.Lock,
                        label = if (target.isHidden) "Unhide app" else "Hide app",
                        testTag = "drawer_menu_hide",
                        onClick = {
                            onToggleHideApp(target.packageName)
                            actionTargetApp = null
                        }
                    )
                    DrawerMenuActionRow(
                        icon = Icons.Rounded.Info,
                        label = "App info",
                        testTag = "drawer_menu_info",
                        onClick = {
                            onOpenAppInfo(target)
                            actionTargetApp = null
                        }
                    )
                    DrawerMenuActionRow(
                        icon = Icons.Rounded.Delete,
                        label = "Uninstall",
                        isDestructive = true,
                        testTag = "drawer_menu_uninstall",
                        onClick = {
                            onUninstallApp(target.packageName)
                            actionTargetApp = null
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTargetApp = null }) { Text("Close") }
            }
        )
    }

    iconEditTargetApp?.let { target ->
        AppIconEditorDialog(
            app = target,
            currentSpec = preferences.customAppIcons[target.packageName],
            appRepository = appRepository,
            iconPackStyle = preferences.iconPackStyle,
            iconShape = preferences.iconShape,
            onPickCustomPhoto = { onPickCustomAppIconPhoto(target.packageName) },
            onSave = { label, spec -> onSaveCustomAppIcon(target.packageName, label, spec) },
            onDismiss = { iconEditTargetApp = null }
        )
    }

    if (showCreateCustomFolderDialog || editingCustomFolder != null) {
        val editing = editingCustomFolder
        DrawerCustomFolderDialog(
            existingFolder = editing,
            allApps = allApps,
            preferences = preferences,
            appRepository = appRepository,
            onSave = { name, pkgs, colorHex ->
                if (editing == null) {
                    onCreateDrawerCustomFolder(name, pkgs, colorHex)
                } else {
                    onUpdateDrawerCustomFolder(editing.id, name, pkgs, colorHex)
                }
            },
            onDelete = editing?.let { folder -> { onDeleteDrawerCustomFolder(folder.id) } },
            onDismiss = {
                showCreateCustomFolderDialog = false
                editingCustomFolder = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun DrawerCustomFolderCard(
    folder: DrawerCustomFolder,
    appsInFolder: List<InstalledApp>,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    notificationCounts: Map<String, Int>,
    badgeStyle: NotificationBadgeStyle,
    cardSurfaceAlpha: Float = 1f,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onEditFolder: () -> Unit,
    onDeleteFolder: () -> Unit
) {
    val accentTint = folder.colorHex?.let { Color(it) }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = (accentTint?.copy(alpha = 0.16f) ?: MaterialTheme.colorScheme.surface)
            .copy(alpha = cardSurfaceAlpha.coerceIn(0.45f, 1f)),
        border = BorderStroke(
            width = 1.dp,
            color = accentTint?.copy(alpha = 0.55f) ?: MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drawer_custom_folder_${folder.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${appsInFolder.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onEditFolder,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("drawer_custom_folder_edit_${folder.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit ${folder.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteFolder,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("drawer_custom_folder_delete_${folder.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete ${folder.name}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                appsInFolder.forEach { app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onLongPressApp(app) }
                            )
                            .padding(vertical = 4.dp)
                            .testTag("drawer_custom_folder_app_${app.packageName}")
                    ) {
                        Box {
                            AppIconAvatar(
                                app = app,
                                appRepository = appRepository,
                                style = preferences.iconPackStyle,
                                shape = preferences.iconShape,
                                size = 42.dp,
                                customIcon = preferences.customAppIcons[app.packageName]
                            )
                            OneUiNotificationBadge(
                                count = notificationCounts[app.packageName] ?: 0,
                                style = badgeStyle,
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = app.displayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun DrawerCategoryFolderCard(
    category: AppCategory,
    appsInCat: List<InstalledApp>,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    notificationCounts: Map<String, Int>,
    badgeStyle: NotificationBadgeStyle,
    cardSurfaceAlpha: Float = 1f,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = cardSurfaceAlpha.coerceIn(0.4f, 1f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${appsInCat.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                appsInCat.forEach { app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onLongPressApp(app) }
                            )
                            .padding(vertical = 4.dp)
                            .testTag("drawer_folder_app_${app.packageName}")
                    ) {
                        Box {
                            AppIconAvatar(
                                app = app,
                                appRepository = appRepository,
                                style = preferences.iconPackStyle,
                                shape = preferences.iconShape,
                                size = 42.dp,
                                customIcon = preferences.customAppIcons[app.packageName]
                            )
                            OneUiNotificationBadge(
                                count = notificationCounts[app.packageName] ?: 0,
                                style = badgeStyle,
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = app.displayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerEmptyState(
    message: String,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerListRow(
    app: InstalledApp,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    duplicateTag: String?,
    notificationCount: Int,
    badgeStyle: NotificationBadgeStyle,
    labelColor: Color = MaterialTheme.colorScheme.onBackground,
    highlightQuery: String = "",
    onLaunch: () -> Unit,
    onLongPress: () -> Unit
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    val annotatedLabel = remember(app.displayLabel, highlightQuery, highlightColor) {
        val trimmed = highlightQuery.trim()
        if (trimmed.isEmpty()) {
            buildAnnotatedString { append(app.displayLabel) }
        } else {
            val idx = app.displayLabel.indexOf(trimmed, ignoreCase = true)
            if (idx < 0) {
                buildAnnotatedString { append(app.displayLabel) }
            } else {
                buildAnnotatedString {
                    append(app.displayLabel.substring(0, idx))
                    withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
                        append(app.displayLabel.substring(idx, idx + trimmed.length))
                    }
                    append(app.displayLabel.substring(idx + trimmed.length))
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .alpha(if (app.isHidden) 0.55f else 1f)
            .combinedClickable(
                onClick = onLaunch,
                onLongClick = onLongPress
            )
            .minimumInteractiveComponentSize()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("drawer_list_app_${app.packageName}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconAvatar(
            app = app,
            appRepository = appRepository,
            style = preferences.iconPackStyle,
            shape = preferences.iconShape,
            size = 38.dp,
            customIcon = preferences.customAppIcons[app.packageName]
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = annotatedLabel,
                style = MaterialTheme.typography.bodyLarge,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (duplicateTag != null) {
                Text(
                    text = duplicateTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        OneUiNotificationBadge(
            count = notificationCount,
            style = badgeStyle
        )
    }
}

@Composable
private fun DrawerMenuActionRow(
    icon: ImageVector,
    label: String,
    testTag: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}
