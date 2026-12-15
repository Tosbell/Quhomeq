package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.FaceIdAuthState
import com.example.model.LiveActivityCategory
import com.example.model.NavigationTurnDirection
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class MediaControlIcon { PREVIOUS, PLAY, PAUSE, NEXT }

fun formatIslandDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

@Composable
fun AnimatedWaveformBars(
    isActive: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 4,
    width: Dp = 20.dp,
    height: Dp = 16.dp
) {
    val transition = rememberInfiniteTransition(label = "island_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier.size(width = width, height = height)) {
        val gap = size.width * 0.14f
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        for (i in 0 until barCount) {
            val fraction = if (isActive) {
                val wave = abs(sin(phase + i * 1.15f))
                (0.28f + 0.72f * wave).coerceIn(0.25f, 1f)
            } else {
                0.26f
            }
            val barH = size.height * fraction
            val left = i * (barW + gap)
            val top = (size.height - barH) / 2f
            drawRoundRect(
                color = tint,
                topLeft = Offset(left, top),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
fun FaceIdReticleGlyph(
    state: FaceIdAuthState,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "face_id_scan")
    val scanLineProgress by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_y"
    )

    val tint = when (state) {
        FaceIdAuthState.SCANNING -> Color(0xFF38BDF8)
        FaceIdAuthState.VERIFIED -> Color(0xFF34D399)
        FaceIdAuthState.FAILED -> Color(0xFFF87171)
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.095f).coerceAtLeast(1.8f)
        val corner = w * 0.24f
        val pad = stroke

        // 4 corner brackets
        val brackets = Path().apply {
            // Top-left
            moveTo(pad, pad + corner); lineTo(pad, pad); lineTo(pad + corner, pad)
            // Top-right
            moveTo(w - pad - corner, pad); lineTo(w - pad, pad); lineTo(w - pad, pad + corner)
            // Bottom-left
            moveTo(pad, h - pad - corner); lineTo(pad, h - pad); lineTo(pad + corner, h - pad)
            // Bottom-right
            moveTo(w - pad - corner, h - pad); lineTo(w - pad, h - pad); lineTo(w - pad, h - pad - corner)
        }
        drawPath(
            path = brackets,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        when (state) {
            FaceIdAuthState.SCANNING -> {
                // Minimalist face eyes + smile + scanning beam
                drawCircle(tint, radius = stroke * 0.65f, center = Offset(w * 0.37f, h * 0.40f))
                drawCircle(tint, radius = stroke * 0.65f, center = Offset(w * 0.63f, h * 0.40f))
                val smile = Path().apply {
                    moveTo(w * 0.36f, h * 0.62f)
                    quadraticTo(w * 0.50f, h * 0.74f, w * 0.64f, h * 0.62f)
                }
                drawPath(smile, tint, style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round))
                val scanY = h * scanLineProgress
                drawLine(
                    color = tint.copy(alpha = 0.85f),
                    start = Offset(w * 0.16f, scanY),
                    end = Offset(w * 0.84f, scanY),
                    strokeWidth = stroke * 0.8f,
                    cap = StrokeCap.Round
                )
            }
            FaceIdAuthState.VERIFIED -> {
                val check = Path().apply {
                    moveTo(w * 0.28f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.68f)
                    lineTo(w * 0.74f, h * 0.34f)
                }
                drawPath(
                    check,
                    tint,
                    style = Stroke(width = stroke * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            FaceIdAuthState.FAILED -> {
                drawLine(tint, Offset(w * 0.33f, h * 0.33f), Offset(w * 0.67f, h * 0.67f), stroke * 1.1f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.67f, h * 0.33f), Offset(w * 0.33f, h * 0.67f), stroke * 1.1f, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun NavigationTurnGlyph(
    direction: NavigationTurnDirection,
    tint: Color,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.13f).coerceAtLeast(2.2f)
        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (direction) {
            NavigationTurnDirection.LEFT, NavigationTurnDirection.SLIGHT_LEFT -> {
                val p = Path().apply {
                    moveTo(w * 0.68f, h * 0.84f)
                    lineTo(w * 0.68f, h * 0.42f)
                    lineTo(w * 0.26f, h * 0.42f)
                    moveTo(w * 0.44f, h * 0.22f)
                    lineTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.44f, h * 0.62f)
                }
                drawPath(p, tint, style = style)
            }
            NavigationTurnDirection.RIGHT, NavigationTurnDirection.SLIGHT_RIGHT -> {
                val p = Path().apply {
                    moveTo(w * 0.32f, h * 0.84f)
                    lineTo(w * 0.32f, h * 0.42f)
                    lineTo(w * 0.74f, h * 0.42f)
                    moveTo(w * 0.56f, h * 0.22f)
                    lineTo(w * 0.76f, h * 0.42f)
                    lineTo(w * 0.56f, h * 0.62f)
                }
                drawPath(p, tint, style = style)
            }
            NavigationTurnDirection.UTURN -> {
                val p = Path().apply {
                    moveTo(w * 0.68f, h * 0.84f)
                    lineTo(w * 0.68f, h * 0.36f)
                    quadraticTo(w * 0.68f, h * 0.16f, w * 0.50f, h * 0.16f)
                    quadraticTo(w * 0.32f, h * 0.16f, w * 0.32f, h * 0.36f)
                    lineTo(w * 0.32f, h * 0.70f)
                    moveTo(w * 0.18f, h * 0.56f)
                    lineTo(w * 0.32f, h * 0.72f)
                    lineTo(w * 0.46f, h * 0.56f)
                }
                drawPath(p, tint, style = style)
            }
            NavigationTurnDirection.ROUNDABOUT -> {
                drawCircle(tint, radius = w * 0.22f, center = Offset(w * 0.50f, h * 0.46f), style = style)
                drawLine(tint, Offset(w * 0.50f, h * 0.86f), Offset(w * 0.50f, h * 0.68f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.46f), Offset(w * 0.86f, h * 0.46f), stroke, StrokeCap.Round)
            }
            NavigationTurnDirection.ARRIVE -> {
                drawCircle(tint, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.40f), style = style)
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.40f))
                drawLine(tint, Offset(w * 0.50f, h * 0.64f), Offset(w * 0.50f, h * 0.86f), stroke, StrokeCap.Round)
            }
            NavigationTurnDirection.STRAIGHT -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.84f)
                    lineTo(w * 0.50f, h * 0.20f)
                    moveTo(w * 0.28f, h * 0.40f)
                    lineTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.72f, h * 0.40f)
                }
                drawPath(p, tint, style = style)
            }
        }
    }
}

