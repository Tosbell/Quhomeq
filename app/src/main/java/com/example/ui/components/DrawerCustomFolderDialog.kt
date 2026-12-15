package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppRepository
import com.example.model.DrawerCustomFolder
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences

private val DrawerFolderColorPresets: List<Long?> = listOf(
    null,
    0xFF3B82F6L,
    0xFF10B981L,
    0xFFF59E0BL,
    0xFFEF4444L,
    0xFF8B5CF6L
)

@Composable
fun DrawerCustomFolderDialog(
    existingFolder: DrawerCustomFolder?,
    allApps: List<InstalledApp>,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    onSave: (name: String, packageNames: List<String>, colorHex: Long?) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var folderName by remember(existingFolder?.id) {
        mutableStateOf(existingFolder?.name ?: "")
    }
    var selectedColor by remember(existingFolder?.id) {
        mutableStateOf(existingFolder?.colorHex)
    }
    var filterQuery by remember { mutableStateOf("") }
    val selectedPackages = remember(existingFolder?.id) {
        mutableStateListOf<String>().apply {
            addAll(existingFolder?.packageNames.orEmpty())
        }
    }

    val filteredApps = remember(allApps, filterQuery) {
        val visible = allApps.filter { !it.isHidden }
        val q = filterQuery.trim()
        if (q.isEmpty()) visible
        else visible.filter {
            it.displayLabel.contains(q, ignoreCase = true) ||
                it.packageName.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("drawer_custom_folder_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (existingFolder == null) "New drawer folder" else "Edit drawer folder")
                if (existingFolder != null && onDelete != null) {
                    TextButton(
                        onClick = {
                            onDelete()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("drawer_custom_folder_delete")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete folder",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_custom_folder_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrawerFolderColorPresets.forEachIndexed { idx, colorLong ->
                        val isSelected = selectedColor == colorLong
                        val swatchColor = colorLong?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceVariant
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = colorLong }
                                .testTag("drawer_custom_folder_color_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = if (colorLong == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    label = { Text("Filter apps (${selectedPackages.size} selected)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_custom_folder_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filteredApps, key = { it.componentKey }) { app ->
                        val checked = selectedPackages.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (checked) selectedPackages.remove(app.packageName)
                                    else selectedPackages.add(app.packageName)
                                }
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("drawer_custom_folder_pick_${app.packageName}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconAvatar(
                                app = app,
                                appRepository = appRepository,
                                style = preferences.iconPackStyle,
                                shape = preferences.iconShape,
                                size = 32.dp,
                                customIcon = preferences.customAppIcons[app.packageName]
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked && !selectedPackages.contains(app.packageName)) {
                                        selectedPackages.add(app.packageName)
                                    } else if (!isChecked) {
                                        selectedPackages.remove(app.packageName)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(folderName.trim().ifBlank { "Folder" }, selectedPackages.toList(), selectedColor)
                    onDismiss()
                },
                enabled = selectedPackages.isNotEmpty(),
                modifier = Modifier.testTag("drawer_custom_folder_save")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
