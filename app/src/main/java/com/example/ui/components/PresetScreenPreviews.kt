package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnswerControlStyle
import com.example.model.CallerAvatarShape
import com.example.model.ClockHorizontalAlign
import com.example.model.ClockLayoutStyle
import com.example.model.ClockWeight
import com.example.model.ContactDisplayDesign
import com.example.model.DefaultContactDisplayDesigns
import com.example.model.DefaultMessagingDesigns
import com.example.model.DefaultPhoneDesigns
import com.example.model.DesignBackgroundMode
import com.example.model.DrawerBackgroundMode
import com.example.model.DrawerViewMode
import com.example.model.DynamicIslandStyle
import com.example.model.FullSuitePreset
import com.example.model.IconPackStyle
import com.example.model.IconShape
import com.example.model.InspirationScreenCategory
import com.example.model.KeypadStyle
import com.example.model.MessageHeaderStyle
import com.example.model.MessagingDesign
import com.example.model.PhoneCallDesign
import com.example.model.WallpaperMode
import com.example.ui.theme.toFontFamily

private val CachedPhonePresets: Map<String, PhoneCallDesign> by lazy {
    DefaultPhoneDesigns.presets().associateBy { it.id }
}
private val CachedMessagingPresets: Map<String, MessagingDesign> by lazy {
    DefaultMessagingDesigns.presets().associateBy { it.id }
}
private val CachedContactPresets: Map<String, ContactDisplayDesign> by lazy {
    DefaultContactDisplayDesigns.presets().associateBy { it.id }
}

internal fun resolvePresetPhoneDesign(preset: FullSuitePreset): PhoneCallDesign =
    CachedPhonePresets[preset.phoneDesignId] ?: DefaultPhoneDesigns.presets().first()

internal fun resolvePresetMessagingDesign(preset: FullSuitePreset): MessagingDesign =
    CachedMessagingPresets[preset.messagingDesignId] ?: DefaultMessagingDesigns.presets().first()

internal fun resolvePresetContactDesign(preset: FullSuitePreset): ContactDisplayDesign =
    CachedContactPresets[preset.contactDesignId] ?: DefaultContactDisplayDesigns.presets().first()

private fun IconShape.toMiniShape(cornerScale: Float = 1f): Shape = when (this) {
    IconShape.CIRCLE -> CircleShape
    IconShape.SQUIRCLE -> RoundedCornerShape((9 * cornerScale).dp)
    IconShape.ROUNDED_SQUARE -> RoundedCornerShape((6 * cornerScale).dp)
    IconShape.PEBBLE -> RoundedCornerShape(
        topStart = (11 * cornerScale).dp,
        topEnd = (7 * cornerScale).dp,
        bottomEnd = (11 * cornerScale).dp,
        bottomStart = (7 * cornerScale).dp
    )
}

@Composable
fun MiniDynamicIslandPill(
    style: DynamicIslandStyle,
    accentColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = true
) {
    val bg = when (style) {
        DynamicIslandStyle.CLASSIC_OBSIDIAN -> Color(0xFF060709)
        DynamicIslandStyle.FROST_CARBON -> Color(0xFF1A1E28).copy(alpha = 0.92f)
        DynamicIslandStyle.ADAPTIVE_GLOW -> Color(0xFF0B1422).copy(alpha = 0.94f)
        DynamicIslandStyle.LIGHT_FROST -> Color(0xFFF6F7FB).copy(alpha = 0.92f)
    }
    val borderColor = when (style) {
        DynamicIslandStyle.ADAPTIVE_GLOW -> accentColor.copy(alpha = 0.72f)
        DynamicIslandStyle.LIGHT_FROST -> Color(0xFF1E2430).copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val dotTint = if (style == DynamicIslandStyle.LIGHT_FROST) accentColor else accentColor.copy(alpha = 0.95f)
    val barTint = if (style == DynamicIslandStyle.LIGHT_FROST) Color(0xFF1E2430).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.75f)

    Box(
        modifier = modifier
            .width(if (compact) 46.dp else 72.dp)
            .height(if (compact) 11.dp else 16.dp)
            .clip(CircleShape)
            .background(bg)
            .border(0.75.dp, borderColor, CircleShape)
            .padding(horizontal = if (compact) 5.dp else 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 4.dp else 6.dp)
                    .clip(CircleShape)
                    .background(dotTint)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(1.5.dp).height(if (compact) 3.dp else 5.dp).clip(CircleShape).background(barTint))
                Box(Modifier.width(1.5.dp).height(if (compact) 5.dp else 8.dp).clip(CircleShape).background(dotTint))
                Box(Modifier.width(1.5.dp).height(if (compact) 3.5.dp else 6.dp).clip(CircleShape).background(barTint))
            }
        }
    }
}

