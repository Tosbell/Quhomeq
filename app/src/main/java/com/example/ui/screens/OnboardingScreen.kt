package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HomeDesignTheme
import com.example.model.IconShape
import com.example.model.PhoneCallDesign
import com.example.model.ThemePresetBlueprints
import com.example.system.OemBrand
import com.example.ui.components.CommGlyph
import com.example.ui.components.CommGlyphIcon
import com.example.ui.components.MinimalistThemeBackdrop
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.LocalQuietSemanticColors
import com.example.ui.theme.bestContrastInk
import com.example.ui.theme.toFontFamily

@Composable
fun OnboardingScreen(
    selectedHomeTheme: HomeDesignTheme,
    phoneDesigns: List<PhoneCallDesign>,
    activePhoneDesignId: String,
    detectedBrand: OemBrand,
    deviceDisplayLabel: String,
    isDefaultHome: Boolean,
    isDefaultDialer: Boolean,
    isBatteryUnrestricted: Boolean,
    hasContactsPermission: Boolean,
    hasCallLogPermission: Boolean,
    hasSmsPermission: Boolean,
    isNotificationListenerEnabled: Boolean,
    onSelectHomeTheme: (HomeDesignTheme) -> Unit,
    onSelectPhoneDesign: (String) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onOpenOemSurvivalHelper: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenOemAutostart: () -> Unit,
    onRequestPhonePermissions: () -> Unit,
    onRequestContactsPermissions: () -> Unit,
    onRequestSmsPermissions: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onComplete: () -> Unit,
    onSkip: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) } // 0 = Style, 1 = Defaults & OEM, 2 = Privacy & Permissions

    BackHandler {
        if (step > 0) {
            step -= 1
        } else {
            onSkip()
        }
    }

    val activePhoneDesign = remember(phoneDesigns, activePhoneDesignId) {
        phoneDesigns.firstOrNull { it.id == activePhoneDesignId } ?: phoneDesigns.firstOrNull()
    }

    val islandTop = LocalDynamicIslandTopClearance.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .padding(top = islandTop)
            .navigationBarsPadding()
            .testTag("onboarding_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            // Top bar with Back / Step counter / Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step -= 1 },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("onboarding_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous step"
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Q",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                        Text(
                            text = "QuHome Setup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("onboarding_skip_btn")
                ) {
                    Text("Skip")
                }
            }

            Spacer(Modifier.height(6.dp))

            // 3-Step Visual Stepper
            OnboardingStepIndicator(
                currentStep = step,
                onSelectStep = { step = it }
            )

            Spacer(Modifier.height(14.dp))

            // Step Content (Scrollable so compact viewports never clip)
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding_step_content"
            ) { targetStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (targetStep) {
                        0 -> StepOneVisualPreset(
                            selectedHomeTheme = selectedHomeTheme,
                            phoneDesigns = phoneDesigns,
                            activePhoneDesign = activePhoneDesign,
                            onSelectHomeTheme = onSelectHomeTheme,
                            onSelectPhoneDesign = onSelectPhoneDesign
                        )

                        1 -> StepTwoDefaultsAndOem(
                            detectedBrand = detectedBrand,
                            deviceDisplayLabel = deviceDisplayLabel,
                            isDefaultHome = isDefaultHome,
                            isDefaultDialer = isDefaultDialer,
                            isBatteryUnrestricted = isBatteryUnrestricted,
                            onRequestDefaultHome = onRequestDefaultHome,
                            onRequestDefaultDialer = onRequestDefaultDialer,
                            onOpenOemSurvivalHelper = onOpenOemSurvivalHelper,
                            onOpenBatterySettings = onOpenBatterySettings,
                            onOpenOemAutostart = onOpenOemAutostart
                        )

                        else -> StepThreePrivacyPermissions(
                            hasCallLogPermission = hasCallLogPermission,
                            hasContactsPermission = hasContactsPermission,
                            hasSmsPermission = hasSmsPermission,
                            isNotificationListenerEnabled = isNotificationListenerEnabled,
                            onRequestPhonePermissions = onRequestPhonePermissions,
                            onRequestContactsPermissions = onRequestContactsPermissions,
                            onRequestSmsPermissions = onRequestSmsPermissions,
                            onOpenNotificationAccessSettings = onOpenNotificationAccessSettings
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            Spacer(Modifier.height(10.dp))

            // Bottom Primary CTA Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        modifier = Modifier
                            .weight(0.4f)
                            .height(50.dp)
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) {
                            step += 1
                        } else {
                            onComplete()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag(if (step < 2) "onboarding_next_btn" else "onboarding_finish_btn")
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Continue to Defaults"
                            1 -> "Continue to Privacy"
                            else -> "Enter QuHome"
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepIndicator(
    currentStep: Int,
    onSelectStep: (Int) -> Unit
) {
    val labels = listOf("1. Style", "2. Defaults & Keep-Alive", "3. Privacy")
    val successColor = LocalQuietSemanticColors.current.success
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { idx, label ->
            val active = idx == currentStep
            val completed = idx < currentStep
            val bg = when {
                active -> MaterialTheme.colorScheme.primary
                completed -> successColor.copy(alpha = 0.16f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            }
            val fg = when {
                active -> MaterialTheme.colorScheme.onPrimary
                completed -> successColor
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                onClick = { onSelectStep(idx) },
                shape = RoundedCornerShape(14.dp),
                color = bg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_stepper_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (completed) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (active || completed) FontWeight.SemiBold else FontWeight.Normal,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StepOneVisualPreset(
    selectedHomeTheme: HomeDesignTheme,
    phoneDesigns: List<PhoneCallDesign>,
    activePhoneDesign: PhoneCallDesign?,
    onSelectHomeTheme: (HomeDesignTheme) -> Unit,
    onSelectPhoneDesign: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "A Clean Phone.\nZero Ads. Zero Bloat.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Pick your starting Home look and Incoming Call style. You can create unlimited custom themes anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Live Paired Preview Card with real preset artwork, typography & shapes
        val blueprint = remember(selectedHomeTheme) { ThemePresetBlueprints.forTheme(selectedHomeTheme) }
        val callBg = activePhoneDesign?.let { Color(it.backgroundColorHex) } ?: Color(0xFF141517)
        val callAccent = activePhoneDesign?.let { Color(it.primaryAccentHex) } ?: Color(0xFF22C55E)
        val callDecline = Color(activePhoneDesign?.declineAccentHex ?: 0xFFEF4444)
        val homeAccent = Color(
            if (selectedHomeTheme.prefersDark) selectedHomeTheme.defaultAccent.darkPrimaryHex
            else selectedHomeTheme.defaultAccent.lightPrimaryHex
        )
        val homeInk = if (selectedHomeTheme.prefersDark) Color(0xFFF8FAFC) else Color(0xFF15181F)
        val dockTileShape = when (blueprint.iconShape) {
            IconShape.CIRCLE -> CircleShape
            IconShape.ROUNDED_SQUARE -> RoundedCornerShape(6.dp)
            IconShape.SQUIRCLE -> RoundedCornerShape(8.dp)
            IconShape.PEBBLE -> RoundedCornerShape(topStart = 12.dp, topEnd = 6.dp, bottomStart = 6.dp, bottomEnd = 12.dp)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_live_preview"),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Home Mini Preview with real MinimalistThemeBackdrop
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(136.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, homeAccent.copy(alpha = 0.48f), RoundedCornerShape(22.dp))
            ) {
                MinimalistThemeBackdrop(
                    theme = selectedHomeTheme,
                    isDark = selectedHomeTheme.prefersDark,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "09:41",
                            fontFamily = blueprint.displayFont.toFontFamily(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Light,
                            color = homeInk
                        )
                        Text(
                            text = selectedHomeTheme.title,
                            fontFamily = blueprint.bodyFont.toFontFamily(),
                            fontSize = 11.sp,
                            color = homeAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(dockTileShape)
                                    .background(
                                        if (idx == 0) homeAccent else homeInk.copy(alpha = 0.16f)
                                    )
                            )
                        }
                    }
                }
            }

            // Incoming Call Mini Preview
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(136.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(callBg)
                    .border(1.5.dp, callAccent.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = activePhoneDesign?.name ?: "Call Theme",
                    fontFamily = (activePhoneDesign?.fontChoice ?: blueprint.bodyFont).toFontFamily(),
                    fontSize = 11.sp,
                    color = Color(activePhoneDesign?.onSurfaceColorHex ?: 0xFFFFFFFF).copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(callAccent.copy(alpha = 0.25f))
                        .border(1.5.dp, callAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "JD",
                        color = Color(activePhoneDesign?.onSurfaceColorHex ?: 0xFFFFFFFF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(callDecline),
                        contentAlignment = Alignment.Center
                    ) {
                        CommGlyphIcon(CommGlyph.END_CALL, bestContrastInk(callDecline), Modifier.size(12.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(callAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = bestContrastInk(callAccent), modifier = Modifier.size(12.dp))
                    }
                }
            }
        }

        Text(
            text = "Home Screen Preset",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeDesignTheme.entries.forEach { preset ->
                val selected = preset == selectedHomeTheme
                Surface(
                    onClick = { onSelectHomeTheme(preset) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (selected) 1.8.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .testTag("onboarding_home_preset_${preset.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val swatchColor = Color(
                            if (preset.prefersDark) preset.defaultAccent.darkPrimaryHex
                            else preset.defaultAccent.lightPrimaryHex
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatchColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = bestContrastInk(swatchColor), modifier = Modifier.size(16.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Incoming Call & Dialer Style",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            phoneDesigns.take(6).forEach { design ->
                FilterChip(
                    selected = design.id == activePhoneDesign?.id,
                    onClick = { onSelectPhoneDesign(design.id) },
                    label = { Text(design.name, fontSize = 12.sp) },
                    modifier = Modifier.testTag("onboarding_phone_preset_${design.id}")
                )
            }
        }
    }
}

@Composable
private fun StepTwoDefaultsAndOem(
    detectedBrand: OemBrand,
    deviceDisplayLabel: String,
    isDefaultHome: Boolean,
    isDefaultDialer: Boolean,
    isBatteryUnrestricted: Boolean,
    onRequestDefaultHome: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onOpenOemSurvivalHelper: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenOemAutostart: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Set Defaults &\nStay Fast in Background",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Make QuHome your default Home and Phone app so custom call themes replace the stock screen reliably.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SetupActionCard(
            icon = Icons.Rounded.Home,
            title = "Default Home Launcher",
            subtitle = if (isDefaultHome) "QuHome is your active Home screen." else "Replaces ad-filled stock launchers with QuHome.",
            isReady = isDefaultHome,
            buttonLabel = if (isDefaultHome) "Active" else "Set Default",
            testTag = "onboarding_default_home_btn",
            onClick = onRequestDefaultHome
        )

        SetupActionCard(
            icon = Icons.Rounded.Call,
            title = "Default Phone & Call Screen",
            subtitle = if (isDefaultDialer) "QuHome handles incoming & outgoing calls." else "Required for custom incoming call backgrounds & caller photos.",
            isReady = isDefaultDialer,
            buttonLabel = if (isDefaultDialer) "Active" else "Set Default",
            testTag = "onboarding_default_dialer_btn",
            onClick = onRequestDefaultDialer
        )

        // OEM Keep-Alive Highlight Card (Infinix / Tecno / Xiaomi / Android)
        val semantic = LocalQuietSemanticColors.current
        val warnColor = if (isBatteryUnrestricted) semantic.success else semantic.warning
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = warnColor.copy(alpha = 0.10f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, warnColor.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .testTag("onboarding_oem_keepalive_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isBatteryUnrestricted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = warnColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${detectedBrand.shortName} Keep-Alive (${detectedBrand.romName})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$deviceDisplayLabel · Battery: ${if (isBatteryUnrestricted) "Unrestricted" else "May restrict background"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = warnColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Text(
                    text = "Phones from Infinix, Tecno, Xiaomi, OPPO, and Vivo aggressively pause background apps. Allowing Autostart & Unrestricted Battery ensures your incoming call screens always appear.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenOemAutostart,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_autostart_btn")
                    ) {
                        Text("Autostart", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenBatterySettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_battery_btn")
                    ) {
                        Text("Battery", fontSize = 12.sp)
                    }
                }
                Button(
                    onClick = onOpenOemSurvivalHelper,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_open_oem_guide_btn")
                ) {
                    Text("Open Step-by-Step OEM Guide", fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun StepThreePrivacyPermissions(
    hasCallLogPermission: Boolean,
    hasContactsPermission: Boolean,
    hasSmsPermission: Boolean,
    isNotificationListenerEnabled: Boolean,
    onRequestPhonePermissions: () -> Unit,
    onRequestContactsPermissions: () -> Unit,
    onRequestSmsPermissions: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "100% On-Device Privacy",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        val privacySuccess = LocalQuietSemanticColors.current.success
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = privacySuccess.copy(alpha = 0.12f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, privacySuccess.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .testTag("onboarding_privacy_promise_card")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(privacySuccess.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = privacySuccess, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Private Local Storage Only",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Your call logs, messages, contacts, and themes stay strictly inside your phone's local database. Zero ads, zero data collection.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Text(
            text = "Optional Permissions (Grant only what you use)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )

        SetupActionCard(
            icon = Icons.Rounded.Call,
            title = "Phone & Call History",
            subtitle = "Shows your device's recent calls and lets you dial directly from QuHome.",
            isReady = hasCallLogPermission,
            buttonLabel = if (hasCallLogPermission) "Granted" else "Allow",
            testTag = "onboarding_perm_phone_btn",
            onClick = onRequestPhonePermissions
        )

        SetupActionCard(
            icon = Icons.Rounded.Person,
            title = "Contacts",
            subtitle = "Displays caller names, profile photos, and lets you assign per-contact call & chat themes.",
            isReady = hasContactsPermission,
            buttonLabel = if (hasContactsPermission) "Granted" else "Allow",
            testTag = "onboarding_perm_contacts_btn",
            onClick = onRequestContactsPermissions
        )

        SetupActionCard(
            icon = Icons.Rounded.Notifications,
            title = "Notification Badges",
            subtitle = "Optional — shows clean unread counts on your Home screen and Drawer app icons.",
            isReady = isNotificationListenerEnabled,
            buttonLabel = if (isNotificationListenerEnabled) "Enabled" else "Enable",
            testTag = "onboarding_perm_notifications_btn",
            onClick = onOpenNotificationAccessSettings
        )

        SetupActionCard(
            icon = Icons.Rounded.Call,
            title = "SMS Messages (Optional)",
            subtitle = "Syncs carrier SMS threads into QuHome's customizable messaging themes.",
            isReady = hasSmsPermission,
            buttonLabel = if (hasSmsPermission) "Granted" else "Allow",
            testTag = "onboarding_perm_sms_btn",
            onClick = onRequestSmsPermissions
        )
    }
}

@Composable
private fun SetupActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isReady: Boolean,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    val activeGreen = LocalQuietSemanticColors.current.success
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isReady) activeGreen.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isReady) activeGreen.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isReady) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (isReady) activeGreen else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(50),
                color = if (isReady) activeGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(testTag)
            ) {
                Text(
                    text = buttonLabel,
                    color = if (isReady) activeGreen else MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }
}
