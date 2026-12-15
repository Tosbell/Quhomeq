package com.example.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.ActiveCallState
import com.example.model.ChargingAlertKind
import com.example.model.DynamicIslandStyle
import com.example.model.DynamicIslandUiState
import com.example.model.FaceIdAuthState
import com.example.model.IslandActivity
import com.example.model.IslandActivityType
import com.example.model.LauncherPreferences
import com.example.model.LiveActivityCategory
import com.example.model.NavigationTurnDirection
import com.example.system.BatteryChargingMonitor
import com.example.system.DynamicIslandBiometricBridge
import com.example.system.QuietNotificationListenerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Coordinates all 8 Dynamic Island capabilities in real time:
 * 1. Music playback (MediaSessionManager + TransportControls + album art)
 * 2. Ongoing phone calls (duration, minimize/return to call controls)
 * 3. Turn-by-turn navigation (Maps / Waze / supported nav apps)
 * 4. Charging & battery alerts (real Android BatteryManager broadcasts)
 * 5. Countdown timers & stopwatch (built-in real-time engine + Android Clock sync)
 * 6. Face ID / Biometric authentication status animations
 * 7. Live activities (food delivery, ride-hailing, flights, sports)
 * 8. Dual simultaneous background activities (split primary pill + detached side bubble)
 */
class DynamicIslandViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val batteryMonitor = BatteryChargingMonitor(appContext)

    private data class IslandConfig(
        val isEnabled: Boolean = true,
        val showWhenIdle: Boolean = true,
        val style: DynamicIslandStyle = DynamicIslandStyle.CLASSIC_OBSIDIAN,
        val topOffsetDp: Int = 6
    )

    private data class UiInteractionState(
        val isExpanded: Boolean = false,
        val expandedActivityId: String? = null,
        val isQuickHubOpen: Boolean = false,
        val isCallMinimizedToIsland: Boolean = false,
        val pinnedPrimaryId: String? = null
    )

    private data class PreviewOverrides(
        val music: IslandActivity.Music? = null,
        val navigation: IslandActivity.Navigation? = null,
        val charging: IslandActivity.Charging? = null,
        val liveActivities: List<IslandActivity.LiveActivityItem> = emptyList()
    )

    private val _config = MutableStateFlow(IslandConfig())
    private val _interaction = MutableStateFlow(UiInteractionState())
    private val _activeCall = MutableStateFlow<ActiveCallState?>(null)
    private val _builtInTimer = MutableStateFlow<IslandActivity.TimerStopwatch?>(null)
    private val _previews = MutableStateFlow(PreviewOverrides())
    private val _notificationAccessConnected = MutableStateFlow(QuietNotificationListenerService.isConnected())

    private var timerTickerJob: Job? = null
    private var chargingAlertDismissJob: Job? = null
    private var faceIdDismissJob: Job? = null
    private var previewMusicTickerJob: Job? = null
    private var batteryMonitorStarted = false
    private var lastCallChangeMillis = 0L

    private val systemFeedsFlow = combine(
        QuietNotificationListenerService.liveMusic,
        QuietNotificationListenerService.liveNavigation,
        QuietNotificationListenerService.liveExternalTimer,
        QuietNotificationListenerService.liveActivities,
        DynamicIslandBiometricBridge.faceIdEvent
    ) { music, nav, extTimer, liveList, faceId ->
        SystemFeeds(music, nav, extTimer, liveList, faceId)
    }

    private data class SystemFeeds(
        val music: IslandActivity.Music?,
        val nav: IslandActivity.Navigation?,
        val extTimer: IslandActivity.TimerStopwatch?,
        val liveList: List<IslandActivity.LiveActivityItem>,
        val faceId: IslandActivity.FaceId?
    )

    private val batteryFeedsFlow = combine(
        batteryMonitor.snapshot,
        batteryMonitor.recentAlert,
        _notificationAccessConnected
    ) { snap, alert, notifConnected ->
        Triple(snap, alert, notifConnected)
    }

    val uiState: StateFlow<DynamicIslandUiState> = combine(
        _config,
        _interaction,
        _activeCall,
        _builtInTimer,
        combine(systemFeedsFlow, batteryFeedsFlow, _previews) { sys, bat, prev -> Triple(sys, bat, prev) }
    ) { cfg, interaction, activeCall, builtInTimer, triple ->
        val (sys, batTriple, previews) = triple
        val (batterySnap, recentChargingAlert, notifConnected) = batTriple

        val list = mutableListOf<IslandActivity>()

        // 1. Face ID notification (transient high-priority)
        sys.faceId?.let { list.add(it) }

        // 2. Ongoing Phone Call (live Telecom or QuHome custom call)
        if (activeCall != null) {
            list.add(
                IslandActivity.PhoneCall(
                    id = "call_${activeCall.callId}",
                    callerName = activeCall.displayName.ifBlank { activeCall.phoneNumber },
                    phoneNumber = activeCall.phoneNumber,
                    phase = activeCall.phase,
                    connectedAtMillis = activeCall.connectedAtMillis,
                    isMuted = activeCall.isMuted,
                    isSpeakerOn = activeCall.isSpeakerOn,
                    isOnHold = activeCall.isOnHold,
                    isLiveSystem = activeCall.isLiveTelecomCall,
                    updatedAtMillis = activeCall.connectedAtMillis ?: lastCallChangeMillis
                )
            )
        }

        // 3. Navigation (real Maps/Waze notification takes precedence over preview)
        val effectiveNav = sys.nav ?: previews.navigation
        if (effectiveNav != null) list.add(effectiveNav)

        // 4. Countdown Timer / Stopwatch (built-in real-time engine or Android Clock)
        val effectiveTimer = builtInTimer ?: sys.extTimer
        if (effectiveTimer != null) list.add(effectiveTimer)

        // 5. Music playback (real MediaSessionManager takes precedence over preview)
        val effectiveMusic = sys.music ?: previews.music
        if (effectiveMusic != null) list.add(effectiveMusic)

        // 6. Live activities (real ongoing delivery/ride/flight/sports + any previews)
        val combinedLive = (sys.liveList + previews.liveActivities).distinctBy { it.id }
        list.addAll(combinedLive)

        // 7. Charging & Battery alerts (urgent plug-in/full/low banner or active charging status)
        val effectiveCharging = recentChargingAlert
            ?: previews.charging
            ?: if (batterySnap.isCharging || batterySnap.isLow) {
                IslandActivity.Charging(
                    id = "island_charging_status",
                    batteryPercent = batterySnap.levelPercent,
                    alertKind = batterySnap.alertKind,
                    detailText = batterySnap.detailText.ifBlank { "${batterySnap.levelPercent}% Battery" },
                    isUrgentBanner = false,
                    isLiveSystem = true,
                    updatedAtMillis = batterySnap.eventTimestamp
                )
            } else null
        if (effectiveCharging != null) list.add(effectiveCharging)

        // Prioritize & select up to two simultaneous activities (Primary + Secondary split bubble)
        val ordered = orderActivities(list, interaction.pinnedPrimaryId)
        val primary = ordered.firstOrNull()
        val secondary = ordered.drop(1).firstOrNull { it.type != primary?.type }
            ?: ordered.drop(1).firstOrNull()

        val validExpandedId = interaction.expandedActivityId?.takeIf { id -> ordered.any { it.id == id } }
        val effectiveExpanded = interaction.isExpanded && (primary != null || interaction.isQuickHubOpen)

        DynamicIslandUiState(
            isEnabled = cfg.isEnabled,
            showWhenIdle = cfg.showWhenIdle,
            style = cfg.style,
            topOffsetDp = cfg.topOffsetDp,
            activities = ordered,
            primaryActivity = primary,
            secondaryActivity = secondary,
            isExpanded = effectiveExpanded,
            expandedActivityId = validExpandedId ?: primary?.id,
            isQuickHubOpen = interaction.isQuickHubOpen && effectiveExpanded,
            isCallMinimizedToIsland = interaction.isCallMinimizedToIsland && activeCall != null,
            isNotificationAccessConnected = notifConnected,
            batteryLevel = batterySnap.levelPercent,
            isCharging = batterySnap.isCharging,
            chargingKind = batterySnap.alertKind
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DynamicIslandUiState())

    init {
        // Auto-dismiss transient charging banner after 4.5s while leaving normal charging status in background
        viewModelScope.launch {
            batteryMonitor.recentAlert.collect { alert ->
                chargingAlertDismissJob?.cancel()
                if (alert != null) {
                    chargingAlertDismissJob = viewModelScope.launch {
                        delay(4500L)
                        batteryMonitor.clearRecentAlert()
                    }
                }
            }
        }

        // Auto-dismiss Face ID verified/failed pill after smooth feedback animation
        viewModelScope.launch {
            DynamicIslandBiometricBridge.faceIdEvent.collect { event ->
                faceIdDismissJob?.cancel()
                if (event != null && event.state != FaceIdAuthState.SCANNING) {
                    faceIdDismissJob = viewModelScope.launch {
                        delay(if (event.state == FaceIdAuthState.VERIFIED) 1800L else 2600L)
                        DynamicIslandBiometricBridge.clear()
                    }
                }
            }
        }
    }

    override fun onCleared() {
        batteryMonitor.stop()
        timerTickerJob?.cancel()
        previewMusicTickerJob?.cancel()
        super.onCleared()
    }

    fun syncPreferences(prefs: LauncherPreferences) {
        QuietNotificationListenerService.dynamicIslandFeedEnabled = prefs.dynamicIslandEnabled
        if (prefs.dynamicIslandEnabled && !batteryMonitorStarted) {
            batteryMonitor.start()
            batteryMonitorStarted = true
        } else if (!prefs.dynamicIslandEnabled && batteryMonitorStarted) {
            batteryMonitor.stop()
            batteryMonitorStarted = false
        }
        _config.value = IslandConfig(
            isEnabled = prefs.dynamicIslandEnabled,
            showWhenIdle = prefs.dynamicIslandShowWhenIdle,
            style = prefs.dynamicIslandStyle,
            topOffsetDp = prefs.dynamicIslandTopOffsetDp
        )
    }

    fun refreshSystemStatus() {
        _notificationAccessConnected.value = QuietNotificationListenerService.isConnected()
    }

    fun syncActiveCall(call: ActiveCallState?) {
        val prev = _activeCall.value
        if (call != prev) {
            lastCallChangeMillis = System.currentTimeMillis()
        }
        _activeCall.value = call
        if (call == null) {
            _interaction.value = _interaction.value.copy(isCallMinimizedToIsland = false)
        } else if (prev == null) {
            // New call arrived: keep full-screen call UI visible until user explicitly minimizes to island
            _interaction.value = _interaction.value.copy(isCallMinimizedToIsland = false)
        }
    }

    fun minimizeCallToIsland() {
        if (_activeCall.value != null) {
            _interaction.value = _interaction.value.copy(
                isCallMinimizedToIsland = true,
                isExpanded = false,
                isQuickHubOpen = false
            )
        }
    }

    fun restoreCallFromIsland() {
        _interaction.value = _interaction.value.copy(
            isCallMinimizedToIsland = false,
            isExpanded = false,
            isQuickHubOpen = false
        )
    }

    // --- Interactive Island Gestures ---

    fun onTapIdlePill() {
        _interaction.value = _interaction.value.copy(
            isExpanded = true,
            isQuickHubOpen = true,
            expandedActivityId = null
        )
    }

    fun onTapPrimaryPill() {
        val current = uiState.value
        val primary = current.primaryActivity
        if (primary == null) {
            onTapIdlePill()
            return
        }
        if (primary is IslandActivity.PhoneCall && current.isCallMinimizedToIsland) {
            restoreCallFromIsland()
            return
        }
        _interaction.value = _interaction.value.copy(
            isExpanded = true,
            isQuickHubOpen = false,
            expandedActivityId = primary.id
        )
    }

    fun onLongPressPrimaryPill() {
        val primary = uiState.value.primaryActivity
        if (primary == null) {
            onTapIdlePill()
            return
        }
        _interaction.value = _interaction.value.copy(
            isExpanded = true,
            isQuickHubOpen = false,
            expandedActivityId = primary.id
        )
    }

    fun onTapSecondaryBubble() {
        val secondary = uiState.value.secondaryActivity ?: return
        if (secondary is IslandActivity.PhoneCall && uiState.value.isCallMinimizedToIsland) {
            restoreCallFromIsland()
            return
        }
        _interaction.value = _interaction.value.copy(
            isExpanded = true,
            isQuickHubOpen = false,
            expandedActivityId = secondary.id,
            pinnedPrimaryId = secondary.id
        )
    }

    fun onLongPressSecondaryBubble() {
        val secondary = uiState.value.secondaryActivity ?: return
        _interaction.value = _interaction.value.copy(
            isExpanded = true,
            isQuickHubOpen = false,
            expandedActivityId = secondary.id
        )
    }

    fun selectExpandedActivity(activityId: String) {
        _interaction.value = _interaction.value.copy(
            isExpanded = true,
            isQuickHubOpen = false,
            expandedActivityId = activityId,
            pinnedPrimaryId = activityId
        )
    }

    fun collapseIsland() {
        _interaction.value = _interaction.value.copy(
            isExpanded = false,
            isQuickHubOpen = false
        )
    }

    fun openSourceApp(activity: IslandActivity): Boolean {
        val pending = activity.contentIntent
        if (pending != null) {
            try {
                pending.send()
                collapseIsland()
                return true
            } catch (_: Throwable) {
            }
        }
        val pkg = activity.sourcePackage
        if (!pkg.isNullOrBlank()) {
            try {
                val launch = appContext.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    appContext.startActivity(launch)
                    collapseIsland()
                    return true
                }
            } catch (_: Throwable) {
            }
        }
        return false
    }

    // --- 1. Music Playback Controls ---

    fun toggleMusicPlayPause() {
        if (QuietNotificationListenerService.toggleMediaPlayPause()) return
        val preview = _previews.value.music ?: return
        val nextPlaying = !preview.isPlaying
        _previews.value = _previews.value.copy(
            music = preview.copy(isPlaying = nextPlaying, updatedAtMillis = System.currentTimeMillis())
        )
        if (nextPlaying) startPreviewMusicTicker() else previewMusicTickerJob?.cancel()
    }

    fun skipMusicNext() {
        if (QuietNotificationListenerService.skipMediaNext()) return
        val preview = _previews.value.music ?: return
        val nextIdx = (PREVIEW_TRACKS.indexOfFirst { it.first == preview.title } + 1) % PREVIEW_TRACKS.size
        val (title, artist, accent) = PREVIEW_TRACKS[nextIdx]
        _previews.value = _previews.value.copy(
            music = preview.copy(
                title = title,
                artist = artist,
                positionMs = 0L,
                accentColorHex = accent,
                isPlaying = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        startPreviewMusicTicker()
    }

    fun skipMusicPrevious() {
        if (QuietNotificationListenerService.skipMediaPrevious()) return
        val preview = _previews.value.music ?: return
        val curIdx = PREVIEW_TRACKS.indexOfFirst { it.first == preview.title }.coerceAtLeast(0)
        val prevIdx = if (curIdx == 0) PREVIEW_TRACKS.lastIndex else curIdx - 1
        val (title, artist, accent) = PREVIEW_TRACKS[prevIdx]
        _previews.value = _previews.value.copy(
            music = preview.copy(
                title = title,
                artist = artist,
                positionMs = 0L,
                accentColorHex = accent,
                isPlaying = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        startPreviewMusicTicker()
    }

    fun seekMusicToFraction(fraction: Float) {
        val currentMusic = uiState.value.activities.filterIsInstance<IslandActivity.Music>().firstOrNull() ?: return
        val duration = currentMusic.durationMs.coerceAtLeast(1L)
        val targetMs = (duration * fraction.coerceIn(0f, 1f)).toLong()
        if (currentMusic.isLiveSystem && QuietNotificationListenerService.seekMediaTo(targetMs)) return
        _previews.value.music?.let { p ->
            _previews.value = _previews.value.copy(music = p.copy(positionMs = targetMs))
        }
    }

    // --- 5. Built-in Real-Time Countdown Timer & Stopwatch ---

    fun startCountdownTimer(durationMinutes: Int, label: String = "Countdown Timer") {
        val totalMs = durationMinutes.coerceIn(1, 180) * 60_000L
        _builtInTimer.value = IslandActivity.TimerStopwatch(
            id = "quhome_timer",
            label = label,
            isStopwatch = false,
            totalDurationMs = totalMs,
            remainingOrElapsedMs = totalMs,
            isRunning = true,
            isLiveSystem = true,
            updatedAtMillis = System.currentTimeMillis()
        )
        _interaction.value = _interaction.value.copy(isQuickHubOpen = false, isExpanded = false)
        startTimerTicker()
    }

    fun startStopwatch() {
        _builtInTimer.value = IslandActivity.TimerStopwatch(
            id = "quhome_stopwatch",
            label = "Stopwatch",
            isStopwatch = true,
            totalDurationMs = 60_000L,
            remainingOrElapsedMs = 0L,
            isRunning = true,
            lapCount = 0,
            isLiveSystem = true,
            updatedAtMillis = System.currentTimeMillis()
        )
        _interaction.value = _interaction.value.copy(isQuickHubOpen = false, isExpanded = false)
        startTimerTicker()
    }

    fun toggleTimerRunning() {
        val current = _builtInTimer.value ?: return
        val nextRunning = !current.isRunning
        _builtInTimer.value = current.copy(isRunning = nextRunning, updatedAtMillis = System.currentTimeMillis())
        if (nextRunning) startTimerTicker() else timerTickerJob?.cancel()
    }

    fun addOneMinuteToTimer() {
        val current = _builtInTimer.value ?: return
        if (current.isStopwatch) return
        _builtInTimer.value = current.copy(
            totalDurationMs = current.totalDurationMs + 60_000L,
            remainingOrElapsedMs = current.remainingOrElapsedMs + 60_000L,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun recordStopwatchLap() {
        val current = _builtInTimer.value ?: return
        if (!current.isStopwatch) return
        _builtInTimer.value = current.copy(
            lapCount = current.lapCount + 1,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun stopBuiltInTimer() {
        timerTickerJob?.cancel()
        _builtInTimer.value = null
    }

    private fun startTimerTicker() {
        timerTickerJob?.cancel()
        timerTickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _builtInTimer.value ?: break
                if (!cur.isRunning) break
                if (cur.isStopwatch) {
                    _builtInTimer.value = cur.copy(
                        remainingOrElapsedMs = cur.remainingOrElapsedMs + 1000L,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    val nextRem = (cur.remainingOrElapsedMs - 1000L).coerceAtLeast(0L)
                    _builtInTimer.value = cur.copy(
                        remainingOrElapsedMs = nextRem,
                        isRunning = nextRem > 0L,
                        label = if (nextRem == 0L) "Time's Up!" else cur.label,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    if (nextRem == 0L) break
                }
            }
        }
    }

    // --- Interactive Preview / Showcase Triggers (for Dynamic Island Studio) ---

    fun togglePreviewMusic() {
        if (_previews.value.music != null) {
            previewMusicTickerJob?.cancel()
            _previews.value = _previews.value.copy(music = null)
        } else {
            val (title, artist, accent) = PREVIEW_TRACKS.first()
            _previews.value = _previews.value.copy(
                music = IslandActivity.Music(
                    id = "preview_music",
                    title = title,
                    artist = artist,
                    isPlaying = true,
                    positionMs = 42_000L,
                    durationMs = 214_000L,
                    accentColorHex = accent,
                    isLiveSystem = false
                )
            )
            startPreviewMusicTicker()
        }
    }

    private fun startPreviewMusicTicker() {
        previewMusicTickerJob?.cancel()
        previewMusicTickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val m = _previews.value.music ?: break
                if (!m.isPlaying) break
                val nextPos = if (m.positionMs + 1000L >= m.durationMs) 0L else m.positionMs + 1000L
                _previews.value = _previews.value.copy(music = m.copy(positionMs = nextPos))
            }
        }
    }

    fun togglePreviewNavigation() {
        if (_previews.value.navigation != null) {
            _previews.value = _previews.value.copy(navigation = null)
        } else {
            _previews.value = _previews.value.copy(
                navigation = IslandActivity.Navigation(
                    id = "preview_nav",
                    appName = "Maps",
                    instruction = "Turn right onto Marina Way",
                    streetName = "Marina Way · Toward Victoria Island",
                    distanceText = "240 m",
                    etaText = "12 min",
                    turnDirection = NavigationTurnDirection.RIGHT,
                    isLiveSystem = false
                )
            )
        }
    }

    fun triggerChargingBannerPreview() {
        val snap = batteryMonitor.snapshot.value
        val pct = snap.levelPercent
        val kind = if (snap.isCharging) snap.alertKind else ChargingAlertKind.FAST_CHARGING
        _previews.value = _previews.value.copy(
            charging = IslandActivity.Charging(
                id = "preview_charging",
                batteryPercent = pct,
                alertKind = kind,
                detailText = "${kind.label} · $pct% charged",
                isUrgentBanner = true,
                isLiveSystem = false
            )
        )
        viewModelScope.launch {
            delay(4500L)
            _previews.value = _previews.value.copy(charging = null)
        }
    }

    fun triggerFaceIdPreview() {
        viewModelScope.launch {
            DynamicIslandBiometricBridge.onScanning(title = "Face ID", subtitle = "Looking for your face…")
            delay(1300L)
            DynamicIslandBiometricBridge.onVerified(title = "Face ID", subtitle = "Identity Verified")
        }
    }

    fun togglePreviewLiveActivity(category: LiveActivityCategory) {
        val id = "preview_live_${category.name.lowercase()}"
        val currentList = _previews.value.liveActivities
        if (currentList.any { it.id == id }) {
            _previews.value = _previews.value.copy(liveActivities = currentList.filterNot { it.id == id })
            return
        }
        val item = when (category) {
            LiveActivityCategory.FOOD_DELIVERY -> IslandActivity.LiveActivityItem(
                id = id,
                category = category,
                appLabel = "Delivery",
                title = "Order on the way",
                subtitle = "Courier is 4 mins away · 2 items",
                statusBadge = "Arriving soon",
                progress = 0.74f,
                trailingMetric = "4 min",
                accentColorHex = 0xFFFB7185,
                isLiveSystem = false
            )
            LiveActivityCategory.RIDE_HAILING -> IslandActivity.LiveActivityItem(
                id = id,
                category = category,
                appLabel = "Ride",
                title = "Driver arriving in 3 min",
                subtitle = "Silver Sedan · KJA-482 · 4.9★",
                statusBadge = "En route",
                progress = 0.62f,
                trailingMetric = "3 min",
                accentColorHex = 0xFF38BDF8,
                isLiveSystem = false
            )
            LiveActivityCategory.FLIGHT -> IslandActivity.LiveActivityItem(
                id = id,
                category = category,
                appLabel = "Flight",
                title = "LOS → LHR · Boarding Gate B14",
                subtitle = "On time · Departs 22:40 · Seat 14A",
                statusBadge = "Boarding",
                progress = 0.45f,
                trailingMetric = "B14",
                accentColorHex = 0xFF818CF8,
                isLiveSystem = false
            )
            LiveActivityCategory.SPORTS -> IslandActivity.LiveActivityItem(
                id = id,
                category = category,
                appLabel = "Live Score",
                title = "ARS 2 — 1 MCI",
                subtitle = "2nd Half · 74' · Premier League",
                statusBadge = "LIVE 74'",
                progress = 0.82f,
                trailingMetric = "2-1",
                accentColorHex = 0xFF34D399,
                isLiveSystem = false
            )
            LiveActivityCategory.GENERAL -> IslandActivity.LiveActivityItem(
                id = id,
                category = category,
                appLabel = "Live Update",
                title = "Background sync in progress",
                subtitle = "72% complete",
                statusBadge = "Active",
                progress = 0.72f,
                trailingMetric = "72%",
                accentColorHex = 0xFFA78BFA,
                isLiveSystem = false
            )
        }
        _previews.value = _previews.value.copy(liveActivities = listOf(item) + currentList.take(2))
    }

    /**
     * Activates two simultaneous background activities (Music + 5-min Timer) so users can
     * immediately experience Dynamic Island dual-activity split mode.
     */
    fun activateDualActivityShowcase() {
        if (_previews.value.music == null && QuietNotificationListenerService.liveMusic.value == null) {
            togglePreviewMusic()
        }
        if (_builtInTimer.value == null) {
            startCountdownTimer(5, "Focus Timer")
        }
        collapseIsland()
    }

    fun dismissActivity(activityId: String) {
        if (_builtInTimer.value?.id == activityId) {
            stopBuiltInTimer()
        }
        if (DynamicIslandBiometricBridge.faceIdEvent.value?.id == activityId) {
            DynamicIslandBiometricBridge.clear()
        }
        if (batteryMonitor.recentAlert.value?.id == activityId) {
            batteryMonitor.clearRecentAlert()
        }
        val prev = _previews.value
        if (prev.music?.id == activityId) {
            previewMusicTickerJob?.cancel()
            _previews.value = _previews.value.copy(music = null)
        }
        if (prev.navigation?.id == activityId) {
            _previews.value = _previews.value.copy(navigation = null)
        }
        if (prev.charging?.id == activityId) {
            _previews.value = _previews.value.copy(charging = null)
        }
        if (prev.liveActivities.any { it.id == activityId }) {
            _previews.value = _previews.value.copy(
                liveActivities = prev.liveActivities.filterNot { it.id == activityId }
            )
        }
        if (_interaction.value.expandedActivityId == activityId) {
            collapseIsland()
        }
    }

    fun clearAllPreviews() {
        previewMusicTickerJob?.cancel()
        _previews.value = PreviewOverrides()
        stopBuiltInTimer()
        DynamicIslandBiometricBridge.clear()
        collapseIsland()
    }

    companion object {
        private val PREVIEW_TRACKS = listOf(
            Triple("Midnight Horizon", "Luma Collective", 0xFF8B5CF6),
            Triple("Velvet Echoes", "Sora & The Waves", 0xFFEC4899),
            Triple("Quiet Pulse", "Kairo Studio", 0xFF06B6D4)
        )

        fun orderActivities(
            activities: List<IslandActivity>,
            pinnedPrimaryId: String?
        ): List<IslandActivity> {
            val sorted = activities.sortedWith(
                compareByDescending<IslandActivity> { it.priority }
                    .thenByDescending { it.updatedAtMillis }
            )
            if (pinnedPrimaryId == null) return sorted
            // Transient Face ID and urgent banners always take top slot
            val top = sorted.firstOrNull()
            if (top?.type == IslandActivityType.FACE_ID) return sorted
            val pinned = sorted.firstOrNull { it.id == pinnedPrimaryId } ?: return sorted
            return listOf(pinned) + sorted.filterNot { it.id == pinnedPrimaryId }
        }
    }
}