@Composable
fun BatteryRingGlyph(
    percent: Int,
    isCharging: Boolean,
    isLow: Boolean,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val ringColor = when {
        isLow -> Color(0xFFF87171)
        isCharging || percent >= 80 -> Color(0xFF34D399)
        else -> Color(0xFFFBBF24)
    }
    Canvas(modifier = modifier.size(size)) {
        val stroke = (this.size.width * 0.12f).coerceAtLeast(2.2f)
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        drawArc(
            color = ringColor.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = (percent.coerceIn(0, 100) / 100f) * 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Lightning bolt inside ring
        val w = this.size.width
        val h = this.size.height
        val bolt = Path().apply {
            moveTo(w * 0.54f, h * 0.24f)
            lineTo(w * 0.37f, h * 0.53f)
            lineTo(w * 0.50f, h * 0.53f)
            lineTo(w * 0.45f, h * 0.77f)
            lineTo(w * 0.64f, h * 0.46f)
            lineTo(w * 0.51f, h * 0.46f)
            close()
        }
        drawPath(bolt, color = ringColor)
    }
}

@Composable
fun TimerRingGlyph(
    progress: Float,
    tint: Color,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = (this.size.width * 0.13f).coerceAtLeast(2.2f)
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        drawArc(
            color = tint.copy(alpha = 0.24f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = tint,
            startAngle = -90f,
            sweepAngle = (progress.coerceIn(0f, 1f)) * 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        drawLine(tint, Offset(cx, cy), Offset(cx, cy - this.size.height * 0.22f), stroke * 0.85f, StrokeCap.Round)
        drawLine(tint, Offset(cx, cy), Offset(cx + this.size.width * 0.15f, cy + this.size.height * 0.08f), stroke * 0.85f, StrokeCap.Round)
    }
}

@Composable
fun LiveActivityGlyph(
    category: LiveActivityCategory,
    tint: Color,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.11f).coerceAtLeast(1.8f)
        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (category) {
            LiveActivityCategory.FOOD_DELIVERY -> {
                // Cloche / delivery bag icon
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.30f),
                    size = Size(w * 0.68f, h * 0.68f),
                    style = style
                )
                drawLine(tint, Offset(w * 0.12f, h * 0.72f), Offset(w * 0.88f, h * 0.72f), stroke, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.24f))
            }
            LiveActivityCategory.RIDE_HAILING -> {
                // Car silhouette
                val body = Path().apply {
                    moveTo(w * 0.16f, h * 0.66f)
                    lineTo(w * 0.22f, h * 0.38f)
                    lineTo(w * 0.78f, h * 0.38f)
                    lineTo(w * 0.84f, h * 0.66f)
                    close()
                }
                drawPath(body, tint, style = style)
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.30f, h * 0.74f))
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.70f, h * 0.74f))
            }
            LiveActivityCategory.FLIGHT -> {
                // Minimalist airplane
                val plane = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.58f, h * 0.44f)
                    lineTo(w * 0.86f, h * 0.56f)
                    lineTo(w * 0.86f, h * 0.64f)
                    lineTo(w * 0.58f, h * 0.58f)
                    lineTo(w * 0.56f, h * 0.78f)
                    lineTo(w * 0.68f, h * 0.86f)
                    lineTo(w * 0.50f, h * 0.82f)
                    lineTo(w * 0.32f, h * 0.86f)
                    lineTo(w * 0.44f, h * 0.78f)
                    lineTo(w * 0.42f, h * 0.58f)
                    lineTo(w * 0.14f, h * 0.64f)
                    lineTo(w * 0.14f, h * 0.56f)
                    lineTo(w * 0.42f, h * 0.44f)
                    close()
                }
                drawPath(plane, color = tint)
            }
            LiveActivityCategory.SPORTS -> {
                // Stadium / trophy circle
                drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f), style = style)
                drawLine(tint, Offset(w * 0.24f, h * 0.50f), Offset(w * 0.76f, h * 0.50f), stroke * 0.8f, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.50f))
            }
            LiveActivityCategory.GENERAL -> {
                drawCircle(tint.copy(alpha = 0.28f), radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(tint, radius = w * 0.18f, center = Offset(w * 0.50f, h * 0.50f))
            }
        }
    }
}

