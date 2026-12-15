package com.example.ui.screens

import android.app.WallpaperManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.AppRepository
import com.example.model.AppShortcutItem
import com.example.model.ClockDateStyle
import com.example.model.ContactRecord
import com.example.model.CustomAppIconSpec
import com.example.model.FocusProfileMode
import com.example.model.GestureTrigger
import com.example.model.GridCoord
import com.example.model.HomeFolder
import com.example.model.HomeGridEngine
import com.example.model.HomeGridItem
import com.example.model.HomePageTransitionEffect
import com.example.model.HostedWidgetRecord
import com.example.model.InstalledApp
import com.example.model.LauncherDestination
import com.example.model.LauncherPreferences
import com.example.model.MessageThread
import com.example.model.QuickSystemAction
import com.example.model.SearchBarPosition
import com.example.model.WallpaperMode
import com.example.ui.components.BuiltInHomeWidgetsStrip
import com.example.ui.components.GlobalSearchOverlay
import com.example.ui.components.HomeAppTile
import com.example.ui.components.HomeBottomDockBar
import com.example.ui.components.HomeDialogsHost
import com.example.ui.components.HomeFolderTile
import com.example.ui.components.HomeRemoveDropZone
import com.example.ui.components.MinimalistThemeBackdrop
import com.example.ui.components.OneUiHomeClockHeader
import com.example.ui.components.OneUiHomeEditBottomBar
import com.example.ui.components.OneUiMultiSelectBar
import com.example.ui.components.PersistentSearchDock
import com.example.ui.components.SmartWidgetStackCard
import com.example.ui.components.detectHomeDragGestures
import com.example.ui.components.detectHomeDragGesturesAfterLongPress
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.LocalQuietSemanticColors
import com.example.ui.theme.isLauncherDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

private sealed class ActiveHomeDrag {
    abstract val pointerInCanvas: Offset
    abstract val grabOffset: Offset
    abstract val itemSizePx: IntSize

    data class GridApp(
        val app: InstalledApp,
        override val pointerInCanvas: Offset,
        override val grabOffset: Offset,
        override val itemSizePx: IntSize
    ) : ActiveHomeDrag()

    data class GridFolder(
        val folder: HomeFolder,
        val memberApps: List<InstalledApp>,
        override val pointerInCanvas: Offset,
        override val grabOffset: Offset,
        override val itemSizePx: IntSize
    ) : ActiveHomeDrag()

    data class DockApp(
        val app: InstalledApp,
        override val pointerInCanvas: Offset,
        override val grabOffset: Offset,
        override val itemSizePx: IntSize
    ) : ActiveHomeDrag()

