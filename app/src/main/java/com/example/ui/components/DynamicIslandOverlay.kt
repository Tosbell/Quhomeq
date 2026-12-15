package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveCallPhase
import com.example.model.ChargingAlertKind
import com.example.model.DynamicIslandStyle
import com.example.model.DynamicIslandUiState
import com.example.model.FaceIdAuthState
import com.example.model.IslandActivity
import com.example.model.IslandActivityType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.bestContrastInk
import kotlinx.coroutines.delay

private val LocalIslandInk = staticCompositionLocalOf { Color.White }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIslandOverlay(
    state: DynamicIslandUiState,
    onTapIdle: () -> Unit,
    onTapPrimary: () -> Unit,
    onLongPressPrimary: () -> Unit,
    onTapSecondary: () -> Unit,
    onLongPressSecondary: () -> Unit,
    onCollapse: () -> Unit,
    onSelectActivity: (String) -> Unit,
    onDismissActivity: (String) -> Unit,
    onOpenSourceApp: (IslandActivity) -> Unit,
    onMusicTogglePlayPause: () -> Unit,
    onMusicNext: () -> Unit,
    onMusicPrevious: () -> Unit,
    onReturnToCall: () -> Unit,
    onToggleCallMute: () -> Unit,
    onToggleCallSpeaker: () -> Unit,
    onEndCall: () -> Unit,
    onStartTimerMinutes: (Int) -> Unit,
    onStartStopwatch: () -> Unit,
    onToggleTimerRunning: () -> Unit,
    onAddOneMinuteTimer: () -> Unit,
    onRecordStopwatchLap: () -> Unit,
    onStopTimer: () -> Unit,
    onOpenIslandStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isEnabled) return
    val hasAnyActivity = state.primaryActivity != null
    if (!hasAnyActivity && !state.showWhenIdle && !state.isExpanded) return

    val haptics = LocalHapticFeedback.current
    val accentColor = resolveActivityAccent(state.activeExpandedActivity ?: state.primaryActivity)
    val isLightFrost = state.style == DynamicIslandStyle.LIGHT_FROST
    val islandInk = if (isLightFrost) Color(0xFF0F172A) else Color.White
    val surfaceBg = when (state.style) {
        DynamicIslandStyle.CLASSIC_OBSIDIAN -> Color(0xFF050608)
        DynamicIslandStyle.FROST_CARBON -> Color(0xEB14171F)
        DynamicIslandStyle.ADAPTIVE_GLOW -> Color(0xFF07090F)
        DynamicIslandStyle.LIGHT_FROST -> Color(0xF0F4F6FB)
    }
    val borderBrush = when (state.style) {
        DynamicIslandStyle.ADAPTIVE_GLOW -> Brush.linearGradient(
            listOf(accentColor.copy(alpha = 0.65f), Color.White.copy(alpha = 0.14f), accentColor.copy(alpha = 0.45f))
        )
        DynamicIslandStyle.FROST_CARBON -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f))
        )
        DynamicIslandStyle.CLASSIC_OBSIDIAN -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.06f))
        )
        DynamicIslandStyle.LIGHT_FROST -> Brush.linearGradient(
            listOf(Color(0xFF0F172A).copy(alpha = 0.18f), accentColor.copy(alpha = 0.28f), Color(0xFF0F172A).copy(alpha = 0.12f))
        )
    }

    CompositionLocalProvider(LocalIslandInk provides islandInk) {
    Box(modifier = modifier.fillMaxSize()) {
        // Tap outside expanded Dynamic Island card to collapse smoothly
        if (state.isExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onCollapse
                    )
                    .testTag("dynamic_island_scrim")
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = state.topOffsetDp.dp, start = 12.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.isExpanded) {
                val cornerRadius by animateDpAsState(
                    targetValue = 32.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                    label = "expanded_corner"
                )
                Box(
                    modifier = Modifier
                        .widthIn(min = 304.dp, max = 368.dp)
                        .fillMaxWidth()
                        .shadow(elevation = 18.dp, shape = RoundedCornerShape(cornerRadius), ambientColor = accentColor.copy(alpha = 0.35f))
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(surfaceBg)
                        .border(1.dp, borderBrush, RoundedCornerShape(cornerRadius))
                        .animateContentSize(
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                        )
                        .padding(16.dp)
                        .testTag("dynamic_island_expanded_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (state.isQuickHubOpen || state.activeExpandedActivity == null) {
                            DynamicIslandQuickHubCard(
                                state = state,
                                onStartTimerMinutes = onStartTimerMinutes,
                                onStartStopwatch = onStartStopwatch,
                                onOpenIslandStudio = {
                                    onCollapse()
                                    onOpenIslandStudio()
                                },
                                onCollapse = onCollapse
                            )
                        } else {
                            ExpandedActivityBody(
                                activity = state.activeExpandedActivity!!,
                                onCollapse = onCollapse,
                                onDismissActivity = onDismissActivity,
                                onOpenSourceApp = onOpenSourceApp,
                                onMusicTogglePlayPause = onMusicTogglePlayPause,
                                onMusicNext = onMusicNext,
                                onMusicPrevious = onMusicPrevious,
                                onReturnToCall = onReturnToCall,
                                onToggleCallMute = onToggleCallMute,
                                onToggleCallSpeaker = onToggleCallSpeaker,
                                onEndCall = onEndCall,
                                onToggleTimerRunning = onToggleTimerRunning,
                                onAddOneMinuteTimer = onAddOneMinuteTimer,
                                onRecordStopwatchLap = onRecordStopwatchLap,
                                onStopTimer = onStopTimer
                            )
                        }

                        // Multi-activity switcher bar when 2+ background activities are active
                        if (state.activities.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                state.activities.take(3).forEach { act ->
                                    val selected = act.id == state.activeExpandedActivity?.id && !state.isQuickHubOpen
                                    val chipAccent = resolveActivityAccent(act)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) chipAccent.copy(alpha = 0.24f) else islandInk.copy(alpha = 0.08f))
                                            .border(
                                                1.dp,
                                                if (selected) chipAccent.copy(alpha = 0.7f) else Color.Transparent,
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable { onSelectActivity(act.id) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("dynamic_island_switch_${act.type.name.lowercase()}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(chipAccent)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = act.type.label,
                                            color = islandInk,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Compact Pill (Idle / Single / Split Dual-Activity)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val primary = state.primaryActivity
                    val targetWidth by animateDpAsState(
                        targetValue = when {
                            primary == null -> 114.dp
                            state.hasDualActivities -> 188.dp
                            primary is IslandActivity.FaceId -> 176.dp
                            else -> 220.dp
                        },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "primary_pill_width"
                    )

                    Box(
                        modifier = Modifier
                            .width(targetWidth)
                            .height(38.dp)
                            .shadow(elevation = 10.dp, shape = RoundedCornerShape(22.dp), ambientColor = accentColor.copy(alpha = 0.35f))
                            .clip(RoundedCornerShape(22.dp))
                            .background(surfaceBg)
                            .border(1.dp, borderBrush, RoundedCornerShape(22.dp))
                            .combinedClickable(
                                onClick = {
                                    if (primary == null) onTapIdle() else onTapPrimary()
                                },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (primary == null) onTapIdle() else onLongPressPrimary()
                                }
                            )
                            .padding(horizontal = 12.dp)
                            .testTag("dynamic_island_primary_pill"),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = primary,
                            contentKey = { it?.id ?: "idle" },
                            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.92f)).togetherWith(fadeOut() + scaleOut(targetScale = 0.92f)) },
                            label = "primary_pill_content"
                        ) { act ->
                            if (act == null) {
                                IdlePillContent(
                                    batteryLevel = state.batteryLevel,
                                    isCharging = state.isCharging
                                )
                            } else {
                                CompactActivityContent(activity = act, isSplit = state.hasDualActivities)
                            }
                        }
                    }

                    // Secondary detached mini-pill for simultaneous 2nd background activity (Function #8)
                    AnimatedVisibility(
                        visible = state.hasDualActivities && state.secondaryActivity != null,
                        enter = fadeIn() + scaleIn(initialScale = 0.6f),
                        exit = fadeOut() + scaleOut(targetScale = 0.6f)
                    ) {
                        val secondary = state.secondaryActivity
                        if (secondary != null) {
                            val secAccent = resolveActivityAccent(secondary)
                            val showMiniText = secondary is IslandActivity.TimerStopwatch ||
                                secondary is IslandActivity.Charging ||
                                secondary is IslandActivity.PhoneCall
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 38.dp, max = if (showMiniText) 78.dp else 44.dp)
                                    .height(38.dp)
                                    .shadow(elevation = 10.dp, shape = RoundedCornerShape(22.dp), ambientColor = secAccent.copy(alpha = 0.35f))
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(surfaceBg)
                                    .border(1.dp, secAccent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                                    .combinedClickable(
                                        onClick = onTapSecondary,
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onLongPressSecondary()
                                        }
                                    )
                                    .padding(horizontal = 9.dp)
                                    .testTag("dynamic_island_secondary_bubble"),
                                contentAlignment = Alignment.Center
                            ) {
                                SecondaryMiniBubbleContent(activity = secondary)
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun IdlePillContent(batteryLevel: Int, isCharging: Boolean) {
    val ink = LocalIslandInk.current
    val bodyFont = MaterialTheme.typography.bodyMedium.fontFamily ?: PlusJakartaSansFontFamily
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isCharging) Color(0xFF10B981) else MaterialTheme.colorScheme.primary)
            )
            Text(
                text = "QuHome",
                color = ink.copy(alpha = 0.78f),
                fontSize = 11.sp,
                fontFamily = bodyFont,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = "$batteryLevel%",
            color = if (isCharging) Color(0xFF10B981) else ink.copy(alpha = 0.68f),
            fontSize = 11.sp,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CompactActivityContent(activity: IslandActivity, isSplit: Boolean) {
    val ink = LocalIslandInk.current
    when (activity) {
        is IslandActivity.Music -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    MusicThumb(activity = activity, sizeDp = 22)
                    Text(
                        text = activity.title,
                        color = ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                AnimatedWaveformBars(
                    isActive = activity.isPlaying,
                    tint = Color(activity.accentColorHex),
                    width = 18.dp,
                    height = 14.dp
                )
            }
        }

        is IslandActivity.PhoneCall -> {
            var elapsedSec by remember(activity.connectedAtMillis, activity.phase) { mutableIntStateOf(0) }
            LaunchedEffect(activity.connectedAtMillis, activity.phase) {
                val start = activity.connectedAtMillis
                if (activity.phase == ActiveCallPhase.ACTIVE && start != null) {
                    while (true) {
                        elapsedSec = ((System.currentTimeMillis() - start) / 1000L).toInt().coerceAtLeast(0)
                        delay(1000L)
                    }
                }
            }
            val durationLabel = if (activity.phase == ActiveCallPhase.ACTIVE) {
                formatIslandDuration(elapsedSec * 1000L)
            } else {
                activity.phase.label.substringBefore(' ')
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Ongoing call",
                        tint = Color(0xFF22C55E),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = durationLabel,
                        color = Color(0xFF4ADE80),
                        fontSize = 12.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!isSplit) {
                    Text(
                        text = activity.callerName,
                        color = ink.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    )
                }
                AnimatedWaveformBars(
                    isActive = activity.phase == ActiveCallPhase.ACTIVE && !activity.isMuted,
                    tint = Color(0xFF4ADE80),
                    width = 16.dp,
                    height = 13.dp
                )
            }
        }

        is IslandActivity.Navigation -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    NavigationTurnGlyph(direction = activity.turnDirection, tint = Color(0xFF38BDF8), size = 18.dp)
                    Text(
                        text = activity.distanceText,
                        color = ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Text(
                    text = activity.etaText,
                    color = Color(0xFF0EA5E9),
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }

        is IslandActivity.TimerStopwatch -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimerRingGlyph(progress = activity.progressFraction, tint = Color(0xFFF59E0B), size = 19.dp)
                    if (!isSplit) {
                        Text(
                            text = activity.label,
                            color = ink.copy(alpha = 0.82f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = formatIslandDuration(activity.remainingOrElapsedMs),
                    color = Color(0xFFF59E0B),
                    fontSize = 13.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        is IslandActivity.Charging -> {
            val isLow = activity.alertKind == ChargingAlertKind.LOW_BATTERY
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BatteryRingGlyph(
                        percent = activity.batteryPercent,
                        isCharging = !isLow,
                        isLow = isLow,
                        size = 20.dp
                    )
                    Text(
                        text = activity.alertKind.label,
                        color = ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${activity.batteryPercent}%",
                    color = if (isLow) Color(0xFFEF4444) else Color(0xFF10B981),
                    fontSize = 12.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        is IslandActivity.FaceId -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FaceIdReticleGlyph(state = activity.state, size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = activity.state.label,
                    color = when (activity.state) {
                        FaceIdAuthState.VERIFIED -> Color(0xFF10B981)
                        FaceIdAuthState.FAILED -> Color(0xFFEF4444)
                        FaceIdAuthState.SCANNING -> Color(0xFF0EA5E9)
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        is IslandActivity.LiveActivityItem -> {
            val tint = Color(activity.accentColorHex)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiveActivityGlyph(category = activity.category, tint = tint, size = 18.dp)
                    Text(
                        text = activity.title,
                        color = ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = activity.trailingMetric,
                    color = tint,
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SecondaryMiniBubbleContent(activity: IslandActivity) {
    when (activity) {
        is IslandActivity.TimerStopwatch -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TimerRingGlyph(progress = activity.progressFraction, tint = Color(0xFFFBBF24), size = 16.dp)
            Text(
                text = formatIslandDuration(activity.remainingOrElapsedMs),
                color = Color(0xFFFBBF24),
                fontSize = 10.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        is IslandActivity.Music -> MusicThumb(activity = activity, sizeDp = 22)
        is IslandActivity.PhoneCall -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Rounded.Call, contentDescription = "Active call", tint = Color(0xFF4ADE80), modifier = Modifier.size(15.dp))
            Text("Live", color = Color(0xFF4ADE80), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        is IslandActivity.Navigation -> NavigationTurnGlyph(direction = activity.turnDirection, tint = Color(0xFF38BDF8), size = 18.dp)
        is IslandActivity.Charging -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            BatteryRingGlyph(
                percent = activity.batteryPercent,
                isCharging = activity.alertKind != ChargingAlertKind.LOW_BATTERY,
                isLow = activity.alertKind == ChargingAlertKind.LOW_BATTERY,
                size = 16.dp
            )
            Text(
                text = "${activity.batteryPercent}%",
                color = Color(0xFF34D399),
                fontSize = 10.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            )
        }
        is IslandActivity.FaceId -> FaceIdReticleGlyph(state = activity.state, size = 18.dp)
        is IslandActivity.LiveActivityItem -> LiveActivityGlyph(
            category = activity.category,
            tint = Color(activity.accentColorHex),
            size = 18.dp
        )
    }
}

@Composable
private fun MusicThumb(activity: IslandActivity.Music, sizeDp: Int) {
    val accent = Color(activity.accentColorHex)
    if (activity.albumArt != null && !activity.albumArt.isRecycled) {
        val imageBitmap = remember(activity.albumArt) { activity.albumArt.asImageBitmap() }
        Image(
            bitmap = imageBitmap,
            contentDescription = "Album artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp / 3).dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp / 3).dp))
                .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.45f)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Music playback",
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.62f).dp)
            )
        }
    }
}

@Composable
private fun DynamicIslandQuickHubCard(
    state: DynamicIslandUiState,
    onStartTimerMinutes: (Int) -> Unit,
    onStartStopwatch: () -> Unit,
    onOpenIslandStudio: () -> Unit,
    onCollapse: () -> Unit
) {
    val ink = LocalIslandInk.current
    val bodyFont = MaterialTheme.typography.titleMedium.fontFamily ?: PlusJakartaSansFontFamily
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Dynamic Island",
                    color = ink,
                    fontSize = 15.sp,
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (state.isCharging) "Battery ${state.batteryLevel}% · ${state.chargingKind.label}" else "Battery ${state.batteryLevel}% · Ready for live activities",
                    color = ink.copy(alpha = 0.68f),
                    fontSize = 11.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IslandSmallCircleButton(
                    testTag = "dynamic_island_open_studio_btn",
                    bg = ink.copy(alpha = 0.12f),
                    onClick = onOpenIslandStudio
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Dynamic Island Studio", tint = ink, modifier = Modifier.size(18.dp))
                }
                IslandSmallCircleButton(
                    testTag = "dynamic_island_close_btn",
                    bg = ink.copy(alpha = 0.12f),
                    onClick = onCollapse
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Collapse Dynamic Island", tint = ink, modifier = Modifier.size(18.dp))
                }
            }
        }

        Text(
            text = "Quick Timer & Stopwatch",
            color = ink.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(1, 5, 10).forEach { mins ->
                IslandActionPill(
                    label = "${mins}m",
                    accent = Color(0xFFF59E0B),
                    textColor = bestContrastInk(Color(0xFFF59E0B)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dynamic_island_quick_timer_${mins}m"),
                    onClick = { onStartTimerMinutes(mins) }
                )
            }
            IslandActionPill(
                label = "Stopwatch",
                accent = Color(0xFF0EA5E9),
                textColor = bestContrastInk(Color(0xFF0EA5E9)),
                modifier = Modifier
                    .weight(1.35f)
                    .testTag("dynamic_island_quick_stopwatch"),
                onClick = onStartStopwatch
            )
        }
    }
}

@Composable
private fun ExpandedActivityBody(
    activity: IslandActivity,
    onCollapse: () -> Unit,
    onDismissActivity: (String) -> Unit,
    onOpenSourceApp: (IslandActivity) -> Unit,
    onMusicTogglePlayPause: () -> Unit,
    onMusicNext: () -> Unit,
    onMusicPrevious: () -> Unit,
    onReturnToCall: () -> Unit,
    onToggleCallMute: () -> Unit,
    onToggleCallSpeaker: () -> Unit,
    onEndCall: () -> Unit,
    onToggleTimerRunning: () -> Unit,
    onAddOneMinuteTimer: () -> Unit,
    onRecordStopwatchLap: () -> Unit,
    onStopTimer: () -> Unit
) {
    val ink = LocalIslandInk.current
    when (activity) {
        is IslandActivity.Music -> {
            val accent = Color(activity.accentColorHex)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MusicThumb(activity = activity, sizeDp = 54)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activity.title,
                            color = ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activity.artist,
                            color = ink.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    AnimatedWaveformBars(isActive = activity.isPlaying, tint = accent, width = 22.dp, height = 18.dp)
                }

                if (activity.durationMs > 0L) {
                    val progress = (activity.positionMs.toFloat() / activity.durationMs.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = accent,
                            trackColor = ink.copy(alpha = 0.16f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatIslandDuration(activity.positionMs),
                                color = ink.copy(alpha = 0.6f),
                                fontSize = 10.sp,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            Text(
                                text = formatIslandDuration(activity.durationMs),
                                color = ink.copy(alpha = 0.6f),
                                fontSize = 10.sp,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IslandSmallCircleButton(
                        testTag = "dynamic_island_music_prev",
                        bg = ink.copy(alpha = 0.10f),
                        sizeDp = 44,
                        onClick = onMusicPrevious
                    ) {
                        MediaTransportGlyph(MediaControlIcon.PREVIOUS, ink, 20.dp)
                    }
                    IslandSmallCircleButton(
                        testTag = "dynamic_island_music_play_pause",
                        bg = accent,
                        sizeDp = 48,
                        onClick = onMusicTogglePlayPause
                    ) {
                        MediaTransportGlyph(
                            if (activity.isPlaying) MediaControlIcon.PAUSE else MediaControlIcon.PLAY,
                            bestContrastInk(accent),
                            22.dp
                        )
                    }
                    IslandSmallCircleButton(
                        testTag = "dynamic_island_music_next",
                        bg = ink.copy(alpha = 0.10f),
                        sizeDp = 44,
                        onClick = onMusicNext
                    ) {
                        MediaTransportGlyph(MediaControlIcon.NEXT, ink, 20.dp)
                    }
                    if (activity.sourcePackage != null || activity.contentIntent != null) {
                        IslandActionPill(
                            label = "Open",
                            accent = ink.copy(alpha = 0.14f),
                            textColor = ink,
                            onClick = { onOpenSourceApp(activity) }
                        )
                    } else {
                        IslandSmallCircleButton(
                            testTag = "dynamic_island_music_dismiss",
                            bg = ink.copy(alpha = 0.10f),
                            sizeDp = 40,
                            onClick = { onDismissActivity(activity.id) }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss player", tint = ink, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        is IslandActivity.PhoneCall -> {
            var elapsedSec by remember(activity.connectedAtMillis, activity.phase) { mutableIntStateOf(0) }
            LaunchedEffect(activity.connectedAtMillis, activity.phase) {
                val start = activity.connectedAtMillis
                if (activity.phase == ActiveCallPhase.ACTIVE && start != null) {
                    while (true) {
                        elapsedSec = ((System.currentTimeMillis() - start) / 1000L).toInt().coerceAtLeast(0)
                        delay(1000L)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "Call", tint = Color(0xFF16A34A), modifier = Modifier.size(22.dp))
                        }
                        Column {
                            Text(
                                text = activity.callerName,
                                color = ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (activity.phase == ActiveCallPhase.ACTIVE) {
                                    "Ongoing call · ${formatIslandDuration(elapsedSec * 1000L)}"
                                } else {
                                    activity.phase.label
                                },
                                color = Color(0xFF16A34A),
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    }
                    AnimatedWaveformBars(isActive = !activity.isMuted, tint = Color(0xFF16A34A), width = 22.dp, height = 16.dp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IslandActionPill(
                        label = if (activity.isMuted) "Unmute" else "Mute",
                        accent = if (activity.isMuted) Color(0xFFF59E0B) else ink.copy(alpha = 0.12f),
                        textColor = if (activity.isMuted) bestContrastInk(Color(0xFFF59E0B)) else ink,
                        modifier = Modifier.weight(1f).testTag("dynamic_island_call_mute"),
                        onClick = onToggleCallMute
                    )
                    IslandActionPill(
                        label = if (activity.isSpeakerOn) "Speaker On" else "Speaker",
                        accent = if (activity.isSpeakerOn) Color(0xFF0EA5E9) else ink.copy(alpha = 0.12f),
                        textColor = if (activity.isSpeakerOn) bestContrastInk(Color(0xFF0EA5E9)) else ink,
                        modifier = Modifier.weight(1.1f).testTag("dynamic_island_call_speaker"),
                        onClick = onToggleCallSpeaker
                    )
                    IslandActionPill(
                        label = "End",
                        accent = Color(0xFFEF4444),
                        textColor = Color.White,
                        modifier = Modifier.weight(0.8f).testTag("dynamic_island_call_end"),
                        onClick = onEndCall
                    )
                }
                IslandActionPill(
                    label = "Return to Call Controls",
                    accent = Color(0xFF16A34A),
                    textColor = Color.White,
                    modifier = Modifier.fillMaxWidth().testTag("dynamic_island_call_return"),
                    onClick = onReturnToCall
                )
            }
        }

        is IslandActivity.Navigation -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0EA5E9).copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        NavigationTurnGlyph(direction = activity.turnDirection, tint = Color(0xFF0EA5E9), size = 28.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activity.distanceText} · ${activity.turnDirection.label}",
                            color = Color(0xFF0EA5E9),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = activity.instruction,
                            color = ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activity.streetName} · ETA ${activity.etaText}",
                            color = ink.copy(alpha = 0.68f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activity.sourcePackage != null || activity.contentIntent != null) {
                        IslandActionPill(
                            label = "Open ${activity.appName}",
                            accent = Color(0xFF0EA5E9),
                            textColor = Color.White,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSourceApp(activity) }
                        )
                    }
                    IslandActionPill(
                        label = if (activity.isLiveSystem) "Collapse" else "End Preview",
                        accent = ink.copy(alpha = 0.12f),
                        textColor = ink,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (activity.isLiveSystem) onCollapse() else onDismissActivity(activity.id)
                        }
                    )
                }
            }
        }

        is IslandActivity.TimerStopwatch -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TimerRingGlyph(progress = activity.progressFraction, tint = Color(0xFFF59E0B), size = 38.dp)
                        Column {
                            Text(
                                text = activity.label,
                                color = ink.copy(alpha = 0.78f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = formatIslandDuration(activity.remainingOrElapsedMs),
                                color = Color(0xFFF59E0B),
                                fontSize = 24.sp,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (activity.isStopwatch && activity.lapCount > 0) {
                        Surface(
                            color = Color(0xFFF59E0B).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Lap ${activity.lapCount}",
                                color = Color(0xFFD97706),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activity.id.startsWith("quhome_")) {
                        IslandActionPill(
                            label = if (activity.isRunning) "Pause" else "Resume",
                            accent = Color(0xFFF59E0B),
                            textColor = Color.Black,
                            modifier = Modifier.weight(1f).testTag("dynamic_island_timer_toggle"),
                            onClick = onToggleTimerRunning
                        )
                        IslandActionPill(
                            label = if (activity.isStopwatch) "Lap" else "+1 min",
                            accent = ink.copy(alpha = 0.14f),
                            textColor = ink,
                            modifier = Modifier.weight(1f).testTag("dynamic_island_timer_secondary"),
                            onClick = {
                                if (activity.isStopwatch) onRecordStopwatchLap() else onAddOneMinuteTimer()
                            }
                        )
                        IslandActionPill(
                            label = "Stop",
                            accent = Color(0xFFEF4444).copy(alpha = 0.88f),
                            textColor = Color.White,
                            modifier = Modifier.weight(0.8f).testTag("dynamic_island_timer_stop"),
                            onClick = onStopTimer
                        )
                    } else {
                        IslandActionPill(
                            label = "Open Clock",
                            accent = Color(0xFFF59E0B),
                            textColor = Color.Black,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSourceApp(activity) }
                        )
                        IslandActionPill(
                            label = "Collapse",
                            accent = ink.copy(alpha = 0.12f),
                            textColor = ink,
                            modifier = Modifier.weight(1f),
                            onClick = onCollapse
                        )
                    }
                }
            }
        }

        is IslandActivity.Charging -> {
            val isLow = activity.alertKind == ChargingAlertKind.LOW_BATTERY
            val accent = if (isLow) Color(0xFFEF4444) else Color(0xFF10B981)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BatteryRingGlyph(percent = activity.batteryPercent, isCharging = !isLow, isLow = isLow, size = 44.dp)
                    Column {
                        Text(
                            text = activity.alertKind.label,
                            color = ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = activity.detailText,
                            color = ink.copy(alpha = 0.72f),
                            fontSize = 12.sp
                        )
                    }
                }
                Text(
                    text = "${activity.batteryPercent}%",
                    color = accent,
                    fontSize = 22.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        is IslandActivity.FaceId -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FaceIdReticleGlyph(state = activity.state, size = 54.dp)
                Text(
                    text = activity.title,
                    color = ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = activity.subtitle,
                    color = when (activity.state) {
                        FaceIdAuthState.VERIFIED -> Color(0xFF10B981)
                        FaceIdAuthState.FAILED -> Color(0xFFEF4444)
                        FaceIdAuthState.SCANNING -> Color(0xFF0EA5E9)
                    },
                    fontSize = 12.sp
                )
            }
        }

        is IslandActivity.LiveActivityItem -> {
            val accent = Color(activity.accentColorHex)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            LiveActivityGlyph(category = activity.category, tint = accent, size = 24.dp)
                        }
                        Column {
                            Text(
                                text = "${activity.appLabel} · ${activity.statusBadge}",
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = activity.title,
                                color = ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activity.subtitle,
                                color = ink.copy(alpha = 0.72f),
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        color = accent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = activity.trailingMetric,
                            color = accent,
                            fontSize = 12.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                activity.progress?.let { p ->
                    LinearProgressIndicator(
                        progress = { p.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = accent,
                        trackColor = ink.copy(alpha = 0.16f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activity.sourcePackage != null || activity.contentIntent != null) {
                        IslandActionPill(
                            label = "Open ${activity.appLabel}",
                            accent = accent,
                            textColor = bestContrastInk(accent),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSourceApp(activity) }
                        )
                    }
                    IslandActionPill(
                        label = if (activity.isLiveSystem) "Collapse" else "Dismiss",
                        accent = ink.copy(alpha = 0.12f),
                        textColor = ink,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (activity.isLiveSystem) onCollapse() else onDismissActivity(activity.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun IslandActionPill(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(accent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IslandSmallCircleButton(
    testTag: String,
    bg: Color,
    sizeDp: Int = 36,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun resolveActivityAccent(activity: IslandActivity?): Color {
    return when (activity) {
        is IslandActivity.Music -> Color(activity.accentColorHex)
        is IslandActivity.PhoneCall -> Color(0xFF22C55E)
        is IslandActivity.Navigation -> Color(0xFF38BDF8)
        is IslandActivity.TimerStopwatch -> Color(0xFFF59E0B)
        is IslandActivity.Charging -> if (activity.alertKind == ChargingAlertKind.LOW_BATTERY) Color(0xFFF87171) else Color(0xFF34D399)
        is IslandActivity.FaceId -> when (activity.state) {
            FaceIdAuthState.VERIFIED -> Color(0xFF34D399)
            FaceIdAuthState.FAILED -> Color(0xFFF87171)
            FaceIdAuthState.SCANNING -> Color(0xFF38BDF8)
        }
        is IslandActivity.LiveActivityItem -> Color(activity.accentColorHex)
        null -> Color(0xFF60A5FA)
    }
}
