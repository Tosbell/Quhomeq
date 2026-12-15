package com.example.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.AppRepository
import com.example.model.HomeFolder
import com.example.model.HostedWidgetRecord
import com.example.model.IconPackStyle
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle

suspend fun PointerInputScope.detectHomeDragGestures(
    onDragStart: (grabOffset: Offset, startLocalPos: Offset) -> Unit,
    onDrag: (currentLocalPos: Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val grabOffset = down.position
        val afterSlop = awaitTouchSlopOrCancellation(down.id) { change, _ ->
            change.consume()
        }
        if (afterSlop != null) {
            onDragStart(grabOffset, afterSlop.position)
            if (drag(afterSlop.id) { change ->
                    change.consume()
                    onDrag(change.position)
                }
            ) {
                onDragEnd()
            } else {
                onDragCancel()
            }
        }
    }
}

suspend fun PointerInputScope.detectHomeDragGesturesAfterLongPress(
    onDragStart: (grabOffset: Offset, startLocalPos: Offset) -> Unit,
    onDrag: (currentLocalPos: Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val grabOffset = down.position
        val longPress = awaitLongPressOrCancellation(down.id)
        if (longPress != null) {
            onDragStart(grabOffset, longPress.position)
            if (drag(longPress.id) { change ->
                    change.consume()
                    onDrag(change.position)
                }
            ) {
                onDragEnd()
            } else {
                onDragCancel()
            }
        }
    }
}

