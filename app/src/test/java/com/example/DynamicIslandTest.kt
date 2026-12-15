package com.example

import android.app.Notification
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.LauncherRepository
import com.example.model.ActiveCallPhase
import com.example.model.ChargingAlertKind
import com.example.model.DynamicIslandStyle
import com.example.model.DynamicIslandUiState
import com.example.model.FaceIdAuthState
import com.example.model.IslandActivity
import com.example.model.LauncherPreferences
import com.example.model.LiveActivityCategory
import com.example.model.NavigationTurnDirection
import com.example.system.DynamicIslandNotificationParser
import com.example.ui.components.DynamicIslandOverlay
import com.example.ui.components.formatIslandDuration
import com.example.ui.theme.QuietHomeTheme
import com.example.viewmodel.DynamicIslandViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DynamicIslandTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `notification parser classifies navigation turns distance and eta accurately`() {
        val nav = DynamicIslandNotificationParser.parseNavigation(
            packageName = "com.google.android.apps.maps",
            title = "Turn left in 250 m",
            text = "Broad Street",
            subText = "8 min",
            category = Notification.CATEGORY_NAVIGATION
        )
        assertNotNull(nav)
        assertEquals(NavigationTurnDirection.LEFT, nav!!.turnDirection)
        assertEquals("250 m", nav.distanceText)
        assertEquals("8 min", nav.etaText)
        assertEquals("Maps", nav.appName)

        val uTurn = DynamicIslandNotificationParser.parseNavigation(
            packageName = "com.waze",
            title = "Make a U-turn in 1.2 km",
            text = "Ring Road",
            subText = "14 min",
            category = Notification.CATEGORY_NAVIGATION
        )
        assertNotNull(uTurn)
        assertEquals(NavigationTurnDirection.UTURN, uTurn!!.turnDirection)
        assertEquals("Waze", uTurn.appName)
    }

    @Test
    fun `notification parser classifies food delivery ride hailing flight and sports live activities`() {
        val food = DynamicIslandNotificationParser.parseLiveActivity(
            packageName = "com.ubercab.eats",
            title = "Order arriving",
            text = "Courier 5 min away",
            subText = "Delivery",
            progress = 75,
            progressMax = 100
        )
        assertNotNull(food)
        assertEquals(LiveActivityCategory.FOOD_DELIVERY, food!!.category)
        assertEquals(0.75f, food.progress!!, 0.01f)

        val ride = DynamicIslandNotificationParser.parseLiveActivity(
            packageName = "ee.mtakso.client.bolt",
            title = "Driver arriving",
            text = "3 min away · Toyota Corolla",
            subText = "Ride",
            progress = 60,
            progressMax = 100
        )
        assertNotNull(ride)
        assertEquals(LiveActivityCategory.RIDE_HAILING, ride!!.category)

        val flight = DynamicIslandNotificationParser.parseLiveActivity(
            packageName = "com.flightradar24free",
            title = "Flight BA74 Boarding",
            text = "Gate B12 · On time",
            subText = "Boarding",
            progress = 50,
            progressMax = 100
        )
        assertNotNull(flight)
        assertEquals(LiveActivityCategory.FLIGHT, flight!!.category)

        val sports = DynamicIslandNotificationParser.parseLiveActivity(
            packageName = "com.sofascore.results",
            title = "ARS 2 - 1 MCI",
            text = "Live · 2nd Half 78'",
            subText = "Premier League",
            progress = -1,
            progressMax = 0
        )
        assertNotNull(sports)
        assertEquals(LiveActivityCategory.SPORTS, sports!!.category)
    }

    @Test
    fun `dynamic island prioritizes face id and supports dual simultaneous activities`() {
        val music = IslandActivity.Music(id = "m1", title = "Midnight Horizon", artist = "Luma", isPlaying = true)
        val timer = IslandActivity.TimerStopwatch(id = "t1", label = "Tea", totalDurationMs = 300_000L, remainingOrElapsedMs = 180_000L)
        val charging = IslandActivity.Charging(id = "c1", batteryPercent = 82, alertKind = ChargingAlertKind.FAST_CHARGING, detailText = "Fast Charging")

        val ordered = DynamicIslandViewModel.orderActivities(listOf(charging, music, timer), pinnedPrimaryId = null)
        assertEquals("t1", ordered[0].id)
        assertEquals("m1", ordered[1].id)
        assertEquals("c1", ordered[2].id)

        // Pinning music puts music primary while keeping timer as secondary
        val pinned = DynamicIslandViewModel.orderActivities(listOf(charging, music, timer), pinnedPrimaryId = "m1")
        assertEquals("m1", pinned[0].id)
        assertEquals("t1", pinned[1].id)

        // Face ID always rises to top even if another activity is pinned
        val faceId = IslandActivity.FaceId(id = "f1", state = FaceIdAuthState.SCANNING)
        val withFace = DynamicIslandViewModel.orderActivities(listOf(music, timer, faceId), pinnedPrimaryId = "m1")
        assertEquals("f1", withFace[0].id)

        assertEquals("03:00", formatIslandDuration(180_000L))
        assertEquals("1:01:05", formatIslandDuration(3_665_000L))
    }

    @Test
    fun `launcher repository persists dynamic island preferences cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherRepository(context)
        repo.clearAll()

        val saved = LauncherPreferences(
            dynamicIslandEnabled = true,
            dynamicIslandShowWhenIdle = false,
            dynamicIslandStyle = DynamicIslandStyle.ADAPTIVE_GLOW,
            dynamicIslandTopOffsetDp = 14
        )
        repo.savePreferences(saved)
        val loaded = repo.loadPreferences()

        assertTrue(loaded.dynamicIslandEnabled)
        assertEquals(false, loaded.dynamicIslandShowWhenIdle)
        assertEquals(DynamicIslandStyle.ADAPTIVE_GLOW, loaded.dynamicIslandStyle)
        assertEquals(14, loaded.dynamicIslandTopOffsetDp)
    }

    @Test
    fun `dynamic island overlay renders dual split pills and expanded interactive controls`() {
        val music = IslandActivity.Music(id = "m1", title = "Quiet Pulse", artist = "Kairo", isPlaying = true, positionMs = 30_000L, durationMs = 180_000L)
        val timer = IslandActivity.TimerStopwatch(id = "quhome_timer", label = "Focus", totalDurationMs = 300_000L, remainingOrElapsedMs = 120_000L)
        var tappedPrimary = false
        var tappedSecondary = false

        val dualState = DynamicIslandUiState(
            isEnabled = true,
            activities = listOf(timer, music),
            primaryActivity = timer,
            secondaryActivity = music,
            isExpanded = false
        )

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                DynamicIslandOverlay(
                    state = dualState,
                    onTapIdle = {},
                    onTapPrimary = { tappedPrimary = true },
                    onLongPressPrimary = {},
                    onTapSecondary = { tappedSecondary = true },
                    onLongPressSecondary = {},
                    onCollapse = {},
                    onSelectActivity = {},
                    onDismissActivity = {},
                    onOpenSourceApp = {},
                    onMusicTogglePlayPause = {},
                    onMusicNext = {},
                    onMusicPrevious = {},
                    onReturnToCall = {},
                    onToggleCallMute = {},
                    onToggleCallSpeaker = {},
                    onEndCall = {},
                    onStartTimerMinutes = {},
                    onStartStopwatch = {},
                    onToggleTimerRunning = {},
                    onAddOneMinuteTimer = {},
                    onRecordStopwatchLap = {},
                    onStopTimer = {},
                    onOpenIslandStudio = {}
                )
            }
        }

        composeRule.onNodeWithTag("dynamic_island_primary_pill").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("dynamic_island_secondary_bubble").assertIsDisplayed().performClick()
        assertTrue(tappedPrimary)
        assertTrue(tappedSecondary)
    }

    @Test
    fun `expanded call card exposes return to call controls`() {
        val call = IslandActivity.PhoneCall(
            id = "call_1",
            callerName = "Adaeze",
            phoneNumber = "+2348012345678",
            phase = ActiveCallPhase.ACTIVE,
            connectedAtMillis = System.currentTimeMillis() - 45_000L
        )
        var returnedToCall = false

        composeRule.setContent {
            QuietHomeTheme(preferences = LauncherPreferences()) {
                DynamicIslandOverlay(
                    state = DynamicIslandUiState(
                        isEnabled = true,
                        activities = listOf(call),
                        primaryActivity = call,
                        isExpanded = true,
                        expandedActivityId = call.id,
                        isCallMinimizedToIsland = true
                    ),
                    onTapIdle = {},
                    onTapPrimary = {},
                    onLongPressPrimary = {},
                    onTapSecondary = {},
                    onLongPressSecondary = {},
                    onCollapse = {},
                    onSelectActivity = {},
                    onDismissActivity = {},
                    onOpenSourceApp = {},
                    onMusicTogglePlayPause = {},
                    onMusicNext = {},
                    onMusicPrevious = {},
                    onReturnToCall = { returnedToCall = true },
                    onToggleCallMute = {},
                    onToggleCallSpeaker = {},
                    onEndCall = {},
                    onStartTimerMinutes = {},
                    onStartStopwatch = {},
                    onToggleTimerRunning = {},
                    onAddOneMinuteTimer = {},
                    onRecordStopwatchLap = {},
                    onStopTimer = {},
                    onOpenIslandStudio = {}
                )
            }
        }

        composeRule.onNodeWithTag("dynamic_island_expanded_card").assertIsDisplayed()
        composeRule.onNodeWithTag("dynamic_island_call_return").assertIsDisplayed().performClick()
        assertTrue(returnedToCall)
    }
}
