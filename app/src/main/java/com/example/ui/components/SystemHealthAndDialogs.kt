package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppRepository
import com.example.data.LauncherRepository
import com.example.system.CrashRecoveryState
import com.example.ui.theme.LocalPerformanceProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UndoActionSnackbarPill(
    message: String,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 10.dp,
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("undo_action_snackbar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onUndo,
                modifier = Modifier.testTag("undo_action_button")
            ) {
                Text(
                    text = "UNDO",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.inversePrimary
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("undo_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun CrashRecoveryBanner(
    state: CrashRecoveryState,
    hasSnapshots: Boolean,
    onRestoreLatestSnapshot: () -> Unit,
    onClearCacheAndDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isSafeModeActive) return
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("crash_recovery_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Safe recovery mode",
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Crash-Safe Recovery Active",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "QuHome detected repeated startup closures and cleared temporary caches to protect your layout.",
                style = MaterialTheme.typography.bodySmall
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (hasSnapshots) {
                    FilledTonalButton(
                        onClick = onRestoreLatestSnapshot,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("crash_recovery_restore_btn")
                    ) {
                        Text("Restore Snapshot", maxLines = 1)
                    }
                }
                Button(
                    onClick = onClearCacheAndDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("crash_recovery_dismiss_btn")
                ) {
                    Text("Keep Layout & OK", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun SystemHealthDialog(
    appRepository: AppRepository,
    isDefaultHome: Boolean,
    isDefaultDialer: Boolean,
    isBatteryUnrestricted: Boolean,
    snapshots: List<LauncherRepository.LayoutSnapshot>,
    onClearCaches: () -> Unit,
    onSaveSnapshotNow: () -> Unit,
    onRestoreSnapshot: (String) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
    onOpenOemHelper: () -> Unit,
    onDismiss: () -> Unit
) {
    val perf = LocalPerformanceProfile.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val stats = remember(refreshTick) { appRepository.computeCacheStats() }
    val runtime = Runtime.getRuntime()
    val usedHeapMb = remember(refreshTick) {
        ((runtime.totalMemory() - runtime.freeMemory()) / (1024f * 1024f)).coerceAtLeast(1f)
    }
    val maxHeapMb = remember(refreshTick) {
        (runtime.maxMemory() / (1024f * 1024f)).coerceAtLeast(32f)
    }
    val fmtDate = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("system_health_dialog"),
        title = {
            Column {
                Text("System Health & Snapshots", fontWeight = FontWeight.Bold)
                Text(
                    text = perf.summaryBadge,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status Checklist Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HealthStatusRow("Default Home Launcher", isDefaultHome)
                        HealthStatusRow("Default Phone App", isDefaultDialer)
                        HealthStatusRow("Battery Unrestricted", isBatteryUnrestricted)
                        if (!isBatteryUnrestricted) {
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onOpenOemHelper()
                                },
                                modifier = Modifier.testTag("health_open_oem_btn")
                            ) {
                                Text("Open Battery & Background Helper")
                            }
                        }
                    }
                }

                // Memory & Cache Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Memory & Cache",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "App Heap: %.1f / %.0f MB · Icons: %.1f MB · Wallpapers: %.1f MB (%d disk blurs)",
                                usedHeapMb,
                                maxHeapMb,
                                stats.iconCacheBytes / (1024f * 1024f),
                                stats.wallpaperCacheBytes / (1024f * 1024f),
                                stats.diskBlurFileCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = {
                                onClearCaches()
                                refreshTick++
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("health_clear_cache_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                String.format(
                                    Locale.US,
                                    "Clear Icon & Wallpaper Cache (%.1f MB)",
                                    stats.totalCacheBytes / (1024f * 1024f)
                                )
                            )
                        }
                    }
                }

                // Rolling Layout Snapshots (Last 3)
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Layout Snapshots (${snapshots.size}/3)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Auto-saved before preset switches & resets",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onSaveSnapshotNow,
                        modifier = Modifier.testTag("health_save_snapshot_btn")
                    ) {
                        Text("Save Now")
                    }
                }

                if (snapshots.isEmpty()) {
                    Text(
                        text = "No snapshots saved yet. Tap \"Save Now\" or apply a preset to record a restore point.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    snapshots.forEachIndexed { idx, snap ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("layout_snapshot_row_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = snap.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = fmtDate.format(Date(snap.createdAtMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onRestoreSnapshot(snap.id)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("layout_snapshot_restore_$idx")
                                ) {
                                    Text("Restore")
                                }
                                IconButton(
                                    onClick = { onDeleteSnapshot(snap.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete snapshot",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun HealthStatusRow(label: String, ok: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (ok) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Active",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = if (ok) "Active" else "Off",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun QuickReplyTemplatesDialog(
    messages: List<String>,
    onAddMessage: (String) -> Unit,
    onRemoveMessage: (Int) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("quick_reply_templates_dialog"),
        title = { Text("Reject-Call Quick SMS Replies", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "These 1-tap replies appear when declining an incoming call.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(120) },
                        placeholder = { Text("Add a new quick reply...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_reply_add_input")
                    )
                    FilledTonalButton(
                        enabled = draft.isNotBlank() && messages.size < 8,
                        onClick = {
                            onAddMessage(draft)
                            draft = ""
                        },
                        modifier = Modifier.testTag("quick_reply_add_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add", modifier = Modifier.size(18.dp))
                    }
                }

                messages.forEachIndexed { idx, msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onRemoveMessage(idx) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("quick_reply_remove_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Remove reply",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                TextButton(
                    onClick = onResetDefaults,
                    modifier = Modifier.testTag("quick_reply_reset_btn")
                ) {
                    Text("Restore default messages")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
