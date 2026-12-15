package com.example.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import com.example.data.CuratedWallpaperCache
import com.example.model.CuratedWallpapers
import com.example.model.HomeDesignTheme
import com.example.model.WallpaperMode
import com.example.ui.theme.LocalPerformanceProfile
import java.util.Calendar
import kotlinx.coroutines.delay

/**
 * Memory-safe curated wallpaper renderer using RGB_565 downscaled decoding via CuratedWallpaperCache.
 * Prevents Inspiration Wall & Home RAM spikes on 2-4 GB budget phones.
 */
@Composable
fun CuratedWallpaperImage(
    @DrawableRes drawableResId: Int,
    contentDescription: String,
    maxEdgePx: Int = 480,
    fallbackColor: Color = Color(0xFF101520),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val perf = LocalPerformanceProfile.current
    val effectiveMaxEdge = maxEdgePx.coerceAtMost(perf.maxWallpaperEdgePx)
    val useRgb565 = perf.useRgb565Wallpapers

    val cached = remember(drawableResId, effectiveMaxEdge, useRgb565) {
        CuratedWallpaperCache.peekCuratedBitmap(drawableResId, effectiveMaxEdge, useRgb565)
    }
    val bitmap by produceState(
        initialValue = cached,
        key1 = drawableResId,
        key2 = effectiveMaxEdge,
        key3 = useRgb565
    ) {
        if (value == null) {
            value = CuratedWallpaperCache.loadCuratedBitmap(context, drawableResId, effectiveMaxEdge, useRgb565)
        }
    }

    val bmp = bitmap
    if (bmp != null && !bmp.isRecycled) {
        val imgBmp = remember(bmp) { bmp.asImageBitmap() }
        Image(
            bitmap = imgBmp,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(fallbackColor))
    }
}

@Composable
private fun TimeOfDayAtmosphericOverlay(enabled: Boolean) {
    if (!enabled) return
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val brush = remember(hour) {
        when (hour) {
            in 5..8 -> Brush.verticalGradient(
                listOf(Color(0xFFFFB074).copy(alpha = 0.16f), Color(0xFF5D6FA8).copy(alpha = 0.08f))
            )
            in 9..16 -> Brush.verticalGradient(
                listOf(Color(0xFF6EC6FF).copy(alpha = 0.09f), Color.Transparent)
            )
            in 17..20 -> Brush.verticalGradient(
                listOf(Color(0xFFF97316).copy(alpha = 0.15f), Color(0xFF3B1D5A).copy(alpha = 0.16f))
            )
            else -> Brush.verticalGradient(
                listOf(Color(0xFF0A1026).copy(alpha = 0.24f), Color(0xFF1E293B).copy(alpha = 0.14f))
            )
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush)
    )
}

