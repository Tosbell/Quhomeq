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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CommunicationRepository
import com.example.model.AnswerControlStyle
import com.example.model.CallerAvatarShape
import com.example.model.DesignBackgroundMode
import com.example.model.FontChoice
import com.example.model.IncomingCallLayout
import com.example.model.KeypadStyle
import com.example.model.PhoneCallDesign
import com.example.ui.components.CallerAvatarView
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.CommGlyph
import com.example.ui.components.CommGlyphIcon
import com.example.ui.components.DesignBackgroundLayer
import com.example.ui.theme.LocalDynamicIslandTopClearance
import com.example.ui.theme.LocalQuietSemanticColors
import com.example.ui.theme.bestContrastInk
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.isBrightColor
import com.example.ui.theme.toFontFamily

@Composable
fun PhoneDesignStudioScreen(
    designs: List<PhoneCallDesign>,
    activeDesignId: String,
    repository: CommunicationRepository,
    onSelectDesign: (String) -> Unit,
    onSaveDesign: (PhoneCallDesign) -> Unit,
    onCreateDesign: (PhoneCallDesign?) -> PhoneCallDesign,
    onDeleteDesign: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onPickBackgroundPhoto: (String) -> Unit,
    onPickCallerAvatarPhoto: (String) -> Unit,
    onPreviewIncoming: (String) -> Unit,
    onBack: () -> Unit
) {
    var editingDesignId by remember { mutableStateOf<String?>(null) }
    var deleteCandidate by remember { mutableStateOf<PhoneCallDesign?>(null) }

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
        PhoneDesignEditorView(
            source = editingSource,
            repository = repository,
            canDelete = designs.size > 1,
            onSave = { updated ->
                onSaveDesign(updated)
                editingDesignId = null
            },
            onPickBackground = { onPickBackgroundPhoto(editingSource.id) },
            onPickAvatar = { onPickCallerAvatarPhoto(editingSource.id) },
            onPreviewIncoming = {
                onSaveDesign(it)
                onPreviewIncoming(it.id)
            },
            onDelete = {
                deleteCandidate = editingSource
            },
            onBack = { editingDesignId = null }
        )
    } else {
        val islandTopClearance = LocalDynamicIslandTopClearance.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(top = islandTopClearance)
                .navigationBarsPadding()
                .testTag("phone_design_studio_screen")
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
                        text = "Phone & Call Designs",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Switch, modify, create, or delete dialer & incoming call themes",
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
                        .testTag("create_phone_design_button")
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
                    PhoneDesignCard(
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
                        onPreviewCall = { onPreviewIncoming(item.id) },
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
            text = { Text("This removes the design from your Phone & Call gallery.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDesign(target.id)
                        if (editingDesignId == target.id) editingDesignId = null
                        deleteCandidate = null
                    },
                    modifier = Modifier.testTag("confirm_delete_phone_design")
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
private fun PhoneDesignCard(
    design: PhoneCallDesign,
    isSelected: Boolean,
    canDelete: Boolean,
    repository: CommunicationRepository,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onPreviewCall: () -> Unit,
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
            .testTag("phone_design_card_${design.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Miniature live preview box
                Box(
                    modifier = Modifier
                        .size(width = 92.dp, height = 112.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    DesignBackgroundLayer(
                        repository = repository,
                        mode = design.backgroundMode,
                        primaryColorHex = design.backgroundColorHex,
                        secondaryColorHex = design.backgroundSecondaryHex,
                        imageFile = design.backgroundImageFile,
                        dimAlpha = design.backgroundDimAlpha
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        CallerAvatarView(
                            repository = repository,
                            displayName = design.name,
                            customAvatarFile = design.defaultCallerAvatarFile,
                            devicePhotoUri = null,
                            shape = design.avatarShape,
                            size = 28.dp,
                            accentColor = Color(design.primaryAccentHex),
                            showRing = design.showAvatarRing
                        )
                        // Mini keypad dots
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(3) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    repeat(3) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(if (design.keypadStyle == KeypadStyle.GLASS_SQUIRCLE || design.keypadStyle == KeypadStyle.PILL_MATRIX) RoundedCornerShape(4.dp) else CircleShape)
                                                .background(Color(design.surfaceColorHex))
                                        )
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(design.primaryAccentHex))
                        )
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
                        text = "${design.keypadStyle.label} · ${design.callLayout.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${design.backgroundMode.label} backdrop · ${design.answerControlStyle.label}",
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
                    modifier = Modifier.weight(1f).testTag("edit_phone_design_${design.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Modify", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onPreviewCall,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Preview", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onDuplicate,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Copy", fontSize = 12.sp)
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_phone_design_${design.id}")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete design", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneDesignEditorView(
    source: PhoneCallDesign,
    repository: CommunicationRepository,
    canDelete: Boolean,
    onSave: (PhoneCallDesign) -> Unit,
    onPickBackground: () -> Unit,
    onPickAvatar: () -> Unit,
    onPreviewIncoming: (PhoneCallDesign) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    var draft by remember(source.id, source.backgroundImageFile, source.defaultCallerAvatarFile) {
        mutableStateOf(source)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("phone_design_editor")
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
                text = "Customize Phone Design",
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
                modifier = Modifier.padding(end = 8.dp).testTag("save_phone_design_button")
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
                // Live Call Preview Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    DesignBackgroundLayer(
                        repository = repository,
                        mode = draft.backgroundMode,
                        primaryColorHex = draft.backgroundColorHex,
                        secondaryColorHex = draft.backgroundSecondaryHex,
                        imageFile = draft.backgroundImageFile,
                        dimAlpha = draft.backgroundDimAlpha
                    )
                    val light = draft.backgroundImageFile == null && Color(draft.backgroundColorHex).luminance() > 0.55f
                    val previewInk = if (light) Color(0xFF0F172A) else Color.White
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Incoming call…", color = Color(draft.primaryAccentHex), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Alex Mercer",
                                fontFamily = draft.fontChoice.toFontFamily(),
                                color = previewInk,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("+1 555 234 5678", color = previewInk.copy(alpha = 0.72f), fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                onClick = { onPreviewIncoming(draft) },
                                shape = RoundedCornerShape(50),
                                color = Color(draft.primaryAccentHex)
                            ) {
                                Text(
                                    "Full Preview",
                                    color = bestContrastInk(Color(draft.primaryAccentHex)),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        CallerAvatarView(
                            repository = repository,
                            displayName = "Alex Mercer",
                            customAvatarFile = draft.defaultCallerAvatarFile,
                            devicePhotoUri = null,
                            shape = draft.avatarShape,
                            size = 84.dp,
                            accentColor = Color(draft.primaryAccentHex),
                            showRing = draft.showAvatarRing
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                    label = { Text("Design Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("phone_design_name_input")
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onPickBackground,
                        modifier = Modifier.weight(1f).testTag("phone_editor_pick_bg")
                    ) {
                        CommGlyphIcon(CommGlyph.PHOTO, MaterialTheme.colorScheme.primary, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Background")
                    }
                    OutlinedButton(
                        onClick = onPickAvatar,
                        modifier = Modifier.weight(1f).testTag("phone_editor_pick_avatar")
                    ) {
                        Text("Pick Profile Pic")
                    }
                }
            }

            item {
                EditorSectionLabel("Keypad Style")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeypadStyle.entries.forEach { style ->
                        FilterChip(
                            selected = draft.keypadStyle == style,
                            onClick = { draft = draft.copy(keypadStyle = style) },
                            label = { Text(style.label) }
                        )
                    }
                }
            }

            item {
                EditorSectionLabel("Incoming Call Layout")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IncomingCallLayout.entries.forEach { layout ->
                        FilterChip(
                            selected = draft.callLayout == layout,
                            onClick = { draft = draft.copy(callLayout = layout) },
                            label = { Text(layout.label) }
                        )
                    }
                }
            }

            item {
                EditorSectionLabel("Answer Control")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnswerControlStyle.entries.forEach { style ->
                        FilterChip(
                            selected = draft.answerControlStyle == style,
                            onClick = { draft = draft.copy(answerControlStyle = style) },
                            label = { Text(style.label) }
                        )
                    }
                }
            }

            item {
                EditorSectionLabel("Background Style")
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
                    Spacer(Modifier.height(6.dp))
                    Text("Photo Dim Overlay: ${(draft.backgroundDimAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = draft.backgroundDimAlpha,
                        onValueChange = { draft = draft.copy(backgroundDimAlpha = it) },
                        valueRange = 0.05f..0.82f
                    )
                }
            }

            item {
                val bgColor = Color(draft.backgroundColorHex)
                val textColor = Color(draft.onSurfaceColorHex)
                val textContrast = contrastRatio(textColor, bgColor)
                if (draft.backgroundMode != DesignBackgroundMode.CUSTOM_PHOTO && textContrast < 4.0f) {
                    val semantic = LocalQuietSemanticColors.current
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = semantic.warning.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Low text contrast (${String.format("%.1f", textContrast)}:1) on this background",
                                style = MaterialTheme.typography.labelMedium,
                                color = semantic.warning,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    val lightBg = isBrightColor(bgColor)
                                    draft = draft.copy(
                                        onSurfaceColorHex = if (lightBg) 0xFF0F172A else 0xFFFFFFFF,
                                        surfaceColorHex = if (lightBg) 0xFFF1F5F9 else 0xFF232834
                                    )
                                }
                            ) {
                                Text("Auto-Fix")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                EditorSectionLabel("Background Primary Color")
                ColorSwatchPickerRow(
                    selectedHex = draft.backgroundColorHex,
                    onSelect = { newBgHex ->
                        val newBg = Color(newBgHex)
                        val lightBg = isBrightColor(newBg)
                        val needsAutoText = contrastRatio(Color(draft.onSurfaceColorHex), newBg) < 4.0f
                        draft = draft.copy(
                            backgroundColorHex = newBgHex,
                            onSurfaceColorHex = if (needsAutoText) {
                                if (lightBg) 0xFF0F172A else 0xFFFFFFFF
                            } else {
                                draft.onSurfaceColorHex
                            },
                            surfaceColorHex = if (needsAutoText) {
                                if (lightBg) 0xFFF1F5F9 else 0xFF232834
                            } else {
                                draft.surfaceColorHex
                            }
                        )
                    }
                )
            }

            if (draft.backgroundMode == DesignBackgroundMode.GRADIENT) {
                item {
                    EditorSectionLabel("Background Gradient Secondary")
                    ColorSwatchPickerRow(
                        selectedHex = draft.backgroundSecondaryHex,
                        onSelect = { draft = draft.copy(backgroundSecondaryHex = it) }
                    )
                }
            }

            item {
                EditorSectionLabel("Dial Button Color")
                ColorSwatchPickerRow(
                    selectedHex = draft.surfaceColorHex,
                    onSelect = { draft = draft.copy(surfaceColorHex = it) }
                )
            }

            item {
                EditorSectionLabel("Text / Digit Color")
                ColorSwatchPickerRow(
                    selectedHex = draft.onSurfaceColorHex,
                    onSelect = { draft = draft.copy(onSurfaceColorHex = it) }
                )
            }

            item {
                EditorSectionLabel("Call / Accent Color")
                ColorSwatchPickerRow(
                    selectedHex = draft.primaryAccentHex,
                    onSelect = { draft = draft.copy(primaryAccentHex = it) }
                )
            }

            item {
                EditorSectionLabel("Decline / End Call Color")
                ColorSwatchPickerRow(
                    selectedHex = draft.declineAccentHex,
                    onSelect = { draft = draft.copy(declineAccentHex = it) }
                )
            }

            item {
                EditorSectionLabel("Caller Profile Shape & Typography")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CallerAvatarShape.entries.forEach { shape ->
                        FilterChip(
                            selected = draft.avatarShape == shape,
                            onClick = { draft = draft.copy(avatarShape = shape) },
                            label = { Text(shape.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Luminous Avatar Ring", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = draft.showAvatarRing,
                        onCheckedChange = { draft = draft.copy(showAvatarRing = it) }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun EditorSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}
