package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CommunicationRepository
import com.example.model.DesignBackgroundMode
import com.example.model.FontChoice
import com.example.model.IncomingCallLayout
import com.example.model.KeypadStyle
import com.example.model.MessageBubbleStyle
import com.example.model.MessageHeaderStyle
import com.example.model.MessagingDesign
import com.example.model.PhoneCallDesign
import com.example.ui.theme.bestContrastInk
import com.example.ui.theme.isBrightColor
import com.example.ui.theme.toFontFamily
import java.util.UUID
import kotlin.math.roundToInt

enum class MiniThemeEditorTab(val label: String) {
    INCOMING_CALL("Incoming Call"),
    MESSAGING("Messaging")
}

private data class QuickPalettePreset(
    val label: String,
    val primaryBgHex: Long,
    val secondaryBgHex: Long,
    val surfaceHex: Long,
    val accentHex: Long,
    val onSurfaceHex: Long
)

private val MINI_PALETTE_PRESETS = listOf(
    QuickPalettePreset("3D Paper", 0xFFECEFF4, 0xFFDCE3EC, 0xFFFDFEFF, 0xFF10B981, 0xFF334155),
    QuickPalettePreset("Obsidian", 0xFF141517, 0xFF23262E, 0xFF525458, 0xFF22C55E, 0xFFFFFFFF),
    QuickPalettePreset("Midnight Coral", 0xFF191E3A, 0xFF2B224B, 0xFF282F54, 0xFFF44D5A, 0xFFFFFFFF),
    QuickPalettePreset("Aurora Teal", 0xFF0E1D34, 0xFF124559, 0xFF1E3A5F, 0xFF38BDF8, 0xFFE6F4FA),
    QuickPalettePreset("Warm Sage", 0xFFF7F4EE, 0xFFE9E2D4, 0xFFFFFFFF, 0xFF3E6B48, 0xFF1F1B18),
    QuickPalettePreset("Sunset Plum", 0xFF211332, 0xFF4A1D4D, 0xFF35214C, 0xFFF59E0B, 0xFFFFFBEB)
)

/**
 * Compact Mini Theme Editor allowing users to quickly create, live-preview, and save
 * themes for both Incoming Calls and Messages (color palettes, background styles,
 * keypad/bubble styles) without leaving their current workflow.
 */
