package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

enum class CommGlyph {
    KEYPAD,
    BACKSPACE,
    PERSON_ADD,
    VOICEMAIL,
    MUTE_OFF,
    MUTE_ON,
    SPEAKER,
    VIDEO,
    HOLD,
    RECORD,
    END_CALL,
    ADD_CALL,
    PALETTE,
    PHOTO,
    MESSAGE_BUBBLE,
    RECENTS_CLOCK
}

@Composable
fun CommGlyphIcon(
    glyph: CommGlyph,
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthFactor: Float = 0.085f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (minOf(w, h) * strokeWidthFactor).coerceAtLeast(1.8f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (glyph) {
            CommGlyph.KEYPAD -> {
                val r = minOf(w, h) * 0.085f
                val xs = listOf(0.24f, 0.50f, 0.76f)
                val ys = listOf(0.20f, 0.45f, 0.70f)
                for (x in xs) {
                    for (y in ys) {
                        drawCircle(tint, radius = r, center = Offset(w * x, h * y))
                    }
                }
                drawCircle(tint, radius = r, center = Offset(w * 0.50f, h * 0.90f))
            }

            CommGlyph.BACKSPACE -> {
                val p = Path().apply {
                    moveTo(w * 0.34f, h * 0.24f)
                    lineTo(w * 0.88f, h * 0.24f)
                    lineTo(w * 0.88f, h * 0.76f)
                    lineTo(w * 0.34f, h * 0.76f)
                    lineTo(w * 0.14f, h * 0.50f)
                    close()
                }
                drawPath(p, color = tint, style = stroke)
                drawLine(tint, Offset(w * 0.48f, h * 0.38f), Offset(w * 0.72f, h * 0.62f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.38f), Offset(w * 0.48f, h * 0.62f), sw, StrokeCap.Round)
            }

            CommGlyph.PERSON_ADD -> {
                drawCircle(tint, radius = w * 0.17f, center = Offset(w * 0.42f, h * 0.31f), style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.14f, h * 0.82f)
                    quadraticTo(w * 0.14f, h * 0.56f, w * 0.42f, h * 0.56f)
                    quadraticTo(w * 0.70f, h * 0.56f, w * 0.70f, h * 0.82f)
                }
                drawPath(body, tint, style = stroke)
                drawLine(tint, Offset(w * 0.78f, h * 0.32f), Offset(w * 0.78f, h * 0.54f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.67f, h * 0.43f), Offset(w * 0.89f, h * 0.43f), sw, StrokeCap.Round)
            }

            CommGlyph.VOICEMAIL -> {
                val r = w * 0.17f
                drawCircle(tint, r, Offset(w * 0.28f, h * 0.52f), style = stroke)
                drawCircle(tint, r, Offset(w * 0.72f, h * 0.52f), style = stroke)
                drawLine(tint, Offset(w * 0.28f, h * 0.52f + r), Offset(w * 0.72f, h * 0.52f + r), sw, StrokeCap.Round)
            }

            CommGlyph.MUTE_OFF, CommGlyph.MUTE_ON -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.36f, h * 0.14f),
                    size = Size(w * 0.28f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke
                )
                val arc = Path().apply {
                    moveTo(w * 0.24f, h * 0.48f)
                    quadraticTo(w * 0.24f, h * 0.72f, w * 0.50f, h * 0.72f)
                    quadraticTo(w * 0.76f, h * 0.72f, w * 0.76f, h * 0.48f)
                }
                drawPath(arc, tint, style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.72f), Offset(w * 0.50f, h * 0.88f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.88f), Offset(w * 0.66f, h * 0.88f), sw, StrokeCap.Round)
                if (glyph == CommGlyph.MUTE_OFF) {
                    drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.18f), sw * 1.05f, StrokeCap.Round)
                }
            }

            CommGlyph.SPEAKER -> {
                val body = Path().apply {
                    moveTo(w * 0.16f, h * 0.38f)
                    lineTo(w * 0.34f, h * 0.38f)
                    lineTo(w * 0.56f, h * 0.20f)
                    lineTo(w * 0.56f, h * 0.80f)
                    lineTo(w * 0.34f, h * 0.62f)
                    lineTo(w * 0.16f, h * 0.62f)
                    close()
                }
                drawPath(body, tint, style = stroke)
                val wave1 = Path().apply {
                    moveTo(w * 0.68f, h * 0.36f)
                    quadraticTo(w * 0.78f, h * 0.50f, w * 0.68f, h * 0.64f)
                }
                val wave2 = Path().apply {
                    moveTo(w * 0.79f, h * 0.26f)
                    quadraticTo(w * 0.92f, h * 0.50f, w * 0.79f, h * 0.74f)
                }
                drawPath(wave1, tint, style = stroke)
                drawPath(wave2, tint, style = stroke)
            }

            CommGlyph.VIDEO -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.26f),
                    size = Size(w * 0.52f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = stroke
                )
                val lens = Path().apply {
                    moveTo(w * 0.66f, h * 0.42f)
                    lineTo(w * 0.88f, h * 0.30f)
                    lineTo(w * 0.88f, h * 0.70f)
                    lineTo(w * 0.66f, h * 0.58f)
                    close()
                }
                drawPath(lens, tint, style = stroke)
            }

            CommGlyph.HOLD -> {
                drawLine(tint, Offset(w * 0.36f, h * 0.22f), Offset(w * 0.36f, h * 0.78f), sw * 1.4f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.64f, h * 0.22f), Offset(w * 0.64f, h * 0.78f), sw * 1.4f, StrokeCap.Round)
            }

            CommGlyph.RECORD -> {
                drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawCircle(tint, radius = w * 0.15f, center = Offset(w * 0.5f, h * 0.5f))
            }

            CommGlyph.END_CALL -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.58f)
                    quadraticTo(w * 0.50f, h * 0.26f, w * 0.86f, h * 0.58f)
                }
                drawPath(p, tint, style = Stroke(width = sw * 1.8f, cap = StrokeCap.Round))
                drawCircle(tint, radius = sw * 1.0f, center = Offset(w * 0.18f, h * 0.60f))
                drawCircle(tint, radius = sw * 1.0f, center = Offset(w * 0.82f, h * 0.60f))
            }

            CommGlyph.ADD_CALL -> {
                drawCircle(tint, radius = w * 0.16f, center = Offset(w * 0.38f, h * 0.34f), style = stroke)
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.78f)
                    quadraticTo(w * 0.14f, h * 0.56f, w * 0.38f, h * 0.56f)
                    quadraticTo(w * 0.62f, h * 0.56f, w * 0.62f, h * 0.78f)
                }
                drawPath(p, tint, style = stroke)
                drawLine(tint, Offset(w * 0.76f, h * 0.28f), Offset(w * 0.76f, h * 0.56f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.62f, h * 0.42f), Offset(w * 0.90f, h * 0.42f), sw, StrokeCap.Round)
            }

            CommGlyph.PALETTE -> {
                drawCircle(tint, radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.36f, h * 0.40f))
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.52f, h * 0.32f))
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.66f, h * 0.44f))
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.58f, h * 0.64f))
            }

            CommGlyph.PHOTO -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.18f),
                    size = Size(w * 0.72f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = stroke
                )
                drawCircle(tint, radius = w * 0.07f, center = Offset(w * 0.34f, h * 0.38f))
                val mtn = Path().apply {
                    moveTo(w * 0.20f, h * 0.74f)
                    lineTo(w * 0.44f, h * 0.52f)
                    lineTo(w * 0.58f, h * 0.65f)
                    lineTo(w * 0.72f, h * 0.48f)
                    lineTo(w * 0.84f, h * 0.74f)
                }
                drawPath(mtn, tint, style = stroke)
            }

            CommGlyph.MESSAGE_BUBBLE -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.18f),
                    size = Size(w * 0.72f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = stroke
                )
                val tail = Path().apply {
                    moveTo(w * 0.32f, h * 0.72f)
                    lineTo(w * 0.22f, h * 0.86f)
                    lineTo(w * 0.46f, h * 0.72f)
                }
                drawPath(tail, tint, style = stroke)
                drawCircle(tint, w * 0.045f, Offset(w * 0.36f, h * 0.45f))
                drawCircle(tint, w * 0.045f, Offset(w * 0.50f, h * 0.45f))
                drawCircle(tint, w * 0.045f, Offset(w * 0.64f, h * 0.45f))
            }

            CommGlyph.RECENTS_CLOCK -> {
                drawCircle(tint, radius = w * 0.37f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.52f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.67f, h * 0.60f), sw, StrokeCap.Round)
            }
        }
    }
}
