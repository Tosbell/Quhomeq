package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.key
import androidx.compose.ui.layout.boundsInRoot
import com.example.data.AppRepository
import com.example.model.IconPackStyle
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import java.util.Locale

@Composable
fun HomeBottomDockBar(
    dockApps: List<InstalledApp>,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    inkColor: Color,
    labelShadow: Shadow?,
    notificationCounts: Map<String, Int>,
    isEditMode: Boolean,
    isDragHoveringDock: Boolean,
    hoveredSlotIndex: Int?,
    draggingDockPackage: String?,
    canvasOriginInRoot: Offset,
    onDockBoundsChanged: (Rect) -> Unit,
    onSlotBoundsChanged: (Int, Rect) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onEditDockApp: (InstalledApp) -> Unit,
    onRemoveFromDock: (String) -> Unit,
    onOpenAddDockApp: () -> Unit,
    onStartDockAppDrag: (InstalledApp, Offset, IntSize, Offset) -> Unit,
    onUpdateDockAppDrag: (Offset) -> Unit,
    onEndDockAppDrag: (InstalledApp, Float) -> Unit,
    onCancelDockAppDrag: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragThresholdPx = with(density) { 10.dp.toPx() }

    val lightBackdrop = inkColor.luminance() < 0.5f
    val containerBg by animateColorAsState(
        targetValue = when {
            isDragHoveringDock -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f)
            isEditMode -> MaterialTheme.colorScheme.surface.copy(alpha = 0.58f)
            lightBackdrop -> MaterialTheme.colorScheme.surface.copy(alpha = 0.56f)
            else -> Color(0xFF10131A).copy(alpha = 0.42f)
        },
        label = "home_dock_bg"
    )
    val containerBorder by animateColorAsState(
        targetValue = when {
            isDragHoveringDock -> MaterialTheme.colorScheme.primary
            isEditMode -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            lightBackdrop -> inkColor.copy(alpha = 0.14f)
            else -> Color.White.copy(alpha = 0.18f)
        },
        label = "home_dock_border"
    )

    fun LayoutCoordinates.toCanvasRect(): Rect {
        return boundsInRoot().translate(-canvasOriginInRoot)
    }

    val iconSizeDp = preferences.iconSizeDp.coerceIn(36, 48).dp
    val showAddSlot = (isEditMode || isDragHoveringDock) && dockApps.size < 5

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                onDockBoundsChanged(coords.toCanvasRect())
            }
            .clip(RoundedCornerShape(26.dp))
            .background(containerBg)
            .border(
                width = if (isDragHoveringDock) 1.5.dp else 1.dp,
                color = containerBorder,
                shape = RoundedCornerShape(26.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("home_bottom_dock")
    ) {
        if (dockApps.isEmpty() && !showAddSlot) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .clickable(onClick = onOpenAddDockApp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tap to add dock apps",
                    style = MaterialTheme.typography.labelMedium,
                    color = inkColor.copy(alpha = 0.78f)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockApps.forEachIndexed { index, app ->
                    key(app.componentKey) {
                    var itemOrigin by remember(app.componentKey) { mutableStateOf(Offset.Zero) }
                    var itemSize by remember(app.componentKey) { mutableStateOf(IntSize(1, 1)) }
                    var totalMoved by remember(app.componentKey) { mutableFloatStateOf(0f) }
                    val latestOnTap by rememberUpdatedState(
                        if (isEditMode) {
                            { onEditDockApp(app) }
                        } else {
                            { onLaunchApp(app) }
                        }
                    )
                    val isBeingDragged = draggingDockPackage == app.packageName
                    val isSlotHovered = hoveredSlotIndex == index

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .onGloballyPositioned { coords ->
                                itemOrigin = coords.positionInRoot()
                                itemSize = coords.size
                                onSlotBoundsChanged(index, coords.toCanvasRect())
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .then(
                                when {
                                    isSlotHovered -> Modifier
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                                        .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                                    isEditMode -> Modifier
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.22f))
                                    else -> Modifier
                                }
                            )
                            .clickable { latestOnTap() }
                            .run {
                                val latestCanvasOrigin by rememberUpdatedState(canvasOriginInRoot)
                                val latestHapticsEnabled by rememberUpdatedState(preferences.hapticsEnabled)
                                val latestOnStartDockAppDrag by rememberUpdatedState(onStartDockAppDrag)
                                val latestOnUpdateDockAppDrag by rememberUpdatedState(onUpdateDockAppDrag)
                                val latestOnEndDockAppDrag by rememberUpdatedState(onEndDockAppDrag)
                                val latestOnCancelDockAppDrag by rememberUpdatedState(onCancelDockAppDrag)
                                pointerInput(app.componentKey, isEditMode) {
                                    var dragBaseInCanvas = Offset.Zero
                                    var lastLocalPos = Offset.Zero
                                    val handleStart: (Offset, Offset) -> Unit = { grabOffset, startLocalPos ->
                                        if (latestHapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        dragBaseInCanvas = itemOrigin - latestCanvasOrigin
                                        lastLocalPos = startLocalPos
                                        totalMoved = (startLocalPos - grabOffset).getDistance()
                                        latestOnStartDockAppDrag(
                                            app,
                                            dragBaseInCanvas + startLocalPos,
                                            itemSize,
                                            grabOffset
                                        )
                                    }
                                    val handleMove: (Offset) -> Unit = { currentLocalPos ->
                                        val delta = currentLocalPos - lastLocalPos
                                        lastLocalPos = currentLocalPos
                                        totalMoved += delta.getDistance()
                                        latestOnUpdateDockAppDrag(delta)
                                    }
                                    val handleEnd: () -> Unit = {
                                        latestOnEndDockAppDrag(app, totalMoved.coerceAtLeast(if (totalMoved >= dragThresholdPx) totalMoved else 0f))
                                    }

                                    if (isEditMode) {
                                        detectHomeDragGestures(
                                            onDragStart = handleStart,
                                            onDrag = handleMove,
                                            onDragEnd = handleEnd,
                                            onDragCancel = { latestOnCancelDockAppDrag() }
                                        )
                                    } else {
                                        detectHomeDragGesturesAfterLongPress(
                                            onDragStart = handleStart,
                                            onDrag = handleMove,
                                            onDragEnd = handleEnd,
                                            onDragCancel = { latestOnCancelDockAppDrag() }
                                        )
                                    }
                                }
                            }
                            .alpha(if (isBeingDragged) 0.28f else 1f)
                            .padding(horizontal = 2.dp, vertical = 4.dp)
                            .testTag("home_dock_app_${app.packageName}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AppIconAvatar(
                                    app = app,
                                    appRepository = appRepository,
                                    style = if (preferences.iconPackStyle == IconPackStyle.TEXT_ONLY) {
                                        IconPackStyle.MINIMAL_ADAPTIVE
                                    } else {
                                        preferences.iconPackStyle
                                    },
                                    shape = preferences.iconShape,
                                    size = iconSizeDp,
                                    customIcon = preferences.customAppIcons[app.packageName]
                                )
                                OneUiNotificationBadge(
                                    count = notificationCounts[app.packageName] ?: 0,
                                    style = if (preferences.showNotificationDots) preferences.notificationBadgeStyle else NotificationBadgeStyle.OFF,
                                    modifier = Modifier.align(Alignment.TopEnd)
                                )
                            }
                            if (preferences.showHomeIconLabels) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = app.displayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        shadow = labelShadow
                                    ),
                                    color = inkColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                            }
                        }
                        if (isEditMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onRemoveFromDock(app.packageName) }
                                    .testTag("delete_dock_app_${app.packageName}"),
                                contentAlignment = Alignment.TopEnd
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove ${app.displayLabel} from dock",
                                        tint = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    }
                }

                if (showAddSlot) {
                    val slotIdx = dockApps.size
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 56.dp)
                            .onGloballyPositioned { coords ->
                                onSlotBoundsChanged(slotIdx, coords.toCanvasRect())
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = 1.dp,
                                color = if (hoveredSlotIndex == slotIdx) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    inkColor.copy(alpha = 0.28f)
                                },
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable(onClick = onOpenAddDockApp)
                            .testTag("home_dock_add_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add app to bottom dock",
                                tint = inkColor,
                                modifier = Modifier.size(22.dp)
                            )
                            if (preferences.showHomeIconLabels) {
                                Text(
                                    text = "Add",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = inkColor.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DockAddAppDialog(
    allApps: List<InstalledApp>,
    dockPackages: List<String>,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    title: String = "Add App to Bottom Dock",
    onPickApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val dockSet = remember(dockPackages) { dockPackages.toSet() }
    val candidates = remember(allApps, dockSet, query) {
        val q = query.trim().lowercase(Locale.getDefault())
        allApps.filter { !it.isHidden }.filter { app ->
            (q.isEmpty() || app.displayLabel.lowercase(Locale.getDefault()).contains(q))
        }.sortedBy { dockSet.contains(it.packageName) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search apps…") },
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    items(candidates, key = { it.componentKey }) { app ->
                        val alreadyInDock = dockSet.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onPickApp(app)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("dock_pick_${app.packageName}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconAvatar(
                                app = app,
                                appRepository = appRepository,
                                style = if (preferences.iconPackStyle == IconPackStyle.TEXT_ONLY) {
                                    IconPackStyle.MINIMAL_ADAPTIVE
                                } else {
                                    preferences.iconPackStyle
                                },
                                shape = preferences.iconShape,
                                size = 32.dp,
                                customIcon = preferences.customAppIcons[app.packageName]
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (alreadyInDock) {
                                Text(
                                    text = "In Dock",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
