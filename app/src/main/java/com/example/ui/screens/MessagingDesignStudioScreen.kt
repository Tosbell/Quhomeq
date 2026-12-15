package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CommunicationRepository
import com.example.model.DesignBackgroundMode
import com.example.model.FontChoice
import com.example.model.MessageBubbleStyle
import com.example.model.MessageHeaderStyle
import com.example.model.MessagingDesign
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.CommGlyph
import com.example.ui.components.CommGlyphIcon
import com.example.ui.components.DesignBackgroundLayer
import com.example.ui.theme.toFontFamily
import kotlin.math.roundToInt

@Composable
fun MessagingDesignStudioScreen(
    designs: List<MessagingDesign>,
    activeDesignId: String,
    repository: CommunicationRepository,
    onSelectDesign: (String) -> Unit,
    onSaveDesign: (MessagingDesign) -> Unit,
    onCreateDesign: (MessagingDesign?) -> MessagingDesign,
    onDeleteDesign: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onPickBackgroundPhoto: (String) -> Unit,
    onBack: () -> Unit
) {
    var editingDesignId by remember { mutableStateOf<String?>(null) }
    var deleteCandidate by remember { mutableStateOf<MessagingDesign?>(null) }

    val editingSource = remember(editingDesignId, designs) {
        editingDesignId?.let { id -> designs.firstOrNull { it.id == id } }
    }

    BackHandler {
        if (editingDesignId != null) {
            editingDesignId = null
        } else {
            onBack()
        }
    }

    if (editingSource != null) {
        MessagingDesignEditorView(
            source = editingSource,
            repository = repository,
            canDelete = designs.size > 1,
            onSave = { updated ->
                onSaveDesign(updated)
                editingDesignId = null
            },
            onPickBackground = { onPickBackgroundPhoto(editingSource.id) },
            onDelete = { deleteCandidate = editingSource },
            onBack = { editingDesignId = null }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("messaging_design_studio_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Messaging Designs",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Switch, modify, create, or delete chat themes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRestoreDefaults) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Restore built-in designs")
                }
                Surface(
                    onClick = {
                        val created = onCreateDesign(designs.firstOrNull { it.id == activeDesignId })
                        editingDesignId = created.id
                    },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("create_messaging_design_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        Text("Create", color = MaterialTheme.colorScheme.onPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(designs, key = { it.id }) { item ->
                    val isSelected = item.id == activeDesignId
                    MessagingDesignCard(
                        design = item,
                        isSelected = isSelected,
                        canDelete = designs.size > 1,
                        repository = repository,
                        onSelect = { onSelectDesign(item.id) },
                        onEdit = { editingDesignId = item.id },
                        onDuplicate = {
                            val dup = onCreateDesign(item)
                            editingDesignId = dup.id
                        },
                        onDelete = { deleteCandidate = item }
                    )
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete \"${target.name}\"?") },
            text = { Text("This removes the messaging theme from your design library.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDesign(target.id)
                        if (editingDesignId == target.id) editingDesignId = null
                        deleteCandidate = null
                    },
                    modifier = Modifier.testTag("confirm_delete_messaging_design")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MessagingDesignCard(
    design: MessagingDesign,
    isSelected: Boolean,
    canDelete: Boolean,
    repository: CommunicationRepository,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(22.dp)
            )
            .testTag("messaging_design_card_${design.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Miniature Chat Preview
                Box(
                    modifier = Modifier
                        .size(width = 104.dp, height = 108.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    DesignBackgroundLayer(
                        repository = repository,
                        mode = design.backgroundMode,
                        primaryColorHex = design.canvasColorHex,
                        secondaryColorHex = design.canvasSecondaryHex,
                        imageFile = design.backgroundImageFile,
                        dimAlpha = design.backgroundDimAlpha
                    )
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .background(Color(design.headerColorHex))
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text("Chats", color = Color(design.headerTextHex), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(design.incomingBubbleHex))
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text("Hey!", color = Color(design.incomingTextHex), fontSize = 9.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(design.outgoingBubbleHex))
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text("On my way", color = Color(design.outgoingTextHex), fontSize = 9.sp)
                            }
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = design.name,
                            fontFamily = design.fontChoice.toFontFamily(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = "${design.headerStyle.label} · ${design.bubbleStyle.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${design.fontChoice.label} · ${design.bubbleCornerDp}dp radius",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).testTag("edit_messaging_design_${design.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Modify", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onDuplicate,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Duplicate", fontSize = 12.sp)
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_messaging_design_${design.id}")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun MessagingDesignEditorView(
    source: MessagingDesign,
    repository: CommunicationRepository,
    canDelete: Boolean,
    onSave: (MessagingDesign) -> Unit,
    onPickBackground: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    var draft by remember(source.id, source.backgroundImageFile) { mutableStateOf(source) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("messaging_design_editor")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Customize Messaging Theme",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (canDelete) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
            Button(
                onClick = { onSave(draft) },
                modifier = Modifier.padding(end = 8.dp).testTag("save_messaging_design_button")
            ) {
                Text("Save")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                // Live Chat Preview Card
                val corner = draft.bubbleCornerDp.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    DesignBackgroundLayer(
                        repository = repository,
                        mode = draft.backgroundMode,
                        primaryColorHex = draft.canvasColorHex,
                        secondaryColorHex = draft.canvasSecondaryHex,
                        imageFile = draft.backgroundImageFile,
                        dimAlpha = draft.backgroundDimAlpha
                    )
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(draft.headerColorHex))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = draft.name.ifBlank { "Preview Chat" },
                                fontFamily = draft.fontChoice.toFontFamily(),
                                color = Color(draft.headerTextHex),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(corner))
                                    .background(Color(draft.incomingBubbleHex))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Really love this custom chat layout!",
                                    fontFamily = draft.fontChoice.toFontFamily(),
                                    color = Color(draft.incomingTextHex),
                                    fontSize = 13.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .clip(RoundedCornerShape(corner))
                                    .background(Color(draft.outgoingBubbleHex))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Built right inside QuHome.",
                                    fontFamily = draft.fontChoice.toFontFamily(),
                                    color = Color(draft.outgoingTextHex),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                    label = { Text("Theme Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("messaging_design_name_input")
                )
            }

            item {
                OutlinedButton(
                    onClick = onPickBackground,
                    modifier = Modifier.fillMaxWidth().testTag("msg_editor_pick_bg")
                ) {
                    CommGlyphIcon(CommGlyph.PHOTO, MaterialTheme.colorScheme.primary, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Chat Wallpaper Photo")
                }
            }

            item {
                MsgEditorLabel("Header Style")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MessageHeaderStyle.entries.forEach { style ->
                        FilterChip(
                            selected = draft.headerStyle == style,
                            onClick = { draft = draft.copy(headerStyle = style) },
                            label = { Text(style.label) }
                        )
                    }
                }
            }

            item {
                MsgEditorLabel("Bubble Shape & Radius (${draft.bubbleCornerDp}dp)")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MessageBubbleStyle.entries.forEach { style ->
                        FilterChip(
                            selected = draft.bubbleStyle == style,
                            onClick = { draft = draft.copy(bubbleStyle = style) },
                            label = { Text(style.label) }
                        )
                    }
                }
                Slider(
                    value = draft.bubbleCornerDp.toFloat(),
                    onValueChange = { draft = draft.copy(bubbleCornerDp = it.roundToInt()) },
                    valueRange = 6f..24f
                )
            }

            item {
                MsgEditorLabel("Chat Canvas Mode")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DesignBackgroundMode.entries.forEach { mode ->
                        FilterChip(
                            selected = draft.backgroundMode == mode,
                            onClick = { draft = draft.copy(backgroundMode = mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                if (draft.backgroundMode == DesignBackgroundMode.CUSTOM_PHOTO) {
                    Text("Wallpaper Dim: ${(draft.backgroundDimAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = draft.backgroundDimAlpha,
                        onValueChange = { draft = draft.copy(backgroundDimAlpha = it) },
                        valueRange = 0f..0.80f
                    )
                }
            }

            item {
                MsgEditorLabel("Header Color")
                ColorSwatchPickerRow(draft.headerColorHex, { draft = draft.copy(headerColorHex = it) })
            }
            item {
                MsgEditorLabel("Header Text Color")
                ColorSwatchPickerRow(draft.headerTextHex, { draft = draft.copy(headerTextHex = it) })
            }
            item {
                MsgEditorLabel("Chat Canvas Background")
                ColorSwatchPickerRow(draft.canvasColorHex, { draft = draft.copy(canvasColorHex = it) })
            }
            item {
                MsgEditorLabel("Incoming Bubble Color")
                ColorSwatchPickerRow(draft.incomingBubbleHex, { draft = draft.copy(incomingBubbleHex = it) })
            }
            item {
                MsgEditorLabel("Incoming Text Color")
                ColorSwatchPickerRow(draft.incomingTextHex, { draft = draft.copy(incomingTextHex = it) })
            }
            item {
                MsgEditorLabel("Outgoing Bubble Color")
                ColorSwatchPickerRow(draft.outgoingBubbleHex, { draft = draft.copy(outgoingBubbleHex = it) })
            }
            item {
                MsgEditorLabel("Outgoing Text Color")
                ColorSwatchPickerRow(draft.outgoingTextHex, { draft = draft.copy(outgoingTextHex = it) })
            }
            item {
                MsgEditorLabel("Accent / FAB Color")
                ColorSwatchPickerRow(draft.accentColorHex, { draft = draft.copy(accentColorHex = it) })
            }

            item {
                MsgEditorLabel("Typography & Chat Options")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontChoice.entries.forEach { font ->
                        FilterChip(
                            selected = draft.fontChoice == font,
                            onClick = { draft = draft.copy(fontChoice = font) },
                            label = { Text(font.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                MsgSwitchRow("Show Contact Avatars in Thread", draft.showAvatarsInChat) {
                    draft = draft.copy(showAvatarsInChat = it)
                }
                MsgSwitchRow("Show Message Timestamps", draft.showTimestamps) {
                    draft = draft.copy(showTimestamps = it)
                }
                MsgSwitchRow("Curved Bottom Quick-Action Dock", draft.showCurvedAttachmentDock) {
                    draft = draft.copy(showCurvedAttachmentDock = it)
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun MsgEditorLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun MsgSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
