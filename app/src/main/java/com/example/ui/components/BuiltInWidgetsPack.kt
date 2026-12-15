package com.example.ui.components

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltInWidgetKind
import com.example.model.FocusProfileMode
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private data class DeviceVitalsSnapshot(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val freeStorageGb: Float,
    val totalStorageGb: Float,
    val nextAlarmLabel: String?
)

private fun readDeviceVitals(context: Context): DeviceVitalsSnapshot {
    val batteryIntent = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull()
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL

    var freeGb = 0f
    var totalGb = 1f
    runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val gb = 1024f * 1024f * 1024f
        freeGb = stat.availableBytes / gb
        totalGb = (stat.totalBytes / gb).coerceAtLeast(1f)
    }

    val nextAlarm = runCatching {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val trigger = am?.nextAlarmClock?.triggerTime
        if (trigger != null && trigger > 0L) {
            SimpleDateFormat("EEE h:mm a", Locale.getDefault()).format(Date(trigger))
        } else null
    }.getOrNull()

    return DeviceVitalsSnapshot(
        batteryPercent = pct,
        isCharging = isCharging,
        freeStorageGb = freeGb,
        totalStorageGb = totalGb,
        nextAlarmLabel = nextAlarm
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuiltInHomeWidgetsStrip(
    preferences: LauncherPreferences,
    installedApps: List<InstalledApp>,
    onUpdateQuickNote: (String) -> Unit,
    onSelectFocusMode: (FocusProfileMode) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enabledWidgets = preferences.builtInWidgets
    if (enabledWidgets.isEmpty()) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var vitals by remember {
        mutableStateOf(
            DeviceVitalsSnapshot(
                batteryPercent = 100,
                isCharging = false,
                freeStorageGb = 0f,
                totalStorageGb = 1f,
                nextAlarmLabel = null
            )
        )
    }
    var editingNote by remember { mutableStateOf(false) }

    LaunchedEffect(enabledWidgets, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                vitals = withContext(Dispatchers.IO) { readDeviceVitals(context) }
                delay(30_000L)
            }
        }
    }

    val containerBg = MaterialTheme.colorScheme.surface.copy(
        alpha = if (preferences.highContrastMode) 0.96f else 0.78f
    )
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = if (preferences.highContrastMode) 0.9f else 0.45f
    )
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("builtin_widgets_strip"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        enabledWidgets.forEach { kind ->
            when (kind) {
                BuiltInWidgetKind.BATTERY_STORAGE -> {
                    val usedFraction = ((vitals.totalStorageGb - vitals.freeStorageGb) / vitals.totalStorageGb)
                        .coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = containerBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_battery_storage")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            RingGauge(
                                fraction = vitals.batteryPercent / 100f,
                                label = "${vitals.batteryPercent}%",
                                color = if (vitals.isCharging) Color(0xFF22C55E) else accent,
                                trackColor = onSurface.copy(alpha = 0.12f)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (vitals.isCharging) "Charging · ${vitals.batteryPercent}%" else "Battery · ${vitals.batteryPercent}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = String.format(
                                        Locale.getDefault(),
                                        "%.1f GB free of %.0f GB storage",
                                        vitals.freeStorageGb,
                                        vitals.totalStorageGb
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(onSurface.copy(alpha = 0.10f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(usedFraction)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.85f))
                                    )
                                }
                            }
                        }
                    }
                }

                BuiltInWidgetKind.QUICK_NOTES -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = containerBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { editingNote = true }
                            .testTag("widget_quick_notes")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Quick Note",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = preferences.quickNoteText.ifBlank { "Tap to jot a reminder, shopping list, or thought…" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (preferences.quickNoteText.isBlank()) muted else onSurface,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { editingNote = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit Quick Note",
                                    tint = accent
                                )
                            }
                        }
                    }
                }

                BuiltInWidgetKind.AGENDA_FOCUS -> {
                    val todayStr = remember {
                        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = containerBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_agenda_focus")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = todayStr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurface
                                )
                                Text(
                                    text = vitals.nextAlarmLabel?.let { "Alarm · $it" } ?: preferences.focusProfileMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FocusProfileMode.entries.forEach { mode ->
                                    val selected = preferences.focusProfileMode == mode
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) accent else onSurface.copy(alpha = 0.08f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectFocusMode(mode) }
                                            .testTag("focus_chip_${mode.name.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = when (mode) {
                                                    FocusProfileMode.STANDARD -> "Standard"
                                                    FocusProfileMode.WORK -> "Work"
                                                    FocusProfileMode.EVENING -> "Evening"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                BuiltInWidgetKind.SCREEN_TIME -> {
                    val totalLaunches = preferences.dailyAppLaunches.values.sum()
                    val labelByPkg = remember(installedApps) {
                        installedApps.associate { it.packageName to it.displayLabel }
                    }
                    val topApps = remember(preferences.dailyAppLaunches, labelByPkg) {
                        preferences.dailyAppLaunches.entries
                            .sortedByDescending { it.value }
                            .take(3)
                            .map { (pkg, count) ->
                                (labelByPkg[pkg] ?: pkg.substringAfterLast('.')) to count
                            }
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = containerBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onOpenSettings() }
                            .testTag("widget_screen_time")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Screen Time Pulse",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurface
                                )
                                Text(
                                    text = "$totalLaunches opens today",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (topApps.isEmpty()) {
                                Text(
                                    text = "Launch counts appear here as you use your apps today.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    topApps.forEach { (name, count) ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = onSurface.copy(alpha = 0.08f)
                                        ) {
                                            Text(
                                                text = "$name · $count",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                    if (preferences.mindfulPausePackages.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = accent.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "${preferences.mindfulPausePackages.size} Mindful",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
    }

    if (editingNote) {
        var draft by remember(preferences.quickNoteText) { mutableStateOf(preferences.quickNoteText) }
        AlertDialog(
            onDismissRequest = { editingNote = false },
            title = { Text("Quick Note") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(400) },
                    label = { Text("Write a note") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_note_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateQuickNote(draft)
                        editingNote = false
                    },
                    modifier = Modifier.testTag("quick_note_save")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNote = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RingGauge(
    fraction: Float,
    label: String,
    color: Color,
    trackColor: Color
) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "ring_gauge"
    )
    Box(
        modifier = Modifier.size(54.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(54.dp)) {
            val stroke = 5.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun MindfulPauseDialog(
    appLabel: String,
    dailyOpens: Int,
    onProceed: () -> Unit,
    onCancel: () -> Unit
) {
    var secondsLeft by remember(appLabel) { mutableIntStateOf(5) }
    LaunchedEffect(appLabel) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }
    val progress by animateFloatAsState(
        targetValue = (5 - secondsLeft) / 5f,
        animationSpec = tween(900),
        label = "mindful_ring"
    )
    val accent = MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = onCancel,
        icon = {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(64.dp)) {
                    val stroke = 6.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = accent.copy(alpha = 0.16f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = if (secondsLeft > 0) "${secondsLeft}s" else "✓",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        },
        title = {
            Text(
                text = "Take a breath before $appLabel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Is opening $appLabel intentional right now?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (dailyOpens > 0) {
                    Text(
                        text = "Opened $dailyOpens time${if (dailyOpens == 1) "" else "s"} today.",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onCancel,
                modifier = Modifier.testTag("mindful_stay_focused_btn")
            ) {
                Text("Stay Focused")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onProceed,
                enabled = secondsLeft == 0,
                modifier = Modifier.testTag("mindful_open_anyway_btn")
            ) {
                Text(if (secondsLeft > 0) "Wait ${secondsLeft}s" else "Open $appLabel")
            }
        }
    )
}

@Composable
fun TipsAndGesturesDialog(
    onDismiss: () -> Unit
) {
    val tips = remember {
        listOf(
            "Universal Search & Math" to "Swipe right or open Search to calculate math (e.g. 245*18 or 15% of 200), call contacts, jump to messages, or open apps.",
            "T9 Smart Dialer & Speed Dial" to "Type contact names directly on the dialpad numbers (e.g. 6-6-6 for Mom). Long-press digits 2–9 to assign or dial Speed Dial contacts.",
            "1-Tap OTP Copy & Scheduled SMS" to "Verification codes in incoming SMS show a 1-tap Copy pill. Use the Schedule button in any chat to queue messages for later.",
            "Focus & Mindful Pause" to "Switch between Standard, Work Focus, and Evening Wind-Down to mute badges, switch to pure OLED black, or add a 5-second breathing pause on distracting apps.",
            "App Locker" to "Lock sensitive apps in Settings → Digital Wellbeing & App Locker behind your device fingerprint, face unlock, or PIN.",
            "Contact QR & vCard Sharing" to "Open any contact and tap Share QR to show a scannable offline QR card or share a .vcf vCard.",
            "My Setups on Inspiration Wall" to "Customize your wallpaper, icons, phone, and messages, then save your own reusable preset card to share or re-apply anytime."
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Tips & Hidden Gestures") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                tips.forEach { (title, body) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("tips_dialog_close")
            ) {
                Text("Got it")
            }
        }
    )
}