@Composable
fun PresetScreenPreviewByCategory(
    preset: FullSuitePreset,
    category: InspirationScreenCategory,
    modifier: Modifier = Modifier,
    detailed: Boolean = false
) {
    when (category) {
        InspirationScreenCategory.ALL_SCREENS -> PresetMultiScreenCollagePreview(preset = preset, modifier = modifier)
        InspirationScreenCategory.HOME, InspirationScreenCategory.WALLPAPERS ->
            PresetHomePreview(preset = preset, detailed = detailed, modifier = modifier)
        InspirationScreenCategory.DRAWER ->
            PresetDrawerPreview(preset = preset, detailed = detailed, modifier = modifier)
        InspirationScreenCategory.PHONE ->
            PresetPhoneDialerPreview(preset = preset, detailed = detailed, modifier = modifier)
        InspirationScreenCategory.MESSAGES ->
            PresetMessagesPreview(preset = preset, detailed = detailed, modifier = modifier)
        InspirationScreenCategory.CONTACTS ->
            PresetContactsPreview(preset = preset, detailed = detailed, modifier = modifier)
    }
}

/**
 * Editorial 3-screen collage used in the "All Screens" Inspiration Wall view:
 * shows Home center-front flanked by peeking Messages & Phone Dialer mockups.
 */
@Composable
fun PresetMultiScreenCollagePreview(
    preset: FullSuitePreset,
    modifier: Modifier = Modifier
) {
    val accent = Color(if (preset.isDarkLook) preset.accentPalette.darkPrimaryHex else preset.accentPalette.lightPrimaryHex)
    val bgTop = Color(preset.paletteSwatches.firstOrNull() ?: 0xFF0E131D)
    val bgBottom = Color(preset.paletteSwatches.getOrElse(1) { preset.paletteSwatches.firstOrNull() ?: 0xFF1C2738 })

    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        bgTop.copy(alpha = 0.92f),
                        bgBottom.copy(alpha = 0.65f),
                        accent.copy(alpha = 0.28f)
                    )
                )
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Left peeking card: Messages screen
        PhoneMiniBezel(
            modifier = Modifier
                .fillMaxHeight(0.80f)
                .aspectRatio(9f / 16f)
                .align(Alignment.CenterStart)
                .offset(x = 2.dp, y = 4.dp)
                .rotate(-7f),
            borderColor = Color.White.copy(alpha = 0.22f)
        ) {
            PresetMessagesPreview(preset = preset, detailed = false, modifier = Modifier.fillMaxSize())
        }

        // Right peeking card: Phone Dialer screen
        PhoneMiniBezel(
            modifier = Modifier
                .fillMaxHeight(0.80f)
                .aspectRatio(9f / 16f)
                .align(Alignment.CenterEnd)
                .offset(x = (-2).dp, y = 4.dp)
                .rotate(7f),
            borderColor = Color.White.copy(alpha = 0.22f)
        ) {
            PresetPhoneDialerPreview(preset = preset, detailed = false, modifier = Modifier.fillMaxSize())
        }

        // Front hero card: Home screen + curated wallpaper
        PhoneMiniBezel(
            modifier = Modifier
                .fillMaxHeight(0.95f)
                .aspectRatio(9f / 16f)
                .align(Alignment.Center)
                .shadow(10.dp, RoundedCornerShape(16.dp)),
            cornerDp = 16.dp,
            borderColor = Color.White.copy(alpha = if (preset.isDarkLook) 0.34f else 0.72f)
        ) {
            PresetHomePreview(preset = preset, detailed = false, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun PhoneMiniBezel(
    modifier: Modifier = Modifier,
    cornerDp: Dp = 13.dp,
    borderColor: Color = Color.White.copy(alpha = 0.24f),
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerDp))
            .border(1.dp, borderColor, RoundedCornerShape(cornerDp))
    ) {
        content()
    }
}