    data class SystemWidget(
        val record: HostedWidgetRecord,
        override val pointerInCanvas: Offset,
        override val grabOffset: Offset,
        override val itemSizePx: IntSize
    ) : ActiveHomeDrag()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    preferences: LauncherPreferences,
    allApps: List<InstalledApp>,
    filteredSearchApps: List<InstalledApp>,
    quickActions: List<QuickSystemAction>,
    searchQuery: String,
    globalSearchOpen: Boolean,
    activePage: Int,
    wallpaperBitmap: Bitmap?,
    wallpaperLuminance: Float?,
    nextAlarmLabel: String?,
    notificationCounts: Map<String, Int>,
    appRepository: AppRepository,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onActivePageChange: (Int) -> Unit,
    onAddHomePage: () -> Unit,
    onRemoveHomePage: (Int) -> Unit,
    onSetDefaultHomePage: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onGlobalSearchOpenChange: (Boolean) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchAppShortcut: (AppShortcutItem) -> Unit,
    onExecuteQuickAction: (QuickSystemAction) -> Unit,
    onGesture: (GestureTrigger) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onPickWallpaperPhoto: () -> Unit,
    onRequestAddSystemWidget: () -> Unit,
    onRemoveSystemWidget: (Int) -> Unit,
    onUpdateSystemWidgetGrid: (Int, Int, Int, Int, Int, Int) -> Unit,
    onMoveHomeAppToCell: (String, Int, Int, Int) -> Unit,
    onRemoveAppFromHome: (String) -> Unit,
    onMoveFolderToCell: (String, Int, Int, Int) -> Unit,
    onCreateFolderFromApps: (String, String, Int) -> Unit,
    onAddAppToFolder: (String, String) -> Unit,
    onAddAppsToFolder: (String, List<String>) -> Unit,
    onRemoveAppFromFolder: (String, String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onSetFolderColor: (String, Long?) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onBatchCreateFolder: (List<String>, Int) -> Unit,
    onBatchMoveAppsToPage: (List<String>, Int) -> Unit,
    onBatchRemoveAppsFromHome: (List<String>) -> Unit,
    onResetHomeGridAlignment: (Int) -> Unit,
    onAddAppToDock: (String, Int?) -> Unit,
    onMoveHomeAppToDock: (String, Int?) -> Unit,
    onReorderDockApp: (String, Int) -> Unit,
    onMoveDockAppToHome: (String, Int, Int, Int) -> Unit,
    onMoveDockAppToFolder: (String, String) -> Unit,
    onCreateFolderFromDockAndHomeApp: (String, String, Int) -> Unit,
    onRemoveAppFromDock: (String) -> Unit,
    onReplaceDockApp: (String, String) -> Unit,
    onUpdateClockDateStyle: ((ClockDateStyle) -> ClockDateStyle) -> Unit,
    onSetClockDatePosition: (Float, Float) -> Unit,
    onSetShowClockHeader: (Boolean) -> Unit,
    onSetClock24Hour: (Boolean) -> Unit,
    onSetShowDateOnHome: (Boolean) -> Unit,
    onPickCustomAppIconPhoto: (String) -> Unit,
    onSaveCustomAppIcon: (String, String?, CustomAppIconSpec?) -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    onUninstallApp: (String) -> Unit,
    onLaunchClock: () -> Unit,
    onLaunchCalendar: () -> Unit,
    onNotifyLocked: () -> Unit,
    onStackWidgets: (Int, Int) -> Unit = { _, _ -> },
    onUnstackWidget: (Int) -> Unit = {},
    onConfigureWidget: (Int) -> Unit = {},
    detectedBrandShortName: String = "Android",
    onOpenGuidedSetup: () -> Unit = {},
    onDismissSetupBanner: () -> Unit = {},
    systemWallpaperIsBright: Boolean = false,
    contacts: List<ContactRecord> = emptyList(),
    messageThreads: List<MessageThread> = emptyList(),
    onCallContact: (ContactRecord) -> Unit = {},
    onMessageContact: (ContactRecord) -> Unit = {},
    onOpenMessageThread: (MessageThread) -> Unit = {},
    onUpdateQuickNote: (String) -> Unit = {},
    onSelectFocusMode: (FocusProfileMode) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val isDark = isLauncherDarkTheme(preferences)
    val effectiveNotificationCounts = remember(notificationCounts, preferences.focusProfileMode) {
        if (preferences.focusProfileMode != FocusProfileMode.STANDARD) emptyMap() else notificationCounts
    }
    val islandTopClearance = LocalDynamicIslandTopClearance.current
    val semanticColors = LocalQuietSemanticColors.current

    val curatedWallpaper = remember(preferences.curatedWallpaperId) {
        com.example.model.CuratedWallpapers.findById(preferences.curatedWallpaperId)
    }

    // Adaptive Wallpaper Luminance ink color (including curated wallpapers & real Android WallpaperColors)
    val inkColor = remember(
        preferences.wallpaperMode,
        curatedWallpaper,
        wallpaperBitmap,
        wallpaperLuminance,
        preferences.wallpaperDimAlpha,
        isDark,
        systemWallpaperIsBright
    ) {
        when {
            preferences.wallpaperMode == WallpaperMode.CUSTOM_PHOTO && wallpaperBitmap != null -> {
                val effectiveLum = (wallpaperLuminance ?: 0.35f) * (1f - preferences.wallpaperDimAlpha * 0.7f)
                if (effectiveLum > 0.62f) Color(0xFF14181F) else Color(0xFFF6F7F9)
            }
            preferences.wallpaperMode == WallpaperMode.SYSTEM_TRANSPARENT -> {
                if (systemWallpaperIsBright && preferences.wallpaperDimAlpha < 0.45f) {
                    Color(0xFF14181F)
                } else {
                    Color(0xFFF6F7F9)
                }
            }
            preferences.wallpaperMode == WallpaperMode.THEME_ARTWORK && curatedWallpaper != null -> {
                if (curatedWallpaper.isDark) Color(0xFFF6F7F9) else Color(0xFF15181F)
            }
            isDark -> Color(0xFFF4F6FA)
            else -> Color(0xFF15181F)
        }
    }
    val hasComplexBackdrop = preferences.wallpaperMode != WallpaperMode.THEME_ARTWORK || curatedWallpaper != null
    val labelShadow = remember(inkColor, hasComplexBackdrop) {
        when {
            inkColor.luminance() > 0.5f -> Shadow(
                color = Color.Black.copy(alpha = if (hasComplexBackdrop) 0.58f else 0.36f),
                blurRadius = if (hasComplexBackdrop) 6f else 4f
            )
            hasComplexBackdrop -> Shadow(
                color = Color.White.copy(alpha = 0.32f),
                blurRadius = 3f
            )
            else -> null
        }
    }

    val appsByPackage = remember(allApps) { allApps.associateBy { it.packageName } }
    val dockApps = remember(preferences.dockPackages, appsByPackage) {
        preferences.dockPackages.mapNotNull { appsByPackage[it] }.take(5)
    }

    var isEditMode by remember { mutableStateOf(false) }
    var isDraggingClock by remember { mutableStateOf(false) }
    var selectedWidgetId by remember { mutableStateOf<Int?>(null) }
    var searchFocused by remember { mutableStateOf(false) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var menuTargetApp by remember { mutableStateOf<InstalledApp?>(null) }
    var menuTargetIsDock by remember { mutableStateOf(false) }
    var menuAnchorInCanvas by remember { mutableStateOf(Offset.Zero) }
    var editingAppIconTarget by remember { mutableStateOf<InstalledApp?>(null) }
    var showDockAddDialog by remember { mutableStateOf(false) }
    var replacingDockApp by remember { mutableStateOf<InstalledApp?>(null) }
    var showClockCustomizer by remember { mutableStateOf(false) }

    val selectedPackages = remember { mutableStateListOf<String>() }
    val isMultiSelectMode = selectedPackages.isNotEmpty()

    var canvasOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var canvasSizePx by remember { mutableStateOf(IntSize.Zero) }
    var gridBoundsInCanvas by remember { mutableStateOf(Rect.Zero) }
    var dockBoundsInCanvas by remember { mutableStateOf(Rect.Zero) }
    val dockSlotBounds = remember { mutableStateMapOf<Int, Rect>() }

    LaunchedEffect(dockApps.size) {
        dockSlotBounds.keys.filter { it > dockApps.size }.forEach { dockSlotBounds.remove(it) }
    }

    var activeDrag by remember { mutableStateOf<ActiveHomeDrag?>(null) }

    val pageCount = preferences.homePageCount.coerceIn(1, LauncherPreferences.MAX_HOME_PAGES)
    val pagerState = rememberPagerState(
        initialPage = activePage.coerceIn(0, pageCount - 1),
        pageCount = { pageCount }
    )
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != activePage) {
            onActivePageChange(pagerState.currentPage)
        }
    }
    LaunchedEffect(activePage, pageCount) {
        val target = activePage.coerceIn(0, pageCount - 1)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    // Cross-page edge auto-flip while dragging near left/right edge
    val dragX = activeDrag?.pointerInCanvas?.x
    LaunchedEffect(dragX, canvasSizePx.width, pagerState.currentPage, pageCount) {
        if (dragX == null || canvasSizePx.width <= 0 || pageCount <= 1) return@LaunchedEffect
        val edgePx = with(density) { 40.dp.toPx() }
        val goLeft = dragX < edgePx && pagerState.currentPage > 0
        val goRight = dragX > canvasSizePx.width - edgePx && pagerState.currentPage < pageCount - 1
        if (goLeft || goRight) {
            delay(550L)
            val nextPage = if (goLeft) pagerState.currentPage - 1 else pagerState.currentPage + 1
            if (nextPage in 0 until pageCount) {
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

    // Native System Wallpaper Parallax synced to Home HorizontalPager scroll (only for live system wallpaper on multi-page)
    LaunchedEffect(preferences.wallpaperMode, pagerState, pageCount) {
        if (preferences.wallpaperMode != WallpaperMode.SYSTEM_TRANSPARENT || pageCount <= 1) return@LaunchedEffect
        val wm = try {
            WallpaperManager.getInstance(context)
        } catch (_: Throwable) {
            return@LaunchedEffect
        }
        try {
            wm.setWallpaperOffsetSteps(1f / (pageCount - 1f), 1f)
        } catch (_: Throwable) {
        }
        var lastSentX = Float.NaN
        snapshotFlow { pagerState.currentPage to pagerState.currentPageOffsetFraction }
            .collect { (page, offsetFraction) ->
                val token = view.windowToken ?: return@collect
                val xOffset = ((page + offsetFraction) / (pageCount - 1f)).coerceIn(0f, 1f)
                if (!lastSentX.isNaN() && kotlin.math.abs(xOffset - lastSentX) < 0.002f) return@collect
                lastSentX = xOffset
                try {
                    wm.setWallpaperOffsets(token, xOffset, 0.5f)
                } catch (_: Throwable) {
                }
            }
    }

    BackHandler(enabled = isEditMode || isMultiSelectMode || globalSearchOpen || searchFocused || selectedWidgetId != null) {
        when {
            globalSearchOpen -> onGlobalSearchOpenChange(false)
            searchFocused -> {
                searchFocused = false
                onSearchQueryChange("")
            }
            selectedWidgetId != null -> selectedWidgetId = null
            isMultiSelectMode -> selectedPackages.clear()
            isEditMode -> isEditMode = false
        }
    }

    val canvasWidthDp = with(density) { canvasSizePx.width.toDp() }
    val baseCols = preferences.homeGridColumns.coerceIn(4, 5)
    val cols = when {
        canvasWidthDp >= 840.dp -> (baseCols + 2).coerceAtMost(7)
        canvasWidthDp >= 600.dp -> (baseCols + 1).coerceAtMost(6)
        else -> baseCols
    }
    val rows = preferences.homeGridRows.coerceIn(5, 6)
    val swipeThresholdPx = with(density) { (76f / preferences.swipeSensitivity.coerceIn(0.6f, 1.5f)).dp.toPx() }
    val removeZoneBottomPx = with(density) { 104.dp.toPx() }

    val editOverviewScale by animateFloatAsState(
        targetValue = if (isEditMode) 0.92f else 1.0f,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.82f),
        label = "home_overview_scale"
    )

    fun pointerToGridCell(pointer: Offset): GridCoord? {
        if (gridBoundsInCanvas.width <= 1f || gridBoundsInCanvas.height <= 1f) return null
        if (!gridBoundsInCanvas.contains(pointer)) return null
        val cellW = gridBoundsInCanvas.width / cols
        val cellH = gridBoundsInCanvas.height / rows
        val c = ((pointer.x - gridBoundsInCanvas.left) / cellW).toInt().coerceIn(0, cols - 1)
        val r = ((pointer.y - gridBoundsInCanvas.top) / cellH).toInt().coerceIn(0, rows - 1)
        return GridCoord(c, r)
    }

    fun isPointerNearCellCenter(pointer: Offset, coord: GridCoord): Boolean {
        if (gridBoundsInCanvas.width <= 1f || gridBoundsInCanvas.height <= 1f) return false
        val cellW = gridBoundsInCanvas.width / cols
        val cellH = gridBoundsInCanvas.height / rows
        val cx = gridBoundsInCanvas.left + (coord.col + 0.5f) * cellW
        val cy = gridBoundsInCanvas.top + (coord.row + 0.5f) * cellH
        val dist = hypot(pointer.x - cx, pointer.y - cy)
        return dist <= minOf(cellW, cellH) * 0.28f
    }

    val isDockVisible = preferences.showHomeBottomDock && !isEditMode && !isMultiSelectMode

    fun pointerToDockSlot(pointer: Offset): Int? {
        if (!isDockVisible || dockBoundsInCanvas.width <= 1f || !dockBoundsInCanvas.contains(pointer)) return null
        val maxSlots = dockApps.size.coerceAtLeast(1)
        val hit = dockSlotBounds.entries
            .filter { it.key in 0 until dockApps.size }
            .firstOrNull { it.value.contains(pointer) }
            ?.key
        if (hit != null) return hit
        val fraction = ((pointer.x - dockBoundsInCanvas.left) / dockBoundsInCanvas.width).coerceIn(0f, 0.999f)
        val slotCount = if (dockApps.size < 5) dockApps.size + 1 else maxSlots
        return (fraction * slotCount).toInt().coerceIn(0, (slotCount - 1).coerceAtMost(4))
    }

    val currentPageItems = remember(
        pagerState.currentPage,
        cols,
        rows,
        preferences.homeAppPlacements,
        preferences.homeFolders,
        preferences.hostedWidgets,
        appsByPackage
    ) {
        HomeGridEngine.resolvePageItems(
            page = pagerState.currentPage,
            columns = cols,
            rows = rows,
            placements = preferences.homeAppPlacements,
            folders = preferences.homeFolders,
            appsByPackage = appsByPackage,
            widgets = preferences.hostedWidgets
        )
    }

    fun widgetDragToGridOrigin(drag: ActiveHomeDrag.SystemWidget): GridCoord? {
        if (gridBoundsInCanvas.width <= 1f || gridBoundsInCanvas.height <= 1f) return null
        val cSpan = drag.record.colSpan.coerceIn(1, cols)
        val rSpan = drag.record.rowSpan.coerceIn(1, rows)
        val cellW = gridBoundsInCanvas.width / cols
        val cellH = gridBoundsInCanvas.height / rows
        val topLeftX = drag.pointerInCanvas.x - drag.grabOffset.x
        val topLeftY = drag.pointerInCanvas.y - drag.grabOffset.y
        val col = ((topLeftX - gridBoundsInCanvas.left) / cellW).roundToInt()
            .coerceIn(0, (cols - cSpan).coerceAtLeast(0))
        val row = ((topLeftY - gridBoundsInCanvas.top) / cellH).roundToInt()
            .coerceIn(0, (rows - rSpan).coerceAtLeast(0))
        return GridCoord(col, row)
    }

    val dragPointer = activeDrag?.pointerInCanvas
    val isRemoveArmed = dragPointer != null && dragPointer.y <= removeZoneBottomPx
    val isHoveringDock = isDockVisible &&
        activeDrag !is ActiveHomeDrag.SystemWidget &&
        dragPointer != null &&
        !isRemoveArmed &&
        dockBoundsInCanvas.contains(dragPointer)
    val hoveredDockSlot = if (isHoveringDock) pointerToDockSlot(dragPointer) else null
    val hoveredGridCoord = if (dragPointer != null && !isRemoveArmed && !isHoveringDock && activeDrag !is ActiveHomeDrag.SystemWidget) {
        pointerToGridCell(dragPointer)
    } else null
    val hoveredWidgetOrigin = (activeDrag as? ActiveHomeDrag.SystemWidget)?.let { widgetDrag ->
        if (!isRemoveArmed) widgetDragToGridOrigin(widgetDrag) else null
    }
    val hoveredStackTargetWidget: HostedWidgetRecord? = remember(
        activeDrag,
        isRemoveArmed,
        pagerState.currentPage,
        preferences.hostedWidgets,
        gridBoundsInCanvas,
        cols,
        rows
    ) {
        val widgetDrag = activeDrag as? ActiveHomeDrag.SystemWidget ?: return@remember null
        if (isRemoveArmed) return@remember null
        val cell = pointerToGridCell(widgetDrag.pointerInCanvas) ?: return@remember null
        preferences.hostedWidgets
            .filter { w ->
                w.page == pagerState.currentPage &&
                    w.appWidgetId != widgetDrag.record.appWidgetId &&
                    (w.stackId == null || w.stackId != widgetDrag.record.stackId)
            }
            .firstOrNull { w ->
                val cs = w.colSpan.coerceIn(1, cols)
                val rs = w.rowSpan.coerceIn(1, rows)
                val sc = w.gridCol.coerceIn(0, (cols - cs).coerceAtLeast(0))
                val sr = w.gridRow.coerceIn(0, (rows - rs).coerceAtLeast(0))
                cell.col in sc until (sc + cs) && cell.row in sr until (sr + rs)
            }
    }

    val mergeTargetItem: HomeGridItem? = remember(activeDrag, hoveredGridCoord, currentPageItems) {
        val drag = activeDrag ?: return@remember null
        val coord = hoveredGridCoord ?: return@remember null
        if (drag is ActiveHomeDrag.GridFolder || drag is ActiveHomeDrag.SystemWidget) return@remember null
        val draggedPkg = when (drag) {
            is ActiveHomeDrag.GridApp -> drag.app.packageName
            is ActiveHomeDrag.DockApp -> drag.app.packageName
            is ActiveHomeDrag.GridFolder, is ActiveHomeDrag.SystemWidget -> return@remember null
        }
        val occupant = currentPageItems.firstOrNull { it.col == coord.col && it.row == coord.row } ?: return@remember null
        when (occupant) {
            is HomeGridItem.FolderCell -> occupant
            is HomeGridItem.AppCell -> {
                if (occupant.app.packageName != draggedPkg && isPointerNearCellCenter(drag.pointerInCanvas, coord)) {
                    occupant
                } else {
                    null
                }
            }
        }
    }

    fun finishDrag(drag: ActiveHomeDrag, totalMovedPx: Float) {
        val pointer = drag.pointerInCanvas
        val tapSlopPx = with(density) { 10.dp.toPx() }
        if (totalMovedPx < tapSlopPx) {
            activeDrag = null
            when (drag) {
                is ActiveHomeDrag.GridApp -> {
                    menuAnchorInCanvas = pointer
                    menuTargetIsDock = false
                    menuTargetApp = drag.app
                }
                is ActiveHomeDrag.DockApp -> {
                    menuAnchorInCanvas = pointer
                    menuTargetIsDock = true
                    menuTargetApp = drag.app
                }
                is ActiveHomeDrag.GridFolder -> openFolderId = drag.folder.id
                is ActiveHomeDrag.SystemWidget -> {
                    selectedWidgetId = if (selectedWidgetId == drag.record.appWidgetId) null else drag.record.appWidgetId
                }
            }
            return
        }

        if (preferences.lockHomeLayout) {
            activeDrag = null
            onNotifyLocked()
            return
        }

        val removeArmed = pointer.y <= removeZoneBottomPx
        val inDock = isDockVisible && drag !is ActiveHomeDrag.SystemWidget && !removeArmed && dockBoundsInCanvas.contains(pointer)
        val targetCell = if (!removeArmed && !inDock) pointerToGridCell(pointer) else null
        val currentPage = pagerState.currentPage

        when (drag) {
            is ActiveHomeDrag.GridApp -> {
                when {
                    removeArmed -> onRemoveAppFromHome(drag.app.packageName)
                    inDock -> onMoveHomeAppToDock(drag.app.packageName, pointerToDockSlot(pointer))
                    targetCell != null -> {
                        val occupant = currentPageItems.firstOrNull { it.col == targetCell.col && it.row == targetCell.row }
                        when {
                            occupant is HomeGridItem.FolderCell -> {
                                onAddAppToFolder(occupant.folder.id, drag.app.packageName)
                            }
                            occupant is HomeGridItem.AppCell &&
                                occupant.app.packageName != drag.app.packageName &&
                                isPointerNearCellCenter(pointer, targetCell) -> {
                                onCreateFolderFromApps(drag.app.packageName, occupant.app.packageName, currentPage)
                            }
                            else -> {
                                onMoveHomeAppToCell(drag.app.packageName, currentPage, targetCell.col, targetCell.row)
                            }
                        }
                    }
                }
            }
            is ActiveHomeDrag.GridFolder -> {
                when {
                    removeArmed -> onDeleteFolder(drag.folder.id)
                    targetCell != null -> onMoveFolderToCell(drag.folder.id, currentPage, targetCell.col, targetCell.row)
                }
            }
            is ActiveHomeDrag.DockApp -> {
                when {
                    removeArmed -> onRemoveAppFromDock(drag.app.packageName)
                    inDock -> {
                        val targetSlot = pointerToDockSlot(pointer) ?: (dockApps.size - 1).coerceAtLeast(0)
                        onReorderDockApp(drag.app.packageName, targetSlot)
                    }
                    targetCell != null -> {
                        val occupant = currentPageItems.firstOrNull { it.col == targetCell.col && it.row == targetCell.row }
                        when {
                            occupant is HomeGridItem.FolderCell -> {
                                onMoveDockAppToFolder(drag.app.packageName, occupant.folder.id)
                            }
                            occupant is HomeGridItem.AppCell &&
                                occupant.app.packageName != drag.app.packageName &&
                                isPointerNearCellCenter(pointer, targetCell) -> {
                                onCreateFolderFromDockAndHomeApp(drag.app.packageName, occupant.app.packageName, currentPage)
                            }
                            else -> {
                                onMoveDockAppToHome(drag.app.packageName, currentPage, targetCell.col, targetCell.row)
                            }
                        }
                    }
                }
            }
            is ActiveHomeDrag.SystemWidget -> {
                when {
                    removeArmed -> {
                        if (selectedWidgetId == drag.record.appWidgetId) selectedWidgetId = null
                        onRemoveSystemWidget(drag.record.appWidgetId)
                    }
                    else -> {
                        // Drop onto another widget on the current page -> merge into a Smart Widget Stack
                        val dropCell = pointerToGridCell(pointer)
                        val stackTarget = dropCell?.let { cell ->
                            preferences.hostedWidgets
                                .filter { w ->
                                    w.page == currentPage &&
                                        w.appWidgetId != drag.record.appWidgetId &&
                                        (w.stackId == null || w.stackId != drag.record.stackId)
                                }
                                .firstOrNull { w ->
                                    val cs = w.colSpan.coerceIn(1, cols)
                                    val rs = w.rowSpan.coerceIn(1, rows)
                                    val sc = w.gridCol.coerceIn(0, (cols - cs).coerceAtLeast(0))
                                    val sr = w.gridRow.coerceIn(0, (rows - rs).coerceAtLeast(0))
                                    cell.col in sc until (sc + cs) && cell.row in sr until (sr + rs)
                                }
                        }
                        if (stackTarget != null) {
                            onStackWidgets(drag.record.appWidgetId, stackTarget.appWidgetId)
                            selectedWidgetId = null
                        } else {
                            val origin = widgetDragToGridOrigin(drag)
                            if (origin != null) {
                                onUpdateSystemWidgetGrid(
                                    drag.record.appWidgetId,
                                    currentPage,
                                    origin.col,
                                    origin.row,
                                    drag.record.colSpan,
                                    drag.record.rowSpan
                                )
                                selectedWidgetId = drag.record.appWidgetId
                            }
                        }
                    }
                }
            }
        }
        activeDrag = null
    }

    val latestOnGesture by rememberUpdatedState(onGesture)
    val latestHapticsEnabled by rememberUpdatedState(preferences.hapticsEnabled)
    val latestLockLayout by rememberUpdatedState(preferences.lockHomeLayout)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                if (pos != canvasOriginInRoot) canvasOriginInRoot = pos
            }
            .onSizeChanged { if (it != canvasSizePx) canvasSizePx = it }
            // Pinch-in gesture to enter One UI Overview / Edit Mode
            .pointerInput(isEditMode, latestLockLayout) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var zoomAcc = 1f
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.size >= 2) {
                            val zoom = event.calculateZoom()
                            zoomAcc *= zoom
                            if (zoomAcc < 0.84f && !isEditMode) {
                                if (latestLockLayout) {
                                    onNotifyLocked()
                                } else {
                                    if (latestHapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    isEditMode = true
                                }
                                zoomAcc = 1f
                            } else if (zoomAcc > 1.16f && isEditMode) {
                                isEditMode = false
                                zoomAcc = 1f
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(isEditMode, latestLockLayout) {
                detectTapGestures(
                    onTap = {
                        if (selectedWidgetId != null) selectedWidgetId = null
                    },
                    onDoubleTap = {
                        if (!isEditMode && !isMultiSelectMode) latestOnGesture(GestureTrigger.DOUBLE_TAP)
                    },
                    onLongPress = {
                        selectedWidgetId = null
                        if (latestLockLayout) {
                            onNotifyLocked()
                        } else {
                            if (latestHapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            isEditMode = !isEditMode
                        }
                    }
                )
            }
            .pointerInput(swipeThresholdPx, isEditMode, isMultiSelectMode) {
                var totalDy = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDy = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (!isEditMode && !isMultiSelectMode && activeDrag == null) {
                            totalDy += dragAmount
                        }
                    },
                    onDragEnd = {
                        if (!isEditMode && !isMultiSelectMode && activeDrag == null) {
                            when {
                                totalDy < -swipeThresholdPx -> latestOnGesture(GestureTrigger.SWIPE_UP)
                                totalDy > swipeThresholdPx -> latestOnGesture(GestureTrigger.SWIPE_DOWN)
                            }
                        }
                        totalDy = 0f
                    }
                )
            }
            .testTag("home_screen_root")
    ) {
        val wallpaperParallaxFraction = if (pageCount > 1) {
            ((pagerState.currentPage + pagerState.currentPageOffsetFraction) / (pageCount - 1f)).coerceIn(0f, 1f)
        } else 0.5f

        MinimalistThemeBackdrop(
            theme = preferences.homeDesignTheme,
            isDark = isDark,
            wallpaperMode = preferences.wallpaperMode,
            wallpaperBitmap = wallpaperBitmap,
            curatedWallpaperId = preferences.curatedWallpaperId,
            wallpaperDimAlpha = preferences.wallpaperDimAlpha,
            wallpaperBlurDp = preferences.wallpaperBlurDp,
            systemWallpaperIsBright = systemWallpaperIsBright,
            timeOfDayTintEnabled = preferences.timeOfDayWallpaperTint,
            parallaxOffsetFraction = wallpaperParallaxFraction,
            parallaxEnabled = preferences.wallpaperParallaxEnabled && pageCount > 1
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = islandTopClearance)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (preferences.searchBarPosition == SearchBarPosition.TOP && !isEditMode && !isMultiSelectMode) {
                PersistentSearchDock(
                    query = searchQuery,
                    isFocused = searchFocused,
                    isBottomDocked = false,
                    filteredApps = filteredSearchApps,
                    quickActions = quickActions,
                    appRepository = appRepository,
                    iconPackStyle = preferences.iconPackStyle,
                    iconShape = preferences.iconShape,
                    onQueryChange = onSearchQueryChange,
                    onFocusChange = { searchFocused = it },
                    onLaunchApp = {
                        onLaunchApp(it)
                        searchFocused = false
                        onSearchQueryChange("")
                    },
                    onExecuteQuickAction = onExecuteQuickAction,
                    customAppIcons = preferences.customAppIcons,
                    isTranslucentGlass = hasComplexBackdrop || preferences.homeDesignTheme == com.example.model.HomeDesignTheme.FROST_GLASS
                )
            }

            if (!preferences.hasCompletedOnboarding && !preferences.dismissedHomeSetupCard && !isEditMode && !isMultiSelectMode) {
                Surface(
                    onClick = onOpenGuidedSetup,
                    shape = RoundedCornerShape(18.dp),
                    color = semanticColors.glassSurface,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            RoundedCornerShape(18.dp)
                        )
                        .testTag("home_setup_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Finish QuHome Setup",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "3-step defaults & $detectedBrandShortName keep-alive",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Start",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismissSetupBanner,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("home_setup_banner_dismiss")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss setup prompt",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Edge-overscroll horizontal gesture detector (SWIPE_LEFT past last page, SWIPE_RIGHT past first page)
            val edgeSwipeConnection = remember(swipeThresholdPx, isEditMode, isMultiSelectMode, pageCount) {
                var overscrollAccX = 0f
                var firedThisGesture = false
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        if (source == NestedScrollSource.UserInput && !isEditMode && !isMultiSelectMode && activeDrag == null) {
                            if (available.x != 0f) {
                                overscrollAccX += available.x
                                if (!firedThisGesture) {
                                    when {
                                        overscrollAccX > swipeThresholdPx && pagerState.currentPage == 0 -> {
                                            firedThisGesture = true
                                            latestOnGesture(GestureTrigger.SWIPE_RIGHT)
                                        }
                                        overscrollAccX < -swipeThresholdPx && pagerState.currentPage == pageCount - 1 -> {
                                            firedThisGesture = true
                                            latestOnGesture(GestureTrigger.SWIPE_LEFT)
                                        }
                                    }
                                }
                            } else {
                                overscrollAccX = 0f
                                firedThisGesture = false
                            }
                        }
                        return Offset.Zero
                    }

                    override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                        overscrollAccX = 0f
                        firedThisGesture = false
                        return androidx.compose.ui.unit.Velocity.Zero
                    }
                }
            }

            // Locked, non-scrolling horizontal pager of dynamic Home pages (zoomed frame in Edit Mode)
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activeDrag == null && !isDraggingClock,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(edgeSwipeConnection)
                    .graphicsLayer {
                        scaleX = editOverviewScale
                        scaleY = editOverviewScale
                    }
                    .then(
                        if (isEditMode) {
                            Modifier
                                .clip(RoundedCornerShape(28.dp))
                                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.08f))
                                .padding(6.dp)
                        } else Modifier
                    )
                    .testTag("home_workspace_pager")
            ) { pageIndex ->
                val pageItems = remember(
                    pageIndex,
                    cols,
                    rows,
                    preferences.homeAppPlacements,
                    preferences.homeFolders,
                    preferences.hostedWidgets,
                    appsByPackage
                ) {
                    HomeGridEngine.resolvePageItems(
                        page = pageIndex,
                        columns = cols,
                        rows = rows,
                        placements = preferences.homeAppPlacements,
                        folders = preferences.homeFolders,
                        appsByPackage = appsByPackage,
                        widgets = preferences.hostedWidgets
                    )
                }
                val pageWidgets = remember(preferences.hostedWidgets, pageIndex) {
                    preferences.hostedWidgets.filter { it.page == pageIndex }
                }

                val perfProfile = com.example.ui.theme.LocalPerformanceProfile.current
                val transitionModifier = if (!perfProfile.allowPageTransitions) {
                    Modifier
                } else {
                    val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                    val absOffset = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
                    when (preferences.homePageTransition) {
                        HomePageTransitionEffect.DEFAULT -> Modifier
                        HomePageTransitionEffect.FADE -> Modifier.graphicsLayer {
                            alpha = 1f - absOffset * 0.65f
                        }
                        HomePageTransitionEffect.DEPTH -> Modifier.graphicsLayer {
                            val s = 1f - absOffset * 0.14f
                            scaleX = s
                            scaleY = s
                            alpha = 1f - absOffset * 0.35f
                        }
                        HomePageTransitionEffect.PARALLAX -> Modifier.graphicsLayer {
                            translationX = pageOffset * size.width * 0.12f
                            val s = 1f - absOffset * 0.06f
                            scaleX = s
                            scaleY = s
                            alpha = 1f - absOffset * 0.18f
                        }
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(transitionModifier)
                        .onGloballyPositioned { coords ->
                            if (pageIndex == pagerState.currentPage) {
                                val nextBounds = coords.boundsInRoot().translate(-canvasOriginInRoot)
                                if (nextBounds != gridBoundsInCanvas) {
                                    gridBoundsInCanvas = nextBounds
                                }
                            }
                        }
                        .testTag("home_grid_page_$pageIndex")
                ) {
                    val cellW = maxWidth / cols
                    val cellH = maxHeight / rows
                    val containerWidthPx = with(density) { maxWidth.toPx() }
                    val containerHeightPx = with(density) { maxHeight.toPx() }

                    // Subtle grid cell guides while editing, resizing a widget, or dragging
                    if (isEditMode || activeDrag != null || selectedWidgetId != null) {
                        val draggingWidget = activeDrag as? ActiveHomeDrag.SystemWidget
                        val widgetOrigin = hoveredWidgetOrigin
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                val isWidgetFootprintHovered = pageIndex == pagerState.currentPage &&
                                    draggingWidget != null &&
                                    widgetOrigin != null &&
                                    c in widgetOrigin.col until (widgetOrigin.col + draggingWidget.record.colSpan.coerceIn(1, cols)) &&
                                    r in widgetOrigin.row until (widgetOrigin.row + draggingWidget.record.rowSpan.coerceIn(1, rows))
                                val isHovered = isWidgetFootprintHovered ||
                                    (pageIndex == pagerState.currentPage &&
                                        hoveredGridCoord?.col == c && hoveredGridCoord?.row == r)
                                Box(
                                    modifier = Modifier
                                        .offset(x = cellW * c, y = cellH * r)
                                        .width(cellW)
                                        .height(cellH)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            if (isHovered) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                            else inkColor.copy(alpha = 0.05f)
                                        )
                                        .border(
                                            width = if (isHovered) 1.5.dp else 0.75.dp,
                                            color = if (isHovered) MaterialTheme.colorScheme.primary
                                            else inkColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                )
                            }
                        }
                    }

                    // 1. Grid-integrated System App Widgets & Smart Widget Stacks
                    if (appWidgetHost != null && appWidgetManager != null) {
                        val pageWidgetStacks = remember(pageWidgets) {
                            pageWidgets
                                .groupBy { it.stackId ?: "single_${it.appWidgetId}" }
                                .entries
                                .map { (stackKey, items) ->
                                    stackKey to items.sortedBy { it.stackOrder }
                                }
                        }
                        pageWidgetStacks.forEach { (stackKey, stackRecords) ->
                            val primaryRecord = stackRecords.first()
                            key(stackKey) {
                                val cSpan = primaryRecord.colSpan.coerceIn(1, cols)
                                val rSpan = primaryRecord.rowSpan.coerceIn(1, rows)
                                val startC = primaryRecord.gridCol.coerceIn(0, (cols - cSpan).coerceAtLeast(0))
                                val startR = primaryRecord.gridRow.coerceIn(0, (rows - rSpan).coerceAtLeast(0))
                                var widgetBoundsInCanvas by remember(stackKey) { mutableStateOf(Rect.Zero) }
                                val draggedWidgetId = (activeDrag as? ActiveHomeDrag.SystemWidget)?.record?.appWidgetId
                                val isWidgetDragged = draggedWidgetId != null && stackRecords.any { it.appWidgetId == draggedWidgetId }
                                val isStackTarget = hoveredStackTargetWidget != null &&
                                    stackRecords.any { it.appWidgetId == hoveredStackTargetWidget.appWidgetId }

                                Box(
                                    modifier = Modifier
                                        .offset(x = cellW * startC, y = cellH * startR)
                                        .width(cellW * cSpan)
                                        .height(cellH * rSpan)
                                        .padding(4.dp)
                                        .onGloballyPositioned { coords ->
                                            val nextBounds = coords.boundsInRoot().translate(-canvasOriginInRoot)
                                            if (nextBounds != widgetBoundsInCanvas) {
                                                widgetBoundsInCanvas = nextBounds
                                            }
                                        }
                                        .alpha(if (isWidgetDragged) 0.25f else 1f)
                                ) {
                                    SmartWidgetStackCard(
                                        records = stackRecords,
                                        gridColumns = cols,
                                        gridRows = rows,
                                        cellWidthDp = cellW.value,
                                        cellHeightDp = cellH.value,
                                        appWidgetHost = appWidgetHost,
                                        appWidgetManager = appWidgetManager,
                                        isEditMode = isEditMode,
                                        selectedWidgetId = selectedWidgetId,
                                        isStackTarget = isStackTarget,
                                        onSelectToggle = { id ->
                                            selectedWidgetId = if (selectedWidgetId == id) null else id
                                        },
                                        onStartDrag = { rec, grabOffset ->
                                            if (latestHapticsEnabled) {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            val w = widgetBoundsInCanvas.width.roundToInt().coerceAtLeast(160)
                                            val h = widgetBoundsInCanvas.height.roundToInt().coerceAtLeast(120)
                                            activeDrag = ActiveHomeDrag.SystemWidget(
                                                record = rec,
                                                pointerInCanvas = Offset(
                                                    x = widgetBoundsInCanvas.left + grabOffset.x,
                                                    y = widgetBoundsInCanvas.top + grabOffset.y
                                                ),
                                                grabOffset = grabOffset,
                                                itemSizePx = IntSize(w, h)
                                            )
                                        },
                                        onDragMove = { delta ->
                                            activeDrag = (activeDrag as? ActiveHomeDrag.SystemWidget)?.let {
                                                it.copy(pointerInCanvas = it.pointerInCanvas + delta)
                                            }
                                        },
                                        onDragEnd = { totalMoved ->
                                            activeDrag?.let { finishDrag(it, totalMoved) }
                                        },
                                        onDragCancel = { activeDrag = null },
                                        onUpdateGrid = { id, c, r, cs, rs ->
                                            onUpdateSystemWidgetGrid(id, pageIndex, c, r, cs, rs)
                                        },
                                        onRemove = { id ->
                                            if (selectedWidgetId == id) selectedWidgetId = null
                                            onRemoveSystemWidget(id)
                                        },
                                        onUnstack = { id ->
                                            selectedWidgetId = null
                                            onUnstackWidget(id)
                                        },
                                        onConfigure = onConfigureWidget
                                    )
                                }
                            }
                        }
                    }

                    // 2. Freely Movable & Designable Time & Date Header on main Home page
                    if (pageIndex == preferences.defaultHomePage.coerceIn(0, pageCount - 1) && preferences.showClockHeader) {
                        var clockSizePx by remember { mutableStateOf(IntSize.Zero) }
                        val maxLeftPx = (containerWidthPx - clockSizePx.width).coerceAtLeast(0f)
                        val maxTopPx = (containerHeightPx - clockSizePx.height).coerceAtLeast(0f)
                        val clockLeftPx = (preferences.clockDateStyle.offsetXFraction.coerceIn(0f, 1f) * maxLeftPx).roundToInt()
                        val clockTopPx = (preferences.clockDateStyle.offsetYFraction.coerceIn(0f, 1f) * maxTopPx).roundToInt()

                        OneUiHomeClockHeader(
                            preferences = preferences,
                            inkColor = inkColor,
                            nextAlarmLabel = nextAlarmLabel,
                            onClockClick = onLaunchClock,
                            onDateClick = onLaunchCalendar,
                            isEditMode = isEditMode,
                            canvasSizePx = IntSize(containerWidthPx.roundToInt(), containerHeightPx.roundToInt()),
                            clockSizePx = clockSizePx,
                            onCustomizeClick = { showClockCustomizer = true },
                            onDragPositionChanged = onSetClockDatePosition,
                            onDragActiveChange = { isDraggingClock = it },
                            modifier = Modifier
                                .offset { IntOffset(clockLeftPx, clockTopPx) }
                                .onSizeChanged { clockSizePx = it }
                        )
                    }

                    // 2b. Built-in Minimalist Widgets Pack on default Home page (below clock header)
                    if (pageIndex == preferences.defaultHomePage.coerceIn(0, pageCount - 1) &&
                        preferences.builtInWidgets.isNotEmpty() &&
                        !isEditMode
                    ) {
                        val widgetsTopOffset = if (preferences.showClockHeader) 128.dp else 12.dp
                        BuiltInHomeWidgetsStrip(
                            preferences = preferences,
                            installedApps = allApps,
                            onUpdateQuickNote = onUpdateQuickNote,
                            onSelectFocusMode = onSelectFocusMode,
                            onOpenSettings = { onNavigate(LauncherDestination.SETTINGS) },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = widgetsTopOffset, start = 4.dp, end = 4.dp)
                                .widthIn(max = 520.dp)
                        )
                    }

                    // 3. Strictly grid-aligned Apps & Folders (keyed by stable item.id)
                    pageItems.forEach { item ->
                        key(item.id) {
                        var itemOriginInRoot by remember(item.id) { mutableStateOf(Offset.Zero) }
                        var itemSizePx by remember(item.id) { mutableStateOf(IntSize(1, 1)) }
                        var dragDistance by remember(item.id) { mutableFloatStateOf(0f) }

                        val isDragged = when (val d = activeDrag) {
                            is ActiveHomeDrag.GridApp -> item is HomeGridItem.AppCell && d.app.packageName == item.app.packageName
                            is ActiveHomeDrag.GridFolder -> item is HomeGridItem.FolderCell && d.folder.id == item.folder.id
                            else -> false
                        }
                        val isMergeTarget = mergeTargetItem?.id == item.id

                        val dragModifier = Modifier.pointerInput(item.id, isEditMode, isMultiSelectMode, latestLockLayout) {
                            if (isMultiSelectMode) return@pointerInput
                            var dragBase = Offset.Zero
                            var lastLocal = Offset.Zero
                            val activeScale = if (isEditMode) 0.92f else 1f
                            val handleStart: (Offset, Offset) -> Unit = { grabOffset, startLocalPos ->
                                if (latestHapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                dragBase = itemOriginInRoot - canvasOriginInRoot
                                lastLocal = startLocalPos
                                dragDistance = ((startLocalPos - grabOffset) * activeScale).getDistance()
                                activeDrag = when (item) {
                                    is HomeGridItem.AppCell -> ActiveHomeDrag.GridApp(
                                        app = item.app,
                                        pointerInCanvas = dragBase + startLocalPos * activeScale,
                                        grabOffset = grabOffset * activeScale,
                                        itemSizePx = itemSizePx
                                    )
                                    is HomeGridItem.FolderCell -> ActiveHomeDrag.GridFolder(
                                        folder = item.folder,
                                        memberApps = item.memberApps,
                                        pointerInCanvas = dragBase + startLocalPos * activeScale,
                                        grabOffset = grabOffset * activeScale,
                                        itemSizePx = itemSizePx
                                    )
                                }
                            }
                            val handleMove: (Offset) -> Unit = { currentLocal ->
                                val delta = (currentLocal - lastLocal) * activeScale
                                lastLocal = currentLocal
                                dragDistance += delta.getDistance()
                                activeDrag = when (val d = activeDrag) {
                                    is ActiveHomeDrag.GridApp -> d.copy(pointerInCanvas = d.pointerInCanvas + delta)
                                    is ActiveHomeDrag.GridFolder -> d.copy(pointerInCanvas = d.pointerInCanvas + delta)
                                    is ActiveHomeDrag.DockApp -> d.copy(pointerInCanvas = d.pointerInCanvas + delta)
                                    is ActiveHomeDrag.SystemWidget -> d.copy(pointerInCanvas = d.pointerInCanvas + delta)
                                    null -> null
                                }
                            }
                            val handleEnd: () -> Unit = {
                                activeDrag?.let { finishDrag(it, dragDistance) }
                            }

                            if (isEditMode) {
                                detectHomeDragGestures(
                                    onDragStart = handleStart,
                                    onDrag = handleMove,
                                    onDragEnd = handleEnd,
                                    onDragCancel = { activeDrag = null }
                                )
                            } else {
                                detectHomeDragGesturesAfterLongPress(
                                    onDragStart = handleStart,
                                    onDrag = handleMove,
                                    onDragEnd = handleEnd,
                                    onDragCancel = { activeDrag = null }
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .offset(x = cellW * item.col, y = cellH * item.row)
                                .width(cellW)
                                .height(cellH)
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    if (pos != itemOriginInRoot) itemOriginInRoot = pos
                                    val sz = coords.size
                                    if (sz != itemSizePx) itemSizePx = sz
                                }
                                .then(dragModifier)
                                .alpha(if (isDragged) 0.25f else 1f),
                            contentAlignment = Alignment.Center
                        ) {
                            when (item) {
                                is HomeGridItem.AppCell -> {
                                    val selected = selectedPackages.contains(item.app.packageName)
                                    HomeAppTile(
                                        app = item.app,
                                        preferences = preferences,
                                        appRepository = appRepository,
                                        inkColor = inkColor,
                                        notificationCount = effectiveNotificationCounts[item.app.packageName] ?: 0,
                                        isFolderTarget = isMergeTarget,
                                        isEditMode = isEditMode,
                                        isSelected = selected,
                                        onClick = {
                                            when {
                                                isMultiSelectMode -> {
                                                    if (selected) selectedPackages.remove(item.app.packageName)
                                                    else selectedPackages.add(item.app.packageName)
                                                }
                                                isEditMode -> {
                                                    menuAnchorInCanvas = (itemOriginInRoot - canvasOriginInRoot) + Offset(itemSizePx.width / 2f, itemSizePx.height / 2f)
                                                    menuTargetIsDock = false
                                                    menuTargetApp = item.app
                                                }
                                                else -> onLaunchApp(item.app)
                                            }
                                        },
                                        onDeleteClick = if (isEditMode) {
                                            { onRemoveAppFromHome(item.app.packageName) }
                                        } else null,
                                        modifier = Modifier.testTag("home_app_${item.app.packageName}")
                                    )
                                }
                                is HomeGridItem.FolderCell -> {
                                    val folderUnread = item.memberApps.sumOf { effectiveNotificationCounts[it.packageName] ?: 0 }
                                    HomeFolderTile(
                                        folder = item.folder,
                                        memberApps = item.memberApps,
                                        preferences = preferences,
                                        appRepository = appRepository,
                                        inkColor = inkColor,
                                        notificationCount = folderUnread,
                                        isMergeTarget = isMergeTarget,
                                        isEditMode = isEditMode,
                                        onClick = { openFolderId = item.folder.id },
                                        onDeleteFolderClick = if (isEditMode) {
                                            { onDeleteFolder(item.folder.id) }
                                        } else null
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }

            // Dynamic One UI Page Dots (with Home icon highlight on default Home page)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_page_dots"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { idx ->
                    val selected = pagerState.currentPage == idx
                    val isDefault = preferences.defaultHomePage == idx
                    Box(
                        modifier = Modifier
                            .size(width = 30.dp, height = 24.dp)
                            .clip(CircleShape)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                            .testTag("home_page_dot_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(
                                    width = if (selected) 18.dp else if (isDefault) 9.dp else 7.dp,
                                    height = if (isDefault && !selected) 9.dp else 7.dp
                                )
                                .clip(CircleShape)
                                .background(
                                    when {
                                        selected -> MaterialTheme.colorScheme.primary
                                        isDefault -> MaterialTheme.colorScheme.primary.copy(alpha = 0.52f)
                                        else -> inkColor.copy(alpha = 0.34f)
                                    }
                                )
                        )
                    }
                }
            }

            if (preferences.searchBarPosition == SearchBarPosition.BOTTOM && !isEditMode && !isMultiSelectMode) {
                PersistentSearchDock(
                    query = searchQuery,
                    isFocused = searchFocused,
                    isBottomDocked = true,
                    filteredApps = filteredSearchApps,
                    quickActions = quickActions,
                    appRepository = appRepository,
                    iconPackStyle = preferences.iconPackStyle,
                    iconShape = preferences.iconShape,
                    onQueryChange = onSearchQueryChange,
                    onFocusChange = { searchFocused = it },
                    onLaunchApp = {
                        onLaunchApp(it)
                        searchFocused = false
                        onSearchQueryChange("")
                    },
                    onExecuteQuickAction = onExecuteQuickAction,
                    customAppIcons = preferences.customAppIcons
                )
            }

            // Bottom Ergonomic Area: Multi-Select Bar, One UI Edit Bar, or Bottom Dock (centered max-width on tablets/foldables)
            when {
                isMultiSelectMode -> {
                    OneUiMultiSelectBar(
                        selectedCount = selectedPackages.size,
                        pageCount = pageCount,
                        currentPage = pagerState.currentPage,
                        onCreateFolder = {
                            onBatchCreateFolder(selectedPackages.toList(), pagerState.currentPage)
                            selectedPackages.clear()
                        },
                        onMoveToNextPage = {
                            val nextPage = (pagerState.currentPage + 1) % pageCount
                            onBatchMoveAppsToPage(selectedPackages.toList(), nextPage)
                            selectedPackages.clear()
                        },
                        onRemoveAll = {
                            onBatchRemoveAppsFromHome(selectedPackages.toList())
                            selectedPackages.clear()
                        },
                        onCancel = { selectedPackages.clear() },
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                }
                isEditMode -> {
                    OneUiHomeEditBottomBar(
                        currentPage = pagerState.currentPage,
                        pageCount = pageCount,
                        defaultHomePage = preferences.defaultHomePage,
                        supportsWidgets = appWidgetHost != null,
                        onSetDefaultPage = { onSetDefaultHomePage(pagerState.currentPage) },
                        onAddPage = onAddHomePage,
                        onRemovePage = { onRemoveHomePage(pagerState.currentPage) },
                        onPickWallpaper = onPickWallpaperPhoto,
                        onOpenThemes = {
                            isEditMode = false
                            onNavigate(LauncherDestination.THEME_GALLERY)
                        },
                        onAddWidget = onRequestAddSystemWidget,
                        onCustomizeClock = { showClockCustomizer = true },
                        onAlignGrid = { onResetHomeGridAlignment(pagerState.currentPage) },
                        onOpenSettings = {
                            isEditMode = false
                            onNavigate(LauncherDestination.SETTINGS)
                        },
                        onDone = { isEditMode = false },
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                }
                preferences.showHomeBottomDock -> {
                    HomeBottomDockBar(
                        dockApps = dockApps,
                        preferences = preferences,
                        appRepository = appRepository,
                        inkColor = inkColor,
                        labelShadow = labelShadow,
                        notificationCounts = effectiveNotificationCounts,
                        isEditMode = false,
                        isDragHoveringDock = isHoveringDock,
                        hoveredSlotIndex = hoveredDockSlot,
                        draggingDockPackage = (activeDrag as? ActiveHomeDrag.DockApp)?.app?.packageName,
                        canvasOriginInRoot = canvasOriginInRoot,
                        onDockBoundsChanged = { rect ->
                            if (rect != dockBoundsInCanvas) dockBoundsInCanvas = rect
                        },
                        onSlotBoundsChanged = { slot, rect ->
                            if (dockSlotBounds[slot] != rect) dockSlotBounds[slot] = rect
                        },
                        onLaunchApp = onLaunchApp,
                        onEditDockApp = { replacingDockApp = it },
                        onRemoveFromDock = onRemoveAppFromDock,
                        onOpenAddDockApp = { showDockAddDialog = true },
                        onStartDockAppDrag = { app, pointer, size, grab ->
                            activeDrag = ActiveHomeDrag.DockApp(app, pointer, grab, size)
                        },
                        onUpdateDockAppDrag = { delta ->
                            activeDrag = (activeDrag as? ActiveHomeDrag.DockApp)?.let {
                                it.copy(pointerInCanvas = it.pointerInCanvas + delta)
                            }
                        },
                        onEndDockAppDrag = { _, moved ->
                            activeDrag?.let { finishDrag(it, moved) }
                        },
                        onCancelDockAppDrag = { activeDrag = null },
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        // Top Remove Drop Zone while dragging
        HomeRemoveDropZone(
            visible = activeDrag != null,
            isArmed = isRemoveArmed,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Floating Drag Ghost
        activeDrag?.let { drag ->
            val ghostOffset = IntOffset(
                x = (drag.pointerInCanvas.x - drag.grabOffset.x).roundToInt(),
                y = (drag.pointerInCanvas.y - drag.grabOffset.y).roundToInt()
            )
            Box(
                modifier = Modifier
                    .offset { ghostOffset }
                    .width(with(density) { drag.itemSizePx.width.coerceAtLeast(160).toDp() })
                    .graphicsLayer {
                        scaleX = 1.08f
                        scaleY = 1.08f
                        alpha = 0.92f
                    }
            ) {
                when (drag) {
                    is ActiveHomeDrag.GridApp -> HomeAppTile(
                        app = drag.app,
                        preferences = preferences,
                        appRepository = appRepository,
                        inkColor = inkColor,
                        onClick = {}
                    )
                    is ActiveHomeDrag.DockApp -> HomeAppTile(
                        app = drag.app,
                        preferences = preferences,
                        appRepository = appRepository,
                        inkColor = inkColor,
                        onClick = {}
                    )
                    is ActiveHomeDrag.GridFolder -> HomeFolderTile(
                        folder = drag.folder,
                        memberApps = drag.memberApps,
                        preferences = preferences,
                        appRepository = appRepository,
                        inkColor = inkColor,
                        notificationCount = 0,
                        isMergeTarget = false,
                        onClick = {}
                    )
                    is ActiveHomeDrag.SystemWidget -> {
                        Box(
                            modifier = Modifier
                                .width(with(density) { drag.itemSizePx.width.coerceAtLeast(160).toDp() })
                                .height(with(density) { drag.itemSizePx.height.coerceAtLeast(100).toDp() })
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                shadowElevation = 4.dp
                            ) {
                                androidx.compose.material3.Text(
                                    text = "${drag.record.providerLabel} · ${drag.record.colSpan}×${drag.record.rowSpan}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Global Search Overlay
        if (globalSearchOpen) {
            GlobalSearchOverlay(
                query = searchQuery,
                filteredApps = filteredSearchApps,
                quickActions = quickActions,
                appRepository = appRepository,
                iconPackStyle = preferences.iconPackStyle,
                iconShape = preferences.iconShape,
                onQueryChange = onSearchQueryChange,
                onLaunchApp = { app ->
                    onGlobalSearchOpenChange(false)
                    onLaunchApp(app)
                },
                onExecuteQuickAction = onExecuteQuickAction,
                onDismiss = { onGlobalSearchOpenChange(false) },
                customAppIcons = preferences.customAppIcons,
                hapticsEnabled = preferences.hapticsEnabled,
                contacts = contacts,
                messageThreads = messageThreads,
                onCallContact = onCallContact,
                onMessageContact = onMessageContact,
                onOpenMessageThread = onOpenMessageThread
            )
        }

        // Anchored Popups, One UI Expanded Folder Overlay, Clock Designer & Icon Editor
        HomeDialogsHost(
            preferences = preferences,
            allApps = allApps,
            appsByPackage = appsByPackage,
            notificationCounts = effectiveNotificationCounts,
            nextAlarmLabel = nextAlarmLabel,
            canvasSizePx = canvasSizePx,
            appRepository = appRepository,
            openFolderId = openFolderId,
            onDismissOpenFolder = { openFolderId = null },
            onRenameFolder = onRenameFolder,
            onSetFolderColor = onSetFolderColor,
            onAddAppsToFolder = onAddAppsToFolder,
            onLaunchApp = onLaunchApp,
            onRemoveAppFromFolder = onRemoveAppFromFolder,
            onDeleteFolder = onDeleteFolder,
            menuTargetApp = menuTargetApp,
            menuTargetIsDock = menuTargetIsDock,
            menuAnchorInCanvas = menuAnchorInCanvas,
            onDismissMenuTarget = {
                menuTargetApp = null
                menuTargetIsDock = false
            },
            onStartMultiSelectApp = { app ->
                if (!selectedPackages.contains(app.packageName)) selectedPackages.add(app.packageName)
            },
            onOpenReplaceDockApp = { app -> replacingDockApp = app },
            onRemoveAppFromDock = onRemoveAppFromDock,
            onLaunchAppShortcut = onLaunchAppShortcut,
            onEditAppIcon = { editingAppIconTarget = it },
            onOpenAppInfo = onOpenAppInfo,
            onRemoveAppFromHome = onRemoveAppFromHome,
            onUninstallApp = onUninstallApp,
            editingAppIconTarget = editingAppIconTarget,
            onDismissEditingAppIconTarget = { editingAppIconTarget = null },
            onPickCustomAppIconPhoto = onPickCustomAppIconPhoto,
            onSaveCustomAppIcon = onSaveCustomAppIcon,
            showDockAddDialog = showDockAddDialog,
            onDismissDockAddDialog = { showDockAddDialog = false },
            onAddAppToDock = onAddAppToDock,
            replacingDockApp = replacingDockApp,
            onDismissReplacingDockApp = { replacingDockApp = null },
            onReplaceDockApp = onReplaceDockApp,
            showClockCustomizer = showClockCustomizer,
            onDismissClockCustomizer = { showClockCustomizer = false },
            onUpdateClockDateStyle = onUpdateClockDateStyle,
            onSetShowClockHeader = onSetShowClockHeader,
            onSetClock24Hour = onSetClock24Hour,
            onSetShowDateOnHome = onSetShowDateOnHome,
            wallpaperBitmap = wallpaperBitmap
        )
    }
}