@Composable
fun MediaTransportGlyph(
    icon: MediaControlIcon,
    tint: Color,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        when (icon) {
            MediaControlIcon.PLAY -> {
                val p = Path().apply {
                    moveTo(w * 0.28f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.82f)
                    close()
                }
                drawPath(p, color = tint)
            }
            MediaControlIcon.PAUSE -> {
                val bw = w * 0.22f
                val bh = h * 0.64f
                drawRoundRect(tint, Offset(w * 0.22f, h * 0.18f), Size(bw, bh), CornerRadius(bw / 2f, bw / 2f))
                drawRoundRect(tint, Offset(w * 0.56f, h * 0.18f), Size(bw, bh), CornerRadius(bw / 2f, bw / 2f))
            }
            MediaControlIcon.NEXT -> {
                val p = Path().apply {
                    moveTo(w * 0.20f, h * 0.22f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.20f, h * 0.78f)
                    close()
                }
                drawPath(p, color = tint)
                drawRoundRect(tint, Offset(w * 0.70f, h * 0.22f), Size(w * 0.13f, h * 0.56f), CornerRadius(4f, 4f))
            }
            MediaControlIcon.PREVIOUS -> {
                val p = Path().apply {
                    moveTo(w * 0.80f, h * 0.22f)
                    lineTo(w * 0.36f, h * 0.50f)
                    lineTo(w * 0.80f, h * 0.78f)
                    close()
                }
                drawPath(p, color = tint)
                drawRoundRect(tint, Offset(w * 0.17f, h * 0.22f), Size(w * 0.13f, h * 0.56f), CornerRadius(4f, 4f))
            }
        }
    }
}
