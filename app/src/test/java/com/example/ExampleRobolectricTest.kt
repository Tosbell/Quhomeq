package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppRepository
import com.example.data.LauncherRepository
import com.example.model.AppCategory
import com.example.model.ClockDateStyle
import com.example.model.ClockHorizontalAlign
import com.example.model.ClockLayoutStyle
import com.example.model.ClockWeight
import com.example.model.DateFormatStyle
import com.example.model.DrawerBackgroundMode
import com.example.model.DrawerCustomFolder
import com.example.model.DrawerScrollDirection
import com.example.model.DrawerSearchBarPosition
import com.example.model.DrawerSortOrder
import com.example.model.DrawerViewMode
import com.example.model.FontChoice
import com.example.model.GestureAction
import com.example.model.GestureTrigger
import com.example.model.HomeAppPlacement
import com.example.model.HomeDesignTheme
import com.example.model.HomeFolder
import com.example.model.HomeGridEngine
import com.example.model.HomeGridItem
import com.example.model.HostedWidgetRecord
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.ui.components.DrawerSectionPage
import com.example.ui.components.buildRecentFrequentHorizontalPages
import com.example.viewmodel.LauncherViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private fun sampleApp(pkg: String, label: String): InstalledApp = InstalledApp(
        packageName = pkg,
        activityName = "$pkg.Main",
        label = label,
        category = AppCategory.UTILITIES
    )

    @Test
    fun `app name matches QuHome`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("QuHome", context.getString(R.string.app_name))
    }

    @Test
    fun `home grid moves cleanly to empty cell and swaps back identically`() {
        val initial = listOf(
            HomeAppPlacement("com.a", page = 0, gridCol = 0, gridRow = 4),
            HomeAppPlacement("com.b", page = 0, gridCol = 1, gridRow = 4),
            HomeAppPlacement("com.c", page = 0, gridCol = 2, gridRow = 4)
        )

        val (afterMove, _) = HomeGridEngine.moveAppToCell(
            packageName = "com.a",
            targetPage = 0,
            targetCol = 3,
            targetRow = 2,
            columns = 4,
            rows = 5,
            placements = initial,
            folders = emptyList()
        )
        assertEquals(3, afterMove.first { it.packageName == "com.a" }.gridCol)
        assertEquals(2, afterMove.first { it.packageName == "com.a" }.gridRow)
        assertEquals(1, afterMove.first { it.packageName == "com.b" }.gridCol)
        assertEquals(4, afterMove.first { it.packageName == "com.b" }.gridRow)

        val (afterSwap, _) = HomeGridEngine.moveAppToCell(
            packageName = "com.b",
            targetPage = 0,
            targetCol = 2,
            targetRow = 4,
            columns = 4,
            rows = 5,
            placements = afterMove,
            folders = emptyList()
        )
        assertEquals(2, afterSwap.first { it.packageName == "com.b" }.gridCol)
        assertEquals(1, afterSwap.first { it.packageName == "com.c" }.gridCol)

        val (restored, _) = HomeGridEngine.moveAppToCell(
            packageName = "com.b",
            targetPage = 0,
            targetCol = 1,
            targetRow = 4,
            columns = 4,
            rows = 5,
            placements = afterSwap,
            folders = emptyList()
        )
        assertEquals(1, restored.first { it.packageName == "com.b" }.gridCol)
        assertEquals(2, restored.first { it.packageName == "com.c" }.gridCol)
    }

    @Test
    fun `home grid resolves folders widgets and aligns bottom rows cleanly`() {
        val apps = listOf(
            sampleApp("com.a", "Alpha"),
            sampleApp("com.b", "Beta"),
            sampleApp("com.c", "Gamma")
        ).associateBy { it.packageName }

        val folder = HomeFolder("f1", "Tools", listOf("com.a", "com.b"), page = 0, gridCol = 0, gridRow = 0, colorHex = 0xFF3E63DD)
        val placements = listOf(HomeAppPlacement("com.c", page = 0, gridCol = 3, gridRow = 1))
        val widget = HostedWidgetRecord(appWidgetId = 42, providerLabel = "Weather", page = 0, gridCol = 0, gridRow = 0, colSpan = 4, rowSpan = 2)

        val occupiedByWidget = HomeGridEngine.widgetOccupiedCells(0, 4, 5, listOf(widget))
        assertEquals(8, occupiedByWidget.size)

        val (alignedP, alignedF) = HomeGridEngine.alignPageToBottomRows(
            page = 0,
            columns = 4,
            rows = 5,
            placements = placements,
            folders = listOf(folder),
            widgets = listOf(widget)
        )
        assertEquals(4, alignedF.first().gridRow)
        assertEquals(0, alignedF.first().gridCol)
        assertEquals(4, alignedP.first().gridRow)
        assertEquals(1, alignedP.first().gridCol)

        val resolved = HomeGridEngine.resolvePageItems(0, 4, 5, alignedP, alignedF, apps, listOf(widget))
        assertEquals(2, resolved.size)
        assertTrue(resolved.any { it is HomeGridItem.FolderCell && it.col == 0 && it.row == 4 })
        assertTrue(resolved.any { it is HomeGridItem.AppCell && it.col == 1 && it.row == 4 })

        val origin = HomeGridEngine.findWidgetOrigin(0, 4, 5, colSpan = 2, rowSpan = 1, placements = alignedP, folders = alignedF, widgets = listOf(widget))
        assertNotNull(origin)
        assertTrue(origin!!.row >= 2)
    }

    @Test
    fun `repository persists and restores all new preferences accurately`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherRepository(context)
        repo.clearAll()

        val customClock = ClockDateStyle(
            layoutStyle = ClockLayoutStyle.SIDE_BY_SIDE,
            horizontalAlign = ClockHorizontalAlign.CENTER,
            offsetXFraction = 0.65f,
            offsetYFraction = 0.28f,
            timeFont = FontChoice.PLAYFAIR_DISPLAY,
            dateFont = FontChoice.JETBRAINS_MONO,
            timeSizeSp = 64,
            dateSizeSp = 17,
            timeWeight = ClockWeight.BOLD,
            dateFormat = DateFormatStyle.FULL,
            showSeconds = true,
            showBackdropCard = true,
            timeColorHex = 0xFFE53935,
            dateColorHex = 0xFF1E88E5
        )
        val saved = LauncherPreferences(
            homeDesignTheme = HomeDesignTheme.OLED_MINIMAL,
            homeGridColumns = 5,
            homeGridRows = 6,
            homePageCount = 4,
            defaultHomePage = 1,
            lockHomeLayout = true,
            dockPackages = listOf("com.phone", "com.msg", "com.cam"),
            homeAppPlacements = listOf(HomeAppPlacement("com.clock", 0, 2, 5)),
            homeFolders = listOf(HomeFolder("fld1", "Work", listOf("com.mail", "com.cal"), 0, 0, 5, colorHex = 0xFF2E7D32)),
            hostedWidgets = listOf(HostedWidgetRecord(99, "Clock", page = 1, heightDp = 180, gridCol = 1, gridRow = 0, colSpan = 3, rowSpan = 2)),
            clockDateStyle = customClock,
            drawerViewMode = DrawerViewMode.FOLDERS,
            drawerShowLayoutSwitcher = false,
            drawerShowMainApps = false,
            drawerSearchBarPosition = DrawerSearchBarPosition.TOP,
            drawerShowRecentApps = true,
            drawerRecentCount = 30,
            drawerRecentColumns = 6,
            drawerShowFrequentApps = true,
            drawerFrequentCount = 24,
            drawerFrequentColumns = 5,
            appLaunchCounts = mapOf("com.phone" to 18, "com.msg" to 9),
            gestureBindings = mapOf(GestureTrigger.DOUBLE_TAP to GestureAction.LAUNCH_APP),
            gestureAppPackages = mapOf(GestureTrigger.DOUBLE_TAP to "com.camera"),
            notificationBadgeStyle = NotificationBadgeStyle.NUMBER,
            hiddenPackages = setOf("com.secret")
        )
        repo.savePreferences(saved)
        val loaded = repo.loadPreferences()

        assertEquals(HomeDesignTheme.OLED_MINIMAL, loaded.homeDesignTheme)
        assertEquals(4, loaded.homePageCount)
        assertEquals(1, loaded.defaultHomePage)
        assertTrue(loaded.lockHomeLayout)
        assertEquals(0xFF2E7D32L, loaded.homeFolders.first().colorHex)
        assertEquals(3, loaded.hostedWidgets.first().colSpan)
        assertEquals(2, loaded.hostedWidgets.first().rowSpan)
        assertEquals(ClockLayoutStyle.SIDE_BY_SIDE, loaded.clockDateStyle.layoutStyle)
        assertEquals(FontChoice.PLAYFAIR_DISPLAY, loaded.clockDateStyle.timeFont)
        assertEquals(FontChoice.JETBRAINS_MONO, loaded.clockDateStyle.dateFont)
        assertEquals(0.65f, loaded.clockDateStyle.offsetXFraction, 0.01f)
        assertTrue(loaded.clockDateStyle.showSeconds)
        assertFalse(loaded.drawerShowLayoutSwitcher)
        assertFalse(loaded.drawerShowMainApps)
        assertEquals(30, loaded.drawerRecentCount)
        assertEquals(6, loaded.drawerRecentColumns)
        assertTrue(loaded.drawerShowFrequentApps)
        assertEquals(24, loaded.drawerFrequentCount)
        assertEquals(5, loaded.drawerFrequentColumns)
        assertEquals(18, loaded.appLaunchCounts["com.phone"])
        assertEquals(GestureAction.LAUNCH_APP, loaded.gestureBindings[GestureTrigger.DOUBLE_TAP])
        assertEquals("com.camera", loaded.gestureAppPackages[GestureTrigger.DOUBLE_TAP])
        assertEquals(NotificationBadgeStyle.NUMBER, loaded.notificationBadgeStyle)
        assertTrue(loaded.hiddenPackages.contains("com.secret"))
    }

    @Test
    fun `view model handles dynamic pages lock layout top 30 launches clock design gestures and unit conversion`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)

        // Dynamic pages + default page
        val initialPages = vm.preferences.value.homePageCount
        vm.addHomePage()
        assertEquals(initialPages + 1, vm.preferences.value.homePageCount)
        vm.setDefaultHomePage(1)
        assertEquals(1, vm.preferences.value.defaultHomePage)
        vm.setActiveHomePage(0)
        vm.goToDefaultHomePage()
        assertEquals(1, vm.activeHomePage.value)
        vm.removeHomePage(vm.preferences.value.homePageCount - 1)
        assertEquals(initialPages, vm.preferences.value.homePageCount)

        // Lock Home layout prevents moving icons
        vm.addAppToHome("com.test.lock", page = 0, col = 0, row = 4)
        vm.setLockHomeLayout(true)
        vm.moveHomeAppToCell("com.test.lock", page = 0, col = 3, row = 1)
        val lockedPlacement = vm.preferences.value.homeAppPlacements.first { it.packageName == "com.test.lock" }
        assertEquals(0, lockedPlacement.gridCol)
        assertEquals(4, lockedPlacement.gridRow)
        vm.setLockHomeLayout(false)

        // Batch multi-select folder + folder color
        vm.addAppToHome("com.test.one", page = 0, col = 1, row = 4)
        vm.addAppToHome("com.test.two", page = 0, col = 2, row = 4)
        vm.batchCreateFolder(listOf("com.test.one", "com.test.two"), page = 0)
        val folder = vm.preferences.value.homeFolders.firstOrNull { it.packageNames.contains("com.test.one") }
        assertNotNull(folder)
        vm.setFolderColor(folder!!.id, 0xFF8E24AA)
        assertEquals(0xFF8E24AAL, vm.preferences.value.homeFolders.first { it.id == folder.id }.colorHex)

        // Top 30 recent & frequent tracking
        for (i in 1..35) {
            vm.recordAppLaunch("com.pkg.$i")
        }
        vm.recordAppLaunch("com.pkg.5")
        vm.recordAppLaunch("com.pkg.5")
        assertEquals(30, vm.preferences.value.recentPackages.size)
        assertEquals("com.pkg.5", vm.preferences.value.recentPackages.first())
        assertEquals(3, vm.preferences.value.appLaunchCounts["com.pkg.5"])

        // Clock & Date free placement & styling
        vm.updateClockDateStyle {
            it.copy(
                layoutStyle = ClockLayoutStyle.VERTICAL_BIG,
                timeFont = FontChoice.SPACE_GROTESK,
                dateFont = FontChoice.PLAYFAIR_DISPLAY
            )
        }
        vm.setClockDatePosition(0.75f, 0.30f)
        assertEquals(ClockLayoutStyle.VERTICAL_BIG, vm.preferences.value.clockDateStyle.layoutStyle)
        assertEquals(0.75f, vm.preferences.value.clockDateStyle.offsetXFraction, 0.01f)
        assertEquals(0.30f, vm.preferences.value.clockDateStyle.offsetYFraction, 0.01f)

        // Launch App gesture binding
        vm.setGestureAppPackage(GestureTrigger.SWIPE_DOWN, "com.example.camera")
        assertEquals(GestureAction.LAUNCH_APP, vm.preferences.value.gestureBindings[GestureTrigger.SWIPE_DOWN])
        assertEquals("com.example.camera", vm.preferences.value.gestureAppPackages[GestureTrigger.SWIPE_DOWN])

        // Offline math & unit conversions
        assertEquals("42", LauncherViewModel.evaluateQuickMath("6 * 7"))
        assertEquals("14", LauncherViewModel.evaluateQuickMath("(2 + 5) * 2"))
        assertEquals("0 °C", LauncherViewModel.evaluateQuickMath("32 f to c"))
        assertTrue(LauncherViewModel.evaluateQuickMath("10 km to mi")?.endsWith("mi") == true)
        assertNull(LauncherViewModel.evaluateQuickMath("camera"))

        val apps = listOf(
            sampleApp("com.maps", "Google Maps"),
            sampleApp("com.mail", "Mail"),
            sampleApp("com.music", "Music")
        )
        val ranked = LauncherViewModel.rankApps(apps, "gm", emptyList())
        assertEquals("com.maps", ranked.first().packageName)
    }

    @Test
    fun `dock and home icon moves never duplicate or lose apps`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        vm.setLockHomeLayout(false)

        // Seed 5 distinct dock icons and 2 Home icons
        val dockInitial = listOf("com.dock.1", "com.dock.2", "com.dock.3", "com.dock.4", "com.dock.5")
        vm.preferences.value.dockPackages.forEach { vm.removeAppFromDock(it) }
        dockInitial.forEachIndexed { idx, pkg -> vm.addAppToDock(pkg, idx) }
        vm.addAppToHome("com.home.a", page = 0, col = 0, row = 4)
        vm.addAppToHome("com.home.b", page = 0, col = 1, row = 4)

        // 1. Reorder inside dock: exact count preserved, zero duplicates
        vm.reorderDockApp("com.dock.1", 3)
        assertEquals(
            listOf("com.dock.2", "com.dock.3", "com.dock.4", "com.dock.1", "com.dock.5"),
            vm.preferences.value.dockPackages
        )

        // 2. Drag Home icon into full 5-slot dock -> swaps displaced dock icon onto vacated Home cell
        vm.moveHomeAppToDock("com.home.a", slotIndex = 1)
        assertEquals("com.home.a", vm.preferences.value.dockPackages[1])
        assertEquals(5, vm.preferences.value.dockPackages.size)
        assertEquals(5, vm.preferences.value.dockPackages.distinct().size)
        // com.home.a must no longer be on the Home grid
        assertFalse(vm.preferences.value.homeAppPlacements.any { it.packageName == "com.home.a" })
        // Displaced com.dock.3 must land cleanly on com.home.a's vacated cell (0, 4)
        val displaced = vm.preferences.value.homeAppPlacements.firstOrNull { it.packageName == "com.dock.3" }
        assertNotNull(displaced)
        assertEquals(0, displaced!!.gridCol)
        assertEquals(4, displaced.gridRow)
        assertFalse(vm.preferences.value.dockPackages.contains("com.dock.3"))

        // 3. Drag Dock icon onto Home grid -> removed from dock, placed on Home with zero duplicates
        vm.moveDockAppToHome("com.dock.5", page = 0, col = 3, row = 3)
        assertFalse(vm.preferences.value.dockPackages.contains("com.dock.5"))
        assertEquals(4, vm.preferences.value.dockPackages.size)
        val movedToHome = vm.preferences.value.homeAppPlacements.filter { it.packageName == "com.dock.5" }
        assertEquals(1, movedToHome.size)
        assertEquals(3, movedToHome.first().gridCol)
        assertEquals(3, movedToHome.first().gridRow)

        // 4. Drag Dock icon onto a widget-occupied cell -> aborts cleanly, stays in dock
        vm.addHostedWidget(appWidgetId = 77, providerLabel = "Calendar", page = 0)
        val widget = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 77 }
        vm.moveDockAppToHome("com.dock.2", page = widget.page, col = widget.gridCol, row = widget.gridRow)
        assertTrue(vm.preferences.value.dockPackages.contains("com.dock.2"))
        assertFalse(vm.preferences.value.homeAppPlacements.any { it.packageName == "com.dock.2" })

        // 5. Drag Dock icon onto a Home icon to create a folder -> removed from dock and Home placements
        vm.createFolderFromDockAndHomeApp("com.dock.4", "com.home.b", page = 0)
        assertFalse(vm.preferences.value.dockPackages.contains("com.dock.4"))
        assertFalse(vm.preferences.value.homeAppPlacements.any { it.packageName == "com.dock.4" })
        assertFalse(vm.preferences.value.homeAppPlacements.any { it.packageName == "com.home.b" })
        val createdFolder = vm.preferences.value.homeFolders.firstOrNull {
            it.packageNames.containsAll(listOf("com.dock.4", "com.home.b"))
        }
        assertNotNull(createdFolder)

        // 6. Drag another Dock icon into that folder -> removed from dock, inside folder once
        vm.moveDockAppToFolder("com.dock.1", createdFolder!!.id)
        assertFalse(vm.preferences.value.dockPackages.contains("com.dock.1"))
        val updatedFolder = vm.preferences.value.homeFolders.first { it.id == createdFolder.id }
        assertEquals(1, updatedFolder.packageNames.count { it == "com.dock.1" })

        // 7. Drag Home icon back into non-full dock -> removed from Home, added to dock without duplicating
        vm.moveHomeAppToDock("com.dock.5", slotIndex = 0)
        assertEquals("com.dock.5", vm.preferences.value.dockPackages.first())
        assertFalse(vm.preferences.value.homeAppPlacements.any { it.packageName == "com.dock.5" })

        // Global invariant: zero overlap between dock, home placements, and folders
        val prefs = vm.preferences.value
        val dockSet = prefs.dockPackages.toSet()
        val homeSet = prefs.homeAppPlacements.map { it.packageName }.toSet()
        val folderSet = prefs.homeFolders.flatMap { it.packageNames }.toSet()
        assertTrue(dockSet.intersect(homeSet).isEmpty())
        assertTrue(dockSet.intersect(folderSet).isEmpty())
        assertTrue(homeSet.intersect(folderSet).isEmpty())
    }

    @Test
    fun `system widgets move cleanly across cells and pages without overlapping other widgets`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        vm.setLockHomeLayout(false)
        if (vm.preferences.value.homePageCount < 2) vm.addHomePage()

        vm.addAppToHome("com.app.underwidget", page = 0, col = 1, row = 2)
        vm.addHostedWidget(
            appWidgetId = 101,
            providerLabel = "Clock",
            page = 0,
            preferredColSpan = 2,
            preferredRowSpan = 2
        )
        vm.addHostedWidget(
            appWidgetId = 102,
            providerLabel = "Weather",
            page = 0,
            preferredColSpan = 2,
            preferredRowSpan = 1
        )

        // Drag widget 101 onto cells (1..2, 2..3) where com.app.underwidget sits
        vm.updateHostedWidgetGrid(appWidgetId = 101, page = 0, col = 1, row = 2, colSpan = 2, rowSpan = 2)
        val moved101 = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 101 }
        assertEquals(0, moved101.page)
        assertEquals(1, moved101.gridCol)
        assertEquals(2, moved101.gridRow)
        assertEquals(2, moved101.colSpan)
        assertEquals(2, moved101.rowSpan)

        // The app that was at (1, 2) must be cleanly displaced outside widget 101's footprint
        val displacedApp = vm.preferences.value.homeAppPlacements.first { it.packageName == "com.app.underwidget" }
        val insideWidget = displacedApp.gridCol in 1..2 && displacedApp.gridRow in 2..3
        assertFalse(insideWidget)

        // Attempt to drag widget 102 onto widget 101's footprint -> rejected cleanly, 102 keeps prior position
        val before102 = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 102 }
        vm.updateHostedWidgetGrid(appWidgetId = 102, page = 0, col = 1, row = 2, colSpan = 2, rowSpan = 1)
        val after102 = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 102 }
        assertEquals(before102.gridCol, after102.gridCol)
        assertEquals(before102.gridRow, after102.gridRow)

        // Drag widget 101 to page 1 and resize taller
        vm.updateHostedWidgetGrid(appWidgetId = 101, page = 1, col = 0, row = 1, colSpan = 3, rowSpan = 3)
        val crossPage101 = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 101 }
        assertEquals(1, crossPage101.page)
        assertEquals(0, crossPage101.gridCol)
        assertEquals(1, crossPage101.gridRow)
        assertEquals(3, crossPage101.colSpan)
        assertEquals(3, crossPage101.rowSpan)
    }

    @Test
    fun `drawer scroll directions persist and recent frequent sections paginate cleanly without squeezing`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherRepository(context)
        repo.clearAll()

        val saved = LauncherPreferences(
            drawerGridScrollDirection = DrawerScrollDirection.VERTICAL,
            drawerListScrollDirection = DrawerScrollDirection.HORIZONTAL,
            drawerFoldersScrollDirection = DrawerScrollDirection.HORIZONTAL
        )
        repo.savePreferences(saved)
        val loaded = repo.loadPreferences()
        assertEquals(DrawerScrollDirection.VERTICAL, loaded.drawerGridScrollDirection)
        assertEquals(DrawerScrollDirection.HORIZONTAL, loaded.drawerListScrollDirection)
        assertEquals(DrawerScrollDirection.HORIZONTAL, loaded.drawerFoldersScrollDirection)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        vm.setDrawerGridScrollDirection(DrawerScrollDirection.VERTICAL)
        vm.setDrawerListScrollDirection(DrawerScrollDirection.HORIZONTAL)
        vm.setDrawerFoldersScrollDirection(DrawerScrollDirection.HORIZONTAL)
        assertEquals(DrawerScrollDirection.VERTICAL, vm.preferences.value.drawerGridScrollDirection)
        assertEquals(DrawerScrollDirection.HORIZONTAL, vm.preferences.value.drawerListScrollDirection)
        assertEquals(DrawerScrollDirection.HORIZONTAL, vm.preferences.value.drawerFoldersScrollDirection)

        // Small counts fit cleanly on 1 combined leading page
        val smallRecent = (1..4).map { sampleApp("com.r.$it", "Recent $it") }
        val smallFreq = (1..4).map { sampleApp("com.f.$it", "Freq $it") }
        val smallPages = buildRecentFrequentHorizontalPages(
            showRecent = true,
            recentApps = smallRecent,
            recentCols = 4,
            showFrequent = true,
            frequentApps = smallFreq,
            frequentCols = 4,
            maxRowsPerPage = 4
        )
        assertEquals(1, smallPages.size)
        assertTrue(smallPages.first() is DrawerSectionPage.Combined)

        // Large counts (30 recent + 30 frequent) automatically spill across multiple pages without dropping any app
        val thirtyRecent = (1..30).map { sampleApp("com.r.$it", "Recent $it") }
        val thirtyFreq = (1..30).map { sampleApp("com.f.$it", "Freq $it") }
        val largePages = buildRecentFrequentHorizontalPages(
            showRecent = true,
            recentApps = thirtyRecent,
            recentCols = 4,
            showFrequent = true,
            frequentApps = thirtyFreq,
            frequentCols = 5,
            maxRowsPerPage = 4
        )
        assertTrue(largePages.size >= 4)
        val allRecentPaginated = largePages.filterIsInstance<DrawerSectionPage.RecentOnly>().flatMap { it.apps }
        val allFreqPaginated = largePages.filterIsInstance<DrawerSectionPage.FrequentOnly>().flatMap { it.apps }
        assertEquals(30, allRecentPaginated.size)
        assertEquals(30, allFreqPaginated.size)
    }

    @Test
    fun `drawer wallpaper background modes dim and blur persist and update cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherRepository(context)
        repo.clearAll()

        val saved = LauncherPreferences(
            drawerBackgroundMode = DrawerBackgroundMode.CUSTOM_PHOTO,
            drawerCustomWallpaperFile = "drawer_bg_sample.jpg",
            drawerWallpaperDimAlpha = 0.62f,
            drawerWallpaperBlurDp = 14f
        )
        repo.savePreferences(saved)
        val loaded = repo.loadPreferences()
        assertEquals(DrawerBackgroundMode.CUSTOM_PHOTO, loaded.drawerBackgroundMode)
        assertEquals("drawer_bg_sample.jpg", loaded.drawerCustomWallpaperFile)
        assertEquals(0.62f, loaded.drawerWallpaperDimAlpha, 0.01f)
        assertEquals(14f, loaded.drawerWallpaperBlurDp, 0.01f)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        vm.setDrawerBackgroundMode(DrawerBackgroundMode.MATCH_HOME)
        vm.setDrawerWallpaperDimAlpha(0.55f)
        vm.setDrawerWallpaperBlurDp(12f)
        assertEquals(DrawerBackgroundMode.MATCH_HOME, vm.preferences.value.drawerBackgroundMode)
        assertEquals(0.55f, vm.preferences.value.drawerWallpaperDimAlpha, 0.01f)
        assertEquals(12f, vm.preferences.value.drawerWallpaperBlurDp, 0.01f)

        vm.setDrawerBackgroundMode(DrawerBackgroundMode.SYSTEM_TRANSPARENT)
        assertEquals(DrawerBackgroundMode.SYSTEM_TRANSPARENT, vm.preferences.value.drawerBackgroundMode)
    }

    @Test
    fun `backup and restore JSON roundtrip preserves layout sort folders and strips device-bound files`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherRepository(context)

        val original = LauncherPreferences(
            homeGridColumns = 5,
            homeGridRows = 6,
            dockPackages = listOf("com.phone", "com.msg"),
            homeAppPlacements = listOf(HomeAppPlacement("com.maps", page = 0, gridCol = 1, gridRow = 4)),
            homeFolders = listOf(HomeFolder("f1", "Travel", listOf("com.a", "com.b"), 0, 2, 4)),
            hostedWidgets = listOf(HostedWidgetRecord(77, "Clock", page = 0, gridCol = 0, gridRow = 0, colSpan = 4, rowSpan = 2)),
            customWallpaperFile = "private_wall.jpg",
            drawerCustomWallpaperFile = "private_drawer.jpg",
            drawerSortOrder = DrawerSortOrder.MOST_USED,
            drawerCustomFolders = listOf(
                DrawerCustomFolder("df1", "Media", listOf("com.music", "com.video"), colorHex = 0xFF3B82F6)
            ),
            requireBiometricForHiddenApps = true
        )

        val json = repo.exportBackupJson(original)
        val restored = repo.importBackupJson(json)
        assertNotNull(restored)
        assertEquals(5, restored!!.homeGridColumns)
        assertEquals(6, restored.homeGridRows)
        assertEquals(listOf("com.phone", "com.msg"), restored.dockPackages)
        assertEquals(DrawerSortOrder.MOST_USED, restored.drawerSortOrder)
        assertTrue(restored.requireBiometricForHiddenApps)
        assertEquals(1, restored.drawerCustomFolders.size)
        assertEquals("Media", restored.drawerCustomFolders.first().name)
        assertEquals(listOf("com.music", "com.video"), restored.drawerCustomFolders.first().packageNames)
        // Device-bound widget IDs and local wallpaper files must be stripped safely on restore
        assertTrue(restored.hostedWidgets.isEmpty())
        assertNull(restored.customWallpaperFile)
        assertNull(restored.drawerCustomWallpaperFile)
        assertNull(repo.importBackupJson("not valid json {{{"))
    }

    @Test
    fun `smart widget stacks merge move together unstack and normalize cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        vm.setLockHomeLayout(false)
        if (vm.preferences.value.homePageCount < 2) vm.addHomePage()

        vm.addHostedWidget(appWidgetId = 201, providerLabel = "Weather", page = 0, preferredColSpan = 2, preferredRowSpan = 2)
        vm.addHostedWidget(appWidgetId = 202, providerLabel = "Clock", page = 0, preferredColSpan = 2, preferredRowSpan = 1)
        vm.addHostedWidget(appWidgetId = 203, providerLabel = "Calendar", page = 0, preferredColSpan = 2, preferredRowSpan = 1)

        // Stack 202 onto 201 -> both share identical stackId, gridCol, gridRow, colSpan, rowSpan
        vm.stackWidgets(draggedWidgetId = 202, targetWidgetId = 201)
        val w201 = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 201 }
        val w202 = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 202 }
        assertNotNull(w201.stackId)
        assertEquals(w201.stackId, w202.stackId)
        assertEquals(w201.gridCol, w202.gridCol)
        assertEquals(w201.gridRow, w202.gridRow)
        assertEquals(w201.colSpan, w202.colSpan)
        assertEquals(w201.rowSpan, w202.rowSpan)

        // Moving 201 moves the entire stack together to page 1
        vm.updateHostedWidgetGrid(appWidgetId = 201, page = 1, col = 1, row = 1, colSpan = 3, rowSpan = 2)
        val moved201 = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 201 }
        val moved202 = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 202 }
        assertEquals(1, moved201.page)
        assertEquals(1, moved202.page)
        assertEquals(1, moved202.gridCol)
        assertEquals(1, moved202.gridRow)
        assertEquals(3, moved202.colSpan)

        // Unstacking 202 normalizes remaining single-item 201 to stackId = null
        vm.unstackWidget(202)
        val afterUnstack201 = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 201 }
        val afterUnstack202 = vm.preferences.value.hostedWidgets.first { it.appWidgetId == 202 }
        assertNull(afterUnstack201.stackId)
        assertNull(afterUnstack202.stackId)

        // Stack 203 onto 201, then remove 203 -> 201 normalizes to stackId = null
        vm.stackWidgets(draggedWidgetId = 203, targetWidgetId = 201)
        assertNotNull(vm.preferences.value.hostedWidgets.first { it.appWidgetId == 201 }.stackId)
        vm.removeHostedWidget(203)
        assertNull(vm.preferences.value.hostedWidgets.first { it.appWidgetId == 201 }.stackId)
    }

    @Test
    fun `drawer sort order custom drawer folders and biometric hidden lock update cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherRepository(context)
        repo.clearAll()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)

        vm.setDrawerSortOrder(DrawerSortOrder.RECENTLY_INSTALLED)
        assertEquals(DrawerSortOrder.RECENTLY_INSTALLED, vm.preferences.value.drawerSortOrder)

        vm.setRequireBiometricForHiddenApps(true)
        assertTrue(vm.preferences.value.requireBiometricForHiddenApps)

        vm.createDrawerCustomFolder("Focus", listOf("com.a", "com.b"), colorHex = 0xFF10B981)
        val created = vm.preferences.value.drawerCustomFolders.firstOrNull { it.name == "Focus" }
        assertNotNull(created)
        assertEquals(listOf("com.a", "com.b"), created!!.packageNames)

        vm.updateDrawerCustomFolder(created.id, "Deep Focus", listOf("com.a", "com.c"), colorHex = 0xFF8B5CF6)
        val updated = vm.preferences.value.drawerCustomFolders.first { it.id == created.id }
        assertEquals("Deep Focus", updated.name)
        assertEquals(listOf("com.a", "com.c"), updated.packageNames)
        assertEquals(0xFF8B5CF6L, updated.colorHex)

        vm.deleteDrawerCustomFolder(created.id)
        assertFalse(vm.preferences.value.drawerCustomFolders.any { it.id == created.id })

        // Verify AppRepository icon cache peek + targeted package eviction never crashes
        val appRepo = AppRepository(context)
        val sample = sampleApp("com.cache.test", "CacheTest")
        assertNull(appRepo.peekAppBitmap(sample, useExternalPack = false, monochrome = false))
        appRepo.evictPackageFromCaches("com.cache.test")
    }

    @Test
    fun `full suite inspiration presets and curated wallpapers persist and apply cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherRepository(context)
        repo.clearAll()

        // Verify we ship more than 3 full-suite presets and curated HD wallpapers
        assertTrue(com.example.model.InspirationPresets.all.size >= 6)
        assertTrue(com.example.model.CuratedWallpapers.all.size >= 5)

        val phoneIds = com.example.model.DefaultPhoneDesigns.presets().map { it.id }.toSet()
        val msgIds = com.example.model.DefaultMessagingDesigns.presets().map { it.id }.toSet()
        val contactIds = com.example.model.DefaultContactDisplayDesigns.presets().map { it.id }.toSet()
        com.example.model.InspirationPresets.all.forEach { preset ->
            assertTrue("Missing phone design ${preset.phoneDesignId}", preset.phoneDesignId in phoneIds)
            assertTrue("Missing msg design ${preset.messagingDesignId}", preset.messagingDesignId in msgIds)
            assertTrue("Missing contact design ${preset.contactDesignId}", preset.contactDesignId in contactIds)
            if (preset.curatedWallpaperId != null) {
                assertNotNull(com.example.model.CuratedWallpapers.findById(preset.curatedWallpaperId))
            }
        }

        // Verify curatedWallpaperId round-trip persistence
        val aurora = com.example.model.InspirationPresets.all.first { it.id == "suite_aurora_horizon" }
        val prefsWithWall = LauncherPreferences(
            wallpaperMode = com.example.model.WallpaperMode.THEME_ARTWORK,
            curatedWallpaperId = aurora.curatedWallpaperId
        )
        val json = repo.serializePreferences(prefsWithWall)
        val restored = repo.parsePreferences(json)
        assertEquals(aurora.curatedWallpaperId, restored.curatedWallpaperId)

        // Verify LauncherViewModel + CommunicationViewModel coordinated apply
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        val commVm = com.example.viewmodel.CommunicationViewModel(app)

        vm.applyFullSuiteHomePreset(aurora, includeDrawer = true)
        commVm.applyPresetCommDesigns(
            phoneDesignId = aurora.phoneDesignId,
            messagingDesignId = aurora.messagingDesignId,
            contactDesignId = aurora.contactDesignId,
            contactsStyle = aurora.contactsDesignStyle
        )

        val p = vm.preferences.value
        assertEquals(aurora.homeDesignTheme, p.homeDesignTheme)
        assertEquals(aurora.curatedWallpaperId, p.curatedWallpaperId)
        assertEquals(aurora.dynamicIslandStyle, p.dynamicIslandStyle)
        assertEquals(aurora.drawerViewMode, p.drawerViewMode)
        assertEquals(aurora.drawerBackgroundMode, p.drawerBackgroundMode)
        assertTrue(com.example.model.InspirationPresets.matchesCurrentPreferences(aurora, p))

        val suite = commVm.suiteState.value
        assertEquals(aurora.phoneDesignId, suite.activePhoneDesignId)
        assertEquals(aurora.messagingDesignId, suite.activeMessagingDesignId)
        assertEquals(aurora.contactDesignId, suite.activeContactDesignId)
        assertEquals(aurora.contactsDesignStyle, suite.contactsDesignStyle)

        // Verify standalone curated wallpaper apply to Home & Drawer
        vm.applyCuratedWallpaper(com.example.model.CuratedWallpapers.KYOTO_DAWN, applyToDrawer = true)
        assertEquals(com.example.model.CuratedWallpapers.KYOTO_DAWN, vm.preferences.value.curatedWallpaperId)
        assertEquals(com.example.model.DrawerBackgroundMode.MATCH_HOME, vm.preferences.value.drawerBackgroundMode)
    }

    @Test
    fun `universal search math T9 dialer OTP extractor and offline QR encoder work accurately`() {
        // 1. Universal Search Math Evaluator
        assertEquals("4410", com.example.model.UniversalSearchEngine.evaluateMathQuery("245*18"))
        assertEquals("55", com.example.model.UniversalSearchEngine.evaluateMathQuery("(120 + 45) / 3"))
        assertEquals("30", com.example.model.UniversalSearchEngine.evaluateMathQuery("15% of 200"))
        assertNull(com.example.model.UniversalSearchEngine.evaluateMathQuery("hello world"))

        // 2. T9 Smart Dialer Matching
        val contacts = listOf(
            com.example.model.ContactRecord(id = "1", name = "Mom", phoneNumber = "+15550101"),
            com.example.model.ContactRecord(id = "2", name = "Alex Rivera", phoneNumber = "+15550202"),
            com.example.model.ContactRecord(id = "3", name = "Samira", phoneNumber = "+15559999")
        )
        val momMatches = com.example.model.T9DialerEngine.matchContacts("666", contacts)
        assertEquals("Mom", momMatches.firstOrNull()?.name)
        val alexMatches = com.example.model.T9DialerEngine.matchContacts("253", contacts)
        assertEquals("Alex Rivera", alexMatches.firstOrNull()?.name)

        // 3. 1-Tap OTP Extractor
        assertEquals("849201", com.example.model.OtpExtractor.extractOtp("Your QuHome verification code is 849201. Do not share."))
        assertEquals("5129", com.example.model.OtpExtractor.extractOtp("Use OTP: 5129 to sign in"))
        assertNull(com.example.model.OtpExtractor.extractOtp("Let's meet tomorrow at the park!"))

        // 4. Offline Contact QR Encoder & vCard builder
        val meCard = com.example.model.QrCodeGenerator.buildContactMeCard("Alex Rivera", "+15550202", "alex@example.com")
        assertTrue(meCard.startsWith("MECARD:"))
        val matrix = com.example.model.QrCodeGenerator.encode(meCard)
        assertNotNull(matrix)
        assertTrue(matrix!!.size >= 21)
        assertEquals(matrix.size, matrix[0].size)
        // Top-left 7x7 finder pattern outer corner must be dark
        assertTrue(matrix[0][0])
        assertTrue(matrix[0][6])
        assertTrue(matrix[6][0])

        val vCard = com.example.model.QrCodeGenerator.buildVCardText("Alex Rivera", "+15550202", "alex@example.com")
        assertTrue(vCard.contains("BEGIN:VCARD"))
        assertTrue(vCard.contains("FN:Alex Rivera"))
    }

    @Test
    fun `quality allrounder launcher and communication preferences persist round-trip`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launcherRepo = LauncherRepository(context)
        launcherRepo.clearAll()

        val customPreset = com.example.model.CustomUserPreset(
            id = "custom_1",
            name = "Morning Linen",
            createdAtMillis = 1_700_000_000_000L,
            homeDesignTheme = HomeDesignTheme.OLED_MINIMAL,
            themeMode = com.example.model.ThemeMode.LIGHT,
            usePureOledBlack = false,
            accentPalette = com.example.model.AccentPalette.entries.first(),
            displayFont = FontChoice.PLAYFAIR_DISPLAY,
            bodyFont = FontChoice.INTER,
            iconPackStyle = com.example.model.IconPackStyle.FROSTED_GLASS,
            iconShape = com.example.model.IconShape.SQUIRCLE,
            curatedWallpaperId = com.example.model.CuratedWallpapers.KYOTO_DAWN,
            wallpaperDimAlpha = 0.25f,
            drawerViewMode = DrawerViewMode.GRID,
            drawerBackgroundMode = DrawerBackgroundMode.MATCH_HOME,
            dynamicIslandStyle = com.example.model.DynamicIslandStyle.entries.first(),
            phoneDesignId = com.example.model.DefaultPhoneDesigns.presets().first().id,
            messagingDesignId = com.example.model.DefaultMessagingDesigns.presets().first().id,
            contactDesignId = com.example.model.DefaultContactDisplayDesigns.presets().first().id,
            contactsDesignStyle = com.example.model.ContactsDesignStyle.entries.first()
        )
        val savedPrefs = LauncherPreferences(
            builtInWidgets = listOf(
                com.example.model.BuiltInWidgetKind.BATTERY_STORAGE,
                com.example.model.BuiltInWidgetKind.QUICK_NOTES,
                com.example.model.BuiltInWidgetKind.SCREEN_TIME
            ),
            quickNoteText = "Call dentist at 3pm",
            focusProfileMode = com.example.model.FocusProfileMode.WORK,
            autoScheduleFocusMode = true,
            mindfulPausePackages = setOf("com.social.app"),
            lockedPackages = setOf("com.bank.app"),
            homePageTransition = com.example.model.HomePageTransitionEffect.DEPTH,
            timeOfDayWallpaperTint = true,
            wallpaperParallaxEnabled = true,
            highContrastMode = true,
            backupReminderEnabled = true,
            lastBackupTimestampMs = 1_700_000_000_000L,
            appLanguageTag = "es",
            customUserPresets = listOf(customPreset)
        )
        launcherRepo.savePreferences(savedPrefs)
        val loadedPrefs = launcherRepo.loadPreferences()
        assertEquals(3, loadedPrefs.builtInWidgets.size)
        assertEquals("Call dentist at 3pm", loadedPrefs.quickNoteText)
        assertEquals(com.example.model.FocusProfileMode.WORK, loadedPrefs.focusProfileMode)
        assertTrue(loadedPrefs.autoScheduleFocusMode)
        assertTrue(loadedPrefs.mindfulPausePackages.contains("com.social.app"))
        assertTrue(loadedPrefs.lockedPackages.contains("com.bank.app"))
        assertEquals(com.example.model.HomePageTransitionEffect.DEPTH, loadedPrefs.homePageTransition)
        assertTrue(loadedPrefs.timeOfDayWallpaperTint)
        assertTrue(loadedPrefs.wallpaperParallaxEnabled)
        assertTrue(loadedPrefs.highContrastMode)
        assertEquals("es", loadedPrefs.appLanguageTag)
        assertEquals(1, loadedPrefs.customUserPresets.size)
        assertEquals("Morning Linen", loadedPrefs.customUserPresets.first().name)
        assertEquals(com.example.model.IconPackStyle.FROSTED_GLASS, loadedPrefs.customUserPresets.first().iconPackStyle)

        // Communication suite new fields persistence
        val commRepo = com.example.data.CommunicationRepository(context)
        val scheduled = com.example.model.ScheduledSmsMessage(
            id = "sched_1",
            address = "+15550101",
            displayName = "Mom",
            body = "Happy Birthday!",
            scheduledAtMillis = 1_900_000_000_000L,
            simSlot = 1
        )
        val commState = com.example.model.CommunicationSuiteState(
            blockedNumbers = setOf("15559999"),
            silenceUnknownCallers = true,
            speedDialMap = mapOf(2 to "+15550101", 3 to "+15550202"),
            selectedSimSlot = 1,
            pinnedThreadAddresses = setOf("15550101"),
            scheduledMessages = listOf(scheduled)
        )
        commRepo.saveSuiteState(commState)
        val restoredComm = commRepo.loadSuiteState()
        assertTrue(restoredComm.blockedNumbers.contains("15559999"))
        assertTrue(restoredComm.silenceUnknownCallers)
        assertEquals("+15550101", restoredComm.speedDialMap[2])
        assertEquals(1, restoredComm.selectedSimSlot)
        assertTrue(restoredComm.pinnedThreadAddresses.contains("15550101"))
        assertEquals(1, restoredComm.scheduledMessages.size)
        assertEquals("Happy Birthday!", restoredComm.scheduledMessages.first().body)
    }

    @Test
    fun `device performance profiler lite mode persistence and expanded OEM helper work accurately`() = runBlocking {
        // 1. Auto Lite activates on <= 4.2 GB RAM budget phone (Tecno/Infinix/itel/A0x)
        val budgetAuto = com.example.system.DevicePerformanceHelper.resolveProfileForSpecs(
            mode = com.example.model.PerformanceMode.AUTO,
            totalRamGb = 3.0f,
            isLowRamDevice = false,
            sdkInt = 34
        )
        assertTrue(budgetAuto.isLiteActive)
        assertFalse(budgetAuto.allowRealTimeBlur)
        assertFalse(budgetAuto.allowWallpaperParallax)
        assertFalse(budgetAuto.allowPageTransitions)
        assertFalse(budgetAuto.allowFrostedGlassEffects)
        assertTrue(budgetAuto.useRgb565Wallpapers)
        assertEquals(8 * 1024 * 1024, budgetAuto.recommendedIconCacheBytes)

        // 2. Auto Lite activates on Android 10 (API 29) even with 8 GB RAM
        val oldAndroidAuto = com.example.system.DevicePerformanceHelper.resolveProfileForSpecs(
            mode = com.example.model.PerformanceMode.AUTO,
            totalRamGb = 8.0f,
            isLowRamDevice = false,
            sdkInt = 29
        )
        assertTrue(oldAndroidAuto.isLiteActive)
        assertFalse(oldAndroidAuto.allowRealTimeBlur)

        // 3. Auto Full Speed on 8 GB RAM / Android 14 flagship
        val flagshipAuto = com.example.system.DevicePerformanceHelper.resolveProfileForSpecs(
            mode = com.example.model.PerformanceMode.AUTO,
            totalRamGb = 8.0f,
            isLowRamDevice = false,
            sdkInt = 34
        )
        assertFalse(flagshipAuto.isLiteActive)
        assertTrue(flagshipAuto.allowRealTimeBlur)
        assertTrue(flagshipAuto.allowWallpaperParallax)
        assertTrue(flagshipAuto.allowPageTransitions)
        assertTrue(flagshipAuto.allowFrostedGlassEffects)

        // 4. Forced ULTRA_LITE on flagship & forced BALANCED on budget device
        val forcedLite = com.example.system.DevicePerformanceHelper.resolveProfileForSpecs(
            mode = com.example.model.PerformanceMode.ULTRA_LITE,
            totalRamGb = 12.0f,
            isLowRamDevice = false,
            sdkInt = 35
        )
        assertTrue(forcedLite.isLiteActive)
        assertFalse(forcedLite.allowPageTransitions)

        val forcedBalanced = com.example.system.DevicePerformanceHelper.resolveProfileForSpecs(
            mode = com.example.model.PerformanceMode.BALANCED,
            totalRamGb = 3.0f,
            isLowRamDevice = true,
            sdkInt = 34
        )
        assertFalse(forcedBalanced.isLiteActive)

        // 5. PerformanceMode persistence & ViewModel update
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherRepository(context)
        repo.clearAll()
        repo.savePreferences(LauncherPreferences(performanceMode = com.example.model.PerformanceMode.ULTRA_LITE))
        assertEquals(com.example.model.PerformanceMode.ULTRA_LITE, repo.loadPreferences().performanceMode)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        vm.setPerformanceMode(com.example.model.PerformanceMode.BALANCED)
        assertEquals(com.example.model.PerformanceMode.BALANCED, vm.preferences.value.performanceMode)

        // 6. Expanded OEM Survival detection (Huawei/Honor, Tecno, Infinix, itel, Xiaomi)
        assertEquals(com.example.system.OemBrand.HUAWEI_HONOR, com.example.system.OemSurvivalHelper.detectBrand("HUAWEI", "HUAWEI"))
        assertEquals(com.example.system.OemBrand.HUAWEI_HONOR, com.example.system.OemSurvivalHelper.detectBrand("HONOR", "HONOR"))
        assertEquals(com.example.system.OemBrand.TECNO, com.example.system.OemSurvivalHelper.detectBrand("TECNO", "TECNO"))
        assertEquals(com.example.system.OemBrand.INFINIX, com.example.system.OemSurvivalHelper.detectBrand("INFINIX", "Infinix"))
        assertEquals(com.example.system.OemBrand.ITEL, com.example.system.OemSurvivalHelper.detectBrand("itel", "itel"))
        assertEquals(com.example.system.OemBrand.XIAOMI, com.example.system.OemSurvivalHelper.detectBrand("Xiaomi", "Redmi"))
        val huaweiProfile = com.example.system.OemSurvivalHelper.profileFor(com.example.system.OemBrand.HUAWEI_HONOR)
        assertTrue(huaweiProfile.steps.size >= 4)
        assertTrue(com.example.system.OemSurvivalHelper.profileFor(com.example.system.OemBrand.TECNO).steps.any { it.id == "tecno_lock_recents" })
    }

    @Test
    fun `polish pack covers preset share codec undo snapshots quick replies shortcuts and crash recovery`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = ApplicationProvider.getApplicationContext<Application>()

        // 1. PresetShareCodec encode/decode round-trip + wrapped text extraction + malformed safety
        val featured = com.example.model.InspirationPresets.all.first()
        val code = com.example.model.PresetShareCodec.encodeFullSuitePreset(featured)
        assertTrue(code.startsWith(com.example.model.PresetShareCodec.PREFIX))
        val decoded = com.example.model.PresetShareCodec.decodePresetCode("Check out my theme:\n$code\nEnjoy!")
        assertNotNull(decoded)
        assertEquals(featured.title, decoded!!.name)
        assertEquals(featured.homeDesignTheme, decoded.homeDesignTheme)
        assertEquals(featured.accentPalette, decoded.accentPalette)
        assertEquals(featured.curatedWallpaperId, decoded.curatedWallpaperId)
        assertEquals(featured.phoneDesignId, decoded.phoneDesignId)
        assertNull(com.example.model.PresetShareCodec.decodePresetCode("not-a-valid-code"))
        assertNotNull(com.example.model.QrCodeGenerator.encode(code))

        // 2. Undo bar + Rolling Layout Snapshots (max 3)
        val repo = LauncherRepository(context)
        repo.clearAll()
        val vm = LauncherViewModel(app)
        vm.setLockHomeLayout(false)
        vm.addAppToHome("com.undo.app", page = 0, col = 2, row = 4)
        assertTrue(vm.preferences.value.homeAppPlacements.any { it.packageName == "com.undo.app" })
        vm.removeAppFromHome("com.undo.app")
        assertFalse(vm.preferences.value.homeAppPlacements.any { it.packageName == "com.undo.app" })
        assertNotNull(vm.undoBanner.value)
        vm.performUndo()
        assertNull(vm.undoBanner.value)
        assertTrue(vm.preferences.value.homeAppPlacements.any { it.packageName == "com.undo.app" })

        // Rolling 3-snapshot limit & restore
        val basePrefs = LauncherPreferences(homeGridColumns = 4, homeGridRows = 5)
        repo.saveLayoutSnapshot("Snap 1", basePrefs)
        repo.saveLayoutSnapshot("Snap 2", basePrefs.copy(homeGridColumns = 5))
        repo.saveLayoutSnapshot("Snap 3", basePrefs.copy(homeGridRows = 6))
        val afterFourth = repo.saveLayoutSnapshot("Snap 4", basePrefs.copy(homeGridColumns = 5, homeGridRows = 6))
        assertEquals(3, afterFourth.size)
        assertEquals("Snap 4", afterFourth.first().label)
        val restoredSnap = repo.restoreSnapshotPreferences(afterFourth.first())
        assertEquals(5, restoredSnap?.homeGridColumns)
        assertEquals(6, restoredSnap?.homeGridRows)

        // 3. Built-in QuHome suite app shortcuts & cache stats/clear
        val appRepo = AppRepository(context)
        val phoneApp = sampleApp(com.example.model.BuiltInSuiteApps.PHONE_PACKAGE, "Phone")
        val phoneShortcuts = appRepo.getAppShortcuts(phoneApp)
        assertTrue(phoneShortcuts.size >= 3)
        assertTrue(phoneShortcuts.any { it.id == "quhome_sc_recents" })
        val cacheStats = appRepo.computeCacheStats()
        assertTrue(cacheStats.totalCacheBytes >= 0L)
        appRepo.clearAllCaches()

        // 4. Reject-Call Quick SMS Replies management
        val commVm = com.example.viewmodel.CommunicationViewModel(app)
        val initialCount = commVm.suiteState.value.quickDeclineMessages.size
        commVm.addQuickDeclineMessage("Driving right now, call you shortly!")
        assertEquals(initialCount + 1, commVm.suiteState.value.quickDeclineMessages.size)
        commVm.removeQuickDeclineMessage(commVm.suiteState.value.quickDeclineMessages.lastIndex)
        assertEquals(initialCount, commVm.suiteState.value.quickDeclineMessages.size)
        commVm.resetQuickDeclineMessages()
        assertTrue(commVm.suiteState.value.quickDeclineMessages.isNotEmpty())

        // 5. CrashRecoveryGuard safe-mode escalation after 2 rapid crashes & healthy reset
        com.example.system.CrashRecoveryGuard.clearSafeMode(context)
        val boot1 = com.example.system.CrashRecoveryGuard.onActivityStartBoot(context)
        assertFalse(boot1.isSafeModeActive)
        // Simulate two consecutive startup failures without reaching markLaunchHealthy
        val boot2 = com.example.system.CrashRecoveryGuard.onActivityStartBoot(context)
        assertFalse(boot2.isSafeModeActive)
        val boot3 = com.example.system.CrashRecoveryGuard.onActivityStartBoot(context)
        assertTrue(boot3.isSafeModeActive)
        com.example.system.CrashRecoveryGuard.clearSafeMode(context)
        assertFalse(com.example.system.CrashRecoveryGuard.readState(context).isSafeModeActive)
    }

    @Test
    fun `home screen renders One UI workspace cleanly`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_workspace_pager").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_page_dot_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_page_dot_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_bottom_dock").assertIsDisplayed()
    }
}
