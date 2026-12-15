package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import com.example.model.ClockDateStyle
import com.example.model.ClockHorizontalAlign
import com.example.model.ClockLayoutStyle
import com.example.model.ClockWeight
import com.example.model.DateFormatStyle
import com.example.model.FontChoice
import com.example.model.LauncherPreferences
import com.example.model.WallpaperMode
import com.example.ui.theme.isLauncherDarkTheme
import kotlin.math.roundToInt

private val CLOCK_COLOR_SWATCHES: List<Pair<String, Long?>> = listOf(
    "Auto" to null,
    "White" to 0xFFFFFFFFL,
    "Ink" to 0xFF14181FL,
    "One UI Blue" to 0xFF4D94FFL,
    "Sage" to 0xFF7CB686L,
    "Amber" to 0xFFE8B954L,
    "Coral" to 0xFFE07A5FL,
    "Lavender" to 0xFFB8A1D9L
)

/**
 * Live-preview Clock & Date Studio allowing full customization of layout, position,
 * independent Time & Date fonts, sizes, weights, colors, date format, seconds, and backdrop.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClockDateCustomizerDialog(
    preferences: LauncherPreferences,
    nextAlarmLabel: String?,
    onUpdateStyle: ((ClockDateStyle) -> ClockDateStyle) -> Unit,
    onSetShowClockHeader: (Boolean) -> Unit,
    onSetClock24Hour: (Boolean) -> Unit,
    onSetShowDateOnHome: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    wallpaperBitmap: Bitmap? = null
) {
    val style = preferences.clockDateStyle
    val isDark = isLauncherDarkTheme(preferences)
    val curatedWallpaper = remember(preferences.curatedWallpaperId) {
        com.example.model.CuratedWallpapers.findById(preferences.curatedWallpaperId)
    }
    val previewInk = when {
        preferences.wallpaperMode == WallpaperMode.CUSTOM_PHOTO && wallpaperBitmap != null -> Color(0xFFF6F7F9)
        preferences.wallpaperMode == WallpaperMode.THEME_ARTWORK && curatedWallpaper != null ->
            if (curatedWallpaper.isDark) Color(0xFFF6F7F9) else Color(0xFF15181F)
        isDark -> Color(0xFFF4F6FA)
        else -> Color(0xFF15181F)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("clock_date_customizer_dialog"),
        title = {
            Text(
                text = "Design Time & Date",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live preview box backed by the user's real theme/wallpaper backdrop
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 104.dp)
                    ) {
                        MinimalistThemeBackdrop(
                            theme = preferences.homeDesignTheme,
                            isDark = isDark,
                            wallpaperMode = if (preferences.wallpaperMode == WallpaperMode.SYSTEM_TRANSPARENT) {
                                WallpaperMode.THEME_ARTWORK
                            } else {
                                preferences.wallpaperMode
                            },
                            wallpaperBitmap = wallpaperBitmap,
                            curatedWallpaperId = preferences.curatedWallpaperId,
                            wallpaperDimAlpha = preferences.wallpaperDimAlpha,
                            wallpaperBlurDp = preferences.wallpaperBlurDp,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            contentAlignment = when (style.horizontalAlign) {
                                ClockHorizontalAlign.START -> Alignment.CenterStart
                                ClockHorizontalAlign.CENTER -> Alignment.Center
                                ClockHorizontalAlign.END -> Alignment.CenterEnd
                            }
                        ) {
                            OneUiHomeClockHeader(
                                preferences = preferences,
                                inkColor = previewInk,
                                nextAlarmLabel = nextAlarmLabel,
                                onClockClick = {},
                                onDateClick = {}
                            )
                        }
                    }
                }

                // Master Toggles
                CustomizerSwitchRow(
                    label = "Show Time & Date on Home",
                    checked = preferences.showClockHeader,
                    testTag = "clock_custom_show_toggle",
                    onCheckedChange = onSetShowClockHeader
                )
                CustomizerSwitchRow(
                    label = "Show Date",
                    checked = preferences.showDateOnHome,
                    testTag = "clock_custom_show_date_toggle",
                    onCheckedChange = onSetShowDateOnHome
                )
                CustomizerSwitchRow(
                    label = "24-hour clock",
                    checked = preferences.clock24Hour,
                    testTag = "clock_custom_24h_toggle",
                    onCheckedChange = onSetClock24Hour
                )
                CustomizerSwitchRow(
                    label = "Show seconds",
                    checked = style.showSeconds,
                    testTag = "clock_custom_seconds_toggle",
                    onCheckedChange = { v -> onUpdateStyle { it.copy(showSeconds = v) } }
                )
                CustomizerSwitchRow(
                    label = "Frosted card backdrop",
                    checked = style.showBackdropCard,
                    testTag = "clock_custom_card_toggle",
                    onCheckedChange = { v -> onUpdateStyle { it.copy(showBackdropCard = v) } }
                )

                HorizontalDivider()

                // Layout & Alignment
                Text("Layout style", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ClockLayoutStyle.entries.forEach { layout ->
                        FilterChip(
                            selected = style.layoutStyle == layout,
                            onClick = { onUpdateStyle { it.copy(layoutStyle = layout) } },
                            label = { Text(layout.label) },
                            modifier = Modifier.testTag("clock_layout_${layout.name}")
                        )
                    }
                }

                Text("Alignment", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClockHorizontalAlign.entries.forEach { align ->
                        FilterChip(
                            selected = style.horizontalAlign == align,
                            onClick = {
                                val snapX = when (align) {
                                    ClockHorizontalAlign.START -> 0.04f
                                    ClockHorizontalAlign.CENTER -> 0.50f
                                    ClockHorizontalAlign.END -> 0.96f
                                }
                                onUpdateStyle { it.copy(horizontalAlign = align, offsetXFraction = snapX) }
                            },
                            label = { Text(align.label) },
                            modifier = Modifier.testTag("clock_align_${align.name}")
                        )
                    }
                }

                // Position Sliders (also freely draggable on Home in Edit Mode)
                Text(
                    text = "Horizontal position (${(style.offsetXFraction * 100).roundToInt()}%)",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = style.offsetXFraction,
                    onValueChange = { v -> onUpdateStyle { it.copy(offsetXFraction = v) } },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("clock_pos_x_slider")
                )
                Text(
                    text = "Vertical position (${(style.offsetYFraction * 100).roundToInt()}%)",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = style.offsetYFraction.coerceIn(0f, 1f),
                    onValueChange = { v -> onUpdateStyle { it.copy(offsetYFraction = v) } },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("clock_pos_y_slider")
                )

                HorizontalDivider()

                // Independent Time Typography
                Text("Time font", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FontChoice.entries.forEach { font ->
                        FilterChip(
                            selected = style.timeFont == font,
                            onClick = { onUpdateStyle { it.copy(timeFont = font) } },
                            label = { Text(font.label) },
                            modifier = Modifier.testTag("clock_time_font_${font.name}")
                        )
                    }
                }

                Text("Time weight", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClockWeight.entries.forEach { weight ->
                        FilterChip(
                            selected = style.timeWeight == weight,
                            onClick = { onUpdateStyle { it.copy(timeWeight = weight) } },
                            label = { Text(weight.label) }
                        )
                    }
                }

                Text("Time size (${style.timeSizeSp} sp)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = style.timeSizeSp.toFloat(),
                    onValueChange = { v -> onUpdateStyle { it.copy(timeSizeSp = v.roundToInt()) } },
                    valueRange = 28f..88f,
                    modifier = Modifier.testTag("clock_time_size_slider")
                )

                Text("Time color", style = MaterialTheme.typography.labelMedium)
                ColorSwatchRow(
                    selectedHex = style.timeColorHex,
                    onSelect = { hex -> onUpdateStyle { it.copy(timeColorHex = hex) } }
                )

                HorizontalDivider()

                // Independent Date Typography
                Text("Date font", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FontChoice.entries.forEach { font ->
                        FilterChip(
                            selected = style.dateFont == font,
                            onClick = { onUpdateStyle { it.copy(dateFont = font) } },
                            label = { Text(font.label) },
                            modifier = Modifier.testTag("clock_date_font_${font.name}")
                        )
                    }
                }

                Text("Date format", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DateFormatStyle.entries.forEach { fmt ->
                        FilterChip(
                            selected = style.dateFormat == fmt,
                            onClick = { onUpdateStyle { it.copy(dateFormat = fmt) } },
                            label = { Text(fmt.label) }
                        )
                    }
                }

                Text("Date size (${style.dateSizeSp} sp)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = style.dateSizeSp.toFloat(),
                    onValueChange = { v -> onUpdateStyle { it.copy(dateSizeSp = v.roundToInt()) } },
                    valueRange = 11f..24f,
                    modifier = Modifier.testTag("clock_date_size_slider")
                )

                Text("Date color", style = MaterialTheme.typography.labelMedium)
                ColorSwatchRow(
                    selectedHex = style.dateColorHex,
                    onSelect = { hex -> onUpdateStyle { it.copy(dateColorHex = hex) } }
                )

                Spacer(Modifier.height(4.dp))
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onUpdateStyle { ClockDateStyle() } },
                modifier = Modifier.testTag("clock_custom_reset")
            ) {
                Text("Reset")
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("clock_custom_done")
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun CustomizerSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchRow(
    selectedHex: Long?,
    onSelect: (Long?) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CLOCK_COLOR_SWATCHES.forEach { (label, hex) ->
            val selected = selectedHex == hex
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (hex != null) Color(hex) else MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (hex == null) {
                    Text("A", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
