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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CallerAvatarShape
import com.example.model.ContactDisplayDesign
import com.example.model.ContactsDesignStyle
import com.example.model.FontChoice
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.CommGlyph
import com.example.ui.components.CommGlyphIcon
import com.example.ui.components.toComposeShape
import com.example.ui.theme.toFontFamily

@Composable
fun ContactDesignStudioScreen(
    designs: List<ContactDisplayDesign>,
    activeDesignId: String,
    onSelectDesign: (String) -> Unit,
    onSaveDesign: (ContactDisplayDesign) -> Unit,
    onCreateDesign: (ContactDisplayDesign?) -> ContactDisplayDesign,
    onDeleteDesign: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onBack: () -> Unit
) {
    var editingDesignId by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (editingDesignId != null) {
            editingDesignId = null
        } else {
            onBack()
        }
    }

    val editingDesign = editingDesignId?.let { id -> designs.firstOrNull { it.id == id } }
    if (editingDesign != null) {
        ContactDisplayDesignEditor(
            initial = editingDesign,
            canDelete = designs.size > 1,
            onSave = { updated ->
                onSaveDesign(updated)
                editingDesignId = null
            },
            onDelete = {
                onDeleteDesign(editingDesign.id)
                editingDesignId = null
            },
            onBack = { editingDesignId = null }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("contact_design_studio_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("contact_studio_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Contact Display Designs",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Create, modify & delete personalized contact layouts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRestoreDefaults) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Restore default contact designs")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val active = designs.firstOrNull { it.id == activeDesignId }
                    val created = onCreateDesign(active)
                    editingDesignId = created.id
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("create_contact_design_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Create Contact Design")
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(designs, key = { it.id }) { design ->
                val isActive = design.id == activeDesignId
                Surface(
                    onClick = { onSelectDesign(design.id) },
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isActive) 2.dp else 1.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(22.dp)
                        )
                        .testTag("contact_design_card_${design.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        ContactDisplayMiniPreview(design = design)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = design.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isActive) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    "Active",
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = "${design.layoutStyle.label} · ${design.avatarShape.label} · ${design.fontChoice.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { editingDesignId = design.id },
                                modifier = Modifier.testTag("edit_contact_design_${design.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit ${design.name}")
                            }
                            if (designs.size > 1) {
                                IconButton(
                                    onClick = { onDeleteDesign(design.id) },
                                    modifier = Modifier.testTag("delete_contact_design_${design.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete ${design.name}",
                                        tint = MaterialTheme.colorScheme.error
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

@Composable
private fun ContactDisplayMiniPreview(design: ContactDisplayDesign) {
    val bg = Color(design.backgroundColorHex)
    val headerBg = Color(design.headerColorHex)
    val headerInk = Color(design.headerTextHex)
    val cardBg = Color(design.cardColorHex)
    val primaryInk = Color(design.primaryTextHex)
    val secondaryInk = Color(design.secondaryTextHex)
    val pillColor = Color(design.actionPillColorHex)
    val accent = Color(design.accentColorHex)
    val fontFamily = design.fontChoice.toFontFamily()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = "C O N T A C T S",
                fontFamily = fontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                color = headerInk
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Inline pill preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(pillColor)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(design.avatarShape.toComposeShape())
                        .background(Color.White.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("OS", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Icon(Icons.Rounded.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                CommGlyphIcon(CommGlyph.MESSAGE_BUBBLE, Color.White, Modifier.size(14.dp))
                Spacer(Modifier.weight(1f))
                Text("Olivia Stonefield", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }

            // Standard contact row preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardBg)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(design.avatarShape.toComposeShape())
                        .background(accent.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("AN", color = primaryInk, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
                Column {
                    Text(
                        text = "Andrew Neals",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryInk
                    )
                    if (design.showStatusSubtitle) {
                        Text(
                            text = "Available for call",
                            fontFamily = fontFamily,
                            fontSize = 10.sp,
                            color = secondaryInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactDisplayDesignEditor(
    initial: ContactDisplayDesign,
    canDelete: Boolean,
    onSave: (ContactDisplayDesign) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    var draft by remember(initial.id) { mutableStateOf(initial) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("contact_design_editor_screen")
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
                text = "Edit Contact Display Design",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("contact_editor_delete_btn")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete design", tint = MaterialTheme.colorScheme.error)
                }
            }
            TextButton(
                onClick = { onSave(draft) },
                modifier = Modifier.testTag("contact_editor_save_btn")
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ContactDisplayMiniPreview(design = draft)

            OutlinedTextField(
                value = draft.name,
                onValueChange = { draft = draft.copy(name = it) },
                label = { Text("Design Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_editor_name_input")
            )

            Text("Base Layout Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ContactsDesignStyle.entries.forEach { style ->
                    FilterChip(
                        selected = draft.layoutStyle == style,
                        onClick = { draft = draft.copy(layoutStyle = style) },
                        label = { Text(style.label) }
                    )
                }
            }

            Text("Avatar Shape", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CallerAvatarShape.entries.forEach { shape ->
                    FilterChip(
                        selected = draft.avatarShape == shape,
                        onClick = { draft = draft.copy(avatarShape = shape) },
                        label = { Text(shape.label) }
                    )
                }
            }

            Text("Typography", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FontChoice.entries.forEach { font ->
                    FilterChip(
                        selected = draft.fontChoice == font,
                        onClick = { draft = draft.copy(fontChoice = font) },
                        label = { Text(font.label.substringBefore(' ')) }
                    )
                }
            }

            Text("Header Color", style = MaterialTheme.typography.labelMedium)
            ColorSwatchPickerRow(
                selectedHex = draft.headerColorHex,
                onSelect = { hex ->
                    val light = Color(hex).luminance() > 0.55f
                    draft = draft.copy(
                        headerColorHex = hex,
                        headerTextHex = if (light) 0xFF1E2433 else 0xFFFFFFFF
                    )
                }
            )

            Text("Canvas Background Color", style = MaterialTheme.typography.labelMedium)
            ColorSwatchPickerRow(
                selectedHex = draft.backgroundColorHex,
                onSelect = { hex ->
                    val light = Color(hex).luminance() > 0.55f
                    draft = draft.copy(
                        backgroundColorHex = hex,
                        primaryTextHex = if (light) 0xFF1E2433 else 0xFFF8FAFC,
                        secondaryTextHex = if (light) 0xFF64748B else 0xFF94A3B8,
                        cardColorHex = if (light) 0xFFFFFFFF else 0xFF202227
                    )
                }
            )

            Text("Contact Card Surface Color", style = MaterialTheme.typography.labelMedium)
            ColorSwatchPickerRow(
                selectedHex = draft.cardColorHex,
                onSelect = { draft = draft.copy(cardColorHex = it) }
            )

            Text("Action Pill & Highlight Color", style = MaterialTheme.typography.labelMedium)
            ColorSwatchPickerRow(
                selectedHex = draft.actionPillColorHex,
                onSelect = { draft = draft.copy(actionPillColorHex = it) }
            )

            Text("Call Accent Color", style = MaterialTheme.typography.labelMedium)
            ColorSwatchPickerRow(
                selectedHex = draft.accentColorHex,
                onSelect = { draft = draft.copy(accentColorHex = it) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show Favorite Spotlight Carousel")
                Switch(
                    checked = draft.showFavoriteCarousel,
                    onCheckedChange = { draft = draft.copy(showFavoriteCarousel = it) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show A–Z Fast Jump Rail")
                Switch(
                    checked = draft.showAlphabetRail,
                    onCheckedChange = { draft = draft.copy(showAlphabetRail = it) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show Contact Status Subtitles")
                Switch(
                    checked = draft.showStatusSubtitle,
                    onCheckedChange = { draft = draft.copy(showStatusSubtitle = it) }
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onSave(draft) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save & Apply")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
