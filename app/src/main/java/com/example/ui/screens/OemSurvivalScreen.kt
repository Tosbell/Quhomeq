package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.OemActionType
import com.example.system.OemBrand
import com.example.system.OemSurvivalHelper
import com.example.system.OemSurvivalStep
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.LocalQuietSemanticColors
import com.example.ui.theme.bestContrastInk

@Composable
fun OemSurvivalScreen(
    detectedBrand: OemBrand,
    deviceDisplayLabel: String,
    isDefaultHome: Boolean,
    isDefaultDialer: Boolean,
    isBatteryUnrestricted: Boolean,
    completedSteps: Set<String>,
    onToggleStepCompleted: (String) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onOpenOemAutostart: (OemBrand) -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onPreviewIncomingCall: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedBrand by remember(detectedBrand) { mutableStateOf(detectedBrand) }
    val profile = remember(selectedBrand) { OemSurvivalHelper.profileFor(selectedBrand) }
    val checkedCount = remember(profile, completedSteps) {
        profile.steps.count { it.id in completedSteps }
    }
    val progress = if (profile.steps.isEmpty()) 0f else checkedCount.toFloat() / profile.steps.size.toFloat()

    val islandTop = LocalDynamicIslandTopClearance.current
    val semantic = LocalQuietSemanticColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .padding(top = islandTop)
            .navigationBarsPadding()
            .testTag("oem_survival_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("oem_survival_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OEM Keep-Alive Helper",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Detected: $deviceDisplayLabel · ${detectedBrand.shortName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("oem_survival_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Readiness Dashboard
                item(key = "readiness_dashboard") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("oem_readiness_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Live Device Readiness",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ReadinessTile(
                                    label = "Launcher",
                                    statusText = if (isDefaultHome) "Active" else "Set Now",
                                    ready = isDefaultHome,
                                    onClick = onRequestDefaultHome,
                                    testTag = "oem_status_home",
                                    modifier = Modifier.weight(1f)
                                )
                                ReadinessTile(
                                    label = "Phone UI",
                                    statusText = if (isDefaultDialer) "Active" else "Set Now",
                                    ready = isDefaultDialer,
                                    onClick = onRequestDefaultDialer,
                                    testTag = "oem_status_dialer",
                                    modifier = Modifier.weight(1f)
                                )
                                ReadinessTile(
                                    label = "Battery",
                                    statusText = if (isBatteryUnrestricted) "Unrestricted" else "Restricted",
                                    ready = isBatteryUnrestricted,
                                    onClick = onOpenBatterySettings,
                                    testTag = "oem_status_battery",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // OEM Brand Switcher
                item(key = "brand_switcher") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Select Device Brand Guide",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OemBrand.entries.forEach { brand ->
                                val isDetected = brand == detectedBrand
                                FilterChip(
                                    selected = selectedBrand == brand,
                                    onClick = { selectedBrand = brand },
                                    label = {
                                        Text(
                                            text = if (isDetected) "${brand.shortName} (This device)" else brand.shortName,
                                            fontSize = 12.sp
                                        )
                                    },
                                    modifier = Modifier.testTag("oem_brand_chip_${brand.name}")
                                )
                            }
                        }
                    }
                }

                // Brand Explanation Banner + Progress
                item(key = "brand_banner") {
                    val accent = if (selectedBrand.isHighRestriction) {
                        semantic.warning
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = accent.copy(alpha = 0.11f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                            .testTag("oem_profile_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (selectedBrand.isHighRestriction) Icons.Rounded.Warning else Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${selectedBrand.shortName} · ${selectedBrand.romName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = selectedBrand.riskBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = profile.whyItMatters,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Checklist progress",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$checkedCount of ${profile.steps.size} done",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }

                // Step-by-Step Checklist Cards
                itemsIndexed(profile.steps, key = { _, step -> step.id }) { index, step ->
                    val isDone = step.id in completedSteps
                    OemStepCard(
                        stepNumber = index + 1,
                        step = step,
                        isDone = isDone,
                        onToggleDone = { onToggleStepCompleted(step.id) },
                        onTriggerAction = {
                            when (step.actionType) {
                                OemActionType.AUTOSTART -> onOpenOemAutostart(selectedBrand)
                                OemActionType.BATTERY_SETTINGS -> onOpenBatterySettings()
                                OemActionType.APP_INFO -> onOpenAppInfo()
                                OemActionType.DEFAULT_HOME -> onRequestDefaultHome()
                                OemActionType.DEFAULT_DIALER -> onRequestDefaultDialer()
                            }
                        }
                    )
                }

                // Verify Custom Call UI Footer Card
                item(key = "verify_call_ui") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "System App Settings",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Need to adjust autostart, lock-screen permissions, or notifications manually? Open QuHome's Android App Info directly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onOpenAppInfo,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("oem_open_app_info_btn")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open App Info", fontSize = 13.sp)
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
private fun ReadinessTile(
    label: String,
    statusText: String,
    ready: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val activeColor = LocalQuietSemanticColors.current.success
    val pendingColor = MaterialTheme.colorScheme.primary
    val tone = if (ready) activeColor else pendingColor

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = tone.copy(alpha = 0.12f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                    contentDescription = null,
                    tint = tone,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tone,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OemStepCard(
    stepNumber: Int,
    step: OemSurvivalStep,
    isDone: Boolean,
    onToggleDone: () -> Unit,
    onTriggerAction: () -> Unit
) {
    val doneColor = LocalQuietSemanticColors.current.success
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isDone) doneColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("oem_step_card_${step.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isDone) doneColor else MaterialTheme.colorScheme.primaryContainer)
                        .clickable(onClick = onToggleDone)
                        .testTag("oem_step_check_${step.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Mark step incomplete",
                            tint = bestContrastInk(doneColor),
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = stepNumber.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = step.pathHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Text(
                text = step.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onTriggerAction,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("oem_step_action_${step.id}")
                ) {
                    Text(step.actionLabel, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onToggleDone,
                    modifier = Modifier.testTag("oem_step_toggle_${step.id}")
                ) {
                    Text(if (isDone) "Done ✓" else "Mark Done", fontSize = 12.sp)
                }
            }
        }
    }
}
