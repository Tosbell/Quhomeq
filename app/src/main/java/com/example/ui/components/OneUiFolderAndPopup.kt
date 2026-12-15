package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppRepository
import com.example.model.AppShortcutItem
import com.example.model.HomeFolder
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.ui.theme.LocalQuietSemanticColors
import com.example.ui.theme.bestContrastInk
import com.example.ui.theme.ensureReadableAccent
import com.example.ui.theme.isLauncherDarkTheme
import java.util.Locale
import kotlin.math.roundToInt

private val ONE_UI_FOLDER_TINTS: List<Pair<String, Long?>> = listOf(
    "Default" to null,
    "Sky" to 0xFF2E5C9AL,
    "Sage" to 0xFF3A6B4CL,
    "Amber" to 0xFF9C6B16L,
    "Coral" to 0xFFB04A35L,
    "Plum" to 0xFF664B8EL
)

/**
 * Reusable One UI Notification Badge supporting Off, Dot, and Unread Number (1..99+).
 */
@Composable
fun OneUiNotificationBadge(
    count: Int,
    style: NotificationBadgeStyle,
    modifier: Modifier = Modifier
) {
    if (count <= 0 || style == NotificationBadgeStyle.OFF) return
    when (style) {
        NotificationBadgeStyle.OFF -> Unit
        NotificationBadgeStyle.DOT -> {
            Box(
                modifier = modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                    .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
        NotificationBadgeStyle.NUMBER -> {
            val text = if (count > 99) "99+" else count.toString()
            Box(
                modifier = modifier
                    .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                    .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onError,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Authentic Samsung One UI full-screen dimmed expanded folder overlay with
 * inline editable title, folder color tint swatches, "+" batch app adder, and clean icon grid.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OneUiExpandedFolderOverlay(
    folder: HomeFolder,
    memberApps: List<InstalledApp>,
    allApps: List<InstalledApp>,
    preferences: LauncherPreferences,
    notificationCounts: Map<String, Int>,
    appRepository: AppRepository,
    onRenameFolder: (String) -> Unit,
    onSetFolderColor: (Long?) -> Unit,
    onAddAppsToFolder: (List<String>) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onRemoveAppFromFolder: (String) -> Unit,
    onDeleteFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    var draftName by remember(folder.id) { mutableStateOf(folder.name) }
    var showAddAppsPicker by remember(folder.id) { mutableStateOf(false) }
    var showColorPicker by remember(folder.id) { mutableStateOf(false) }

    val isDark = isLauncherDarkTheme(preferences)
    val baseCardColor = folder.colorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.surface
    val cardTint = baseCardColor.copy(alpha = if (folder.colorHex != null) 0.92f else 0.94f)
    val contentInk = if (folder.colorHex != null) {
        bestContrastInk(baseCardColor)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val deleteInk = if (folder.colorHex != null) {
        ensureReadableAccent(
            accent = Color(0xFFFFB4AB),
            background = baseCardColor,
            minRatio = 4.2f,
            fallbackInk = contentInk
        )
    } else {
        MaterialTheme.colorScheme.error
    }
    val overlayScrim = if (isDark) Color.Black.copy(alpha = 0.64f) else Color(0xFF0E141F).copy(alpha = 0.46f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(overlayScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 32.dp)
            .testTag("oneui_expanded_folder_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editable One UI Folder Title above the card
            BasicTextField(
                value = draftName,
                onValueChange = {
                    draftName = it
                    onRenameFolder(it)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_folder_name_input")
            )

            // Main Translucent One UI Folder Card
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = cardTint,
                border = BorderStroke(1.dp, contentInk.copy(alpha = 0.16f)),
                tonalElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Folder Header Actions: Color Dot + Add Apps (+)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${memberApps.size} apps",
                            style = MaterialTheme.typography.labelMedium,
                            color = contentInk.copy(alpha = 0.72f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Color swatch toggle button
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { showColorPicker = !showColorPicker }
                                    .testTag("folder_color_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(folder.colorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.primary)
                                        .border(1.5.dp, contentInk.copy(alpha = 0.75f), CircleShape)
                                )
                            }
                            IconButton(
                                onClick = { showAddAppsPicker = true },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("folder_add_apps_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add apps to folder",
                                    tint = contentInk
                                )
                            }
                        }
                    }

                    if (showColorPicker) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ONE_UI_FOLDER_TINTS.forEach { (label, hex) ->
                                val selected = folder.colorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(hex?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceVariant)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else contentInk.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                        .clickable { onSetFolderColor(hex) }
                                        .testTag("folder_tint_$label"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = label,
                                            tint = if (hex == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (memberApps.isEmpty()) {
                        Text(
                            text = "Tap + to add apps into this folder.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentInk.copy(alpha = 0.75f),
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            maxItemsInEachRow = 4
                        ) {
                            memberApps.forEach { app ->
                                Box(modifier = Modifier.width(76.dp)) {
                                    HomeAppTile(
                                        app = app,
                                        preferences = preferences,
                                        appRepository = appRepository,
                                        inkColor = contentInk,
                                        notificationCount = notificationCounts[app.packageName] ?: 0,
                                        onClick = {
                                            onDismiss()
                                            onLaunchApp(app)
                                        }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable { onRemoveAppFromFolder(app.packageName) }
                                            .testTag("remove_folder_app_${app.packageName}"),
                                        contentAlignment = Alignment.TopEnd
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove ${app.displayLabel} from folder",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                onDeleteFolder()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("home_folder_delete_button")
                        ) {
                            Text("Delete Folder", color = deleteInk)
                        }
                        Button(
                            onClick = onDismiss,
                            shape = CircleShape,
                            modifier = Modifier.testTag("home_folder_done_button")
                        ) {
                            Text("Done")
                        }
                    }
                }
            }
        }
    }

    if (showAddAppsPicker) {
        FolderBatchAddAppsDialog(
            allApps = allApps,
            existingPackages = folder.packageNames.toSet(),
            preferences = preferences,
            appRepository = appRepository,
            onConfirmAdd = { selected ->
                onAddAppsToFolder(selected)
                showAddAppsPicker = false
            },
            onDismiss = { showAddAppsPicker = false }
        )
    }
}

@Composable
private fun FolderBatchAddAppsDialog(
    allApps: List<InstalledApp>,
    existingPackages: Set<String>,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    onConfirmAdd: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    val candidates = remember(allApps, existingPackages, query) {
        val q = query.trim().lowercase(Locale.getDefault())
        allApps.filter { !it.isHidden && !existingPackages.contains(it.packageName) }
            .filter { q.isEmpty() || it.displayLabel.lowercase(Locale.getDefault()).contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add apps to folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search apps…") },
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                    items(candidates, key = { it.componentKey }) { app ->
                        val isChecked = selected.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isChecked) selected.remove(app.packageName) else selected.add(app.packageName)
                                }
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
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
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = {
                                    if (isChecked) selected.remove(app.packageName) else selected.add(app.packageName)
                                }
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmAdd(selected.toList()) },
                enabled = selected.isNotEmpty()
            ) {
                Text("Add (${selected.size})")
            }
        }
    )
}

/**
 * Samsung One UI floating anchored quick-action popup card displayed directly near
 * a long-pressed app icon — featuring real Android App Shortcuts + ergonomic icon action bar.
 */
@Composable
fun OneUiIconPopupMenu(
    app: InstalledApp,
    anchorInCanvas: Offset,
    canvasSizePx: IntSize,
    shortcuts: List<AppShortcutItem>,
    showSelectAction: Boolean,
    replaceActionLabel: String? = null,
    onReplaceAction: (() -> Unit)? = null,
    onSelectApp: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onEditIcon: () -> Unit,
    onAppInfo: () -> Unit,
    onRemoveFromHome: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
    appRepository: AppRepository? = null
) {
    BackHandler { onDismiss() }

    val density = LocalDensity.current
    val cardWidthPx = with(density) { 276.dp.toPx() }
    val estimatedHeightPx = with(density) { (130 + shortcuts.size * 46).dp.toPx() }
    val marginPx = with(density) { 12.dp.toPx() }

    val leftPx = (anchorInCanvas.x - cardWidthPx / 2f)
        .coerceIn(marginPx, (canvasSizePx.width - cardWidthPx - marginPx).coerceAtLeast(marginPx))
    val preferAboveY = anchorInCanvas.y - estimatedHeightPx - with(density) { 36.dp.toPx() }
    val topPx = if (preferAboveY >= marginPx * 3f) {
        preferAboveY
    } else {
        (anchorInCanvas.y + with(density) { 42.dp.toPx() })
            .coerceAtMost((canvasSizePx.height - estimatedHeightPx - marginPx).coerceAtLeast(marginPx))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.24f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("home_app_menu_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 10.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                .width(276.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Header: App Title + Info icon
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            onDismiss()
                            onAppInfo()
                        },
                        modifier = Modifier.size(36.dp).testTag("home_menu_app_info")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "App info",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Real Android App Shortcuts (with native ShortcutInfo icons when available)
                if (shortcuts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        shortcuts.forEach { sc ->
                            var scIcon by remember(sc.packageName, sc.id) { mutableStateOf<Bitmap?>(null) }
                            LaunchedEffect(sc.packageName, sc.id, appRepository) {
                                if (appRepository != null) {
                                    scIcon = appRepository.loadShortcutIconBitmap(sc)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onDismiss()
                                        onLaunchShortcut(sc)
                                    }
                                    .minimumInteractiveComponentSize()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("app_shortcut_${sc.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val bmp = scIcon
                                if (bmp != null && !bmp.isRecycled) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = sc.shortLabel,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = sc.shortLabel,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = sc.shortLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                // One UI Horizontal Quick Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (replaceActionLabel != null && onReplaceAction != null) {
                        PopupCompactAction(
                            icon = Icons.Rounded.Add,
                            label = replaceActionLabel,
                            testTag = "home_menu_replace",
                            onClick = {
                                onDismiss()
                                onReplaceAction()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else if (showSelectAction) {
                        PopupCompactAction(
                            icon = Icons.Rounded.Check,
                            label = "Select",
                            testTag = "home_menu_select",
                            onClick = {
                                onDismiss()
                                onSelectApp()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PopupCompactAction(
                        icon = Icons.Rounded.Edit,
                        label = "Edit",
                        testTag = "home_menu_edit_icon",
                        onClick = {
                            onDismiss()
                            onEditIcon()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PopupCompactAction(
                        icon = Icons.Rounded.Close,
                        label = "Remove",
                        testTag = "home_menu_remove",
                        onClick = {
                            onDismiss()
                            onRemoveFromHome()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PopupCompactAction(
                        icon = Icons.Rounded.Delete,
                        label = "Uninstall",
                        isDestructive = true,
                        testTag = "home_menu_uninstall",
                        onClick = {
                            onDismiss()
                            onUninstall()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PopupCompactAction(
    icon: ImageVector,
    label: String,
    testTag: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(vertical = 6.dp, horizontal = 2.dp)
            .testTag(testTag)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(19.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * One UI Batch Multi-Select bottom action bar (Create Folder, Move Page, Remove, Cancel).
 */
@Composable
fun OneUiMultiSelectBar(
    selectedCount: Int,
    pageCount: Int,
    currentPage: Int,
    onCreateFolder: () -> Unit,
    onMoveToNextPage: () -> Unit,
    onRemoveAll: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalQuietSemanticColors.current
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = semanticColors.glassSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_multiselect_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$selectedCount selected",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("multiselect_cancel")
                ) {
                    Text("Cancel")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCreateFolder,
                    enabled = selectedCount >= 2,
                    modifier = Modifier.weight(1f).testTag("multiselect_folder")
                ) {
                    Text("Folder", maxLines = 1)
                }
                if (pageCount > 1) {
                    val nextPageLabel = "Page ${((currentPage + 1) % pageCount) + 1}"
                    Button(
                        onClick = onMoveToNextPage,
                        enabled = selectedCount >= 1,
                        modifier = Modifier.weight(1f).testTag("multiselect_move_page")
                    ) {
                        Text(nextPageLabel, maxLines = 1)
                    }
                }
                TextButton(
                    onClick = onRemoveAll,
                    enabled = selectedCount >= 1,
                    modifier = Modifier.testTag("multiselect_remove")
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
