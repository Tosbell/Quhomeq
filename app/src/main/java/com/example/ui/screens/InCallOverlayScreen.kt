package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import java.util.Locale
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CommunicationRepository
import com.example.model.ActiveCallPhase
import com.example.model.ActiveCallState
import com.example.model.AnswerControlStyle
import com.example.model.CallManager
import com.example.model.IncomingCallLayout
import com.example.model.PhoneCallDesign
import com.example.ui.components.CallerAvatarView
import com.example.ui.components.CommGlyph
import com.example.ui.components.CommGlyphIcon
import com.example.ui.components.DesignBackgroundLayer
import com.example.ui.components.rememberDesignIsLight
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun InCallOverlayScreen(
    callManager: CallManager,
    repository: CommunicationRepository,
    onAnswer: () -> Unit,
    onDeclineOrEnd: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onToggleRecord: () -> Unit,
    onToggleKeypad: () -> Unit,
    onPressDtmf: (Char) -> Unit,
    onPickLiveBackground: () -> Unit,
    onPickLiveAvatar: () -> Unit,
    onSwitchDesign: (String) -> Unit,
    onMinimizeToIsland: (() -> Unit)? = null,
    quickDeclineMessages: List<String> = emptyList(),
    onDeclineWithSms: (String) -> Unit = {}
) {
    val callState = callManager.activeCall ?: return
    val design = callManager.activeTheme
    val allDesigns = callManager.availableThemes
    val deviceContactPhotoUri = callManager.effectiveDevicePhotoUri

    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showQuickReplySheet by remember { mutableStateOf(false) }
    var elapsedSec by remember(callState.callId, callState.connectedAtMillis) { mutableIntStateOf(0) }

    LaunchedEffect(callState.phase, callState.connectedAtMillis) {
        val start = callState.connectedAtMillis
        if (callState.phase == ActiveCallPhase.ACTIVE && start != null) {
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - start) / 1000L).toInt().coerceAtLeast(0)
                delay(1000L)
            }
        }
    }

    val effectiveBgFile = callManager.effectiveBackgroundImageFile
    val effectiveAvatarFile = callManager.effectiveProfilePictureFile
    val hasPhotoBg = callManager.hasCustomPhotoBackground
    val effectiveDimAlpha = if (hasPhotoBg) design.backgroundDimAlpha.coerceAtLeast(0.32f) else design.backgroundDimAlpha
    val isLightBg = rememberDesignIsLight(
        repository = repository,
        mode = callManager.effectiveBackgroundMode,
        primaryColorHex = design.backgroundColorHex,
        imageFile = effectiveBgFile,
        dimAlpha = effectiveDimAlpha
    )
    val inkColor = if (isLightBg) Color(0xFF0F172A) else Color.White
    val subtleInk = inkColor.copy(alpha = 0.72f)
    val acceptColor = Color(design.primaryAccentHex)
    val declineColor = Color(design.declineAccentHex)
    val fontFamily = design.fontChoice.toFontFamily()

    val statusText = when (callState.phase) {
        ActiveCallPhase.ACTIVE -> String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60)
        else -> callState.phase.label
    }

    val pulseTransition = rememberInfiniteTransition(label = "ring_pulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (callState.phase == ActiveCallPhase.RINGING_INCOMING) 1.08f else 1.0f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "ring_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("incall_overlay_screen")
    ) {
        DesignBackgroundLayer(
            repository = repository,
            mode = callManager.effectiveBackgroundMode,
            primaryColorHex = design.backgroundColorHex,
            secondaryColorHex = design.backgroundSecondaryHex,
            imageFile = effectiveBgFile,
            dimAlpha = if (hasPhotoBg) design.backgroundDimAlpha.coerceAtLeast(0.32f) else design.backgroundDimAlpha
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with live "Customize Call" pill (change background, profile picture, or design right when a call arrives!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!callState.isLiveTelecomCall) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = inkColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "THEME PREVIEW",
                                fontFamily = fontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.2.sp,
                                color = subtleInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (onMinimizeToIsland != null) {
                        Surface(
                            onClick = onMinimizeToIsland,
                            shape = RoundedCornerShape(50),
                            color = inkColor.copy(alpha = 0.16f),
                            modifier = Modifier.testTag("incall_minimize_to_island_button")
                        ) {
                            Text(
                                text = "Minimize",
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                if (!callState.isLiveTelecomCall) {
                    Surface(
                        onClick = { showCustomizeSheet = !showCustomizeSheet },
                        shape = RoundedCornerShape(50),
                        color = inkColor.copy(alpha = if (showCustomizeSheet) 0.26f else 0.14f),
                        modifier = Modifier.testTag("incall_customize_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CommGlyphIcon(
                                glyph = CommGlyph.PALETTE,
                                tint = inkColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Style / Photo",
                                fontFamily = fontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = inkColor
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Caller Header Card based on selected IncomingCallLayout
            when (design.callLayout) {
                IncomingCallLayout.FLOATING_GLASS_CARD -> {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = inkColor.copy(alpha = if (isLightBg) 0.08f else 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, inkColor.copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp, horizontal = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.scale(ringScale)) {
                                CallerAvatarView(
                                    repository = repository,
                                    displayName = callState.displayName,
                                    customAvatarFile = effectiveAvatarFile,
                                    devicePhotoUri = deviceContactPhotoUri,
                                    shape = design.avatarShape,
                                    size = 112.dp,
                                    accentColor = acceptColor,
                                    showRing = design.showAvatarRing,
                                    modifier = Modifier.clickable { onPickLiveAvatar() }
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = callState.displayName,
                                fontFamily = fontFamily,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = callState.phoneNumber,
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = subtleInk
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = statusText,
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = acceptColor
                            )
                        }
                    }
                }

                IncomingCallLayout.POSTER_FULLBLEED -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusText.uppercase(),
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = acceptColor
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = callState.displayName,
                            fontFamily = fontFamily,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = callState.phoneNumber,
                            fontFamily = fontFamily,
                            fontSize = 15.sp,
                            color = subtleInk
                        )
                        Spacer(Modifier.height(18.dp))
                        Box(modifier = Modifier.scale(ringScale)) {
                            CallerAvatarView(
                                repository = repository,
                                displayName = callState.displayName,
                                customAvatarFile = effectiveAvatarFile,
                                devicePhotoUri = deviceContactPhotoUri,
                                shape = design.avatarShape,
                                size = 146.dp,
                                accentColor = acceptColor,
                                showRing = design.showAvatarRing,
                                modifier = Modifier.clickable { onPickLiveAvatar() }
                            )
                        }
                    }
                }

                IncomingCallLayout.MINIMAL_SPLIT -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = statusText,
                                fontFamily = fontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = acceptColor
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = callState.displayName,
                                fontFamily = fontFamily,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkColor,
                                maxLines = 2
                            )
                            Text(
                                text = callState.phoneNumber,
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = subtleInk
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        CallerAvatarView(
                            repository = repository,
                            displayName = callState.displayName,
                            customAvatarFile = effectiveAvatarFile,
                            devicePhotoUri = deviceContactPhotoUri,
                            shape = design.avatarShape,
                            size = 92.dp,
                            accentColor = acceptColor,
                            showRing = design.showAvatarRing,
                            modifier = Modifier.clickable { onPickLiveAvatar() }
                        )
                    }
                }

                IncomingCallLayout.CLASSIC_GRID -> {
                    // Matches Image 2 right screen: number at top, blue status, centered circular avatar, caller name!
                    Text(
                        text = callState.phoneNumber,
                        fontFamily = fontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 1.2.sp,
                        color = inkColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = statusText,
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF3B82F6)
                    )
                    Spacer(Modifier.height(22.dp))
                    Box(modifier = Modifier.scale(ringScale)) {
                        CallerAvatarView(
                            repository = repository,
                            displayName = callState.displayName,
                            customAvatarFile = effectiveAvatarFile,
                            devicePhotoUri = deviceContactPhotoUri,
                            shape = design.avatarShape,
                            size = 114.dp,
                            accentColor = acceptColor,
                            showRing = design.showAvatarRing,
                            modifier = Modifier.clickable { onPickLiveAvatar() }
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = callState.displayName,
                        fontFamily = fontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = inkColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (callState.dtmfDigits.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = callState.dtmfDigits,
                    fontFamily = fontFamily,
                    fontSize = 16.sp,
                    letterSpacing = 2.sp,
                    color = acceptColor
                )
            }

            Spacer(Modifier.weight(1f))

            if (callState.isKeypadOpen && callState.phase != ActiveCallPhase.RINGING_INCOMING) {
                InCallDtmfPad(
                    inkColor = inkColor,
                    onDigit = onPressDtmf
                )
                Spacer(Modifier.height(12.dp))
            } else if (callState.phase != ActiveCallPhase.RINGING_INCOMING) {
                // Signature 2x3 minimalist action grid (Image 2 right screen!)
                Column(
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        InCallActionTile(
                            glyph = if (callState.isMuted) CommGlyph.MUTE_OFF else CommGlyph.MUTE_ON,
                            label = if (callState.isMuted) "Muted" else "Mute",
                            active = callState.isMuted,
                            inkColor = inkColor,
                            accentColor = acceptColor,
                            onClick = onToggleMute,
                            tag = "incall_mute_btn"
                        )
                        InCallActionTile(
                            glyph = CommGlyph.KEYPAD,
                            label = "Keypad",
                            active = callState.isKeypadOpen,
                            inkColor = inkColor,
                            accentColor = acceptColor,
                            onClick = onToggleKeypad,
                            tag = "incall_keypad_btn"
                        )
                        InCallActionTile(
                            glyph = CommGlyph.HOLD,
                            label = if (callState.isOnHold) "Resume" else "Hold",
                            active = callState.isOnHold,
                            inkColor = inkColor,
                            accentColor = acceptColor,
                            onClick = onToggleHold,
                            tag = "incall_hold_btn"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        InCallActionTile(
                            glyph = CommGlyph.PHOTO,
                            label = "Background",
                            active = false,
                            inkColor = inkColor,
                            accentColor = acceptColor,
                            onClick = onPickLiveBackground,
                            tag = "incall_bg_btn"
                        )
                        InCallActionTile(
                            glyph = CommGlyph.ADD_CALL,
                            label = "Avatar",
                            active = false,
                            inkColor = inkColor,
                            accentColor = acceptColor,
                            onClick = onPickLiveAvatar,
                            tag = "incall_avatar_btn"
                        )
                        InCallActionTile(
                            glyph = CommGlyph.PALETTE,
                            label = "Design",
                            active = showCustomizeSheet,
                            inkColor = inkColor,
                            accentColor = acceptColor,
                            onClick = { showCustomizeSheet = true },
                            tag = "incall_design_btn"
                        )
                    }
                }
                Spacer(Modifier.height(26.dp))
            }

            // Bottom Call Controls (Incoming vs Active)
            if (callState.phase == ActiveCallPhase.RINGING_INCOMING) {
                if (quickDeclineMessages.isNotEmpty()) {
                    Surface(
                        onClick = { showQuickReplySheet = !showQuickReplySheet },
                        shape = RoundedCornerShape(50),
                        color = inkColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .padding(bottom = 14.dp)
                            .testTag("incall_quick_reply_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CommGlyphIcon(
                                glyph = CommGlyph.MESSAGE_BUBBLE,
                                tint = inkColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Decline with Quick SMS",
                                fontFamily = fontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = inkColor
                            )
                        }
                    }
                }
                if (design.answerControlStyle == AnswerControlStyle.SLIDE_TO_ANSWER) {
                    SlideToAnswerBar(
                        acceptColor = acceptColor,
                        declineColor = declineColor,
                        inkColor = inkColor,
                        onAnswer = onAnswer,
                        onDecline = onDeclineOrEnd
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 22.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(declineColor)
                                    .clickable(onClick = onDeclineOrEnd)
                                    .testTag("incall_decline_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                CommGlyphIcon(
                                    glyph = CommGlyph.END_CALL,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Decline", color = inkColor, fontSize = 13.sp, fontFamily = fontFamily)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .scale(ringScale)
                                    .clip(CircleShape)
                                    .background(acceptColor)
                                    .clickable(onClick = onAnswer)
                                    .testTag("incall_answer_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "Answer Call",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Answer", color = inkColor, fontSize = 13.sp, fontFamily = fontFamily)
                        }
                    }
                }
            } else {
                // Active Call Bottom Row: Record | Red End Call | Speaker (Image 2!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InCallActionTile(
                        glyph = CommGlyph.RECORD,
                        label = if (callState.isRecording) "Recording" else "Note",
                        active = callState.isRecording,
                        inkColor = inkColor,
                        accentColor = declineColor,
                        onClick = onToggleRecord,
                        tag = "incall_record_btn"
                    )

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(declineColor)
                            .clickable(onClick = onDeclineOrEnd)
                            .testTag("incall_end_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        CommGlyphIcon(
                            glyph = CommGlyph.END_CALL,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    InCallActionTile(
                        glyph = CommGlyph.SPEAKER,
                        label = "Speaker",
                        active = callState.isSpeakerOn,
                        inkColor = inkColor,
                        accentColor = acceptColor,
                        onClick = onToggleSpeaker,
                        tag = "incall_speaker_btn"
                    )
                }
            }
        }

        // Quick-Decline SMS Reply Sheet during incoming call
        AnimatedVisibility(
            visible = showQuickReplySheet && callState.phase == ActiveCallPhase.RINGING_INCOMING,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color(0xFF141720).copy(alpha = 0.96f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("incall_quick_reply_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Decline & Send SMS",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { showQuickReplySheet = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    quickDeclineMessages.forEachIndexed { idx, msg ->
                        Surface(
                            onClick = {
                                showQuickReplySheet = false
                                onDeclineWithSms(msg)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.10f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("incall_quick_reply_opt_$idx")
                        ) {
                            Text(
                                text = msg,
                                color = Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)
                            )
                        }
                    }
                    var customReplyDraft by remember { mutableStateOf("") }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = customReplyDraft,
                            onValueChange = { customReplyDraft = it.take(120) },
                            placeholder = {
                                Text(
                                    text = "Write a custom reply...",
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 13.sp
                                )
                            },
                            singleLine = true,
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White.copy(alpha = 0.65f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                cursorColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("incall_quick_reply_custom_input")
                        )
                        Surface(
                            onClick = {
                                val text = customReplyDraft.trim()
                                if (text.isNotEmpty()) {
                                    showQuickReplySheet = false
                                    onDeclineWithSms(text)
                                    customReplyDraft = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (customReplyDraft.isNotBlank()) acceptColor else Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("incall_quick_reply_custom_send")
                        ) {
                            Text(
                                text = "Send",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live In-Call Customizer Overlay Sheet (Background, Profile Photo, Design Switcher!)
        AnimatedVisibility(
            visible = showCustomizeSheet,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color(0xFF141720).copy(alpha = 0.96f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("incall_customize_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Customize Incoming Call",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { showCustomizeSheet = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onPickLiveBackground,
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("incall_change_bg_photo")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CommGlyphIcon(CommGlyph.PHOTO, Color.White, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Change Background", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        Surface(
                            onClick = onPickLiveAvatar,
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("incall_change_avatar_photo")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Profile Picture", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    Text("Switch Call Design", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allDesigns.forEach { d ->
                            val selected = d.id == design.id
                            Surface(
                                onClick = { onSwitchDesign(d.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) Color(d.primaryAccentHex) else Color.White.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = d.name,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InCallActionTile(
    glyph: CommGlyph,
    label: String,
    active: Boolean,
    inkColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) accentColor.copy(alpha = 0.28f) else Color.Transparent)
                .border(
                    width = if (active) 1.5.dp else 0.dp,
                    color = if (active) accentColor else Color.Transparent,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            CommGlyphIcon(
                glyph = glyph,
                tint = if (active) accentColor else inkColor,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (active) accentColor else inkColor.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

@Composable
private fun SlideToAnswerBar(
    acceptColor: Color,
    declineColor: Color,
    inkColor: Color,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    var dragX by remember { mutableFloatStateOf(0f) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(34.dp))
                .background(inkColor.copy(alpha = 0.14f))
                .border(1.dp, inkColor.copy(alpha = 0.22f), RoundedCornerShape(34.dp))
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "Slide right to answer  →",
                color = inkColor.copy(alpha = 0.85f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.Center)
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(dragX.roundToInt().coerceIn(0, 420), 0) }
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(acceptColor)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragX > 220f) onAnswer()
                                dragX = 0f
                            },
                            onDragCancel = { dragX = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                dragX = (dragX + dragAmount).coerceIn(0f, 420f)
                            }
                        )
                    }
                    .clickable(onClick = onAnswer)
                    .testTag("incall_slide_answer_thumb"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Call, contentDescription = "Slide to Answer", tint = Color.White)
            }
        }

        Surface(
            onClick = onDecline,
            shape = RoundedCornerShape(50),
            color = declineColor.copy(alpha = 0.90f),
            modifier = Modifier.testTag("incall_decline_pill")
        ) {
            Text(
                text = "Decline",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 11.dp)
            )
        }
    }
}

@Composable
private fun InCallDtmfPad(
    inkColor: Color,
    onDigit: (Char) -> Unit
) {
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9'),
        listOf('*', '0', '#')
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { ch ->
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(inkColor.copy(alpha = 0.14f))
                            .clickable { onDigit(ch) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(ch.toString(), color = inkColor, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
