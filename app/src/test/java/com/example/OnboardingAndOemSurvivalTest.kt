package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.LauncherRepository
import com.example.model.DefaultPhoneDesigns
import com.example.model.HomeDesignTheme
import com.example.model.LauncherPreferences
import com.example.system.OemBrand
import com.example.system.OemSurvivalHelper
import com.example.ui.screens.OemSurvivalScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.QuietHomeTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnboardingAndOemSurvivalTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `oem survival helper detects Infinix Tecno itel Xiaomi and provides tailored guides`() {
        assertEquals(OemBrand.INFINIX, OemSurvivalHelper.detectBrand("INFINIX", "Infinix"))
        assertEquals(OemBrand.TECNO, OemSurvivalHelper.detectBrand("TECNO MOBILE LIMITED", "TECNO"))
        assertEquals(OemBrand.ITEL, OemSurvivalHelper.detectBrand("itel", "itel"))
        assertEquals(OemBrand.XIAOMI, OemSurvivalHelper.detectBrand("Xiaomi", "Redmi"))
        assertEquals(OemBrand.XIAOMI, OemSurvivalHelper.detectBrand("Xiaomi", "POCO"))
        assertEquals(OemBrand.OPPO_REALME, OemSurvivalHelper.detectBrand("realme", "realme"))
        assertEquals(OemBrand.VIVO, OemSurvivalHelper.detectBrand("vivo", "iQOO"))
        assertEquals(OemBrand.SAMSUNG, OemSurvivalHelper.detectBrand("samsung", "samsung"))
        assertEquals(OemBrand.GENERIC, OemSurvivalHelper.detectBrand("Google", "Pixel"))

        OemBrand.entries.forEach { brand ->
            val profile = OemSurvivalHelper.profileFor(brand)
            assertTrue("Expected steps for ${brand.name}", profile.steps.isNotEmpty())
            assertTrue("Expected explanation for ${brand.name}", profile.whyItMatters.isNotBlank())
        }
    }

    @Test
    fun `launcher repository persists onboarding completion and oem survival checklist`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherRepository(context)
        repo.clearAll()

        val saved = LauncherPreferences(
            hasCompletedOnboarding = true,
            dismissedHomeSetupCard = true,
            completedOemSteps = setOf("infinix_autostart", "infinix_battery")
        )
        repo.savePreferences(saved)
        val loaded = repo.loadPreferences()

        assertTrue(loaded.hasCompletedOnboarding)
        assertTrue(loaded.dismissedHomeSetupCard)
        assertEquals(setOf("infinix_autostart", "infinix_battery"), loaded.completedOemSteps)
    }

    @Test
    fun `onboarding screen walks through all three guided steps cleanly`() {
        val phoneDesigns = DefaultPhoneDesigns.presets()
        var chosenHomeTheme = HomeDesignTheme.ONE_UI_CLEAN
        var requestedHome = false
        var openedOemHelper = false
        var completed = false

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                OnboardingScreen(
                    selectedHomeTheme = chosenHomeTheme,
                    phoneDesigns = phoneDesigns,
                    activePhoneDesignId = phoneDesigns.first().id,
                    detectedBrand = OemBrand.INFINIX,
                    deviceDisplayLabel = "Infinix Note 40",
                    isDefaultHome = false,
                    isDefaultDialer = false,
                    isBatteryUnrestricted = false,
                    hasContactsPermission = false,
                    hasCallLogPermission = false,
                    hasSmsPermission = false,
                    isNotificationListenerEnabled = false,
                    onSelectHomeTheme = { chosenHomeTheme = it },
                    onSelectPhoneDesign = {},
                    onRequestDefaultHome = { requestedHome = true },
                    onRequestDefaultDialer = {},
                    onOpenOemSurvivalHelper = { openedOemHelper = true },
                    onOpenBatterySettings = {},
                    onOpenOemAutostart = {},
                    onRequestPhonePermissions = {},
                    onRequestContactsPermissions = {},
                    onRequestSmsPermissions = {},
                    onOpenNotificationAccessSettings = {},
                    onComplete = { completed = true },
                    onSkip = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Step 1: Visual preset selection
        composeRule.onNodeWithTag("onboarding_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_live_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_home_preset_OLED_MINIMAL").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(HomeDesignTheme.OLED_MINIMAL, chosenHomeTheme)

        // Advance to Step 2: Defaults & OEM Keep-Alive
        composeRule.onNodeWithTag("onboarding_next_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_default_home_btn").performClick()
        assertTrue(requestedHome)
        composeRule.onNodeWithTag("onboarding_open_oem_guide_btn").performScrollTo().performClick()
        assertTrue(openedOemHelper)

        // Advance to Step 3: Privacy & Permissions
        composeRule.onNodeWithTag("onboarding_next_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_privacy_promise_card").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_finish_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(completed)
    }

    @Test
    fun `oem survival screen switches brand guides toggles checklist and triggers actions`() {
        var toggledStep: String? = null
        var autostartBrand: OemBrand? = null

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                OemSurvivalScreen(
                    detectedBrand = OemBrand.TECNO,
                    deviceDisplayLabel = "TECNO Camon 30",
                    isDefaultHome = true,
                    isDefaultDialer = false,
                    isBatteryUnrestricted = false,
                    completedSteps = emptySet(),
                    onToggleStepCompleted = { toggledStep = it },
                    onRequestDefaultHome = {},
                    onRequestDefaultDialer = {},
                    onOpenOemAutostart = { autostartBrand = it },
                    onOpenBatterySettings = {},
                    onOpenAppInfo = {},
                    onPreviewIncomingCall = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("oem_survival_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("oem_readiness_card").assertIsDisplayed()

        // Switch guide to Xiaomi
        composeRule.onNodeWithTag("oem_brand_chip_XIAOMI").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Scroll to Xiaomi Autostart card inside LazyColumn, trigger action & toggle completion
        composeRule.onNodeWithTag("oem_survival_list")
            .performScrollToNode(hasTestTag("oem_step_card_xiaomi_autostart"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("oem_step_action_xiaomi_autostart").performClick()
        composeRule.onNodeWithTag("oem_step_toggle_xiaomi_autostart").performClick()
        composeRule.waitForIdle()

        assertEquals(OemBrand.XIAOMI, autostartBrand)
        assertEquals("xiaomi_autostart", toggledStep)
    }
}
