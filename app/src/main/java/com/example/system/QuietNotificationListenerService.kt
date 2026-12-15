package com.example.system

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.model.IslandActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Privacy-first NotificationListenerService powering:
 * 1. App icon unread badge dots/counts.
 * 2. Optional Dynamic Island live feeds (active media sessions via MediaSessionManager,
 *    turn-by-turn navigation, clock timers, and live delivery/ride/flight/sports status).
 *
 * Privacy guarantee: all data lives strictly in volatile RAM — NEVER persisted to disk,
 * NEVER logged, and NEVER sent off-device.
 */
class QuietNotificationListenerService : NotificationListenerService() {

    companion object {
        private val _activeBadgePackages = MutableStateFlow<Set<String>>(emptySet())
        val activeBadgePackages: StateFlow<Set<String>> = _activeBadgePackages.asStateFlow()

        private val _activeBadgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val activeBadgeCounts: StateFlow<Map<String, Int>> = _activeBadgeCounts.asStateFlow()

        private val _liveMusic = MutableStateFlow<IslandActivity.Music?>(null)
        val liveMusic: StateFlow<IslandActivity.Music?> = _liveMusic.asStateFlow()

        private val _liveNavigation = MutableStateFlow<IslandActivity.Navigation?>(null)
        val liveNavigation: StateFlow<IslandActivity.Navigation?> = _liveNavigation.asStateFlow()

        private val _liveExternalTimer = MutableStateFlow<IslandActivity.TimerStopwatch?>(null)
        val liveExternalTimer: StateFlow<IslandActivity.TimerStopwatch?> = _liveExternalTimer.asStateFlow()

        private val _liveActivities = MutableStateFlow<List<IslandActivity.LiveActivityItem>>(emptyList())
        val liveActivities: StateFlow<List<IslandActivity.LiveActivityItem>> = _liveActivities.asStateFlow()

        @Volatile
        private var connected: Boolean = false

        @Volatile
        var dynamicIslandFeedEnabled: Boolean = true

        @Volatile
        private var activeMediaController: MediaController? = null

        fun isConnected(): Boolean = connected

        fun toggleMediaPlayPause(): Boolean {
            val ctrl = activeMediaController ?: return false
            return try {
                val state = ctrl.playbackState?.state
                if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                    ctrl.transportControls.pause()
                } else {
                    ctrl.transportControls.play()
                }
                true
            } catch (_: Throwable) {
                false
            }
        }

        fun skipMediaNext(): Boolean {
            val ctrl = activeMediaController ?: return false
            return try {
                ctrl.transportControls.skipToNext()
                true
            } catch (_: Throwable) {
                false
            }
        }

        fun skipMediaPrevious(): Boolean {
            val ctrl = activeMediaController ?: return false
            return try {
                ctrl.transportControls.skipToPrevious()
                true
            } catch (_: Throwable) {
                false
            }
        }