@Composable
fun HomeRemoveDropZone(
    visible: Boolean,
    isArmed: Boolean,
    label: String = "Remove from Home",
    armedLabel: String = "Release to remove",
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 8.dp, start = 24.dp, end = 24.dp)
            .testTag("home_remove_drop_zone")
    ) {
        Surface(
            shape = CircleShape,
            color = if (isArmed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
            modifier = Modifier.border(
                width = if (isArmed) 2.dp else 1.dp,
                color = if (isArmed) MaterialTheme.colorScheme.onError.copy(alpha = 0.7f) else MaterialTheme.colorScheme.error.copy(alpha = 0.55f),
                shape = CircleShape
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Remove from Home",
                    tint = if (isArmed) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isArmed) armedLabel else label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isArmed) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun HomeAppTile(
    app: InstalledApp,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    inkColor: Color,
    notificationCount: Int = 0,
    isFolderTarget: Boolean = false,
    isEditMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val labelShadow = remember(inkColor) {
        Shadow(
            color = if (inkColor.luminance() > 0.5f) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.72f),
            blurRadius = 6f
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.65f),
        label = "icon_press_scale"
    )

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .then(
                    when {
                        isSelected -> Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f))
                            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                        isFolderTarget -> Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f))
                            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                        isEditMode -> Modifier
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.24f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        else -> Modifier
                    }
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            if (preferences.iconPackStyle != IconPackStyle.TEXT_ONLY || preferences.customAppIcons.containsKey(app.packageName)) {
                Box {
                    AppIconAvatar(
                        app = app,
                        appRepository = appRepository,
                        style = preferences.iconPackStyle,
                        shape = preferences.iconShape,
                        size = preferences.iconSizeDp.coerceIn(36, 56).dp,
                        customIcon = preferences.customAppIcons[app.packageName]
                    )
                    OneUiNotificationBadge(
                        count = notificationCount,
                        style = if (preferences.showNotificationDots) preferences.notificationBadgeStyle else NotificationBadgeStyle.OFF,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }
            if (preferences.showHomeIconLabels || (preferences.iconPackStyle == IconPackStyle.TEXT_ONLY && !preferences.customAppIcons.containsKey(app.packageName))) {
                Spacer(Modifier.height(4.dp))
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
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        if (isEditMode && !isSelected && onDeleteClick != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDeleteClick)
                    .testTag("delete_home_app_${app.packageName}"),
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
                        contentDescription = "Remove ${app.displayLabel} from Home",
                        tint = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HomeFolderTile(
    folder: HomeFolder,
    memberApps: List<InstalledApp>,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    inkColor: Color,
    notificationCount: Int,
    isMergeTarget: Boolean,
    isEditMode: Boolean = false,
    onClick: () -> Unit,
    onDeleteFolderClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val labelShadow = remember(inkColor) {
        Shadow(
            color = if (inkColor.luminance() > 0.5f) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.72f),
            blurRadius = 6f
        )
    }
    val folderBg = folder.colorHex?.let { Color(it).copy(alpha = 0.85f) }
        ?: MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag("home_folder_${folder.id}")
        ) {
            Box(
                modifier = Modifier
                    .size(preferences.iconSizeDp.coerceIn(42, 54).dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(folderBg)
                    .border(
                        width = if (isMergeTarget) 2.dp else 1.dp,
                        color = if (isMergeTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val topRow = memberApps.take(2)
                    val botRow = memberApps.drop(2).take(2)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        topRow.forEach { app ->
                            AppIconAvatar(
                                app = app,
                                appRepository = appRepository,
                                style = if (preferences.iconPackStyle == IconPackStyle.TEXT_ONLY) IconPackStyle.MINIMAL_ADAPTIVE else preferences.iconPackStyle,
                                shape = preferences.iconShape,
                                size = 17.dp,
                                customIcon = preferences.customAppIcons[app.packageName]
                            )
                        }
                    }
                    if (botRow.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            botRow.forEach { app ->
                                AppIconAvatar(
                                    app = app,
                                    appRepository = appRepository,
                                    style = if (preferences.iconPackStyle == IconPackStyle.TEXT_ONLY) IconPackStyle.MINIMAL_ADAPTIVE else preferences.iconPackStyle,
                                    shape = preferences.iconShape,
                                    size = 17.dp,
                                    customIcon = preferences.customAppIcons[app.packageName]
                                )
                            }
                        }
                    }
                }
                OneUiNotificationBadge(
                    count = notificationCount,
                    style = if (preferences.showNotificationDots) preferences.notificationBadgeStyle else NotificationBadgeStyle.OFF,
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }
            if (preferences.showHomeIconLabels) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, shadow = labelShadow),
                    color = inkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (isEditMode && onDeleteFolderClick != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDeleteFolderClick)
                    .testTag("delete_home_folder_${folder.id}"),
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
                        contentDescription = "Delete ${folder.name} folder",
                        tint = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

/**
 * Transparent container that wraps [android.appwidget.AppWidgetHostView] so normal taps & internal
 * widget interactions pass through untouched, while long-press (or immediate drag in edit/selected
 * mode) cleanly initiates Home screen drag-and-drop movement without losing touch events to the
 * native widget view.
 */
private class WidgetTouchInterceptorFrameLayout(context: android.content.Context) :
    android.widget.FrameLayout(context) {

    var immediateDragEnabled: Boolean = false
    var onDragStart: ((grabOffsetX: Float, grabOffsetY: Float) -> Unit)? = null
    var onDragMove: ((deltaX: Float, deltaY: Float) -> Unit)? = null
    var onDragEnd: ((totalMovedPx: Float) -> Unit)? = null
    var onDragCancel: (() -> Unit)? = null
    var onQuickTap: (() -> Unit)? = null

    private val touchSlop = android.view.ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val longPressTimeoutMs = android.view.ViewConfiguration.getLongPressTimeout().toLong().coerceIn(320L, 520L)

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var grabOffsetX = 0f
    private var grabOffsetY = 0f
    private var totalMovedPx = 0f
    private var isDragging = false
    private var trackingPointer = false

    private val longPressRunnable = Runnable {
        if (!trackingPointer || isDragging) return@Runnable
        startDragSession()
    }

    init {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        clipChildren = false
        clipToPadding = false
    }

    private fun startDragSession() {
        isDragging = true
        parent?.requestDisallowInterceptTouchEvent(true)
        // Cancel any pressed state inside the hosted AppWidgetHostView so release doesn't click it
        val now = android.os.SystemClock.uptimeMillis()
        val cancelEvent = android.view.MotionEvent.obtain(
            now, now, android.view.MotionEvent.ACTION_CANCEL, 0f, 0f, 0
        )
        for (i in 0 until childCount) {
            getChildAt(i).dispatchTouchEvent(cancelEvent)
        }
        cancelEvent.recycle()
        onDragStart?.invoke(grabOffsetX, grabOffsetY)
    }

    override fun onInterceptTouchEvent(ev: android.view.MotionEvent): Boolean {
        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                removeCallbacks(longPressRunnable)
                isDragging = false
                trackingPointer = true
                downRawX = ev.rawX
                downRawY = ev.rawY
                lastRawX = ev.rawX
                lastRawY = ev.rawY
                totalMovedPx = 0f
                val loc = IntArray(2)
                getLocationOnScreen(loc)
                grabOffsetX = (ev.rawX - loc[0]).coerceAtLeast(0f)
                grabOffsetY = (ev.rawY - loc[1]).coerceAtLeast(0f)
                if (immediateDragEnabled) {
                    return true
                }
                postDelayed(longPressRunnable, longPressTimeoutMs)
                return false
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                if (isDragging) return true
                val dx = ev.rawX - downRawX
                val dy = ev.rawY - downRawY
                if (kotlin.math.hypot(dx.toDouble(), dy.toDouble()) > touchSlop) {
                    removeCallbacks(longPressRunnable)
                    trackingPointer = false
                }
                return false
            }
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                trackingPointer = false
                return isDragging
            }
        }
        return isDragging
    }

    override fun onTouchEvent(ev: android.view.MotionEvent): Boolean {
        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                return immediateDragEnabled || isDragging
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                val stepX = ev.rawX - lastRawX
                val stepY = ev.rawY - lastRawY
                lastRawX = ev.rawX
                lastRawY = ev.rawY
                val distFromDown = kotlin.math.hypot(
                    (ev.rawX - downRawX).toDouble(),
                    (ev.rawY - downRawY).toDouble()
                ).toFloat()
                if (!isDragging && immediateDragEnabled && distFromDown > touchSlop) {
                    startDragSession()
                }
                if (isDragging) {
                    totalMovedPx += kotlin.math.hypot(stepX.toDouble(), stepY.toDouble()).toFloat()
                    onDragMove?.invoke(stepX, stepY)
                    return true
                }
                return immediateDragEnabled
            }
            android.view.MotionEvent.ACTION_UP -> {
                removeCallbacks(longPressRunnable)
                val wasDragging = isDragging
                isDragging = false
                trackingPointer = false
                parent?.requestDisallowInterceptTouchEvent(false)
                if (wasDragging) {
                    onDragEnd?.invoke(totalMovedPx)
                    return true
                }
                if (immediateDragEnabled) {
                    performClick()
                    return true
                }
                return false
            }
            android.view.MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                val wasDragging = isDragging
                isDragging = false
                trackingPointer = false
                parent?.requestDisallowInterceptTouchEvent(false)
                if (wasDragging) {
                    onDragCancel?.invoke()
                    return true
                }
                return false
            }
        }
        return super.onTouchEvent(ev)
    }

    override fun performClick(): Boolean {
        super.performClick()
        onQuickTap?.invoke()
        return true
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }
}