@Composable
fun MinimalistThemeBackdrop(
    theme: HomeDesignTheme,
    isDark: Boolean,
    wallpaperMode: WallpaperMode = WallpaperMode.THEME_ARTWORK,
    wallpaperBitmap: Bitmap? = null,
    curatedWallpaperId: String? = null,
    wallpaperDimAlpha: Float = 0.24f,
    wallpaperBlurDp: Float = 0f,
    systemWallpaperIsBright: Boolean = false,
    timeOfDayTintEnabled: Boolean = false,
    parallaxOffsetFraction: Float = 0.5f,
    parallaxEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val perf = LocalPerformanceProfile.current

    val effectiveParallax = parallaxEnabled && perf.allowWallpaperParallax
    val effectiveTimeTint = timeOfDayTintEnabled && perf.allowTimeOfDayTint
    val allowHardwareBlur = perf.allowRealTimeBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val parallaxMod = if (effectiveParallax) {
        Modifier.graphicsLayer {
            val clamped = parallaxOffsetFraction.coerceIn(0f, 1f)
            scaleX = 1.08f
            scaleY = 1.08f
            translationX = -(clamped - 0.5f) * size.width * 0.065f
        }
    } else {
        Modifier
    }

    if (wallpaperMode == WallpaperMode.SYSTEM_TRANSPARENT) {
        val scrimColor = if (!isDark && systemWallpaperIsBright) {
            Color.White.copy(alpha = (wallpaperDimAlpha * 0.28f).coerceIn(0f, 0.25f))
        } else {
            Color.Black.copy(alpha = (wallpaperDimAlpha * 0.36f).coerceIn(0f, 0.36f))
        }
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(scrimColor)
        ) {
            TimeOfDayAtmosphericOverlay(effectiveTimeTint)
        }
        return
    }

    if (wallpaperMode == WallpaperMode.CUSTOM_PHOTO && wallpaperBitmap != null) {
        val needsDiskPreBlur = !allowHardwareBlur && wallpaperBlurDp > 0.5f
        val displayBitmap by produceState(
            initialValue = wallpaperBitmap,
            key1 = wallpaperBitmap,
            key2 = (wallpaperBlurDp * 2f).toInt(),
            key3 = needsDiskPreBlur
        ) {
            if (needsDiskPreBlur) {
                delay(60L)
                val tag = "custom_${wallpaperBitmap.width}x${wallpaperBitmap.height}_${wallpaperBitmap.generationId}"
                value = CuratedWallpaperCache.loadOrCreateDiskBlurredBitmap(
                    context = context,
                    cacheTag = tag,
                    radiusDp = wallpaperBlurDp,
                    sourceBitmapProvider = { wallpaperBitmap }
                ) ?: wallpaperBitmap
            } else {
                value = wallpaperBitmap
            }
        }
        val imageBitmap = remember(displayBitmap) { displayBitmap.asImageBitmap() }
        val blurMod = if (allowHardwareBlur && wallpaperBlurDp > 0.5f) {
            Modifier.blur(wallpaperBlurDp.dp)
        } else {
            Modifier
        }
        val photoScrim = if (!isDark && wallpaperDimAlpha < 0.16f) {
            Color.White.copy(alpha = (wallpaperDimAlpha * 0.55f).coerceIn(0f, 0.12f))
        } else {
            Color.Black.copy(alpha = wallpaperDimAlpha.coerceIn(0f, 0.85f))
        }
        Box(modifier = modifier.fillMaxSize()) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Personal wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(parallaxMod)
                    .then(blurMod)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(photoScrim)
            )
            TimeOfDayAtmosphericOverlay(effectiveTimeTint)
        }
        return
    }

    val curatedWallpaper = remember(curatedWallpaperId) {
        CuratedWallpapers.findById(curatedWallpaperId)
    }
    if (curatedWallpaper != null) {
        val needsDiskPreBlur = !allowHardwareBlur && wallpaperBlurDp > 0.5f
        val initialCurated = remember(curatedWallpaper.drawableResId, perf.maxWallpaperEdgePx, perf.useRgb565Wallpapers) {
            CuratedWallpaperCache.peekCuratedBitmap(
                curatedWallpaper.drawableResId,
                perf.maxWallpaperEdgePx,
                perf.useRgb565Wallpapers
            )
        }
        val curatedBitmap by produceState(
            initialValue = initialCurated,
            key1 = curatedWallpaper.id,
            key2 = (wallpaperBlurDp * 2f).toInt(),
            key3 = needsDiskPreBlur to perf.maxWallpaperEdgePx
        ) {
            value = if (needsDiskPreBlur) {
                CuratedWallpaperCache.loadOrCreateDiskBlurredBitmap(
                    context = context,
                    cacheTag = "curated_${curatedWallpaper.id}",
                    radiusDp = wallpaperBlurDp,
                    sourceBitmapProvider = {
                        CuratedWallpaperCache.loadCuratedBitmap(
                            context = context,
                            resId = curatedWallpaper.drawableResId,
                            maxEdgePx = 420,
                            useRgb565 = true
                        )
                    }
                )
            } else {
                CuratedWallpaperCache.loadCuratedBitmap(
                    context = context,
                    resId = curatedWallpaper.drawableResId,
                    maxEdgePx = perf.maxWallpaperEdgePx,
                    useRgb565 = perf.useRgb565Wallpapers
                )
            }
        }

        val blurMod = if (allowHardwareBlur && wallpaperBlurDp > 0.5f) {
            Modifier.blur(wallpaperBlurDp.dp)
        } else {
            Modifier
        }
        val scrim = if (!curatedWallpaper.isDark) {
            Color.White.copy(alpha = (wallpaperDimAlpha * 0.55f).coerceIn(0f, 0.45f))
        } else {
            Color.Black.copy(alpha = wallpaperDimAlpha.coerceIn(0f, 0.72f))
        }
        val fallbackBg = Color(curatedWallpaper.paletteHex.firstOrNull() ?: 0xFF101828)
        Box(modifier = modifier.fillMaxSize().background(fallbackBg)) {
            val bmp = curatedBitmap
            if (bmp != null && !bmp.isRecycled) {
                val imgBmp = remember(bmp) { bmp.asImageBitmap() }
                Image(
                    bitmap = imgBmp,
                    contentDescription = curatedWallpaper.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(parallaxMod)
                        .then(blurMod)
                )
            }
            if (scrim.alpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scrim)
                )
            }
            TimeOfDayAtmosphericOverlay(effectiveTimeTint)
        }
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(parallaxMod)
            .drawWithCache {
                val w = size.width
                val h = size.height
                when (theme) {
                    HomeDesignTheme.ONE_UI_CLEAN -> {
                        val bg = if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF101928), Color(0xFF0A0E16), Color(0xFF080A0F)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFFE6F0FF), Color(0xFFF4F7FC), Color(0xFFFAFBFE)))
                        }
                        val orb = if (isDark) Color(0xFF28559A).copy(alpha = 0.22f) else Color(0xFF0381FE).copy(alpha = 0.08f)
                        onDrawBehind {
                            drawRect(brush = bg)
                            drawCircle(color = orb, radius = w * 0.58f, center = Offset(w * 0.88f, h * 0.16f))
                        }
                    }
                    HomeDesignTheme.OLED_MINIMAL -> {
                        val bg = if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF050608), Color(0xFF000000)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFFF6F7F9), Color(0xFFECEEF2)))
                        }
                        onDrawBehind { drawRect(brush = bg) }
                    }
                    HomeDesignTheme.FROST_GLASS -> {
                        val sky = if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF314964), Color(0xFF1A2736), Color(0xFF0C1219)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFFD5E3F0), Color(0xFFBACBDC), Color(0xFF93A7BC)))
                        }
                        val ridge = Path().apply {
                            moveTo(0f, h * 0.56f)
                            cubicTo(w * 0.30f, h * 0.48f, w * 0.68f, h * 0.60f, w, h * 0.52f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        val ridgeColor = (if (isDark) Color(0xFF0B1118) else Color(0xFF5D7287)).copy(alpha = 0.42f)
                        onDrawBehind {
                            drawRect(brush = sky)
                            drawPath(ridge, ridgeColor)
                        }
                    }
                    HomeDesignTheme.WARM_PAPER -> {
                        val bg = if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF1C1915), Color(0xFF13110E)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFFFAF7F0), Color(0xFFF2ECE0), Color(0xFFEBE4D4)))
                        }
                        val glow = if (isDark) Color(0xFFE9C46A).copy(alpha = 0.08f) else Color(0xFFD99A4E).copy(alpha = 0.10f)
                        onDrawBehind {
                            drawRect(brush = bg)
                            drawCircle(color = glow, radius = w * 0.42f, center = Offset(w * 0.78f, h * 0.22f))
                        }
                    }
                    HomeDesignTheme.BOTANICAL_MIST -> {
                        val bg = if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF131D17), Color(0xFF0C120F)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFFEBF2ED), Color(0xFFE0EAE3), Color(0xFFD5E3DA)))
                        }
                        val leaf = Path().apply {
                            moveTo(w * 0.78f, h * 0.92f)
                            cubicTo(w * 0.48f, h * 0.74f, w * 0.54f, h * 0.42f, w * 0.88f, h * 0.36f)
                            cubicTo(w * 0.96f, h * 0.60f, w * 0.90f, h * 0.82f, w * 0.78f, h * 0.92f)
                            close()
                        }
                        val leafColor = (if (isDark) Color(0xFF6B9876) else Color(0xFF5E8A68)).copy(alpha = 0.16f)
                        onDrawBehind {
                            drawRect(brush = bg)
                            drawPath(leaf, leafColor)
                        }
                    }
                    HomeDesignTheme.SWISS_POSTER -> {
                        val bg = if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF1B1E24), Color(0xFF111318)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFFF3EFEA), Color(0xFFE6E0D8)))
                        }
                        val accentOrb = Color(0xFFE07A5F).copy(alpha = if (isDark) 0.16f else 0.18f)
                        val lineColor = (if (isDark) Color.White else Color.Black).copy(alpha = 0.06f)
                        onDrawBehind {
                            drawRect(brush = bg)
                            drawLine(lineColor, Offset(w * 0.24f, 0f), Offset(w * 0.24f, h), strokeWidth = 1.5f)
                            drawCircle(accentOrb, radius = w * 0.24f, center = Offset(w * 0.80f, h * 0.20f))
                        }
                    }
                }
            }
    )
    TimeOfDayAtmosphericOverlay(timeOfDayTintEnabled)
    }
}