@Composable
fun PresetHomePreview(
    preset: FullSuitePreset,
    detailed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = Color(if (preset.isDarkLook) preset.accentPalette.darkPrimaryHex else preset.accentPalette.lightPrimaryHex)
    val ink = if (preset.isDarkLook) Color(0xFFF6F8FC) else Color(0xFF15181F)
    val displayFamily = remember(preset.displayFont) { preset.displayFont.toFontFamily() }
    val bodyFamily = remember(preset.bodyFont) { preset.bodyFont.toFontFamily() }
    val iconShape = remember(preset.iconShape, detailed) {
        preset.iconShape.toMiniShape(if (detailed) 1.25f else 0.75f)
    }
    val clockWeight = when (preset.clockDateStyle.timeWeight) {
        ClockWeight.LIGHT -> FontWeight.Light
        ClockWeight.REGULAR -> FontWeight.Normal
        ClockWeight.MEDIUM -> FontWeight.Medium
        ClockWeight.BOLD -> FontWeight.Bold
    }
    val clockAlign = when (preset.clockDateStyle.horizontalAlign) {
        ClockHorizontalAlign.START -> Alignment.Start
        ClockHorizontalAlign.CENTER -> Alignment.CenterHorizontally
        ClockHorizontalAlign.END -> Alignment.End
    }

    Box(modifier = modifier) {
        MinimalistThemeBackdrop(
            theme = preset.homeDesignTheme,
            isDark = preset.isDarkLook,
            wallpaperMode = WallpaperMode.THEME_ARTWORK,
            curatedWallpaperId = preset.curatedWallpaperId,
            wallpaperDimAlpha = preset.wallpaperDimAlpha,
            wallpaperBlurDp = 0f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (detailed) 16.dp else 9.dp, vertical = if (detailed) 12.dp else 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Dynamic Island pill at top center
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MiniDynamicIslandPill(
                    style = preset.dynamicIslandStyle,
                    accentColor = accent,
                    compact = !detailed
                )
            }

            // Styled Clock & Date block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (detailed) 10.dp else 4.dp),
                horizontalAlignment = clockAlign
            ) {
                val clockContent: @Composable () -> Unit = {
                    when (preset.clockDateStyle.layoutStyle) {
                        ClockLayoutStyle.VERTICAL_BIG -> {
                            Column(horizontalAlignment = clockAlign) {
                                Text(
                                    text = "09",
                                    fontFamily = displayFamily,
                                    fontWeight = clockWeight,
                                    fontSize = if (detailed) 38.sp else 20.sp,
                                    lineHeight = if (detailed) 36.sp else 19.sp,
                                    color = ink
                                )
                                Text(
                                    text = "41",
                                    fontFamily = displayFamily,
                                    fontWeight = clockWeight,
                                    fontSize = if (detailed) 38.sp else 20.sp,
                                    lineHeight = if (detailed) 36.sp else 19.sp,
                                    color = accent.copy(alpha = 0.96f)
                                )
                                Text(
                                    text = "THU · 10 DEC",
                                    fontFamily = bodyFamily,
                                    fontSize = if (detailed) 9.sp else 6.sp,
                                    letterSpacing = 0.8.sp,
                                    color = ink.copy(alpha = 0.78f)
                                )
                            }
                        }
                        ClockLayoutStyle.DATE_ABOVE -> {
                            Column(horizontalAlignment = clockAlign) {
                                Text(
                                    text = "Thursday, Dec 10",
                                    fontFamily = bodyFamily,
                                    fontSize = if (detailed) 10.sp else 6.sp,
                                    color = ink.copy(alpha = 0.76f)
                                )
                                Text(
                                    text = "09:41",
                                    fontFamily = displayFamily,
                                    fontWeight = clockWeight,
                                    fontSize = if (detailed) 34.sp else 19.sp,
                                    color = ink
                                )
                            }
                        }
                        ClockLayoutStyle.SIDE_BY_SIDE -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (detailed) 8.dp else 4.dp)
                            ) {
                                Text(
                                    text = "09:41",
                                    fontFamily = displayFamily,
                                    fontWeight = clockWeight,
                                    fontSize = if (detailed) 30.sp else 17.sp,
                                    color = ink
                                )
                                Column {
                                    Text(
                                        text = "THU",
                                        fontFamily = bodyFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = if (detailed) 9.sp else 6.sp,
                                        color = accent
                                    )
                                    Text(
                                        text = "Dec 10",
                                        fontFamily = bodyFamily,
                                        fontSize = if (detailed) 9.sp else 6.sp,
                                        color = ink.copy(alpha = 0.76f)
                                    )
                                }
                            }
                        }
                        else -> {
                            Column(horizontalAlignment = clockAlign) {
                                Text(
                                    text = "09:41",
                                    fontFamily = displayFamily,
                                    fontWeight = clockWeight,
                                    fontSize = if (detailed) 34.sp else 19.sp,
                                    color = ink
                                )
                                Text(
                                    text = "Thu, Dec 10",
                                    fontFamily = bodyFamily,
                                    fontSize = if (detailed) 10.sp else 6.sp,
                                    color = ink.copy(alpha = 0.76f)
                                )
                            }
                        }
                    }
                }

                if (preset.clockDateStyle.showBackdropCard || preset.clockDateStyle.layoutStyle == ClockLayoutStyle.MINIMAL_PILL) {
                    Surface(
                        shape = RoundedCornerShape(if (detailed) 16.dp else 10.dp),
                        color = (if (preset.isDarkLook) Color(0xFF0F141F) else Color.White).copy(alpha = 0.56f),
                        border = BorderStroke(0.75.dp, ink.copy(alpha = 0.16f))
                    ) {
                        Box(modifier = Modifier.padding(horizontal = if (detailed) 14.dp else 8.dp, vertical = if (detailed) 8.dp else 4.dp)) {
                            clockContent()
                        }
                    }
                } else {
                    clockContent()
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Mini app row + floating dock
            Column(verticalArrangement = Arrangement.spacedBy(if (detailed) 10.dp else 5.dp)) {
                if (detailed) {
                    val sampleApps = listOf(
                        "Calendar" to accent,
                        "Photos" to Color(0xFFEC4899),
                        "Notes" to Color(0xFFF59E0B),
                        "Music" to Color(0xFF10B981)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        sampleApps.forEach { (label, tint) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                MiniHomeAppTile(
                                    preset = preset,
                                    baseColor = tint,
                                    accent = accent,
                                    ink = ink,
                                    shape = iconShape,
                                    size = 32.dp
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = label,
                                    fontFamily = bodyFamily,
                                    fontSize = 8.sp,
                                    color = ink.copy(alpha = 0.88f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Bottom dock pill
                Surface(
                    shape = RoundedCornerShape(if (detailed) 20.dp else 11.dp),
                    color = (if (preset.isDarkLook) Color(0xFF0C1018) else Color.White).copy(alpha = if (preset.isDarkLook) 0.54f else 0.72f),
                    border = BorderStroke(0.75.dp, ink.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val dockIcons = listOf(
                        Icons.Rounded.Call to Color(0xFF22C55E),
                        Icons.Rounded.Email to accent,
                        Icons.Rounded.Place to Color(0xFF38BDF8),
                        Icons.Rounded.Favorite to Color(0xFFF59E0B)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (detailed) 12.dp else 6.dp, vertical = if (detailed) 8.dp else 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockIcons.forEach { (icon, tint) ->
                            val tileBg = when (preset.iconPackStyle) {
                                IconPackStyle.MONOCHROME_INK -> ink.copy(alpha = 0.14f)
                                IconPackStyle.MINIMAL_ADAPTIVE -> accent.copy(alpha = 0.22f)
                                else -> tint.copy(alpha = 0.88f)
                            }
                            val iconTint = when (preset.iconPackStyle) {
                                IconPackStyle.MONOCHROME_INK -> ink
                                IconPackStyle.MINIMAL_ADAPTIVE -> if (preset.isDarkLook) Color.White else accent
                                else -> Color.White
                            }
                            Box(
                                modifier = Modifier
                                    .size(if (detailed) 30.dp else 15.dp)
                                    .clip(iconShape)
                                    .background(tileBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(if (detailed) 16.dp else 8.dp)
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
private fun MiniHomeAppTile(
    preset: FullSuitePreset,
    baseColor: Color,
    accent: Color,
    ink: Color,
    shape: Shape,
    size: Dp
) {
    val bg = when (preset.iconPackStyle) {
        IconPackStyle.MONOCHROME_INK -> ink.copy(alpha = 0.14f)
        IconPackStyle.MINIMAL_ADAPTIVE -> accent.copy(alpha = 0.20f)
        else -> baseColor.copy(alpha = 0.88f)
    }
    val innerDot = when (preset.iconPackStyle) {
        IconPackStyle.MONOCHROME_INK -> ink.copy(alpha = 0.85f)
        IconPackStyle.MINIMAL_ADAPTIVE -> accent
        else -> Color.White.copy(alpha = 0.92f)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(bg)
            .border(0.6.dp, ink.copy(alpha = 0.14f), shape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.36f)
                .clip(CircleShape)
                .background(innerDot)
        )
    }
}

@Composable
fun PresetDrawerPreview(
    preset: FullSuitePreset,
    detailed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = Color(if (preset.isDarkLook) preset.accentPalette.darkPrimaryHex else preset.accentPalette.lightPrimaryHex)
    val ink = if (preset.isDarkLook) Color(0xFFF6F8FC) else Color(0xFF15181F)
    val cardBg = (if (preset.isDarkLook) Color(0xFF141822) else Color.White).copy(alpha = 0.78f)
    val iconShape = remember(preset.iconShape, detailed) {
        preset.iconShape.toMiniShape(if (detailed) 1.15f else 0.7f)
    }
    val bodyFamily = remember(preset.bodyFont) { preset.bodyFont.toFontFamily() }

    Box(modifier = modifier) {
        if (preset.drawerBackgroundMode == DrawerBackgroundMode.MATCH_HOME) {
            MinimalistThemeBackdrop(
                theme = preset.homeDesignTheme,
                isDark = preset.isDarkLook,
                wallpaperMode = WallpaperMode.THEME_ARTWORK,
                curatedWallpaperId = preset.curatedWallpaperId,
                wallpaperDimAlpha = preset.drawerWallpaperDimAlpha,
                wallpaperBlurDp = 6f,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (preset.usePureOledBlack) Color.Black else if (preset.isDarkLook) Color(0xFF111318) else Color(0xFFF6F7FB))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (detailed) 14.dp else 8.dp, vertical = if (detailed) 12.dp else 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Drawer top layout indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (preset.drawerViewMode) {
                        DrawerViewMode.GRID -> "All Apps"
                        DrawerViewMode.FOLDERS -> "Smart Folders"
                        DrawerViewMode.ALPHABETICAL -> "A–Z Index"
                    },
                    fontFamily = bodyFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (detailed) 12.sp else 7.5.sp,
                    color = ink
                )
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = preset.drawerViewMode.label,
                        fontSize = if (detailed) 8.sp else 5.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (preset.isDarkLook) Color.White else accent,
                        modifier = Modifier.padding(horizontal = if (detailed) 7.dp else 4.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (detailed) 10.dp else 5.dp))

            // Main content area reflecting Grid / Folders / List
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (preset.drawerViewMode) {
                    DrawerViewMode.GRID -> {
                        val tints = listOf(
                            accent, Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEC4899),
                            Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFEF4444), Color(0xFF8B5CF6),
                            Color(0xFF0EA5E9), Color(0xFF84CC16), Color(0xFFF97316), accent
                        )
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            repeat(3) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    repeat(4) { col ->
                                        val idx = row * 4 + col
                                        MiniHomeAppTile(
                                            preset = preset,
                                            baseColor = tints[idx % tints.size],
                                            accent = accent,
                                            ink = ink,
                                            shape = iconShape,
                                            size = if (detailed) 30.dp else 15.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                    DrawerViewMode.FOLDERS -> {
                        val folderNames = listOf("Social", "Work", "Media", "Tools")
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(if (detailed) 8.dp else 4.dp)
                        ) {
                            repeat(2) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(if (detailed) 8.dp else 4.dp)
                                ) {
                                    repeat(2) { col ->
                                        val name = folderNames[row * 2 + col]
                                        Surface(
                                            shape = RoundedCornerShape(if (detailed) 14.dp else 8.dp),
                                            color = cardBg,
                                            border = BorderStroke(0.6.dp, ink.copy(alpha = 0.12f)),
                                            modifier = Modifier.weight(1f).fillMaxHeight()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(if (detailed) 8.dp else 4.dp),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = name,
                                                    fontFamily = bodyFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = if (detailed) 9.sp else 5.5.sp,
                                                    color = ink
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    repeat(3) { i ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(if (detailed) 13.dp else 7.dp)
                                                                .clip(iconShape)
                                                                .background(accent.copy(alpha = 0.35f + i * 0.2f))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    DrawerViewMode.ALPHABETICAL -> {
                        val rows = listOf("A" to "Agenda", "C" to "Camera", "M" to "Messages", "N" to "Notes", "S" to "Studio")
                        Row(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.SpaceEvenly
                            ) {
                                rows.take(if (detailed) 5 else 4).forEach { (letter, appName) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(if (detailed) 8.dp else 4.dp)
                                    ) {
                                        Text(
                                            text = letter,
                                            fontSize = if (detailed) 9.sp else 6.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(if (detailed) 18.dp else 10.dp)
                                                .clip(iconShape)
                                                .background(ink.copy(alpha = 0.14f))
                                        )
                                        Text(
                                            text = appName,
                                            fontFamily = bodyFamily,
                                            fontSize = if (detailed) 10.sp else 6.5.sp,
                                            color = ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            // Alphabet fast-scroll rail
                            Column(
                                modifier = Modifier.fillMaxHeight().padding(start = 2.dp),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                listOf("A", "F", "M", "S", "Z").forEach { c ->
                                    Text(
                                        text = c,
                                        fontSize = if (detailed) 7.sp else 4.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ink.copy(alpha = 0.55f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (detailed) 8.dp else 4.dp))

            // Bottom one-handed search bar
            Surface(
                shape = CircleShape,
                color = cardBg,
                border = BorderStroke(0.6.dp, ink.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (detailed) 10.dp else 6.dp, vertical = if (detailed) 6.dp else 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = ink.copy(alpha = 0.65f),
                        modifier = Modifier.size(if (detailed) 12.dp else 7.dp)
                    )
                    Text(
                        text = "Search apps…",
                        fontFamily = bodyFamily,
                        fontSize = if (detailed) 9.sp else 5.5.sp,
                        color = ink.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
fun PresetPhoneDialerPreview(
    preset: FullSuitePreset,
    detailed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val design = remember(preset.phoneDesignId) { resolvePresetPhoneDesign(preset) }
    val bg1 = Color(design.backgroundColorHex)
    val bg2 = Color(design.backgroundSecondaryHex)
    val surface = Color(design.surfaceColorHex)
    val onSurface = Color(design.onSurfaceColorHex)
    val primary = Color(design.primaryAccentHex)
    val fontFamily = remember(design.fontChoice) { design.fontChoice.toFontFamily() }

    val keyShape = when (design.keypadStyle) {
        KeypadStyle.NEUMORPHIC_3D, KeypadStyle.GLASS_SQUIRCLE -> RoundedCornerShape(if (detailed) 11.dp else 6.dp)
        KeypadStyle.PILL_MATRIX -> RoundedCornerShape(50)
        KeypadStyle.CIRCULAR_FLAT, KeypadStyle.OUTLINED_RING -> CircleShape
    }

    Box(
        modifier = modifier.background(
            if (design.backgroundMode == DesignBackgroundMode.GRADIENT) {
                Brush.verticalGradient(listOf(bg1, bg2))
            } else {
                Brush.verticalGradient(listOf(bg1, bg1))
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (detailed) 16.dp else 9.dp, vertical = if (detailed) 12.dp else 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = design.name,
                fontFamily = fontFamily,
                fontSize = if (detailed) 9.sp else 5.5.sp,
                color = onSurface.copy(alpha = 0.65f),
                maxLines = 1
            )

            Text(
                text = "094 821 305",
                fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (detailed) 17.sp else 9.5.sp,
                letterSpacing = 0.6.sp,
                color = onSurface
            )

            // 3x4 keypad grid
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("*", "0", "#")
            )
            Column(verticalArrangement = Arrangement.spacedBy(if (detailed) 7.dp else 3.5.dp)) {
                rows.forEach { rowDigits ->
                    Row(horizontalArrangement = Arrangement.spacedBy(if (detailed) 10.dp else 5.dp)) {
                        rowDigits.forEach { digit ->
                            val isOutline = design.keypadStyle == KeypadStyle.OUTLINED_RING
                            Box(
                                modifier = Modifier
                                    .size(if (detailed) 32.dp else 16.dp)
                                    .clip(keyShape)
                                    .background(if (isOutline) Color.Transparent else surface.copy(alpha = 0.92f))
                                    .border(
                                        width = if (isOutline) 1.dp else 0.5.dp,
                                        color = onSurface.copy(alpha = if (isOutline) 0.45f else 0.14f),
                                        shape = keyShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = digit,
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = if (detailed) 12.sp else 6.5.sp,
                                    color = onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Primary Call CTA button
            Box(
                modifier = Modifier
                    .size(if (detailed) 38.dp else 20.dp)
                    .clip(CircleShape)
                    .background(primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (detailed) 18.dp else 10.dp)
                )
            }
        }
    }
}

@Composable
fun PresetIncomingCallPreview(
    preset: FullSuitePreset,
    detailed: Boolean = true,
    modifier: Modifier = Modifier
) {
    val design = remember(preset.phoneDesignId) { resolvePresetPhoneDesign(preset) }
    val bg1 = Color(design.backgroundColorHex)
    val bg2 = Color(design.backgroundSecondaryHex)
    val onSurface = Color(design.onSurfaceColorHex)
    val accept = Color(design.primaryAccentHex)
    val decline = Color(design.declineAccentHex)
    val fontFamily = remember(design.fontChoice) { design.fontChoice.toFontFamily() }

    val avatarShape = when (design.avatarShape) {
        CallerAvatarShape.CIRCLE -> CircleShape
        CallerAvatarShape.SQUIRCLE -> RoundedCornerShape(18.dp)
        CallerAvatarShape.ROUNDED_CARD -> RoundedCornerShape(12.dp)
    }

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(bg1, bg2))
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (detailed) 18.dp else 10.dp, vertical = if (detailed) 18.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "INCOMING CALL",
                    fontSize = if (detailed) 9.sp else 6.sp,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accept
                )
                Spacer(modifier = Modifier.height(if (detailed) 14.dp else 6.dp))
                Box(
                    modifier = Modifier
                        .size(if (detailed) 60.dp else 32.dp)
                        .clip(avatarShape)
                        .background(accept.copy(alpha = 0.22f))
                        .then(
                            if (design.showAvatarRing) {
                                Modifier.border(2.dp, accept.copy(alpha = 0.75f), avatarShape)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "EL",
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (detailed) 20.sp else 11.sp,
                        color = onSurface
                    )
                }
                Spacer(modifier = Modifier.height(if (detailed) 10.dp else 5.dp))
                Text(
                    text = "Elena Lin",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (detailed) 18.sp else 10.sp,
                    color = onSurface
                )
                Text(
                    text = "Mobile · HD Voice",
                    fontSize = if (detailed) 10.sp else 6.sp,
                    color = onSurface.copy(alpha = 0.65f)
                )
            }

            if (design.answerControlStyle == AnswerControlStyle.SLIDE_TO_ANSWER) {
                Surface(
                    shape = CircleShape,
                    color = onSurface.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, onSurface.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (detailed) 32.dp else 18.dp)
                                .clip(CircleShape)
                                .background(accept),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (detailed) 16.dp else 9.dp))
                        }
                        Text(
                            text = "Slide to answer",
                            fontSize = if (detailed) 10.sp else 6.sp,
                            color = onSurface.copy(alpha = 0.8f)
                        )
                        Box(
                            modifier = Modifier
                                .size(if (detailed) 26.dp else 14.dp)
                                .clip(CircleShape)
                                .background(decline.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (detailed) 13.dp else 8.dp))
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (detailed) 42.dp else 22.dp)
                            .clip(CircleShape)
                            .background(decline),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (detailed) 18.dp else 10.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(if (detailed) 42.dp else 22.dp)
                            .clip(CircleShape)
                            .background(accept),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (detailed) 18.dp else 10.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun PresetMessagesPreview(
    preset: FullSuitePreset,
    detailed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val design = remember(preset.messagingDesignId) { resolvePresetMessagingDesign(preset) }
    val headerBg = Color(design.headerColorHex)
    val headerText = Color(design.headerTextHex)
    val canvas1 = Color(design.canvasColorHex)
    val canvas2 = Color(design.canvasSecondaryHex)
    val inBg = Color(design.incomingBubbleHex)
    val inText = Color(design.incomingTextHex)
    val outBg = Color(design.outgoingBubbleHex)
    val outText = Color(design.outgoingTextHex)
    val accent = Color(design.accentColorHex)
    val fontFamily = remember(design.fontChoice) { design.fontChoice.toFontFamily() }
    val corner = (design.bubbleCornerDp * if (detailed) 0.72f else 0.45f).dp

    Box(
        modifier = modifier.background(
            if (design.backgroundMode == DesignBackgroundMode.GRADIENT) {
                Brush.verticalGradient(listOf(canvas1, canvas2))
            } else {
                Brush.verticalGradient(listOf(canvas1, canvas1))
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header style (Curved Wave / Floating Pill / Clean)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (detailed) 46.dp else 26.dp)
            ) {
                if (design.headerStyle == MessageHeaderStyle.CURVED_WAVE) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width, size.height * 0.72f)
                            quadraticTo(size.width * 0.5f, size.height * 1.12f, 0f, size.height * 0.78f)
                            close()
                        }
                        drawPath(path, color = headerBg)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (design.headerStyle == MessageHeaderStyle.FLOATING_PILL) 4.dp else 0.dp)
                            .clip(if (design.headerStyle == MessageHeaderStyle.FLOATING_PILL) CircleShape else RoundedCornerShape(0.dp))
                            .background(headerBg)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (detailed) 14.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (detailed) 8.dp else 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (detailed) 22.dp else 11.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("M", fontSize = if (detailed) 10.sp else 6.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(
                        text = "Maya",
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (detailed) 12.sp else 7.sp,
                        color = headerText
                    )
                }
            }

            // Chat bubbles
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (detailed) 12.dp else 7.dp, vertical = if (detailed) 10.dp else 5.dp),
                verticalArrangement = Arrangement.spacedBy(if (detailed) 8.dp else 4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = inBg,
                    modifier = Modifier.fillMaxWidth(0.78f).align(Alignment.Start)
                ) {
                    Text(
                        text = if (detailed) "Love this new calm theme!" else "Love this setup!",
                        fontFamily = fontFamily,
                        fontSize = if (detailed) 10.sp else 6.sp,
                        color = inText,
                        modifier = Modifier.padding(horizontal = if (detailed) 10.dp else 6.dp, vertical = if (detailed) 6.dp else 3.5.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = outBg,
                    modifier = Modifier.fillMaxWidth(0.74f).align(Alignment.End)
                ) {
                    Text(
                        text = if (detailed) "Matches the home & dialer too." else "Matches every screen.",
                        fontFamily = fontFamily,
                        fontSize = if (detailed) 10.sp else 6.sp,
                        color = outText,
                        modifier = Modifier.padding(horizontal = if (detailed) 10.dp else 6.dp, vertical = if (detailed) 6.dp else 3.5.dp)
                    )
                }
                if (detailed) {
                    Surface(
                        shape = RoundedCornerShape(corner),
                        color = inBg,
                        modifier = Modifier.fillMaxWidth(0.62f).align(Alignment.Start)
                    ) {
                        Text(
                            text = "Sending coffee invite now",
                            fontFamily = fontFamily,
                            fontSize = 10.sp,
                            color = inText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Composer bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (detailed) 10.dp else 6.dp, vertical = if (detailed) 8.dp else 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (detailed) 6.dp else 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (detailed) 24.dp else 13.dp)
                        .clip(CircleShape)
                        .background(inBg)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "Message…",
                        fontSize = if (detailed) 8.5.sp else 5.sp,
                        color = inText.copy(alpha = 0.55f)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(if (detailed) 24.dp else 13.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(if (detailed) 12.dp else 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PresetContactsPreview(
    preset: FullSuitePreset,
    detailed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val design = remember(preset.contactDesignId) { resolvePresetContactDesign(preset) }
    val bg = Color(design.backgroundColorHex)
    val headerBg = Color(design.headerColorHex)
    val headerText = Color(design.headerTextHex)
    val card = Color(design.cardColorHex)
    val primaryText = Color(design.primaryTextHex)
    val secondaryText = Color(design.secondaryTextHex)
    val accent = Color(design.accentColorHex)
    val actionPill = Color(design.actionPillColorHex)
    val fontFamily = remember(design.fontChoice) { design.fontChoice.toFontFamily() }
    val avatarShape = if (design.avatarShape == CallerAvatarShape.CIRCLE) CircleShape else RoundedCornerShape(if (detailed) 10.dp else 6.dp)

    Column(
        modifier = modifier.background(bg)
    ) {
        // Header banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .padding(horizontal = if (detailed) 14.dp else 8.dp, vertical = if (detailed) 10.dp else 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Contacts",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (detailed) 13.sp else 8.sp,
                    color = headerText
                )
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(if (detailed) 14.dp else 8.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = if (detailed) 12.dp else 7.dp, vertical = if (detailed) 8.dp else 5.dp),
            verticalArrangement = Arrangement.spacedBy(if (detailed) 7.dp else 4.dp)
        ) {
            if (design.showFavoriteCarousel) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("AL" to accent, "MK" to actionPill, "SR" to Color(0xFFF59E0B), "EL" to Color(0xFFEC4899)).forEach { (init, tint) ->
                        Box(
                            modifier = Modifier
                                .size(if (detailed) 28.dp else 15.dp)
                                .clip(avatarShape)
                                .background(tint.copy(alpha = 0.22f))
                                .border(1.dp, tint.copy(alpha = 0.55f), avatarShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = init,
                                fontSize = if (detailed) 9.sp else 5.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                        }
                    }
                }
            }

            val people = listOf(
                Triple("Aria Lin", "Product Lead", accent),
                Triple("Marcus Kim", "Studio Partner", actionPill),
                Triple("Sora Sato", "Architect", Color(0xFFF59E0B))
            )
            people.forEach { (name, role, tint) ->
                Surface(
                    shape = RoundedCornerShape(if (detailed) 12.dp else 7.dp),
                    color = card,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (detailed) 10.dp else 6.dp, vertical = if (detailed) 7.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (detailed) 8.dp else 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (detailed) 24.dp else 13.dp)
                                .clip(avatarShape)
                                .background(tint.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name.first().toString(),
                                fontSize = if (detailed) 10.sp else 6.sp,
                                fontWeight = FontWeight.Bold,
                                color = tint
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (detailed) 10.sp else 6.5.sp,
                                color = primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (detailed) {
                                Text(
                                    text = role,
                                    fontSize = 8.sp,
                                    color = secondaryText,
                                    maxLines = 1
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(if (detailed) 18.dp else 10.dp)
                                .clip(CircleShape)
                                .background(actionPill.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                tint = actionPill,
                                modifier = Modifier.size(if (detailed) 10.dp else 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
