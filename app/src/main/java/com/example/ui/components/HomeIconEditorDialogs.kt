package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.data.AppRepository
import com.example.model.BuiltInIconGlyph
import com.example.model.CustomAppIconSpec
import com.example.model.IconPackStyle
import com.example.model.IconShape
import com.example.model.InstalledApp

private val IconColorPalette: List<Pair<String, Long?>> = listOf(
    "Auto" to null,
    "Ink" to 0xFFE6E8EC,
    "Obsidian" to 0xFF12151C,
    "Blue" to 0xFF0381FE,
    "Sage" to 0xFF8FB996,
    "Amber" to 0xFFE9C46A,
    "Coral" to 0xFFE07A5F,
    "Plum" to 0xFFB8A1D9
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppIconEditorDialog(
    app: InstalledApp,
    currentSpec: CustomAppIconSpec?,
    appRepository: AppRepository,
    iconPackStyle: IconPackStyle,
    iconShape: IconShape,
    onPickCustomPhoto: () -> Unit,
    onSave: (newLabel: String, spec: CustomAppIconSpec?) -> Unit,
    onDismiss: () -> Unit
) {
    var labelField by remember(app.packageName) {
        mutableStateOf(
            TextFieldValue(
                text = app.displayLabel,
                selection = TextRange(app.displayLabel.length)
            )
        )
    }
    var selectedGlyph by remember(app.packageName, currentSpec) {
        mutableStateOf(currentSpec?.glyph ?: BuiltInIconGlyph.NONE)
    }
    var selectedTintHex by remember(app.packageName, currentSpec) {
        mutableStateOf(currentSpec?.tintHex)
    }
    var selectedContainerHex by remember(app.packageName, currentSpec) {
        mutableStateOf(currentSpec?.containerHex)
    }
    var customImageFile by remember(app.packageName, currentSpec) {
        mutableStateOf(currentSpec?.customImageFile)
    }

    val previewSpec = remember(selectedGlyph, selectedTintHex, selectedContainerHex, customImageFile) {
        CustomAppIconSpec(
            glyph = selectedGlyph,
            tintHex = selectedTintHex,
            containerHex = selectedContainerHex,
            customImageFile = customImageFile
        )
    }
    val previewApp = remember(app, labelField.text) {
        app.copy(customLabel = labelField.text.trim().takeIf { it.isNotEmpty() && it != app.label })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("app_icon_editor_dialog"),
        title = { Text("Edit Icon & Name") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppIconAvatar(
                        app = previewApp,
                        appRepository = appRepository,
                        style = iconPackStyle,
                        shape = iconShape,
                        size = 54.dp,
                        customIcon = previewSpec
                    )
                    OutlinedTextField(
                        value = labelField,
                        onValueChange = { labelField = it },
                        label = { Text("App Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("app_icon_editor_label_input")
                    )
                }

                OutlinedButton(
                    onClick = onPickCustomPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("pick_custom_app_icon_photo")
                ) {
                    Text(if (customImageFile != null) "Replace Icon Photo" else "Pick Icon from Photos")
                }

                Text(
                    text = "Minimal Glyphs",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BuiltInIconGlyph.entries.forEach { glyph ->
                        val selected = selectedGlyph == glyph && customImageFile == null
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 0.75.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedGlyph = glyph
                                    customImageFile = null
                                }
                                .minimumInteractiveComponentSize()
                                .testTag("glyph_pick_${glyph.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (glyph != BuiltInIconGlyph.NONE) {
                                    BuiltInIconGlyphCanvas(
                                        glyph = glyph,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        monogramChar = labelField.text.take(1).uppercase().ifBlank { "A" },
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = glyph.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Icon Tint",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                ColorSwatchRow(
                    selectedHex = selectedTintHex,
                    prefix = "tint_pick",
                    onSelect = { selectedTintHex = it }
                )

                Text(
                    text = "Container Color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                ColorSwatchRow(
                    selectedHex = selectedContainerHex,
                    prefix = "container_pick",
                    onSelect = { selectedContainerHex = it }
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        onSave(app.label, null)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("reset_custom_app_icon_button")
                ) { Text("Reset") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val isDefaultSpec = previewSpec.glyph == BuiltInIconGlyph.NONE &&
                        previewSpec.tintHex == null &&
                        previewSpec.containerHex == null &&
                        previewSpec.customImageFile == null
                    onSave(labelField.text.trim().ifBlank { app.label }, if (isDefaultSpec) null else previewSpec)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_custom_app_icon_button")
            ) { Text("Save") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchRow(
    selectedHex: Long?,
    prefix: String,
    onSelect: (Long?) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconColorPalette.forEach { (name, hex) ->
            val selected = selectedHex == hex
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onSelect(hex) }
                    .testTag("${prefix}_$name"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (hex == null) {
                            Text("A", style = MaterialTheme.typography.labelSmall)
                        } else if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = name,
                                tint = if (Color(hex).red + Color(hex).green + Color(hex).blue > 1.6f) Color.Black else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