/**
 * Grid-integrated Android System AppWidget rendered with zero background in normal mode
 * (transparent directly over the wallpaper) and One UI drag-to-move + 4-edge drag-to-resize
 * handles when selected or in Edit Mode.
 */
@Composable
fun SystemAppWidgetCard(
    record: HostedWidgetRecord,
    gridColumns: Int,
    gridRows: Int,
    cellWidthDp: Float,
    cellHeightDp: Float,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    isEditMode: Boolean,
    isSelected: Boolean,
    isStacked: Boolean = false,
    isStackTarget: Boolean = false,
    onSelectToggle: () -> Unit,
    onStartDrag: (grabOffset: Offset) -> Unit,
    onDragMove: (delta: Offset) -> Unit,
    onDragEnd: (totalMovedPx: Float) -> Unit,
    onDragCancel: () -> Unit,
    onUpdateGrid: (col: Int, row: Int, colSpan: Int, rowSpan: Int) -> Unit,
    onRemove: (Int) -> Unit,
    onUnstack: ((Int) -> Unit)? = null,
    onConfigure: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val providerInfo = remember(record.appWidgetId) {
        try {
            appWidgetManager.getAppWidgetInfo(record.appWidgetId)
        } catch (_: Exception) {
            null
        }
    }
    val canConfigure = remember(providerInfo) {
        if (providerInfo == null) false
        else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            providerInfo.configure != null &&
                (providerInfo.widgetFeatures and android.appwidget.AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
        } else {
            providerInfo.configure != null
        }
    }
    var widgetViewFailed by remember(record.appWidgetId) { mutableStateOf(false) }

    val latestRecord = androidx.compose.runtime.rememberUpdatedState(record)
    val latestOnSelectToggle = androidx.compose.runtime.rememberUpdatedState(onSelectToggle)
    val latestOnStartDrag = androidx.compose.runtime.rememberUpdatedState(onStartDrag)
    val latestOnDragMove = androidx.compose.runtime.rememberUpdatedState(onDragMove)
    val latestOnDragEnd = androidx.compose.runtime.rememberUpdatedState(onDragEnd)
    val latestOnDragCancel = androidx.compose.runtime.rememberUpdatedState(onDragCancel)
    val latestOnUpdateGrid = androidx.compose.runtime.rememberUpdatedState(onUpdateGrid)

    val showFrame = isEditMode || isSelected
    val widgetWidthDp = (cellWidthDp * record.colSpan).coerceAtLeast(48f)
    val widgetHeightDp = (cellHeightDp * record.rowSpan).coerceAtLeast(48f)
    val cellWidthPx = with(density) { cellWidthDp.dp.toPx() }.coerceAtLeast(48f)
    val cellHeightPx = with(density) { cellHeightDp.dp.toPx() }.coerceAtLeast(48f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("system_widget_${record.appWidgetId}")
    ) {
        if (providerInfo != null && !widgetViewFailed) {
            AndroidView(
                factory = { ctx ->
                    val container = WidgetTouchInterceptorFrameLayout(ctx)
                    try {
                        val hostView = appWidgetHost.createView(
                            ctx.applicationContext,
                            record.appWidgetId,
                            providerInfo
                        ).apply {
                            setAppWidget(record.appWidgetId, providerInfo)
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            setPadding(0, 0, 0, 0)
                        }
                        container.addView(
                            hostView,
                            android.widget.FrameLayout.LayoutParams(
                                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        )
                    } catch (_: Throwable) {
                        widgetViewFailed = true
                    }
                    container
                },
                update = { container ->
                    container.immediateDragEnabled = showFrame
                    container.onDragStart = { gx, gy -> latestOnStartDrag.value(Offset(gx, gy)) }
                    container.onDragMove = { dx, dy -> latestOnDragMove.value(Offset(dx, dy)) }
                    container.onDragEnd = { moved -> latestOnDragEnd.value(moved) }
                    container.onDragCancel = { latestOnDragCancel.value() }
                    container.onQuickTap = { latestOnSelectToggle.value() }

                    val hostView = container.getChildAt(0) as? android.appwidget.AppWidgetHostView
                    if (hostView != null) {
                        hostView.setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        try {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                hostView.updateAppWidgetSize(
                                    android.os.Bundle.EMPTY,
                                    listOf(android.util.SizeF(widgetWidthDp, widgetHeightDp))
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                hostView.updateAppWidgetSize(
                                    android.os.Bundle.EMPTY,
                                    widgetWidthDp.toInt(),
                                    widgetHeightDp.toInt(),
                                    widgetWidthDp.toInt(),
                                    widgetHeightDp.toInt()
                                )
                            }
                        } catch (_: Throwable) {
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onSelectToggle),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${record.providerLabel}\n(Tap to resize or remove)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        // Visual indicator when another widget is being dragged onto this widget to create a Smart Stack
        if (isStackTarget) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    .border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "Drop to stack",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Transparent One UI outline + 4-edge drag-to-resize handles ONLY while selected or in Edit Mode
        if (showFrame) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(22.dp)
                    )
            )

            // Floating compact control pill (top-end) — Configure, Unstack, Remove
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = "${record.colSpan}×${record.rowSpan}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (canConfigure && onConfigure != null) {
                        IconButton(
                            onClick = { onConfigure(record.appWidgetId) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("widget_configure_${record.appWidgetId}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Configure ${record.providerLabel}",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (isStacked && onUnstack != null) {
                        IconButton(
                            onClick = { onUnstack(record.appWidgetId) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("widget_unstack_${record.appWidgetId}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Unstack ${record.providerLabel}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onRemove(record.appWidgetId) },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("widget_remove_${record.appWidgetId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Remove ${record.providerLabel}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Right Edge Resize Handle
            WidgetResizeHandle(
                contentDescription = "Resize widget right edge",
                testTag = "widget_resize_right_${record.appWidgetId}",
                cellStepPx = cellWidthPx,
                isHorizontal = true,
                onStepDelta = { steps ->
                    val r = latestRecord.value
                    val maxSpan = (gridColumns - r.gridCol).coerceAtLeast(1)
                    val nextSpan = (r.colSpan + steps).coerceIn(1, maxSpan)
                    if (nextSpan != r.colSpan) {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        latestOnUpdateGrid.value(r.gridCol, r.gridRow, nextSpan, r.rowSpan)
                    }
                },
                modifier = Modifier.align(Alignment.CenterEnd)
            )

            // Left Edge Resize Handle
            WidgetResizeHandle(
                contentDescription = "Resize widget left edge",
                testTag = "widget_resize_left_${record.appWidgetId}",
                cellStepPx = cellWidthPx,
                isHorizontal = true,
                onStepDelta = { steps ->
                    val r = latestRecord.value
                    val rightEdge = r.gridCol + r.colSpan
                    val nextCol = (r.gridCol + steps).coerceIn(0, rightEdge - 1)
                    val nextSpan = (rightEdge - nextCol).coerceAtLeast(1)
                    if (nextCol != r.gridCol || nextSpan != r.colSpan) {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        latestOnUpdateGrid.value(nextCol, r.gridRow, nextSpan, r.rowSpan)
                    }
                },
                modifier = Modifier.align(Alignment.CenterStart)
            )

            // Bottom Edge Resize Handle
            WidgetResizeHandle(
                contentDescription = "Resize widget bottom edge",
                testTag = "widget_resize_bottom_${record.appWidgetId}",
                cellStepPx = cellHeightPx,
                isHorizontal = false,
                onStepDelta = { steps ->
                    val r = latestRecord.value
                    val maxSpan = (gridRows - r.gridRow).coerceAtLeast(1)
                    val nextSpan = (r.rowSpan + steps).coerceIn(1, maxSpan)
                    if (nextSpan != r.rowSpan) {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        latestOnUpdateGrid.value(r.gridCol, r.gridRow, r.colSpan, nextSpan)
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            // Top Edge Resize Handle
            WidgetResizeHandle(
                contentDescription = "Resize widget top edge",
                testTag = "widget_resize_top_${record.appWidgetId}",
                cellStepPx = cellHeightPx,
                isHorizontal = false,
                onStepDelta = { steps ->
                    val r = latestRecord.value
                    val bottomEdge = r.gridRow + r.rowSpan
                    val nextRow = (r.gridRow + steps).coerceIn(0, bottomEdge - 1)
                    val nextSpan = (bottomEdge - nextRow).coerceAtLeast(1)
                    if (nextRow != r.gridRow || nextSpan != r.rowSpan) {
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        latestOnUpdateGrid.value(r.gridCol, nextRow, r.colSpan, nextSpan)
                    }
                },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

/**
 * One UI Smart Widget Stack: renders a single widget transparently or multiple stacked widgets
 * inside an in-place swipeable HorizontalPager with subtle bottom page dots.
 */
@Composable
fun SmartWidgetStackCard(
    records: List<HostedWidgetRecord>,
    gridColumns: Int,
    gridRows: Int,
    cellWidthDp: Float,
    cellHeightDp: Float,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    isEditMode: Boolean,
    selectedWidgetId: Int?,
    isStackTarget: Boolean,
    onSelectToggle: (Int) -> Unit,
    onStartDrag: (HostedWidgetRecord, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: (Float) -> Unit,
    onDragCancel: () -> Unit,
    onUpdateGrid: (appWidgetId: Int, col: Int, row: Int, colSpan: Int, rowSpan: Int) -> Unit,
    onRemove: (Int) -> Unit,
    onUnstack: (Int) -> Unit,
    onConfigure: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (records.isEmpty()) return
    if (records.size == 1) {
        val record = records.first()
        SystemAppWidgetCard(
            record = record,
            gridColumns = gridColumns,
            gridRows = gridRows,
            cellWidthDp = cellWidthDp,
            cellHeightDp = cellHeightDp,
            appWidgetHost = appWidgetHost,
            appWidgetManager = appWidgetManager,
            isEditMode = isEditMode,
            isSelected = selectedWidgetId == record.appWidgetId,
            isStacked = false,
            isStackTarget = isStackTarget,
            onSelectToggle = { onSelectToggle(record.appWidgetId) },
            onStartDrag = { grab -> onStartDrag(record, grab) },
            onDragMove = onDragMove,
            onDragEnd = onDragEnd,
            onDragCancel = onDragCancel,
            onUpdateGrid = { c, r, cs, rs -> onUpdateGrid(record.appWidgetId, c, r, cs, rs) },
            onRemove = onRemove,
            onUnstack = onUnstack,
            onConfigure = onConfigure,
            modifier = modifier
        )
        return
    }

    val stackPager = androidx.compose.foundation.pager.rememberPagerState(pageCount = { records.size })
    val stackKey = records.first().stackId ?: records.first().appWidgetId.toString()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("widget_stack_$stackKey")
    ) {
        androidx.compose.foundation.pager.HorizontalPager(
            state = stackPager,
            userScrollEnabled = !isEditMode && selectedWidgetId == null,
            modifier = Modifier.fillMaxSize()
        ) { idx ->
            val rec = records[idx]
            SystemAppWidgetCard(
                record = rec,
                gridColumns = gridColumns,
                gridRows = gridRows,
                cellWidthDp = cellWidthDp,
                cellHeightDp = cellHeightDp,
                appWidgetHost = appWidgetHost,
                appWidgetManager = appWidgetManager,
                isEditMode = isEditMode,
                isSelected = selectedWidgetId == rec.appWidgetId,
                isStacked = true,
                isStackTarget = isStackTarget,
                onSelectToggle = { onSelectToggle(rec.appWidgetId) },
                onStartDrag = { grab -> onStartDrag(rec, grab) },
                onDragMove = onDragMove,
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
                onUpdateGrid = { c, r, cs, rs -> onUpdateGrid(rec.appWidgetId, c, r, cs, rs) },
                onRemove = onRemove,
                onUnstack = onUnstack,
                onConfigure = onConfigure,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle One UI stack pagination dots along the bottom edge
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
                .testTag("widget_stack_dots_$stackKey"),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            records.indices.forEach { dotIdx ->
                val active = stackPager.currentPage == dotIdx
                Box(
                    modifier = Modifier
                        .size(width = if (active) 12.dp else 5.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                        )
                )
            }
        }
    }
}

@Composable
private fun WidgetResizeHandle(
    contentDescription: String,
    testTag: String,
    cellStepPx: Float,
    isHorizontal: Boolean,
    onStepDelta: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnStep = androidx.compose.runtime.rememberUpdatedState(onStepDelta)
    val latestStepPx = androidx.compose.runtime.rememberUpdatedState(cellStepPx)
    Box(
        modifier = modifier
            .size(48.dp)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag)
            .pointerInput(isHorizontal) {
                var accumPx = 0f
                detectDragGestures(
                    onDragStart = { accumPx = 0f },
                    onDragCancel = { accumPx = 0f },
                    onDragEnd = { accumPx = 0f },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val stepPx = latestStepPx.value.coerceAtLeast(48f)
                        accumPx += if (isHorizontal) dragAmount.x else dragAmount.y
                        val threshold = stepPx * 0.55f
                        if (accumPx >= threshold) {
                            accumPx -= stepPx
                            latestOnStep.value(1)
                        } else if (accumPx <= -threshold) {
                            accumPx += stepPx
                            latestOnStep.value(-1)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
        )
    }
}

/**
 * Samsung One UI-style ergonomic bottom edit toolbar + page overview manager
 * (Set Main Home, + Add Page, Delete Page, Wallpaper, Themes, Widgets, Clock, Align, Settings, Done).
 */
@Composable
fun OneUiHomeEditBottomBar(
    currentPage: Int,
    pageCount: Int,
    defaultHomePage: Int,
    supportsWidgets: Boolean,
    onSetDefaultPage: () -> Unit,
    onAddPage: () -> Unit,
    onRemovePage: () -> Unit,
    onPickWallpaper: () -> Unit,
    onOpenThemes: () -> Unit,
    onAddWidget: () -> Unit,
    onCustomizeClock: () -> Unit,
    onAlignGrid: () -> Unit,
    onOpenSettings: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_edit_bottom_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // One UI Page Manager Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isMain = currentPage == defaultHomePage
                    Surface(
                        shape = CircleShape,
                        color = if (isMain) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onSetDefaultPage)
                            .testTag("home_edit_set_main_page")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = "Main home page",
                                tint = if (isMain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isMain) "Main · ${currentPage + 1}/$pageCount" else "Set Main (${currentPage + 1}/$pageCount)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMain) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (pageCount < LauncherPreferences.MAX_HOME_PAGES) {
                        OutlinedButton(
                            onClick = onAddPage,
                            modifier = Modifier.height(32.dp).testTag("home_edit_add_page"),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                        ) {
                            Text("+ Page", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (pageCount > 1) {
                        TextButton(
                            onClick = onRemovePage,
                            modifier = Modifier.height(32.dp).testTag("home_edit_remove_page"),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Delete", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Primary One UI Edit Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OneUiEditActionButton(
                    icon = Icons.Rounded.Edit,
                    label = "Wallpaper",
                    testTag = "home_edit_wallpaper",
                    onClick = onPickWallpaper,
                    modifier = Modifier.weight(1f)
                )
                OneUiEditActionButton(
                    icon = Icons.Rounded.Star,
                    label = "Themes",
                    testTag = "home_edit_themes",
                    onClick = onOpenThemes,
                    modifier = Modifier.weight(1f)
                )
                if (supportsWidgets) {
                    OneUiEditActionButton(
                        icon = Icons.Rounded.Add,
                        label = "Widgets",
                        testTag = "home_edit_widgets",
                        onClick = onAddWidget,
                        modifier = Modifier.weight(1f)
                    )
                }
                OneUiEditActionButton(
                    icon = Icons.Rounded.Home,
                    label = "Clock",
                    testTag = "home_edit_clock",
                    onClick = onCustomizeClock,
                    modifier = Modifier.weight(1f)
                )
                OneUiEditActionButton(
                    icon = Icons.Rounded.Refresh,
                    label = "Align",
                    testTag = "home_edit_align_grid",
                    onClick = onAlignGrid,
                    modifier = Modifier.weight(1f)
                )
                OneUiEditActionButton(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    testTag = "home_edit_settings",
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = onDone,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("home_edit_done")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Done")
            }
        }
    }
}

@Composable
private fun OneUiEditActionButton(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(vertical = 5.dp, horizontal = 2.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
