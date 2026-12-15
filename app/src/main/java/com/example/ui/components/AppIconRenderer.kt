package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.StrokeJoin
import com.example.data.AppRepository
import com.example.model.BuiltInIconGlyph
import com.example.model.BuiltInSuiteApps
import com.example.model.CustomAppIconSpec
import com.example.model.IconPackStyle
import com.example.model.IconShape
import com.example.model.InstalledApp
import com.example.ui.theme.LocalQuietSemanticColors
import com.example.ui.theme.bestContrastInk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Provided once near the root so dozens of visible AppIconAvatars share a single
 * icon-pack generation observer instead of attaching per-icon StateFlow collectors.
 */
val LocalIconPackGeneration = staticCompositionLocalOf { 0 }

private val IconSquircleShape: Shape = RoundedCornerShape(percent = 32)
private val IconRoundedSquareShape: Shape = RoundedCornerShape(10.dp)
private val IconPebbleShape: Shape = RoundedCornerShape(
    topStartPercent = 42,
    topEndPercent = 20,
    bottomStartPercent = 20,
    bottomEndPercent = 42
)

private val DarkMonochromeColorFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.82f, 0f, 0f, 0f, 52f,
            0f, 0.82f, 0f, 0f, 52f,
            0f, 0f, 0.82f, 0f, 54f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

fun IconShape.toComposeShape(): Shape = when (this) {
    IconShape.SQUIRCLE -> IconSquircleShape
    IconShape.CIRCLE -> CircleShape
    IconShape.ROUNDED_SQUARE -> IconRoundedSquareShape
    IconShape.PEBBLE -> IconPebbleShape
}

