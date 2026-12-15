package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CommunicationRepository
import com.example.model.CallerAvatarShape
import com.example.model.DesignBackgroundMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun rememberCommImageBitmap(
    repository: CommunicationRepository,
    localFile: String?,
    contentUri: String? = null
): Bitmap? {
    val cached = remember(localFile, contentUri) {
        repository.peekImage(localFile) ?: repository.peekImage(contentUri)
    }
    val bmp by produceState<Bitmap?>(initialValue = cached, localFile, contentUri) {
        if (cached != null && !cached.isRecycled) {
            value = cached
        } else {
            value = withContext(Dispatchers.IO) {
                repository.loadLocalImage(localFile) ?: repository.loadContentUriImage(contentUri)
            }
        }
    }
    return bmp?.takeIf { !it.isRecycled }
}

/**
 * Evaluates whether text placed over a communication design backdrop should use dark ink (true)
 * or light ink (false), inspecting real custom photo luminance when a photo background is active.
 */
@Composable
fun rememberDesignIsLight(
    repository: CommunicationRepository,
    mode: DesignBackgroundMode,
    primaryColorHex: Long,
    imageFile: String?,
    dimAlpha: Float
): Boolean {
    val usesPhoto = (mode == DesignBackgroundMode.CUSTOM_PHOTO || !imageFile.isNullOrBlank()) && !imageFile.isNullOrBlank()
    val cachedLum = remember(imageFile, usesPhoto) {
        if (usesPhoto) repository.peekImageLuminance(imageFile) else null
    }
    val photoLum by produceState<Float?>(initialValue = cachedLum, imageFile, usesPhoto) {
        value = if (!usesPhoto) {
            null
        } else if (cachedLum != null) {
            cachedLum
        } else {
            repository.getLocalImageLuminance(imageFile)
        }
    }
    return if (usesPhoto) {
        val raw = photoLum ?: 0.35f
        val effectiveLum = raw * (1f - dimAlpha.coerceIn(0f, 0.85f) * 0.88f)
        effectiveLum > 0.58f
    } else {
        Color(primaryColorHex).luminance() > 0.52f
    }
}

@Composable
fun DesignBackgroundLayer(
    repository: CommunicationRepository,
    mode: DesignBackgroundMode,
    primaryColorHex: Long,
    secondaryColorHex: Long,
    imageFile: String?,
    dimAlpha: Float,
    modifier: Modifier = Modifier
) {
    val primary = Color(primaryColorHex)
    val secondary = Color(secondaryColorHex)
    val photoBmp = if (mode == DesignBackgroundMode.CUSTOM_PHOTO || !imageFile.isNullOrBlank()) {
        rememberCommImageBitmap(repository, localFile = imageFile)
    } else null

    Box(modifier = modifier.fillMaxSize()) {
        when {
            photoBmp != null && (mode == DesignBackgroundMode.CUSTOM_PHOTO || !imageFile.isNullOrBlank()) -> {
                Image(
                    bitmap = remember(photoBmp) { photoBmp.asImageBitmap() },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = dimAlpha.coerceIn(0f, 0.85f)))
                )
            }
            mode == DesignBackgroundMode.GRADIENT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(primary, secondary)
                            )
                        )
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(primary)
                )
            }
        }
    }
}

private val CallerSquircleShape: Shape = RoundedCornerShape(percent = 30)
private val CallerRoundedCardShape: Shape = RoundedCornerShape(22.dp)
private val WHITESPACE_REGEX = Regex("\\s+")

fun CallerAvatarShape.toComposeShape(): Shape = when (this) {
    CallerAvatarShape.CIRCLE -> CircleShape
    CallerAvatarShape.SQUIRCLE -> CallerSquircleShape
    CallerAvatarShape.ROUNDED_CARD -> CallerRoundedCardShape
}

@Composable
fun CallerAvatarView(
    repository: CommunicationRepository,
    displayName: String,
    customAvatarFile: String?,
    devicePhotoUri: String?,
    shape: CallerAvatarShape,
    size: Dp,
    accentColor: Color,
    showRing: Boolean,
    modifier: Modifier = Modifier
) {
    val bmp = rememberCommImageBitmap(repository, localFile = customAvatarFile, contentUri = devicePhotoUri)
    val composeShape = shape.toComposeShape()
    val initials = remember(displayName) {
        displayName.trim()
            .split(WHITESPACE_REGEX)
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1).uppercase() }
            .ifBlank { "?" }
    }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showRing) {
                    Modifier
                        .border(2.5.dp, accentColor.copy(alpha = 0.72f), composeShape)
                        .padding(4.dp)
                } else Modifier
            )
            .clip(composeShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.30f),
                        accentColor.copy(alpha = 0.14f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = remember(bmp) { bmp.asImageBitmap() },
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                fontSize = (size.value * 0.34f).sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

/**
 * Draws the asymmetric Modychat-style curved header wave that cleanly transitions
 * from a rich dark/tinted header into the conversation/list sheet below.
 */
@Composable
fun CurvedWaveBackdrop(
    headerColor: Color,
    sheetColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val waveRadius = 34.dp.toPx().coerceAtMost(h * 0.35f)
            val sheetPath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h - waveRadius)
                quadraticTo(0f, h - waveRadius * 2f, waveRadius, h - waveRadius * 2f)
                lineTo(w - waveRadius, h - waveRadius * 2f)
                quadraticTo(w, h - waveRadius * 2f, w, h - waveRadius * 3f)
                lineTo(w, h)
                close()
            }
            onDrawBehind {
                drawRect(color = headerColor)
                drawPath(sheetPath, color = sheetColor)
            }
        }
    )
}

val CommDesignColorSwatches: List<Long> = listOf(
    0xFFECEFF4, // Soft 3D Paper
    0xFFF7F4EE, // Warm Paper
    0xFFF4F6FB, // Alabaster Mist
    0xFFFFFFFF, // Pure White
    0xFF141517, // Obsidian Charcoal
    0xFF08090B, // OLED Ink
    0xFF191E3A, // Modychat Navy
    0xFF0E1D34, // Deep Aurora Blue
    0xFF124559, // Ocean Teal
    0xFF2B224B, // Royal Plum
    0xFF56595E, // Slate Metal
    0xFFE6ECF9, // Ice Blue Bubble
    0xFF22C55E, // Emerald Call
    0xFF10B981, // Mint Green
    0xFF3E6B48, // Botanical Sage
    0xFF2563EB, // One UI Blue
    0xFF38BDF8, // Sky Pill
    0xFFF44D5A, // Coral Red
    0xFFEA4335, // Crimson End
    0xFFF59E0B, // Warm Amber
    0xFF8B5CF6, // Vivid Violet
    0xFF1D243B  // Midnight Ink
)

@Composable
fun ColorSwatchPickerRow(
    selectedHex: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    swatches: List<Long> = CommDesignColorSwatches
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        swatches.forEach { hex ->
            val color = Color(hex)
            val isSelected = hex == selectedHex
            val checkTint = if (color.luminance() > 0.55f) Color(0xFF111827) else Color.White
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) checkTint else Color.Gray.copy(alpha = 0.35f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected color",
                        tint = checkTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
