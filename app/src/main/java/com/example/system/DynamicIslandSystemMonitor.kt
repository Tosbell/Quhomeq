package com.example.system

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.service.notification.StatusBarNotification
import com.example.model.ChargingAlertKind
import com.example.model.FaceIdAuthState
import com.example.model.IslandActivity
import com.example.model.LiveActivityCategory
import com.example.model.NavigationTurnDirection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class BatteryChargingSnapshot(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false,
    val isFull: Boolean = false,
    val isLow: Boolean = false,
    val alertKind: ChargingAlertKind = ChargingAlertKind.CHARGING,
    val detailText: String = "",
    val pluggedType: Int = 0,
    val eventTimestamp: Long = 0L
)

/**
 * Lightweight volatile bridge so BiometricAuthHelper / Face ID authentication
 * drives live Face ID scanning / verified / failed feedback in the Dynamic Island.
 */
object DynamicIslandBiometricBridge {
    private val _faceIdEvent = MutableStateFlow<IslandActivity.FaceId?>(null)
    val faceIdEvent: StateFlow<IslandActivity.FaceId?> = _faceIdEvent.asStateFlow()

    fun onScanning(title: String = "Face ID", subtitle: String = "Looking for your face…") {
        _faceIdEvent.value = IslandActivity.FaceId(
            state = FaceIdAuthState.SCANNING,
            title = title,
            subtitle = subtitle,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun onVerified(title: String = "Face ID", subtitle: String = "Unlocked") {
        _faceIdEvent.value = IslandActivity.FaceId(
            state = FaceIdAuthState.VERIFIED,
            title = title,
            subtitle = subtitle,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun onFailed(title: String = "Face ID", subtitle: String = "Not recognized · Try again") {
        _faceIdEvent.value = IslandActivity.FaceId(
            state = FaceIdAuthState.FAILED,
            title = title,
            subtitle = subtitle,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun clear() {
        _faceIdEvent.value = null
    }
}

/**
 * Real-time Android battery & charging monitor using standard system sticky broadcasts
 * (zero special permissions required).
 */
class BatteryChargingMonitor(private val context: Context) {
    private val _snapshot = MutableStateFlow(BatteryChargingSnapshot())
    val snapshot: StateFlow<BatteryChargingSnapshot> = _snapshot.asStateFlow()

    private val _recentAlert = MutableStateFlow<IslandActivity.Charging?>(null)
    val recentAlert: StateFlow<IslandActivity.Charging?> = _recentAlert.asStateFlow()

    private var receiver: BroadcastReceiver? = null
    private var lastPlugged: Int? = null
    private var lastLowAlerted: Boolean = false
    private var lastFullAlerted: Boolean = false

    fun start() {
        if (receiver != null) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        val r = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                when (intent.action) {
                    Intent.ACTION_BATTERY_CHANGED -> handleBatteryIntent(intent, fromPowerEdge = false)
                    Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED -> {
                        val sticky = ctx?.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                        if (sticky != null) handleBatteryIntent(sticky, fromPowerEdge = true)
                    }
                }
            }
        }
        receiver = r
        try {
            val sticky = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(r, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(r, filter)
            }
            if (sticky != null) handleBatteryIntent(sticky, fromPowerEdge = false)
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        val r = receiver ?: return
        try {
            context.unregisterReceiver(r)
        } catch (_: Throwable) {
        }
        receiver = null
    }

    fun clearRecentAlert() {
        _recentAlert.value = null
    }

    private fun handleBatteryIntent(intent: Intent, fromPowerEdge: Boolean) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else _snapshot.value.levelPercent
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL || (isCharging && pct >= 100)
        val isLow = !isCharging && pct <= 15

        val kind = when {
            isFull -> ChargingAlertKind.FULL_BATTERY
            isLow -> ChargingAlertKind.LOW_BATTERY
            plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS -> ChargingAlertKind.WIRELESS_CHARGING
            plugged == BatteryManager.BATTERY_PLUGGED_AC -> ChargingAlertKind.FAST_CHARGING
            else -> ChargingAlertKind.CHARGING
        }

        val detail = when (kind) {
            ChargingAlertKind.FULL_BATTERY -> "100% · Ready to unplug"
            ChargingAlertKind.LOW_BATTERY -> "$pct% remaining · Connect charger"
            ChargingAlertKind.WIRELESS_CHARGING -> "Wireless pad · $pct%"
            ChargingAlertKind.FAST_CHARGING -> "AC power · $pct%"
            ChargingAlertKind.CHARGING -> "USB charging · $pct%"
        }

        val prevPlugged = lastPlugged
        val justPluggedIn = (prevPlugged != null && prevPlugged == 0 && plugged != 0) || (fromPowerEdge && plugged != 0)
        val justUnplugged = (prevPlugged != null && prevPlugged != 0 && plugged == 0)
        lastPlugged = plugged

        val now = System.currentTimeMillis()
        _snapshot.value = BatteryChargingSnapshot(
            levelPercent = pct,
            isCharging = isCharging,
            isFull = isFull,
            isLow = isLow,
            alertKind = kind,
            detailText = detail,
            pluggedType = plugged,
            eventTimestamp = now
        )

        if (justPluggedIn) {
            lastLowAlerted = false
            _recentAlert.value = IslandActivity.Charging(
                batteryPercent = pct,
                alertKind = kind,
                detailText = detail,
                isUrgentBanner = true,
                updatedAtMillis = now
            )
        } else if (isFull && !lastFullAlerted) {
            lastFullAlerted = true
            _recentAlert.value = IslandActivity.Charging(
                batteryPercent = pct,
                alertKind = ChargingAlertKind.FULL_BATTERY,
                detailText = detail,
                isUrgentBanner = true,
                updatedAtMillis = now
            )
        } else if (isLow && !lastLowAlerted) {
            lastLowAlerted = true
            _recentAlert.value = IslandActivity.Charging(
                batteryPercent = pct,
                alertKind = ChargingAlertKind.LOW_BATTERY,
                detailText = detail,
                isUrgentBanner = true,
                updatedAtMillis = now
            )
        } else if (justUnplugged) {
            lastFullAlerted = false
            _recentAlert.value = null
        }
    }
}

/**
 * Pure, privacy-safe classifier for ongoing system notifications (Navigation, Clock Timers,
 * Food Delivery, Ride-Hailing, Flights, and Sports). Runs strictly in volatile RAM.
 */
object DynamicIslandNotificationParser {

    private val navigationPackages = setOf(
        "com.google.android.apps.maps",
        "com.waze",
        "com.here.app.maps",
        "net.osmand",
        "net.osmand.plus",
        "com.sygic.aura",
        "ru.yandex.yandexmaps",
        "com.mapquest.android.ace",
        "com.tomtom.gplay.navapp",
        "com.apple.android.maps"
    )

    private val clockPackages = setOf(
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.sec.android.app.clockpackage",
        "com.oneplus.deskclock",
        "com.miui.clock",
        "com.transsion.deskclock",
        "com.coloros.alarmclock"
    )

    private val foodDeliveryKeywords = listOf(
        "ubereats", "doordash", "grubhub", "deliveroo", "glovo", "chowdeck",
        "jumia", "grabfood", "swiggy", "zomato", "wolt", "instacart", "postmates", "justeat", "foodpanda"
    )

    private val rideHailingKeywords = listOf(
        "com.ubercab", "bolt", "lyft", "indrive", "grab", "olacabs", "didi", "careem", "taxify", "yango"
    )

    private val flightKeywords = listOf(
        "flighty", "flightradar", "flightaware", "skyscanner", "delta", "united", "americanairlines",
        "lufthansa", "emirates", "britishairways", "ryanair", "airpeace", "kayak", "tripit", "expedia"
    )

    private val sportsKeywords = listOf(
        "sofascore", "fotmob", "livescore", "flashscore", "espn", "nba", "nfl", "premierleague",
        "bleacherreport", "onefootball", "thescore", "cricbuzz", "googlequicksearchbox"
    )

    fun parseNavigation(
        packageName: String,
        title: String,
        text: String,
        subText: String,
        category: String?,
        contentIntent: android.app.PendingIntent? = null
    ): IslandActivity.Navigation? {
        val pkgLower = packageName.lowercase(Locale.US)
        val isNavCategory = category == Notification.CATEGORY_NAVIGATION
        val isKnownNavApp = navigationPackages.any { pkgLower == it || pkgLower.startsWith(it) }
        if (!isNavCategory && !isKnownNavApp) return null
        if (title.isBlank() && text.isBlank()) return null

        val combined = "$title $text $subText".lowercase(Locale.US)
        val turn = detectTurnDirection(combined)
        val distanceRegex = Regex("""(\d+(?:\.\d+)?\s?(?:m|km|ft|mi|yd))""", RegexOption.IGNORE_CASE)
        val etaRegex = Regex("""(\d+\s?(?:min|hr|h)\b(?:\s?\d+\s?min)?|\d{1,2}:\d{2}\s?(?:am|pm)?)""", RegexOption.IGNORE_CASE)
        val distance = distanceRegex.find(title)?.value ?: distanceRegex.find(text)?.value ?: ""
        val eta = etaRegex.find(subText)?.value ?: etaRegex.find(text)?.value ?: ""

        val appName = when {
            pkgLower.contains("waze") -> "Waze"
            pkgLower.contains("here") -> "HERE WeGo"
            pkgLower.contains("osmand") -> "OsmAnd"
            pkgLower.contains("apple") -> "Apple Maps"
            else -> "Maps"
        }

        val instruction = title.ifBlank { turn.label }
        val street = text.ifBlank { subText.ifBlank { turn.label } }

        return IslandActivity.Navigation(
            id = "nav_$packageName",
            appName = appName,
            instruction = instruction,
            streetName = street,
            distanceText = distance.ifBlank { "Ahead" },
            etaText = eta.ifBlank { "Live" },
            turnDirection = turn,
            sourcePackage = packageName,
            contentIntent = contentIntent,
            isLiveSystem = true,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun detectTurnDirection(textLower: String): NavigationTurnDirection {
        return when {
            textLower.contains("u-turn") || textLower.contains("u turn") || textLower.contains("make a u") -> NavigationTurnDirection.UTURN
            textLower.contains("roundabout") || textLower.contains("traffic circle") -> NavigationTurnDirection.ROUNDABOUT
            textLower.contains("arrived") || textLower.contains("destination") -> NavigationTurnDirection.ARRIVE
            textLower.contains("slight left") || textLower.contains("keep left") -> NavigationTurnDirection.SLIGHT_LEFT
            textLower.contains("slight right") || textLower.contains("keep right") -> NavigationTurnDirection.SLIGHT_RIGHT
            textLower.contains("left") -> NavigationTurnDirection.LEFT
            textLower.contains("right") -> NavigationTurnDirection.RIGHT
            else -> NavigationTurnDirection.STRAIGHT
        }
    }

    fun parseClockTimer(sbn: StatusBarNotification): IslandActivity.TimerStopwatch? {
        val pkgLower = sbn.packageName?.lowercase(Locale.US) ?: return null
        val notif = sbn.notification ?: return null
        val extras = notif.extras ?: return null
        val isClockApp = clockPackages.any { pkgLower.contains(it) } || pkgLower.contains("clock") || pkgLower.contains("timer")
        val usesChrono = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        if (!isClockApp && !usesChrono) return null

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val combinedLower = "$title $text".lowercase(Locale.US)
        if (!usesChrono && !combinedLower.contains("timer") && !combinedLower.contains("stopwatch")) return null

        val isCountDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
        } else {
            combinedLower.contains("timer")
        }
        val isStopwatch = !isCountDown && combinedLower.contains("stopwatch")
        val targetWhen = notif.`when`
        val now = System.currentTimeMillis()
        val deltaMs = if (isStopwatch) {
            (now - targetWhen).coerceAtLeast(0L)
        } else {
            (targetWhen - now).coerceAtLeast(0L)
        }
        if (deltaMs <= 0L && !isStopwatch) return null

        return IslandActivity.TimerStopwatch(
            id = "sys_timer_${sbn.key}",
            label = title.ifBlank { if (isStopwatch) "Stopwatch" else "Timer" },
            isStopwatch = isStopwatch,
            totalDurationMs = if (isStopwatch) 60_000L else deltaMs.coerceAtLeast(60_000L),
            remainingOrElapsedMs = deltaMs,
            isRunning = true,
            sourcePackage = sbn.packageName,
            contentIntent = notif.contentIntent,
            isLiveSystem = true,
            updatedAtMillis = now
        )
    }

    fun parseLiveActivity(
        packageName: String,
        title: String,
        text: String,
        subText: String,
        progress: Int,
        progressMax: Int,
        contentIntent: android.app.PendingIntent? = null
    ): IslandActivity.LiveActivityItem? {
        if (title.isBlank() && text.isBlank()) return null
        val pkgLower = packageName.lowercase(Locale.US)
        val combined = "$pkgLower $title $text $subText".lowercase(Locale.US)

        val category = when {
            foodDeliveryKeywords.any { pkgLower.contains(it) } ||
                (combined.contains("order") && (combined.contains("deliver") || combined.contains("kitchen") || combined.contains("courier"))) ->
                LiveActivityCategory.FOOD_DELIVERY
            rideHailingKeywords.any { pkgLower.contains(it) } ||
                (combined.contains("driver") && (combined.contains("arriving") || combined.contains("min away") || combined.contains("pickup"))) ->
                LiveActivityCategory.RIDE_HAILING
            flightKeywords.any { pkgLower.contains(it) } ||
                (combined.contains("flight") && (combined.contains("gate") || combined.contains("boarding") || combined.contains("landing"))) ->
                LiveActivityCategory.FLIGHT
            sportsKeywords.any { pkgLower.contains(it) } &&
                (combined.contains("vs") || combined.contains(" - ") || combined.contains("live") || combined.contains("half") || combined.contains("quarter")) ->
                LiveActivityCategory.SPORTS
            progressMax > 0 && progress in 0..progressMax ->
                LiveActivityCategory.GENERAL
            else -> return null
        }

        val accent = when (category) {
            LiveActivityCategory.FOOD_DELIVERY -> 0xFFFB7185
            LiveActivityCategory.RIDE_HAILING -> 0xFF38BDF8
            LiveActivityCategory.FLIGHT -> 0xFF818CF8
            LiveActivityCategory.SPORTS -> 0xFF34D399
            LiveActivityCategory.GENERAL -> 0xFFA78BFA
        }

        val progressFraction = if (progressMax > 0 && progress in 0..progressMax) {
            (progress.toFloat() / progressMax.toFloat()).coerceIn(0f, 1f)
        } else null

        val etaRegex = Regex("""(\d+\s?(?:min|m|h|hr)\b)""", RegexOption.IGNORE_CASE)
        val trailing = etaRegex.find(text)?.value ?: etaRegex.find(subText)?.value ?: category.label

        return IslandActivity.LiveActivityItem(
            id = "live_$packageName",
            category = category,
            appLabel = packageName.substringAfterLast('.').replaceFirstChar { it.uppercaseChar() },
            title = title.ifBlank { category.label },
            subtitle = text.ifBlank { subText },
            statusBadge = subText.ifBlank { category.label },
            progress = progressFraction,
            trailingMetric = trailing,
            accentColorHex = accent,
            sourcePackage = packageName,
            contentIntent = contentIntent,
            isLiveSystem = true,
            updatedAtMillis = System.currentTimeMillis()
        )
    }
}
