package com.example.model

import android.app.PendingIntent
import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

enum class DynamicIslandStyle(val label: String) {
    CLASSIC_OBSIDIAN("Obsidian"),
    FROST_CARBON("Carbon"),
    ADAPTIVE_GLOW("Adaptive Glow"),
    LIGHT_FROST("Light Frost")
}

enum class IslandActivityType(val label: String, val defaultPriority: Int) {
    FACE_ID("Face ID", 100),
    PHONE_CALL("Phone Call", 90),
    NAVIGATION("Navigation", 80),
    TIMER_STOPWATCH("Timer", 70),
    MUSIC("Music", 60),
    LIVE_ACTIVITY("Live Activity", 50),
    CHARGING("Charging", 40)
}

enum class NavigationTurnDirection(val label: String) {
    STRAIGHT("Continue"),
    LEFT("Turn Left"),
    RIGHT("Turn Right"),
    SLIGHT_LEFT("Keep Left"),
    SLIGHT_RIGHT("Keep Right"),
    UTURN("U-Turn"),
    ROUNDABOUT("Roundabout"),
    ARRIVE("Destination")
}

enum class LiveActivityCategory(val label: String) {
    FOOD_DELIVERY("Food Delivery"),
    RIDE_HAILING("Ride-Hailing"),
    FLIGHT("Flight"),
    SPORTS("Sports"),
    GENERAL("Live Update")
}

enum class FaceIdAuthState(val label: String) {
    SCANNING("Scanning Face ID…"),
    VERIFIED("Face ID Verified"),
    FAILED("Try Again")
}

enum class ChargingAlertKind(val label: String) {
    CHARGING("Charging"),
    FAST_CHARGING("Fast Charging"),
    WIRELESS_CHARGING("Wireless Charging"),
    FULL_BATTERY("Battery Full"),
    LOW_BATTERY("Low Battery")
}

@Immutable
sealed interface IslandActivity {
    val id: String
    val type: IslandActivityType
    val priority: Int
    val updatedAtMillis: Long
    val sourcePackage: String?
    val contentIntent: PendingIntent?
    val isLiveSystem: Boolean

    @Immutable
    data class Music(
        override val id: String = "island_music",
        val title: String,
        val artist: String,
        val albumArt: Bitmap? = null,
        val isPlaying: Boolean = true,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val accentColorHex: Long = 0xFF8B5CF6,
        override val sourcePackage: String? = null,
        override val contentIntent: PendingIntent? = null,
        override val isLiveSystem: Boolean = true,
        override val updatedAtMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val type: IslandActivityType = IslandActivityType.MUSIC
        override val priority: Int = if (isPlaying) IslandActivityType.MUSIC.defaultPriority + 5 else IslandActivityType.MUSIC.defaultPriority
    }

    @Immutable
    data class PhoneCall(
        override val id: String = "island_call",
        val callerName: String,
        val phoneNumber: String,
        val phase: ActiveCallPhase,
        val connectedAtMillis: Long? = null,
        val isMuted: Boolean = false,
        val isSpeakerOn: Boolean = false,
        val isOnHold: Boolean = false,
        val accentColorHex: Long = 0xFF22C55E,
        override val sourcePackage: String? = null,
        override val contentIntent: PendingIntent? = null,
        override val isLiveSystem: Boolean = true,
        override val updatedAtMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val type: IslandActivityType = IslandActivityType.PHONE_CALL
        override val priority: Int = IslandActivityType.PHONE_CALL.defaultPriority
    }

    @Immutable
    data class Navigation(
        override val id: String = "island_nav",
        val appName: String,
        val instruction: String,
        val streetName: String,
        val distanceText: String,
        val etaText: String,
        val turnDirection: NavigationTurnDirection = NavigationTurnDirection.STRAIGHT,
        val accentColorHex: Long = 0xFF38BDF8,
        override val sourcePackage: String? = null,
        override val contentIntent: PendingIntent? = null,
        override val isLiveSystem: Boolean = true,
        override val updatedAtMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val type: IslandActivityType = IslandActivityType.NAVIGATION
        override val priority: Int = IslandActivityType.NAVIGATION.defaultPriority
    }

