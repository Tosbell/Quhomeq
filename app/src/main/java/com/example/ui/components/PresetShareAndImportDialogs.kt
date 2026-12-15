package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CuratedWallpapers
import com.example.model.CustomUserPreset
import com.example.model.PresetShareCodec
import com.example.model.QrCodeGenerator

@Composable
fun PresetShareQrDialog(
    presetTitle: String,
    shareCode: String,
    onSystemShare: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val qrMatrix = remember(shareCode) { QrCodeGenerator.encode(shareCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("preset_share_qr_dialog"),
        title = {
            Column {
                Text(
                    text = "Share \"$presetTitle\"",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Friends can scan this QR or paste the code into Inspiration Wall → Import",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (qrMatrix != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("preset_share_qr_canvas")
                    ) {
                        Canvas(
                            modifier = Modifier
                                .padding(14.dp)
                                .size(196.dp)
                        ) {
                            val dim = qrMatrix.size
                            val cell = size.width / dim.toFloat()
                            for (r in 0 until dim) {
                                val row = qrMatrix[r]
                                for (c in 0 until dim) {
                                    if (row[c]) {
                                        drawRect(
                                            color = Color.Black,
                                            topLeft = Offset(c * cell, r * cell),
                                            size = Size(cell + 0.5f, cell + 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = shareCode,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(12.dp)
                            .testTag("preset_share_code_text")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(shareCode))
                            copied = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_copy_code_btn")
                    ) {
                        if (copied) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copied")
                        } else {
                            Text("Copy Code")
                        }
                    }
                    Button(
                        onClick = { onSystemShare(shareCode) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_system_share_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun PresetImportCodeDialog(
    onImportPreset: (CustomUserPreset, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var rawCode by remember { mutableStateOf("") }
    val decoded = remember(rawCode) {
        if (rawCode.isBlank()) null else PresetShareCodec.decodePresetCode(rawCode)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("preset_import_code_dialog"),
        title = { Text("Import Setup Code", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Paste a QUHOME1: setup code shared from another phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawCode,
                    onValueChange = { rawCode = it },
                    placeholder = { Text("QUHOME1:...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_import_input")
                )
                OutlinedButton(
                    onClick = {
                        val pasted = clipboard.getText()?.text.orEmpty()
                        if (pasted.isNotBlank()) rawCode = pasted
                    },
                    modifier = Modifier.testTag("preset_import_paste_btn")
                ) {
                    Text("Paste from Clipboard")
                }

                if (decoded != null) {
                    val wallTitle = CuratedWallpapers.findById(decoded.curatedWallpaperId)?.title
                        ?: decoded.homeDesignTheme.title
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_import_preview_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(decoded.accentPalette.lightPrimaryHex))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = decoded.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$wallTitle · ${decoded.accentPalette.label} · ${decoded.iconPackStyle.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else if (rawCode.isNotBlank()) {
                    Text(
                        text = "Code not recognized — make sure it starts with QUHOME1:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    enabled = decoded != null,
                    onClick = {
                        decoded?.let {
                            onImportPreset(it, false)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.testTag("preset_import_save_only_btn")
                ) {
                    Text("Save")
                }
                Button(
                    enabled = decoded != null,
                    onClick = {
                        decoded?.let {
                            onImportPreset(it, true)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.testTag("preset_import_apply_btn")
                ) {
                    Text("Import & Apply")
                }
            }
        }
    )
}