@Composable
fun ThemeMiniEditorDialog(
    initialTab: MiniThemeEditorTab,
    baseCallDesign: PhoneCallDesign,
    baseMessagingDesign: MessagingDesign,
    repository: CommunicationRepository,
    onDismiss: () -> Unit,
    onSaveCallTheme: (PhoneCallDesign) -> Unit,
    onSaveMessagingTheme: (MessagingDesign) -> Unit,
    onPreviewCallTheme: ((PhoneCallDesign) -> Unit)? = null
) {
    var activeTab by remember { mutableStateOf(initialTab) }

    var callDraft by remember(baseCallDesign.id) {
        mutableStateOf(
            baseCallDesign.copy(
                id = "phone_mini_${UUID.randomUUID().toString().take(8)}",
                name = "${baseCallDesign.name} Custom",
                isBuiltIn = false
            )
        )
    }

    var msgDraft by remember(baseMessagingDesign.id) {
        mutableStateOf(
            baseMessagingDesign.copy(
                id = "msg_mini_${UUID.randomUUID().toString().take(8)}",
                name = "${baseMessagingDesign.name} Custom",
                isBuiltIn = false
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 660.dp)
                .testTag("theme_mini_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Quick Theme Mini Editor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Create, preview & save call or chat styles",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("mini_editor_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close mini editor")
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Mode Switcher (Incoming Call | Messaging)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MiniThemeEditorTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                )
                                .clickable { activeTab = tab }
                                .padding(vertical = 8.dp)
                                .testTag("mini_editor_tab_${tab.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeTab == MiniThemeEditorTab.INCOMING_CALL) {
                        CallMiniEditorBody(
                            draft = callDraft,
                            repository = repository,
                            onChange = { callDraft = it }
                        )
                    } else {
                        MessagingThemeCreatorBody(
                            draft = msgDraft,
                            repository = repository,
                            onChange = { msgDraft = it }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeTab == MiniThemeEditorTab.INCOMING_CALL && onPreviewCallTheme != null) {
                        OutlinedButton(
                            onClick = {
                                onSaveCallTheme(callDraft)
                                onPreviewCallTheme(callDraft)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mini_editor_preview_call_btn")
                        ) {
                            Text("Preview Ring", fontSize = 12.sp)
                        }
                    }
                    Button(
                        onClick = {
                            if (activeTab == MiniThemeEditorTab.INCOMING_CALL) {
                                onSaveCallTheme(callDraft)
                            } else {
                                onSaveMessagingTheme(msgDraft)
                            }
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mini_editor_save_btn")
                    ) {
                        Text(
                            text = if (activeTab == MiniThemeEditorTab.INCOMING_CALL) "Save Call Theme" else "Save Chat Theme",
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dedicated reusable Messaging Visual Theme Creator dialog so users can define,
 * live-preview, and save unique visual themes for their messaging interface.
 */
@Composable
fun MessagingThemeCreatorDialog(
    baseDesign: MessagingDesign,
    repository: CommunicationRepository,
    onDismiss: () -> Unit,
    onSaveTheme: (MessagingDesign) -> Unit
) {
    var draft by remember(baseDesign.id) {
        mutableStateOf(
            baseDesign.copy(
                id = "msg_theme_${UUID.randomUUID().toString().take(8)}",
                name = "${baseDesign.name} Remix",
                isBuiltIn = false
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 650.dp)
                .testTag("messaging_theme_creator_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Messaging Visual Theme Creator",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Define colors, bubbles & canvas for your chats",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close creator")
                    }
                }

                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MessagingThemeCreatorBody(
                        draft = draft,
                        repository = repository,
                        onChange = { draft = it }
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onSaveTheme(draft)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("messaging_creator_save_btn")
                    ) {
                        Text("Save & Apply Theme")
                    }
                }
            }
        }
    }
}

@Composable
private fun CallMiniEditorBody(
    draft: PhoneCallDesign,
    repository: CommunicationRepository,
    onChange: (PhoneCallDesign) -> Unit
) {
    val bgLight = rememberDesignIsLight(
        repository = repository,
        mode = draft.backgroundMode,
        primaryColorHex = draft.backgroundColorHex,
        imageFile = draft.backgroundImageFile,
        dimAlpha = draft.backgroundDimAlpha
    )
    val previewInk = if (bgLight) Color(0xFF0F172A) else Color.White
    val previewFont = draft.fontChoice.toFontFamily()
    val acceptBg = Color(draft.primaryAccentHex)
    val declineBg = Color(draft.declineAccentHex)

    // Live Incoming Call Mini Preview
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(136.dp)
            .clip(RoundedCornerShape(20.dp))
            .testTag("mini_editor_call_preview")
    ) {
        DesignBackgroundLayer(
            repository = repository,
            mode = draft.backgroundMode,
            primaryColorHex = draft.backgroundColorHex,
            secondaryColorHex = draft.backgroundSecondaryHex,
            imageFile = draft.backgroundImageFile,
            dimAlpha = draft.backgroundDimAlpha
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Incoming Call · ${draft.callLayout.label}",
                fontFamily = previewFont,
                fontSize = 10.sp,
                color = previewInk.copy(alpha = 0.78f),
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(draft.avatarShape.toComposeShape())
                        .background(acceptBg.copy(alpha = 0.35f))
                        .border(1.5.dp, acceptBg, draft.avatarShape.toComposeShape()),
                    contentAlignment = Alignment.Center
                ) {
                    Text("AL", fontFamily = previewFont, color = previewInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Column {
                    Text("Alex Rivera", fontFamily = previewFont, color = previewInk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("+1 555-0192", fontFamily = previewFont, color = previewInk.copy(alpha = 0.72f), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(declineBg),
                    contentAlignment = Alignment.Center
                ) {
                    CommGlyphIcon(CommGlyph.END_CALL, bestContrastInk(declineBg), Modifier.size(16.dp))
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(acceptBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, tint = bestContrastInk(acceptBg), modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    OutlinedTextField(
        value = draft.name,
        onValueChange = { onChange(draft.copy(name = it)) },
        label = { Text("Theme Name") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mini_editor_call_name_input")
    )

    Text("Quick Color Palettes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MINI_PALETTE_PRESETS.forEach { preset ->
            Surface(
                onClick = {
                    onChange(
                        draft.copy(
                            backgroundColorHex = preset.primaryBgHex,
                            backgroundSecondaryHex = preset.secondaryBgHex,
                            surfaceColorHex = preset.surfaceHex,
                            primaryAccentHex = preset.accentHex,
                            onSurfaceColorHex = preset.onSurfaceHex
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(preset.primaryBgHex), Color(preset.accentHex))))
                    )
                    Text(preset.label, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    Text("Background Style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val availableModes = buildList {
            add(DesignBackgroundMode.SOLID)
            add(DesignBackgroundMode.GRADIENT)
            if (draft.backgroundImageFile != null) add(DesignBackgroundMode.CUSTOM_PHOTO)
        }
        availableModes.forEach { mode ->
            FilterChip(
                selected = draft.backgroundMode == mode,
                onClick = { onChange(draft.copy(backgroundMode = mode)) },
                label = { Text(mode.label, fontSize = 12.sp) }
            )
        }
    }

    Text("Background Color", style = MaterialTheme.typography.labelSmall)
    ColorSwatchPickerRow(
        selectedHex = draft.backgroundColorHex,
        onSelect = { hex ->
            val light = Color(hex).luminance() > 0.55f
            onChange(
                draft.copy(
                    backgroundColorHex = hex,
                    onSurfaceColorHex = if (light) 0xFF1E293B else 0xFFFFFFFF
                )
            )
        }
    )

    if (draft.backgroundMode == DesignBackgroundMode.GRADIENT) {
        Text("Gradient Secondary Color", style = MaterialTheme.typography.labelSmall)
        ColorSwatchPickerRow(
            selectedHex = draft.backgroundSecondaryHex,
            onSelect = { onChange(draft.copy(backgroundSecondaryHex = it)) }
        )
    }

    Text("Accept & Accent Color", style = MaterialTheme.typography.labelSmall)
    ColorSwatchPickerRow(
        selectedHex = draft.primaryAccentHex,
        onSelect = { onChange(draft.copy(primaryAccentHex = it)) }
    )

    Text("Decline Button Color", style = MaterialTheme.typography.labelSmall)
    ColorSwatchPickerRow(
        selectedHex = draft.declineAccentHex,
        onSelect = { onChange(draft.copy(declineAccentHex = it)) }
    )

    Text("Typography", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FontChoice.entries.forEach { font ->
            FilterChip(
                selected = draft.fontChoice == font,
                onClick = { onChange(draft.copy(fontChoice = font)) },
                label = { Text(font.label, fontFamily = font.toFontFamily(), fontSize = 11.sp) }
            )
        }
    }

    Text("Call Layout", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IncomingCallLayout.entries.forEach { layout ->
            FilterChip(
                selected = draft.callLayout == layout,
                onClick = { onChange(draft.copy(callLayout = layout)) },
                label = { Text(layout.label, fontSize = 11.sp) }
            )
        }
    }

    Text("Dialpad Key Style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        KeypadStyle.entries.forEach { style ->
            FilterChip(
                selected = draft.keypadStyle == style,
                onClick = { onChange(draft.copy(keypadStyle = style)) },
                label = { Text(style.label, fontSize = 11.sp) }
            )
        }
    }
}

@Composable
fun MessagingThemeCreatorBody(
    draft: MessagingDesign,
    repository: CommunicationRepository,
    onChange: (MessagingDesign) -> Unit
) {
    val msgFont = draft.fontChoice.toFontFamily()
    // Live Messaging Bubble Preview
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .clip(RoundedCornerShape(20.dp))
            .testTag("messaging_creator_preview")
    ) {
        DesignBackgroundLayer(
            repository = repository,
            mode = draft.backgroundMode,
            primaryColorHex = draft.canvasColorHex,
            secondaryColorHex = draft.canvasSecondaryHex,
            imageFile = draft.backgroundImageFile,
            dimAlpha = draft.backgroundDimAlpha
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(draft.headerColorHex))
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(
                    text = draft.name.ifBlank { "My Chat Theme" },
                    fontFamily = msgFont,
                    color = Color(draft.headerTextHex),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(draft.bubbleCornerDp.dp))
                        .background(Color(draft.incomingBubbleHex))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Love this custom look!",
                        fontFamily = msgFont,
                        color = Color(draft.incomingTextHex),
                        fontSize = 12.sp
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(draft.bubbleCornerDp.dp))
                            .background(Color(draft.outgoingBubbleHex))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Saved privately on QuHome",
                            fontFamily = msgFont,
                            color = Color(draft.outgoingTextHex),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    OutlinedTextField(
        value = draft.name,
        onValueChange = { onChange(draft.copy(name = it)) },
        label = { Text("Messaging Theme Name") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("messaging_creator_name_input")
    )

    Text("Quick Color Palettes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MINI_PALETTE_PRESETS.forEach { preset ->
            val lightCanvas = Color(preset.primaryBgHex).luminance() > 0.55f
            val outgoingInkHex = if (isBrightColor(Color(preset.accentHex))) 0xFF111827 else 0xFFFFFFFF
            Surface(
                onClick = {
                    onChange(
                        draft.copy(
                            headerColorHex = preset.primaryBgHex,
                            headerTextHex = if (lightCanvas) 0xFF1E293B else 0xFFFFFFFF,
                            canvasColorHex = if (lightCanvas) preset.primaryBgHex else 0xFF10131A,
                            canvasSecondaryHex = preset.secondaryBgHex,
                            incomingBubbleHex = if (lightCanvas) 0xFFE8EEF9 else 0xFF202636,
                            incomingTextHex = if (lightCanvas) 0xFF1D243B else 0xFFF1F5F9,
                            outgoingBubbleHex = preset.accentHex,
                            outgoingTextHex = outgoingInkHex,
                            accentColorHex = preset.accentHex
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(preset.primaryBgHex), Color(preset.accentHex))))
                    )
                    Text(preset.label, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    Text("Header & Background Style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        MessageHeaderStyle.entries.forEach { style ->
            FilterChip(
                selected = draft.headerStyle == style,
                onClick = { onChange(draft.copy(headerStyle = style)) },
                label = { Text(style.label, fontSize = 11.sp) }
            )
        }
    }

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val availableBgModes = buildList {
            add(DesignBackgroundMode.SOLID)
            add(DesignBackgroundMode.GRADIENT)
            if (draft.backgroundImageFile != null) add(DesignBackgroundMode.CUSTOM_PHOTO)
        }
        availableBgModes.forEach { mode ->
            FilterChip(
                selected = draft.backgroundMode == mode,
                onClick = { onChange(draft.copy(backgroundMode = mode)) },
                label = { Text("Bg: ${mode.label}", fontSize = 11.sp) }
            )
        }
    }

    Text("Typography", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FontChoice.entries.forEach { font ->
            FilterChip(
                selected = draft.fontChoice == font,
                onClick = { onChange(draft.copy(fontChoice = font)) },
                label = { Text(font.label, fontFamily = font.toFontFamily(), fontSize = 11.sp) }
            )
        }
    }

    Text("Bubble Style & Roundness (${draft.bubbleCornerDp}dp)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        MessageBubbleStyle.entries.forEach { style ->
            FilterChip(
                selected = draft.bubbleStyle == style,
                onClick = { onChange(draft.copy(bubbleStyle = style)) },
                label = { Text(style.label, fontSize = 11.sp) }
            )
        }
    }
    Slider(
        value = draft.bubbleCornerDp.toFloat(),
        onValueChange = { onChange(draft.copy(bubbleCornerDp = it.roundToInt().coerceIn(6, 26))) },
        valueRange = 6f..26f
    )

    Text("Header Color", style = MaterialTheme.typography.labelSmall)
    ColorSwatchPickerRow(
        selectedHex = draft.headerColorHex,
        onSelect = { hex ->
            val light = Color(hex).luminance() > 0.55f
            onChange(draft.copy(headerColorHex = hex, headerTextHex = if (light) 0xFF1D243B else 0xFFFFFFFF))
        }
    )

    Text("Chat Background Color", style = MaterialTheme.typography.labelSmall)
    ColorSwatchPickerRow(
        selectedHex = draft.canvasColorHex,
        onSelect = { onChange(draft.copy(canvasColorHex = it)) }
    )

    Text("Outgoing Bubble Color", style = MaterialTheme.typography.labelSmall)
    ColorSwatchPickerRow(
        selectedHex = draft.outgoingBubbleHex,
        onSelect = { hex ->
            val light = Color(hex).luminance() > 0.6f
            onChange(
                draft.copy(
                    outgoingBubbleHex = hex,
                    accentColorHex = hex,
                    outgoingTextHex = if (light) 0xFF111827 else 0xFFFFFFFF
                )
            )
        }
    )

    Text("Incoming Bubble Color", style = MaterialTheme.typography.labelSmall)
    ColorSwatchPickerRow(
        selectedHex = draft.incomingBubbleHex,
        onSelect = { hex ->
            val light = Color(hex).luminance() > 0.55f
            onChange(
                draft.copy(
                    incomingBubbleHex = hex,
                    incomingTextHex = if (light) 0xFF1D243B else 0xFFF1F5F9
                )
            )
        }
    )
}
