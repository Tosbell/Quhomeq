package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppRepository
import com.example.model.AppCategory
import com.example.model.DrawerViewMode
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences
import com.example.model.computeDuplicateAppTags
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.QuietHomeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LauncherRegressionFixesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `duplicate work profile apps receive clear profile badges`() {
        val personal = InstalledApp(
            packageName = "com.example.mail",
            activityName = "com.example.mail.Main",
            label = "Mail",
            category = AppCategory.SOCIAL,
            userSerial = 0L,
            isWorkProfile = false
        )
        val work = InstalledApp(
            packageName = "com.example.mail",
            activityName = "com.example.mail.Main",
            label = "Mail",
            category = AppCategory.SOCIAL,
            userSerial = 10L,
            isWorkProfile = true
        )

        val tags = computeDuplicateAppTags(listOf(personal, work))
        assertEquals("Personal", tags[personal.componentKey])
        assertEquals("Work", tags[work.componentKey])
    }

    @Test
    fun `app drawer renders cleanly and switches view modes`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = AppRepository(context)
        val apps = listOf(
            InstalledApp("com.alpha", "com.alpha.Main", "Alpha", category = AppCategory.UTILITIES),
            InstalledApp("com.beta", "com.beta.Main", "Beta", category = AppCategory.MEDIA)
        )
        var selectedMode = DrawerViewMode.GRID

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences(drawerViewMode = selectedMode)) {
                AppDrawerScreen(
                    allApps = apps,
                    preferences = LauncherPreferences(drawerViewMode = selectedMode),
                    notificationCounts = mapOf("com.alpha" to 3),
                    appRepository = repo,
                    onBack = {},
                    onOpenSettings = {},
                    onLaunchApp = {},
                    onLaunchAppShortcut = {},
                    onAddAppToHome = {},
                    onRemoveAppFromHome = {},
                    onToggleHideApp = {},
                    onSetDrawerViewMode = { selectedMode = it },
                    onOpenAppInfo = {},
                    onUninstallApp = {},
                    onPickCustomAppIconPhoto = {},
                    onSaveCustomAppIcon = { _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("app_drawer_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_mode_GRID").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_mode_FOLDERS").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_mode_ALPHABETICAL").assertIsDisplayed()

        composeRule.onAllNodesWithTag("widgets_hub_screen").assertCountEquals(0)

        composeRule.onNodeWithTag("drawer_mode_FOLDERS").performClick()
        composeRule.waitForIdle()
        assertEquals(DrawerViewMode.FOLDERS, selectedMode)
    }

    @Test
    fun `app drawer hides layout tabs and main grid while rendering custom recent and frequent grids`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = AppRepository(context)
        val apps = (1..8).map { i ->
            InstalledApp("com.app$i", "com.app$i.Main", "App $i", category = AppCategory.UTILITIES)
        }
        val prefs = LauncherPreferences(
            drawerShowLayoutSwitcher = false,
            drawerShowMainApps = false,
            drawerShowRecentApps = true,
            drawerRecentCount = 8,
            drawerRecentColumns = 4,
            drawerShowFrequentApps = true,
            drawerFrequentCount = 6,
            drawerFrequentColumns = 3,
            recentPackages = apps.map { it.packageName },
            appLaunchCounts = mapOf("com.app1" to 12, "com.app2" to 9, "com.app3" to 4)
        )

        composeRule.setContent {
            QuietHomeTheme(preferences = prefs) {
                AppDrawerScreen(
                    allApps = apps,
                    preferences = prefs,
                    notificationCounts = emptyMap(),
                    appRepository = repo,
                    onBack = {},
                    onOpenSettings = {},
                    onLaunchApp = {},
                    onLaunchAppShortcut = {},
                    onAddAppToHome = {},
                    onRemoveAppFromHome = {},
                    onToggleHideApp = {},
                    onSetDrawerViewMode = {},
                    onOpenAppInfo = {},
                    onUninstallApp = {},
                    onPickCustomAppIconPhoto = {},
                    onSaveCustomAppIcon = { _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("drawer_layout_switcher").assertCountEquals(0)
        composeRule.onAllNodesWithTag("app_drawer_grid").assertCountEquals(0)
        composeRule.onNodeWithTag("drawer_recent_row").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_frequent_section").assertIsDisplayed()
    }

    @Test
    fun `one ui settings screen contains clean launcher controls and clock customizer`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = AppRepository(context)
        var requestedDefaultHome = false

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                SettingsScreen(
                    preferences = LauncherPreferences(),
                    allApps = emptyList(),
                    externalIconPacks = emptyList(),
                    appRepository = repo,
                    isDefaultHome = false,
                    isAccessibilityLockEnabled = false,
                    isNotificationListenerEnabled = false,
                    onBack = {},
                    onRequestDefaultHome = { requestedDefaultHome = true },
                    onOpenThemeGallery = {},
                    onSetHomeGrid = { _, _ -> },
                    onSetLockHomeLayout = {},
                    onSetIconPackStyle = {},
                    onSetIconShape = {},
                    onSetIconSizeDp = {},
                    onSetShowHomeIconLabels = {},
                    onSetShowClockHeader = {},
                    onSetClock24Hour = {},
                    onSetShowDateOnHome = {},
                    onUpdateClockDateStyle = {},
                    onSetClockDatePosition = { _, _ -> },
                    onSetShowHomeBottomDock = {},
                    onSetSearchBarPosition = {},
                    onSelectExternalIconPack = {},
                    onSelectImportedIconPack = {},
                    onImportIconPack = {},
                    onDeleteImportedIconPack = {},
                    onSetDrawerViewMode = {},
                    onSetDrawerGridScrollDirection = {},
                    onSetDrawerListScrollDirection = {},
                    onSetDrawerFoldersScrollDirection = {},
                    onSetDrawerShowLayoutSwitcher = {},
                    onSetDrawerShowMainApps = {},
                    onSetDrawerGrid = { _, _ -> },
                    onSetDrawerSearchBarPosition = {},
                    onSetDrawerShowRecentApps = {},
                    onSetDrawerRecentCount = {},
                    onSetDrawerRecentColumns = {},
                    onSetDrawerShowFrequentApps = {},
                    onSetDrawerFrequentCount = {},
                    onSetDrawerFrequentColumns = {},
                    onSetDrawerAutoOpenKeyboard = {},
                    onToggleAppHidden = {},
                    onSetThemeMode = {},
                    onSetUsePureOledBlack = {},
                    onSetUseDynamicColor = {},
                    onSetAccentPalette = {},
                    onSetDisplayFont = {},
                    onSetWallpaperDimAlpha = {},
                    onSetWallpaperBlurDp = {},
                    onSetGestureBinding = { _, _ -> },
                    onSetGestureAppPackage = { _, _ -> },
                    onSetSwipeSensitivity = {},
                    onSetHapticsEnabled = {},
                    onSetNotificationBadgeStyle = {},
                    onOpenNotificationAccessSettings = {},
                    onOpenAccessibilitySettings = {},
                    onAlignHomeGrid = {},
                    onResetAllSettings = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Home screen settings").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_default_home_row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_default_home_row").performClick()
        composeRule.waitForIdle()
        assertTrue(requestedDefaultHome)

        composeRule.onNodeWithTag("settings_open_icons_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_icons_subscreen").assertIsDisplayed()

        composeRule.onAllNodesWithTag("settings_vault_card").assertCountEquals(0)
        composeRule.onAllNodesWithTag("settings_mindful_pause_card").assertCountEquals(0)
    }
}