    @Immutable
    data class TimerStopwatch(
        override val id: String = "island_timer",
        val label: String,
        val isStopwatch: Boolean = false,
        val totalDurationMs: Long = 0L,
        val remainingOrElapsedMs: Long = 0L,
        val isRunning: Boolean = true,
        val lapCount: Int = 0,
        val accentColorHex: Long = 0xFFF59E0B,
        override val sourcePackage: String? = null,
        override val contentIntent: PendingIntent? = null,
        override val isLiveSystem: Boolean = true,
        override val updatedAtMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val type: IslandActivityType = IslandActivityType.TIMER_STOPWATCH
        override val priority: Int = IslandActivityType.TIMER_STOPWATCH.defaultPriority
        val progressFraction: Float
            get() = if (!isStopwatch && totalDurationMs > 0L) {
                (remainingOrElapsedMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                ((remainingOrElapsedMs % 60_000L) / 60_000f).coerceIn(0f, 1f)
            }
    }

    @Immutable
    data class Charging(
        override val id: String = "island_charging",
        val batteryPercent: Int,
        val alertKind: ChargingAlertKind,
        val detailText: String,
        val isUrgentBanner: Boolean = false,
        override val sourcePackage: String? = null,
        override val contentIntent: PendingIntent? = null,
        override val isLiveSystem: Boolean = true,
        override val updatedAtMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val type: IslandActivityType = IslandActivityType.CHARGING
        override val priority: Int = if (isUrgentBanner) 95 else IslandActivityType.CHARGING.defaultPriority
    }

    @Immutable
    data class FaceId(
        override val id: String = "island_face_id",
        val state: FaceIdAuthState,
        val title: String = "Face ID",
        val subtitle: String = state.label,
        override val sourcePackage: String? = null,
        override val contentIntent: PendingIntent? = null,
        override val isLiveSystem: Boolean = true,
        override val updatedAtMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val type: IslandActivityType = IslandActivityType.FACE_ID
        override val priority: Int = IslandActivityType.FACE_ID.defaultPriority
    }

    @Immutable
    data class LiveActivityItem(
        override val id: String,
        val category: LiveActivityCategory,
        val appLabel: String,
        val title: String,
        val subtitle: String,
        val statusBadge: String,
        val progress: Float? = null,
        val trailingMetric: String = "",
        val accentColorHex: Long = 0xFFFB7185,
        override val sourcePackage: String? = null,
        override val contentIntent: PendingIntent? = null,
        override val isLiveSystem: Boolean = true,
        override val updatedAtMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val type: IslandActivityType = IslandActivityType.LIVE_ACTIVITY
        override val priority: Int = IslandActivityType.LIVE_ACTIVITY.defaultPriority
    }
}

@Immutable
data class DynamicIslandUiState(
    val isEnabled: Boolean = true,
    val showWhenIdle: Boolean = true,
    val style: DynamicIslandStyle = DynamicIslandStyle.CLASSIC_OBSIDIAN,
    val topOffsetDp: Int = 6,
    val activities: List<IslandActivity> = emptyList(),
    val primaryActivity: IslandActivity? = null,
    val secondaryActivity: IslandActivity? = null,
    val isExpanded: Boolean = false,
    val expandedActivityId: String? = null,
    val isQuickHubOpen: Boolean = false,
    val isCallMinimizedToIsland: Boolean = false,
    val isNotificationAccessConnected: Boolean = false,
    val batteryLevel: Int = 100,
    val isCharging: Boolean = false,
    val chargingKind: ChargingAlertKind = ChargingAlertKind.CHARGING
) {
    val hasDualActivities: Boolean
        get() = primaryActivity != null && secondaryActivity != null

    val activeExpandedActivity: IslandActivity?
        get() = activities.firstOrNull { it.id == expandedActivityId } ?: primaryActivity
}
