package com.example

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LauncherRepository
import com.example.model.ActiveCallPhase
import com.example.model.LauncherPreferences
import com.example.ui.components.rememberDesignIsLight
import com.example.ui.screens.InCallOverlayScreen
import com.example.ui.theme.QuietHomeTheme
import com.example.viewmodel.CommunicationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full-screen lock-screen-capable Activity launched automatically by QuietInCallService
 * whenever a real incoming or outgoing cellular call arrives while QuHome is the Default Phone App.
 */
class InCallActivity : ComponentActivity() {

    private val commViewModel: CommunicationViewModel by viewModels()

    private lateinit var liveBgPicker: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var liveAvatarPicker: ActivityResultLauncher<PickVisualMediaRequest>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        liveBgPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) commViewModel.updateActiveCallBackgroundFromUri(uri)
        }
        liveAvatarPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) commViewModel.updateActiveCallAvatarFromUri(uri)
        }

        setContent {
            val launcherPreferences by produceState(initialValue = LauncherPreferences()) {
                value = withContext(Dispatchers.IO) {
                    try {
                        LauncherRepository(this@InCallActivity).loadPreferences()
                    } catch (_: Throwable) {
                        LauncherPreferences()
                    }
                }
            }
            val callManager by commViewModel.callManager.collectAsStateWithLifecycle()
            val activeCall = callManager.activeCall

            LaunchedEffect(activeCall) {
                if (activeCall == null || activeCall.phase == ActiveCallPhase.ENDED) {
                    finish()
                }
            }

            QuietHomeTheme(preferences = launcherPreferences) {
                val activeTheme = callManager.activeTheme
                val isLightCallScreen = rememberDesignIsLight(
                    repository = commViewModel.repository,
                    mode = callManager.effectiveBackgroundMode,
                    primaryColorHex = activeTheme.backgroundColorHex,
                    imageFile = callManager.effectiveBackgroundImageFile,
                    dimAlpha = if (callManager.hasCustomPhotoBackground) {
                        activeTheme.backgroundDimAlpha.coerceAtLeast(0.32f)
                    } else {
                        activeTheme.backgroundDimAlpha
                    }
                )
                val view = LocalView.current
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = isLightCallScreen
                    controller.isAppearanceLightNavigationBars = isLightCallScreen
                }

                if (activeCall != null) {
                    InCallOverlayScreen(
                        callManager = callManager,
                        repository = commViewModel.repository,
                        onAnswer = commViewModel::answerActiveCall,
                        onDeclineOrEnd = commViewModel::declineOrEndActiveCall,
                        onToggleMute = commViewModel::toggleCallMute,
                        onToggleSpeaker = commViewModel::toggleCallSpeaker,
                        onToggleHold = commViewModel::toggleCallHold,
                        onToggleRecord = commViewModel::toggleCallRecord,
                        onToggleKeypad = commViewModel::toggleCallKeypad,
                        onPressDtmf = commViewModel::pressCallDtmf,
                        onPickLiveBackground = {
                            try {
                                liveBgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } catch (_: Throwable) {
                            }
                        },
                        onPickLiveAvatar = {
                            try {
                                liveAvatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } catch (_: Throwable) {
                            }
                        },
                        onSwitchDesign = commViewModel::switchActiveCallDesign
                    )
                }
            }
        }
    }
}