        fun seekMediaTo(positionMs: Long): Boolean {
            val ctrl = activeMediaController ?: return false
            return try {
                ctrl.transportControls.seekTo(positionMs.coerceAtLeast(0L))
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile
    private var pendingRefreshJob: Job? = null

    private var mediaSessionManager: MediaSessionManager? = null
    private val trackedCallbacks = mutableMapOf<MediaController, MediaController.Callback>()

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        syncMediaControllers(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected = true
        registerMediaSessionListener()
        scheduleRefreshActivePackages(immediate = true)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        connected = false
        pendingRefreshJob?.cancel()
        pendingRefreshJob = null
        unregisterMediaSessionListener()
        _activeBadgePackages.value = emptySet()
        _activeBadgeCounts.value = emptyMap()
        _liveMusic.value = null
        _liveNavigation.value = null
        _liveExternalTimer.value = null
        _liveActivities.value = emptyList()
    }

    override fun onDestroy() {
        pendingRefreshJob?.cancel()
        pendingRefreshJob = null
        serviceScope.cancel()
        unregisterMediaSessionListener()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        scheduleRefreshActivePackages(immediate = false)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        scheduleRefreshActivePackages(immediate = false)
    }

    private fun scheduleRefreshActivePackages(immediate: Boolean) {
        pendingRefreshJob?.cancel()
        pendingRefreshJob = serviceScope.launch {
            if (!immediate) delay(150L)
            refreshActivePackages()
        }
    }

    private fun registerMediaSessionListener() {
        try {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = mgr
            val component = ComponentName(this, QuietNotificationListenerService::class.java)
            mgr.addOnActiveSessionsChangedListener(sessionsChangedListener, component)
            syncMediaControllers(mgr.getActiveSessions(component).orEmpty())
        } catch (_: Throwable) {
        }
    }

    private fun unregisterMediaSessionListener() {
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Throwable) {
        }
        trackedCallbacks.forEach { (controller, cb) ->
            try {
                controller.unregisterCallback(cb)
            } catch (_: Throwable) {
            }
        }
        trackedCallbacks.clear()
        activeMediaController = null
    }

    private fun syncMediaControllers(controllers: List<MediaController>) {
        trackedCallbacks.forEach { (controller, cb) ->
            try {
                controller.unregisterCallback(cb)
            } catch (_: Throwable) {
            }
        }
        trackedCallbacks.clear()

        if (!dynamicIslandFeedEnabled || controllers.isEmpty()) {
            activeMediaController = null
            _liveMusic.value = null
            return
        }

        controllers.forEach { ctrl ->
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    publishBestMediaController(controllers)
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    publishBestMediaController(controllers)
                }

                override fun onSessionDestroyed() {
                    publishBestMediaController(controllers.filterNot { it === ctrl })
                }
            }
            try {
                ctrl.registerCallback(cb)
                trackedCallbacks[ctrl] = cb
            } catch (_: Throwable) {
            }
        }
        publishBestMediaController(controllers)
    }

    private fun publishBestMediaController(controllers: List<MediaController>) {
        if (!dynamicIslandFeedEnabled) {
            activeMediaController = null
            _liveMusic.value = null
            return
        }
        val chosen = controllers.firstOrNull { c ->
            val st = c.playbackState?.state
            st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        } ?: controllers.firstOrNull { c ->
            val st = c.playbackState?.state
            st == PlaybackState.STATE_PAUSED && c.metadata != null
        }

        activeMediaController = chosen
        if (chosen == null) {
            _liveMusic.value = null
            return
        }

        val meta = chosen.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Now Playing"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)
            ?: chosen.packageName.substringAfterLast('.')
        val rawArt: Bitmap? = downscaleAlbumArt(
            meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        )
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val playback = chosen.playbackState
        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING || playback?.state == PlaybackState.STATE_BUFFERING
        val position = playback?.position?.coerceAtLeast(0L) ?: 0L

        _liveMusic.value = IslandActivity.Music(
            id = "media_${chosen.packageName}",
            title = title,
            artist = artist,
            albumArt = rawArt,
            isPlaying = isPlaying,
            positionMs = position,
            durationMs = duration,
            sourcePackage = chosen.packageName,
            contentIntent = chosen.sessionActivity,
            isLiveSystem = true,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    private fun downscaleAlbumArt(source: Bitmap?, maxDim: Int = 160): Bitmap? {
        if (source == null || source.isRecycled) return null
        val w = source.width
        val h = source.height
        if (w <= maxDim && h <= maxDim) return source
        return try {
            val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
            val targetW = (w * scale).toInt().coerceAtLeast(1)
            val targetH = (h * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        } catch (_: Throwable) {
            source
        }
    }

    private fun refreshActivePackages() {
        try {
            val allNotifs = activeNotifications?.toList().orEmpty()
            val counts = mutableMapOf<String, Int>()
            var foundNav: IslandActivity.Navigation? = null
            var foundTimer: IslandActivity.TimerStopwatch? = null
            val foundLive = mutableListOf<IslandActivity.LiveActivityItem>()
            var fallbackMediaNotif: IslandActivity.Music? = null

            for (sbn in allNotifs) {
                val pkg = sbn.packageName ?: continue
                if (!sbn.isOngoing) {
                    val num = sbn.notification?.number?.takeIf { it > 0 } ?: 1
                    counts[pkg] = (counts[pkg] ?: 0) + num
                }

                if (!dynamicIslandFeedEnabled || pkg == packageName) continue
                val notif = sbn.notification ?: continue
                val extras = notif.extras ?: continue
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

                if (sbn.isOngoing) {
                    if (foundNav == null) {
                        foundNav = DynamicIslandNotificationParser.parseNavigation(
                            packageName = pkg,
                            title = title,
                            text = text,
                            subText = subText,
                            category = notif.category,
                            contentIntent = notif.contentIntent
                        )
                    }
                    if (foundTimer == null) {
                        foundTimer = DynamicIslandNotificationParser.parseClockTimer(sbn)
                    }
                    if (activeMediaController == null && fallbackMediaNotif == null && notif.category == Notification.CATEGORY_TRANSPORT && title.isNotBlank()) {
                        val artBmp = try {
                            downscaleAlbumArt((notif.getLargeIcon()?.loadDrawable(this) as? BitmapDrawable)?.bitmap)
                        } catch (_: Throwable) {
                            null
                        }
                        fallbackMediaNotif = IslandActivity.Music(
                            id = "media_notif_$pkg",
                            title = title,
                            artist = text.ifBlank { pkg.substringAfterLast('.') },
                            albumArt = artBmp,
                            isPlaying = true,
                            sourcePackage = pkg,
                            contentIntent = notif.contentIntent,
                            isLiveSystem = true,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    }
                    if (foundNav?.sourcePackage != pkg && foundTimer?.sourcePackage != pkg && notif.category != Notification.CATEGORY_TRANSPORT) {
                        val prog = extras.getInt(Notification.EXTRA_PROGRESS, -1)
                        val progMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
                        DynamicIslandNotificationParser.parseLiveActivity(
                            packageName = pkg,
                            title = title,
                            text = text,
                            subText = subText,
                            progress = prog,
                            progressMax = progMax,
                            contentIntent = notif.contentIntent
                        )?.let { item ->
                            if (foundLive.none { it.id == item.id }) foundLive.add(item)
                        }
                    }
                }
            }

            _activeBadgeCounts.value = counts
            _activeBadgePackages.value = counts.keys

            if (dynamicIslandFeedEnabled) {
                _liveNavigation.value = foundNav
                _liveExternalTimer.value = foundTimer
                _liveActivities.value = foundLive
                if (activeMediaController == null) {
                    _liveMusic.value = fallbackMediaNotif
                }
            }
        } catch (_: Exception) {
        }
    }
}
