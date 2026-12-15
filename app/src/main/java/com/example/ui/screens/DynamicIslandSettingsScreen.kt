package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DynamicIslandStyle
import com.example.model.DynamicIslandUiState
import com.example.model.LiveActivityCategory
import com.example.ui.theme.LocalDynamicIslandTopClearance
import kotlin.math.roundToInt

@Composable
fun DynamicIslandSettingsScreen(
    state: DynamicIslandUiState,
    onBack: () -> Unit,
    onSetEnabled: (Boolean) -> Unit,
    onSetShowWhenIdle: (Boolean) -> Unit,
    onSetStyle: (DynamicIslandStyle) -> Unit,
    onSetTopOffsetDp: (Int) -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onStartTimerMinutes: (Int) -> Unit,
    onStartStopwatch: () -> Unit,
    onTogglePreviewMusic: () -> Unit,
    onTriggerCallPreviewToIsland: () -> Unit,
    onTogglePreviewNavigation: () -> Unit,
    onTriggerChargingPreview: () -> Unit,
    onTriggerFaceIdPreview: () -> Unit,
    onTogglePreviewLiveActivity: (LiveActivityCategory) -> Unit,
    onActivateDualActivityShowcase: () -> Unit,
    onClearAllPreviews: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("dynamic_island_settings_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val islandTop = LocalDynamicIslandTopClearance.current
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                // Leave clean headroom below the live Dynamic Island pill at top
                .padding(top = if (islandTop > 0.dp) islandTop + 4.dp else 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dynamic_island_studio_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dynamic Island",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tap to open · Press & hold for rich controls",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("dynamic_island_settings_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Appearance & Positioning
                item(key = "display_settings") {
                    IslandSectionHeader("Display & Cutout Alignment")
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Enable Dynamic Island", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Live interactive pill for music, calls, maps, timers, charging & more",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.isEnabled,
                                    onCheckedChange = onSetEnabled,
                                    modifier = Modifier.testTag("dynamic_island_toggle_enabled")
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Show compact pill when idle", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Keep a subtle top pill ready for quick timers & battery status",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.showWhenIdle,
                                    onCheckedChange = onSetShowWhenIdle,
                                    modifier = Modifier.testTag("dynamic_island_toggle_idle")
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                            Text("Visual style", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DynamicIslandStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = state.style == style,
                                        onClick = { onSetStyle(style) },
                                        label = { Text(style.label) },
                                        modifier = Modifier.testTag("dynamic_island_style_${style.name.lowercase()}")
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "Top camera-cutout offset (${state.topOffsetDp}dp)",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Slider(
                                    value = state.topOffsetDp.toFloat(),
                                    onValueChange = { onSetTopOffsetDp(it.roundToInt()) },
                                    valueRange = 0f..28f,
                                    modifier = Modifier.testTag("dynamic_island_offset_slider")
                                )
                            }
                        }
                    }
                }

                // 2. Live System Feeds
                item(key = "live_feeds") {
                    IslandSectionHeader("Real-Time System Integrations")
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenNotificationAccessSettings)
                                    .padding(vertical = 4.dp)
                                    .testTag("dynamic_island_notification_access_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Notification & Media Access", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (state.isNotificationAccessConnected) {
                                            "Connected ✓ · Live music, Maps turns, Clock timers & delivery/ride/flight/sports"
                                        } else {
                                            "Tap to connect for live music playback, Maps directions & Live Activities"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open notification access",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                            Text(
                                text = "Automatic Hardware Hooks: Phone Calls (live duration + minimize), Battery & Charging (${state.batteryLevel}%), Face ID Biometrics, and Dual Background Activities — 100% on-device in RAM.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3. Built-in Timers & Stopwatch
                item(key = "timers_stopwatch") {
                    IslandSectionHeader("Built-In Countdown Timers & Stopwatch")
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Monitor timers or stopwatch progress right from the Dynamic Island without opening Clock.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(1, 3, 5, 10, 25).forEach { mins ->
                                    OutlinedButton(
                                        onClick = { onStartTimerMinutes(mins) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("studio_timer_${mins}m")
                                    ) {
                                        Text("${mins}m")
                                    }
                                }
                            }
                            Button(
                                onClick = onStartStopwatch,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("studio_start_stopwatch")
                            ) {
                                Text("Start Live Stopwatch")
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun IslandSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
    )
}
