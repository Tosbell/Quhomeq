package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClockHorizontalAlign
import com.example.model.ClockLayoutStyle
import com.example.model.ClockWeight
import com.example.model.LauncherPreferences
import com.example.ui.theme.ensureReadableAccent
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun ClockWeight.toFontWeight(): FontWeight = when (this) {
    ClockWeight.LIGHT -> FontWeight.Light
    ClockWeight.REGULAR -> FontWeight.Normal
    ClockWeight.MEDIUM -> FontWeight.Medium
    ClockWeight.BOLD -> FontWeight.Bold
}

/**
 * Freely movable and independently designable One UI Time & Date header.
 * Supports 5 layouts, independent Time & Date fonts/sizes/colors, custom date formats,
 * frosted card backdrop, and direct drag-to-reposition in Edit Mode.
 */
@Composable
fun OneUiHomeClockHeader(
    preferences: LauncherPreferences,
    inkColor: Color,
    nextAlarmLabel: String?,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEditMode: Boolean = false,
    canvasSizePx: IntSize = IntSize.Zero,
    clockSizePx: IntSize = IntSize.Zero,
    onCustomizeClick: (() -> Unit)? = null,
    onDragPositionChanged: ((Float, Float) -> Unit)? = null,
    onDragActiveChange: ((Boolean) -> Unit)? = null
) {
    val style = preferences.clockDateStyle
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(style.showSeconds) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val tickMs = if (style.showSeconds) 1_000L else {
                val remainder = 60_000L - (nowMillis % 60_000L)
                remainder.coerceIn(1_000L, 60_000L)
            }
            delay(tickMs)
        }
    }

    val date = remember(nowMillis) { Date(nowMillis) }
    val locale = Locale.getDefault()
    val isVerticalBig = style.layoutStyle == ClockLayoutStyle.VERTICAL_BIG
    val timePattern = remember(preferences.clock24Hour, style.showSeconds) {
        when {
            preferences.clock24Hour && style.showSeconds -> "HH:mm:ss"
            preferences.clock24Hour -> "HH:mm"
            style.showSeconds -> "h:mm:ss"
            else -> "h:mm"
        }
    }
    val timeFormat = remember(timePattern, locale) { SimpleDateFormat(timePattern, locale) }
    val hourPattern = if (preferences.clock24Hour) "HH" else "hh"
    val hourFormat = remember(hourPattern, locale) { SimpleDateFormat(hourPattern, locale) }
    val minuteFormat = remember(locale) { SimpleDateFormat("mm", locale) }
    val amPmFormat = remember(locale) { SimpleDateFormat("a", locale) }
    val dateFormat = remember(style.dateFormat.pattern, locale) {
        SimpleDateFormat(style.dateFormat.pattern, locale)
    }

    val timeText = remember(nowMillis, timeFormat, isVerticalBig) {
        if (isVerticalBig) "" else timeFormat.format(date)
    }
    val hourText = remember(nowMillis, hourFormat, isVerticalBig) {
        if (isVerticalBig) hourFormat.format(date) else ""
    }
    val minuteText = remember(nowMillis, minuteFormat, isVerticalBig) {
        if (isVerticalBig) minuteFormat.format(date) else ""
    }
    val amPmText = remember(nowMillis, preferences.clock24Hour, amPmFormat) {
        if (preferences.clock24Hour) null else amPmFormat.format(date)
    }
    val dateText = remember(nowMillis, dateFormat, preferences.showDateOnHome) {
        if (preferences.showDateOnHome) dateFormat.format(date) else ""
    }

    val resolvedTimeColor = style.timeColorHex?.let { Color(it) } ?: inkColor
    val resolvedDateColor = style.dateColorHex?.let { Color(it) } ?: inkColor.copy(alpha = 0.86f)
    val estimatedBackdrop = remember(inkColor) {
        if (inkColor.luminance() > 0.5f) Color(0xFF141820) else Color(0xFFF2F4F8)
    }
    val primaryAccent = MaterialTheme.colorScheme.primary
    val readableAccentMinute = remember(primaryAccent, estimatedBackdrop, resolvedTimeColor) {
        ensureReadableAccent(
            accent = primaryAccent,
            background = estimatedBackdrop,
            minRatio = 3.6f,
            fallbackInk = resolvedTimeColor
        )
    }
    val timeShadow = remember(resolvedTimeColor) {
        if (resolvedTimeColor.luminance() > 0.5f) {
            Shadow(color = Color.Black.copy(alpha = 0.42f), blurRadius = 6f)
        } else {
            Shadow(color = Color.White.copy(alpha = 0.24f), blurRadius = 3f)
        }
    }
    val dateShadow = remember(resolvedDateColor) {
        if (resolvedDateColor.luminance() > 0.5f) {
            Shadow(color = Color.Black.copy(alpha = 0.38f), blurRadius = 4f)
        } else {
            Shadow(color = Color.White.copy(alpha = 0.22f), blurRadius = 2.5f)
        }
    }

    val timeTextStyle = remember(style.timeFont, style.timeWeight, style.timeSizeSp, timeShadow) {
        val clamped = style.timeSizeSp.coerceIn(28, 88)
        TextStyle(
            fontFamily = style.timeFont.toFontFamily(),
            fontWeight = style.timeWeight.toFontWeight(),
            fontSize = clamped.sp,
            lineHeight = (clamped * 1.04f).sp,
            letterSpacing = (-1.2f).sp,
            shadow = timeShadow
        )
    }
    val dateTextStyle = remember(style.dateFont, style.dateSizeSp, dateShadow) {
        val clamped = style.dateSizeSp.coerceIn(11, 24)
        TextStyle(
            fontFamily = style.dateFont.toFontFamily(),
            fontWeight = FontWeight.Medium,
            fontSize = clamped.sp,
            lineHeight = (clamped * 1.3f).sp,
            shadow = dateShadow
        )
    }

    val align = when (style.horizontalAlign) {
        ClockHorizontalAlign.START -> Alignment.Start
        ClockHorizontalAlign.CENTER -> Alignment.CenterHorizontally
        ClockHorizontalAlign.END -> Alignment.End
    }
    val textAlign = when (style.horizontalAlign) {
        ClockHorizontalAlign.START -> TextAlign.Start
        ClockHorizontalAlign.CENTER -> TextAlign.Center
        ClockHorizontalAlign.END -> TextAlign.End
    }

    val dateSubtitle = remember(dateText, nextAlarmLabel) {
        if (nextAlarmLabel.isNullOrBlank()) {
            dateText
        } else {
            "$dateText  ·  $nextAlarmLabel"
        }
    }

    val latestOffsetX by rememberUpdatedState(style.offsetXFraction)
    val latestOffsetY by rememberUpdatedState(style.offsetYFraction)
    val latestCanvasSize by rememberUpdatedState(canvasSizePx)
    val latestClockSize by rememberUpdatedState(clockSizePx)
    val latestOnDrag by rememberUpdatedState(onDragPositionChanged)
    val latestOnDragActive by rememberUpdatedState(onDragActiveChange)

    val useCard = style.showBackdropCard || style.layoutStyle == ClockLayoutStyle.MINIMAL_PILL

    val dragModifier = if (isEditMode && onDragPositionChanged != null) {
        Modifier.pointerInput(isEditMode) {
            var curX = latestOffsetX
            var curY = latestOffsetY
            detectDragGestures(
                onDragStart = {
                    curX = latestOffsetX
                    curY = latestOffsetY
                    latestOnDragActive?.invoke(true)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val availW = (latestCanvasSize.width - latestClockSize.width).coerceAtLeast(120).toFloat()
                    val availH = (latestCanvasSize.height - latestClockSize.height).coerceAtLeast(160).toFloat()
                    curX = (curX + dragAmount.x / availW).coerceIn(0f, 1f)
                    curY = (curY + dragAmount.y / availH).coerceIn(0f, 1f)
                    latestOnDrag?.invoke(curX, curY)
                },
                onDragEnd = { latestOnDragActive?.invoke(false) },
                onDragCancel = { latestOnDragActive?.invoke(false) }
            )
        }
    } else {
        Modifier
    }

    @Composable
    fun TimeBlock() {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    if (isEditMode && onCustomizeClick != null) onCustomizeClick() else onClockClick()
                }
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .testTag("home_clock_tap")
        ) {
            if (style.layoutStyle == ClockLayoutStyle.VERTICAL_BIG) {
                Column(horizontalAlignment = align) {
                    Text(text = hourText, style = timeTextStyle, color = resolvedTimeColor)
                    Text(
                        text = minuteText,
                        style = timeTextStyle,
                        color = style.timeColorHex?.let { Color(it) } ?: readableAccentMinute
                    )
                }
            } else {
                Text(
                    text = timeText,
                    style = timeTextStyle,
                    color = resolvedTimeColor,
                    textAlign = textAlign
                )
            }
            if (amPmText != null) {
                Text(
                    text = amPmText,
                    style = dateTextStyle.copy(fontSize = (style.dateSizeSp.coerceIn(11, 20)).sp),
                    color = resolvedTimeColor.copy(alpha = 0.78f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }

    @Composable
    fun DateBlock() {
        if (preferences.showDateOnHome) {
            Text(
                text = dateSubtitle,
                style = dateTextStyle,
                color = resolvedDateColor,
                textAlign = textAlign,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        if (isEditMode && onCustomizeClick != null) onCustomizeClick() else onDateClick()
                    }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("home_date_tap")
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = when {
            useCard -> MaterialTheme.colorScheme.surface.copy(alpha = 0.42f)
            isEditMode -> MaterialTheme.colorScheme.surface.copy(alpha = 0.28f)
            else -> Color.Transparent
        },
        border = when {
            isEditMode -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
            useCard -> BorderStroke(1.dp, inkColor.copy(alpha = 0.16f))
            else -> null
        },
        modifier = modifier
            .then(dragModifier)
            .testTag("home_clock_header")
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (useCard || isEditMode) 14.dp else 4.dp,
                vertical = if (useCard || isEditMode) 10.dp else 4.dp
            ),
            horizontalAlignment = align,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            when (style.layoutStyle) {
                ClockLayoutStyle.DATE_ABOVE -> {
                    DateBlock()
                    TimeBlock()
                }
                ClockLayoutStyle.SIDE_BY_SIDE -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TimeBlock()
                        if (preferences.showDateOnHome) {
                            Box(
                                modifier = Modifier
                                    .size(width = 1.5.dp, height = (style.timeSizeSp * 0.6f).dp)
                                    .background(resolvedDateColor.copy(alpha = 0.35f))
                            )
                            DateBlock()
                        }
                    }
                }
                ClockLayoutStyle.STACKED,
                ClockLayoutStyle.VERTICAL_BIG,
                ClockLayoutStyle.MINIMAL_PILL -> {
                    TimeBlock()
                    DateBlock()
                }
            }

            if (isEditMode && onCustomizeClick != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f))
                        .clickable(onClick = onCustomizeClick)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("home_clock_style_pill")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Style clock and date",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Drag to move · Tap to style",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}
