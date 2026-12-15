package com.example.system

import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import com.example.InCallActivity
import com.example.model.ActiveCallPhase
import com.example.model.ActiveCallState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

object QuietCallBridge {
    private var serviceRef: WeakReference<QuietInCallService>? = null
    private var activeTelecomCall: Call? = null

    private val _liveTelecomState = MutableStateFlow<ActiveCallState?>(null)
    val liveTelecomState: StateFlow<ActiveCallState?> = _liveTelecomState.asStateFlow()

    internal fun attachService(service: QuietInCallService) {
        serviceRef = WeakReference(service)
    }

    internal fun detachService(service: QuietInCallService) {
        if (serviceRef?.get() === service) {
            serviceRef = null
        }
    }

    internal fun onCallAdded(call: Call) {
        activeTelecomCall = call
        publishFromCall(call)
    }

    internal fun onCallStateChanged(call: Call) {
        if (activeTelecomCall === call) {
            publishFromCall(call)
        }
    }

    internal fun onCallRemoved(call: Call) {
        if (activeTelecomCall === call) {
            activeTelecomCall = null
            _liveTelecomState.value = null
        }
    }

    internal fun onAudioStateChanged(audioState: CallAudioState?) {
        val current = _liveTelecomState.value ?: return
        if (audioState == null) return
        _liveTelecomState.value = current.copy(
            isMuted = audioState.isMuted,
            isSpeakerOn = audioState.route == CallAudioState.ROUTE_SPEAKER
        )
    }

    private fun publishFromCall(call: Call) {
        val details = call.details
        val rawNumber = details?.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() } ?: "Unknown"
        val callerName = details?.callerDisplayName?.takeIf { it.isNotBlank() } ?: rawNumber
        val stateCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            details?.state ?: Call.STATE_NEW
        } else {
            @Suppress("DEPRECATION")
            call.state
        }
        val phase = when (stateCode) {
            Call.STATE_RINGING -> ActiveCallPhase.RINGING_INCOMING
            Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_SELECT_PHONE_ACCOUNT -> ActiveCallPhase.DIALING
            Call.STATE_ACTIVE -> ActiveCallPhase.ACTIVE
            Call.STATE_HOLDING -> ActiveCallPhase.HOLDING
            Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING -> ActiveCallPhase.ENDED
            else -> ActiveCallPhase.DIALING
        }
        val existing = _liveTelecomState.value
        val connectedAt = when {
            phase == ActiveCallPhase.ACTIVE && existing?.connectedAtMillis != null -> existing.connectedAtMillis
            phase == ActiveCallPhase.ACTIVE -> System.currentTimeMillis()
            else -> existing?.connectedAtMillis
        }
        @Suppress("DEPRECATION")
        val audioState = serviceRef?.get()?.callAudioState
        val resolvedCallId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            details?.id
        } else {
            null
        } ?: existing?.callId ?: "telecom_${System.currentTimeMillis()}"
        _liveTelecomState.value = ActiveCallState(
            callId = resolvedCallId,
            displayName = callerName,
            phoneNumber = rawNumber,
            phase = phase,
            connectedAtMillis = connectedAt,
            isMuted = audioState?.isMuted ?: existing?.isMuted ?: false,
            isSpeakerOn = (audioState?.route == CallAudioState.ROUTE_SPEAKER) || (existing?.isSpeakerOn == true),
            isOnHold = phase == ActiveCallPhase.HOLDING,
            isKeypadOpen = existing?.isKeypadOpen ?: false,
            dtmfDigits = existing?.dtmfDigits.orEmpty(),
            isLiveTelecomCall = true,
            overrideBackgroundFile = existing?.overrideBackgroundFile,
            overrideAvatarFile = existing?.overrideAvatarFile,
            overrideDesignId = existing?.overrideDesignId
        )
    }

    fun answer(): Boolean {
        val call = activeTelecomCall ?: return false
        return try {
            call.answer(VideoProfile.STATE_AUDIO_ONLY)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun rejectOrDisconnect(): Boolean {
        val call = activeTelecomCall ?: return false
        return try {
            val stateCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                call.details?.state ?: Call.STATE_NEW
            } else {
                @Suppress("DEPRECATION")
                call.state
            }
            if (stateCode == Call.STATE_RINGING) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    call.reject(Call.REJECT_REASON_DECLINED)
                } else {
                    @Suppress("DEPRECATION")
                    call.reject(false, null)
                }
            } else {
                call.disconnect()
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun setMuted(muted: Boolean): Boolean {
        val service = serviceRef?.get() ?: return false
        return try {
            service.setMuted(muted)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun setSpeaker(enabled: Boolean): Boolean {
        val service = serviceRef?.get() ?: return false
        return try {
            val route = if (enabled) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
            @Suppress("DEPRECATION")
            service.setAudioRoute(route)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun setHold(hold: Boolean): Boolean {
        val call = activeTelecomCall ?: return false
        return try {
            if (hold) call.hold() else call.unhold()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun playDtmf(digit: Char) {
        val call = activeTelecomCall ?: return
        try {
            call.playDtmfTone(digit)
            call.stopDtmfTone()
        } catch (_: Throwable) {
        }
    }
}

class QuietInCallService : InCallService() {

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            QuietCallBridge.onCallStateChanged(call)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            QuietCallBridge.onCallStateChanged(call)
        }
    }

    override fun onCreate() {
        super.onCreate()
        QuietCallBridge.attachService(this)
    }

    override fun onDestroy() {
        QuietCallBridge.detachService(this)
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        call.registerCallback(callCallback)
        QuietCallBridge.onCallAdded(call)
        try {
            val launchIntent = Intent(this, InCallActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(launchIntent)
        } catch (_: Throwable) {
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        try {
            call.unregisterCallback(callCallback)
        } catch (_: Throwable) {
        }
        QuietCallBridge.onCallRemoved(call)
    }

    @Deprecated("Deprecated in API 34, still called on older APIs")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        @Suppress("DEPRECATION")
        super.onCallAudioStateChanged(audioState)
        QuietCallBridge.onAudioStateChanged(audioState)
    }
}