@Composable
fun AppIconAvatar(
    app: InstalledApp,
    appRepository: AppRepository,
    style: IconPackStyle,
    shape: IconShape,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    customIcon: CustomAppIconSpec? = null
) {
    val hasCustomVisual = customIcon != null && (
        customIcon.customImageFile != null ||
            customIcon.glyph != BuiltInIconGlyph.NONE ||
            customIcon.tintHex != null ||
            customIcon.containerHex != null
        )
    if (style == IconPackStyle.TEXT_ONLY && !hasCustomVisual) {
        // Minimalist editorial dot marker for pure distraction-free mode
        Box(
            modifier = modifier.size(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
            )
        }
        return
    }

    val useExternal = style == IconPackStyle.EXTERNAL_PACK
    val monochrome = style == IconPackStyle.MONOCHROME_INK ||
        style == IconPackStyle.MINIMAL_ADAPTIVE ||
        style == IconPackStyle.ACCENT_TINT
    val isFrostedGlass = style == IconPackStyle.FROSTED_GLASS &&
        com.example.ui.theme.LocalPerformanceProfile.current.allowFrostedGlassEffects
    val isPastelTone = style == IconPackStyle.PASTEL_TONE
    val isAccentTint = style == IconPackStyle.ACCENT_TINT
    val customImageFile = customIcon?.customImageFile
    val isBuiltInSuite = BuiltInSuiteApps.destinationForPackage(app.packageName) != null
    val iconPackGen = LocalIconPackGeneration.current
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.45f

    val customPhotoBitmap: Bitmap? = if (customImageFile != null) {
        val cachedCustomPhoto = remember(customImageFile) {
            appRepository.peekCustomAppIconBitmap(customImageFile)
        }
        val loaded by produceState<Bitmap?>(
            initialValue = cachedCustomPhoto,
            key1 = customImageFile
        ) {
            if (cachedCustomPhoto != null && !cachedCustomPhoto.isRecycled) {
                value = cachedCustomPhoto
            } else {
                value = withContext(Dispatchers.IO) {
                    appRepository.loadCustomAppIconBitmap(customImageFile)
                }
            }
        }
        loaded
    } else {
        null
    }

    val activeGlyph = customIcon?.glyph ?: BuiltInIconGlyph.NONE
    val needsStandardIcon = customImageFile == null && activeGlyph == BuiltInIconGlyph.NONE && !isBuiltInSuite
    val bitmap: Bitmap? = if (needsStandardIcon) {
        val cachedAppBitmap = remember(app.componentKey, style, iconPackGen, isDarkSurface) {
            appRepository.peekAppBitmap(
                app = app,
                useExternalPack = useExternal,
                monochrome = monochrome,
                onDarkSurface = isDarkSurface
            )
        }
        val loaded by produceState<Bitmap?>(
            initialValue = cachedAppBitmap,
            app.componentKey,
            style,
            iconPackGen,
            isDarkSurface
        ) {
            if (cachedAppBitmap != null && !cachedAppBitmap.isRecycled) {
                value = cachedAppBitmap
            } else {
                value = withContext(Dispatchers.IO) {
                    appRepository.getAppBitmap(
                        app = app,
                        useExternalPack = useExternal,
                        monochrome = monochrome,
                        onDarkSurface = isDarkSurface
                    )
                }
            }
        }
        loaded
    } else {
        null
    }

    val composeShape = shape.toComposeShape()
    val tintColor = customIcon?.tintHex?.let { Color(it) } ?: when {
        isAccentTint -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val containerColor = customIcon?.containerHex?.let { Color(it) } ?: when {
        activeGlyph != BuiltInIconGlyph.NONE ->
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
        isFrostedGlass -> MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkSurface) 0.42f else 0.68f)
        isPastelTone -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDarkSurface) 0.72f else 0.88f)
        isAccentTint -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
        style == IconPackStyle.MINIMAL_ADAPTIVE -> MaterialTheme.colorScheme.surfaceVariant
        style == IconPackStyle.MONOCHROME_INK ->
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDarkSurface) 0.84f else 0.58f)
        else -> Color.Transparent
    }
    val hasBorder = monochrome || isFrostedGlass || isPastelTone || customIcon?.containerHex != null || activeGlyph != BuiltInIconGlyph.NONE
    val borderColor = when {
        isFrostedGlass -> Color.White.copy(alpha = if (isDarkSurface) 0.34f else 0.72f)
        isAccentTint -> MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
        isPastelTone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = if (isDarkSurface && monochrome) 0.75f else 0.6f)
    }
    val darkMonochromeFilter = if (
        customIcon?.tintHex == null &&
        style == IconPackStyle.MONOCHROME_INK &&
        isDarkSurface
    ) {
        DarkMonochromeColorFilter
    } else {
        null
    }
    val pastelColorFilter = remember(isPastelTone) {
        if (!isPastelTone) null
        else ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(0.55f) }
        )
    }
    val accentTintFilter = remember(isAccentTint, tintColor) {
        if (!isAccentTint) null
        else ColorFilter.tint(tintColor, blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(composeShape)
            .background(containerColor)
            .then(
                if (hasBorder) {
                    Modifier.border(
                        width = if (isFrostedGlass) 1.dp else 0.75.dp,
                        color = borderColor,
                        shape = composeShape
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            customPhotoBitmap != null && !customPhotoBitmap.isRecycled -> {
                Image(
                    bitmap = remember(customPhotoBitmap) { customPhotoBitmap.asImageBitmap() },
                    contentDescription = app.displayLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            activeGlyph != BuiltInIconGlyph.NONE -> {
                BuiltInIconGlyphCanvas(
                    glyph = activeGlyph,
                    tint = tintColor,
                    monogramChar = app.displayLabel.take(1).uppercase(),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding((size.value * 0.22f).coerceAtLeast(5f).dp)
                )
            }
            isBuiltInSuite -> {
                val semanticColors = LocalQuietSemanticColors.current
                val (suiteGlyph, suiteBg, suiteFg) = when (app.packageName) {
                    BuiltInSuiteApps.PHONE_PACKAGE -> {
                        val bg = semanticColors.success
                        Triple(BuiltInIconGlyph.PHONE, bg, bestContrastInk(bg))
                    }
                    BuiltInSuiteApps.MESSAGES_PACKAGE -> {
                        val bg = MaterialTheme.colorScheme.primary
                        Triple(BuiltInIconGlyph.MESSAGE, bg, bestContrastInk(bg))
                    }
                    else -> {
                        val bg = semanticColors.info
                        Triple(BuiltInIconGlyph.HOME, bg, bestContrastInk(bg))
                    }
                }
                val finalBg = when {
                    style == IconPackStyle.MINIMAL_ADAPTIVE || isAccentTint -> MaterialTheme.colorScheme.primaryContainer
                    isFrostedGlass -> Color.Transparent
                    isPastelTone -> suiteBg.copy(alpha = 0.28f)
                    monochrome -> Color.Transparent
                    else -> suiteBg
                }
                val finalFg = when {
                    style == IconPackStyle.MINIMAL_ADAPTIVE || isAccentTint -> MaterialTheme.colorScheme.onPrimaryContainer
                    isFrostedGlass -> MaterialTheme.colorScheme.onSurface
                    isPastelTone -> suiteBg
                    monochrome -> tintColor
                    else -> suiteFg
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(finalBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (app.packageName == BuiltInSuiteApps.CONTACTS_PACKAGE) {
                        CommGlyphIcon(
                            glyph = CommGlyph.PERSON_ADD,
                            tint = finalFg,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding((size.value * 0.22f).coerceAtLeast(5f).dp)
                        )
                    } else {
                        BuiltInIconGlyphCanvas(
                            glyph = suiteGlyph,
                            tint = finalFg,
                            monogramChar = app.displayLabel.take(1).uppercase(),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding((size.value * 0.22f).coerceAtLeast(5f).dp)
                        )
                    }
                }
            }
            bitmap != null && !bitmap.isRecycled -> {
                val isAlphaMasked = remember(bitmap) { appRepository.peekHasTransparentBorder(bitmap) }
                Image(
                    bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                    contentDescription = app.displayLabel,
                    contentScale = ContentScale.Crop,
                    colorFilter = when {
                        customIcon?.tintHex != null -> ColorFilter.tint(tintColor)
                        isAccentTint && isAlphaMasked -> ColorFilter.tint(tintColor)
                        isAccentTint -> accentTintFilter
                        isPastelTone -> pastelColorFilter
                        style == IconPackStyle.MINIMAL_ADAPTIVE && isAlphaMasked -> ColorFilter.tint(tintColor)
                        darkMonochromeFilter != null && !isAlphaMasked -> darkMonochromeFilter
                        else -> null
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            when {
                                (style == IconPackStyle.MINIMAL_ADAPTIVE || isAccentTint) && isAlphaMasked -> Modifier.padding(6.dp)
                                isFrostedGlass || isPastelTone -> Modifier.padding(4.dp).clip(composeShape)
                                else -> Modifier
                            }
                        )
                )
            }
            else -> {
                Text(
                    text = app.displayLabel.take(1).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tintColor
                )
            }
        }
    }
}

@Composable
fun BuiltInIconGlyphCanvas(
    glyph: BuiltInIconGlyph,
    tint: Color,
    monogramChar: String = "A",
    modifier: Modifier = Modifier
) {
    if (glyph == BuiltInIconGlyph.MONOGRAM) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = monogramChar.ifBlank { "A" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint
            )
        }
        return
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = size.minDimension
        val strokeW = (s * 0.11f).coerceAtLeast(1.8f)
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (glyph) {
            BuiltInIconGlyph.NONE, BuiltInIconGlyph.MONOGRAM -> Unit
            BuiltInIconGlyph.PHONE -> {
                val path = Path().apply {
                    moveTo(w * 0.25f, h * 0.16f)
                    lineTo(w * 0.40f, h * 0.16f)
                    lineTo(w * 0.46f, h * 0.34f)
                    lineTo(w * 0.36f, h * 0.44f)
                    cubicTo(w * 0.42f, h * 0.56f, w * 0.48f, h * 0.62f, w * 0.60f, h * 0.68f)
                    lineTo(w * 0.70f, h * 0.58f)
                    lineTo(w * 0.86f, h * 0.64f)
                    lineTo(w * 0.86f, h * 0.80f)
                    cubicTo(w * 0.86f, h * 0.86f, w * 0.78f, h * 0.88f, w * 0.70f, h * 0.86f)
                    cubicTo(w * 0.38f, h * 0.80f, w * 0.18f, h * 0.56f, w * 0.16f, h * 0.28f)
                    cubicTo(w * 0.15f, h * 0.20f, w * 0.19f, h * 0.16f, w * 0.25f, h * 0.16f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            BuiltInIconGlyph.MESSAGE -> {
                val path = Path().apply {
                    moveTo(w * 0.16f, h * 0.22f)
                    lineTo(w * 0.84f, h * 0.22f)
                    lineTo(w * 0.84f, h * 0.68f)
                    lineTo(w * 0.44f, h * 0.68f)
                    lineTo(w * 0.24f, h * 0.84f)
                    lineTo(w * 0.24f, h * 0.68f)
                    lineTo(w * 0.16f, h * 0.68f)
                    close()
                }
                drawPath(path, tint, style = stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.40f), Offset(w * 0.68f, h * 0.40f), strokeW, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.52f), Offset(w * 0.56f, h * 0.52f), strokeW, StrokeCap.Round)
            }
            BuiltInIconGlyph.CAMERA -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.28f),
                    size = Size(w * 0.76f, h * 0.54f),
                    cornerRadius = CornerRadius(s * 0.12f, s * 0.12f),
                    style = stroke
                )
                val topPath = Path().apply {
                    moveTo(w * 0.34f, h * 0.28f)
                    lineTo(w * 0.40f, h * 0.18f)
                    lineTo(w * 0.60f, h * 0.18f)
                    lineTo(w * 0.66f, h * 0.28f)
                }
                drawPath(topPath, tint, style = stroke)
                drawCircle(tint, radius = s * 0.15f, center = Offset(w * 0.50f, h * 0.55f), style = stroke)
            }
            BuiltInIconGlyph.MUSIC -> {
                val stemX1 = w * 0.38f
                val stemX2 = w * 0.74f
                drawLine(tint, Offset(stemX1, h * 0.24f), Offset(stemX2, h * 0.18f), strokeW * 1.2f, StrokeCap.Round)
                drawLine(tint, Offset(stemX1, h * 0.24f), Offset(stemX1, h * 0.72f), strokeW, StrokeCap.Round)
                drawLine(tint, Offset(stemX2, h * 0.18f), Offset(stemX2, h * 0.66f), strokeW, StrokeCap.Round)
                drawCircle(tint, radius = s * 0.11f, center = Offset(w * 0.30f, h * 0.74f))
                drawCircle(tint, radius = s * 0.11f, center = Offset(w * 0.66f, h * 0.68f))
            }
            BuiltInIconGlyph.BOOK -> {
                val path = Path().apply {
                    moveTo(w * 0.50f, h * 0.24f)
                    lineTo(w * 0.14f, h * 0.18f)
                    lineTo(w * 0.14f, h * 0.74f)
                    lineTo(w * 0.50f, h * 0.82f)
                    lineTo(w * 0.86f, h * 0.74f)
                    lineTo(w * 0.86f, h * 0.18f)
                    close()
                }
                drawPath(path, tint, style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.24f), Offset(w * 0.50f, h * 0.82f), strokeW, StrokeCap.Round)
            }
            BuiltInIconGlyph.COMPASS -> {
                drawCircle(tint, radius = s * 0.38f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                val needle = Path().apply {
                    moveTo(w * 0.64f, h * 0.36f)
                    lineTo(w * 0.56f, h * 0.56f)
                    lineTo(w * 0.36f, h * 0.64f)
                    lineTo(w * 0.44f, h * 0.44f)
                    close()
                }
                drawPath(needle, tint, style = stroke)
            }
            BuiltInIconGlyph.TERMINAL -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.18f),
                    size = Size(w * 0.76f, h * 0.64f),
                    cornerRadius = CornerRadius(s * 0.12f, s * 0.12f),
                    style = stroke
                )
                val chevron = Path().apply {
                    moveTo(w * 0.28f, h * 0.38f)
                    lineTo(w * 0.44f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.62f)
                }
                drawPath(chevron, tint, style = stroke)
                drawLine(tint, Offset(w * 0.52f, h * 0.62f), Offset(w * 0.72f, h * 0.62f), strokeW, StrokeCap.Round)
            }
            BuiltInIconGlyph.CALENDAR -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.22f),
                    size = Size(w * 0.68f, h * 0.62f),
                    cornerRadius = CornerRadius(s * 0.10f, s * 0.10f),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.16f, h * 0.40f), Offset(w * 0.84f, h * 0.40f), strokeW)
                drawLine(tint, Offset(w * 0.34f, h * 0.14f), Offset(w * 0.34f, h * 0.28f), strokeW, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.14f), Offset(w * 0.66f, h * 0.28f), strokeW, StrokeCap.Round)
            }
            BuiltInIconGlyph.LOCK -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.84f, h * 0.25f)
                    lineTo(w * 0.84f, h * 0.54f)
                    cubicTo(w * 0.84f, h * 0.74f, w * 0.67f, h * 0.86f, w * 0.5f, h * 0.90f)
                    cubicTo(w * 0.33f, h * 0.86f, w * 0.16f, h * 0.74f, w * 0.16f, h * 0.54f)
                    lineTo(w * 0.16f, h * 0.25f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            BuiltInIconGlyph.WALLET -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.24f),
                    size = Size(w * 0.72f, h * 0.54f),
                    cornerRadius = CornerRadius(s * 0.11f, s * 0.11f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.58f, h * 0.43f),
                    size = Size(w * 0.28f, h * 0.16f),
                    cornerRadius = CornerRadius(s * 0.06f, s * 0.06f),
                    style = stroke
                )
                drawCircle(tint, radius = s * 0.045f, center = Offset(w * 0.68f, h * 0.51f))
            }
            BuiltInIconGlyph.HEART -> {
                val path = Path().apply {
                    moveTo(w * 0.50f, h * 0.82f)
                    cubicTo(w * 0.18f, h * 0.62f, w * 0.14f, h * 0.36f, w * 0.28f, h * 0.24f)
                    cubicTo(w * 0.38f, h * 0.16f, w * 0.47f, h * 0.24f, w * 0.50f, h * 0.34f)
                    cubicTo(w * 0.53f, h * 0.24f, w * 0.62f, h * 0.16f, w * 0.72f, h * 0.24f)
                    cubicTo(w * 0.86f, h * 0.36f, w * 0.82f, h * 0.62f, w * 0.50f, h * 0.82f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            BuiltInIconGlyph.STAR -> {
                val cx = w * 0.5f
                val cy = h * 0.52f
                val outer = s * 0.38f
                val inner = s * 0.17f
                val path = Path()
                for (i in 0 until 10) {
                    val angle = (-Math.PI / 2.0) + i * (Math.PI / 5.0)
                    val r = if (i % 2 == 0) outer else inner
                    val px = cx + (kotlin.math.cos(angle) * r).toFloat()
                    val py = cy + (kotlin.math.sin(angle) * r).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, tint, style = stroke)
            }
            BuiltInIconGlyph.BOLT -> {
                val path = Path().apply {
                    moveTo(w * 0.56f, h * 0.14f)
                    lineTo(w * 0.24f, h * 0.54f)
                    lineTo(w * 0.48f, h * 0.54f)
                    lineTo(w * 0.44f, h * 0.86f)
                    lineTo(w * 0.76f, h * 0.46f)
                    lineTo(w * 0.52f, h * 0.46f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            BuiltInIconGlyph.LEAF -> {
                val path = Path().apply {
                    moveTo(w * 0.24f, h * 0.76f)
                    cubicTo(w * 0.20f, h * 0.36f, w * 0.44f, h * 0.16f, w * 0.82f, h * 0.18f)
                    cubicTo(w * 0.82f, h * 0.56f, w * 0.62f, h * 0.80f, w * 0.24f, h * 0.76f)
                    close()
                }
                drawPath(path, tint, style = stroke)
                drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.58f, h * 0.42f), strokeW, StrokeCap.Round)
            }
            BuiltInIconGlyph.GLOBE -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val r = s * 0.37f
                drawCircle(tint, radius = r, center = Offset(cx, cy), style = stroke)
                drawLine(tint, Offset(cx - r, cy), Offset(cx + r, cy), strokeW * 0.85f)
                drawOval(
                    color = tint,
                    topLeft = Offset(cx - r * 0.48f, cy - r),
                    size = Size(r * 0.96f, r * 2f),
                    style = stroke
                )
            }
            BuiltInIconGlyph.HOME -> {
                val path = Path().apply {
                    moveTo(w * 0.16f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.84f, h * 0.46f)
                    lineTo(w * 0.84f, h * 0.82f)
                    lineTo(w * 0.20f, h * 0.82f)
                    lineTo(w * 0.20f, h * 0.46f)
                }
                drawPath(path, tint, style = stroke)
            }
        }
    }
}

