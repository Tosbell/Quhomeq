package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppRepository
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.model.computeDuplicateAppTags
import kotlinx.coroutines.launch

/**
 * Leading horizontal page descriptor for Recent & Frequently Used apps so increasing
 * their count increases page count cleanly instead of squeezing main apps below.
 */
sealed class DrawerSectionPage {
    abstract val label: String

    data class Combined(
        val recentApps: List<InstalledApp>,
        val frequentApps: List<InstalledApp>
    ) : DrawerSectionPage() {
        override val label: String = "Recent & Frequent"
    }

    data class RecentOnly(
        val apps: List<InstalledApp>,
        val pageNumber: Int,
        val totalPages: Int,
        val totalAppsCount: Int
    ) : DrawerSectionPage() {
        override val label: String =
            if (totalPages > 1) "Recent · $pageNumber/$totalPages" else "Recent"
    }

    data class FrequentOnly(
        val apps: List<InstalledApp>,
        val pageNumber: Int,
        val totalPages: Int,
        val totalAppsCount: Int
    ) : DrawerSectionPage() {
        override val label: String =
            if (totalPages > 1) "Frequent · $pageNumber/$totalPages" else "Frequent"
    }
}

/**
 * Computes zero-squeeze leading pages for Recent & Frequent sections in any Horizontal drawer mode.
 */
fun buildRecentFrequentHorizontalPages(
    showRecent: Boolean,
    recentApps: List<InstalledApp>,
    recentCols: Int,
    showFrequent: Boolean,
    frequentApps: List<InstalledApp>,
    frequentCols: Int,
    maxRowsPerPage: Int
): List<DrawerSectionPage> {
    val safeRows = maxRowsPerPage.coerceIn(2, 6)
    val safeRecentCols = recentCols.coerceIn(3, 6)
    val safeFreqCols = frequentCols.coerceIn(3, 6)

    val recentRowCount = if (showRecent && recentApps.isNotEmpty()) {
        (recentApps.size + safeRecentCols - 1) / safeRecentCols
    } else 0
    val freqRowCount = if (showFrequent && frequentApps.isNotEmpty()) {
        (frequentApps.size + safeFreqCols - 1) / safeFreqCols
    } else 0

    if (recentRowCount == 0 && freqRowCount == 0) return emptyList()

    // If both sections are compact enough to comfortably share one page without crowding, combine them
    if (recentRowCount > 0 && freqRowCount > 0 && (recentRowCount + freqRowCount) <= (safeRows - 1).coerceAtLeast(2)) {
        return listOf(DrawerSectionPage.Combined(recentApps = recentApps, frequentApps = frequentApps))
    }

    val pages = mutableListOf<DrawerSectionPage>()
    if (recentRowCount > 0) {
        val perPage = (safeRecentCols * safeRows).coerceAtLeast(safeRecentCols)
        val chunks = recentApps.chunked(perPage)
        chunks.forEachIndexed { idx, chunk ->
            pages.add(
                DrawerSectionPage.RecentOnly(
                    apps = chunk,
                    pageNumber = idx + 1,
                    totalPages = chunks.size,
                    totalAppsCount = recentApps.size
                )
            )
        }
    }
    if (freqRowCount > 0) {
        val perPage = (safeFreqCols * safeRows).coerceAtLeast(safeFreqCols)
        val chunks = frequentApps.chunked(perPage)
        chunks.forEachIndexed { idx, chunk ->
            pages.add(
                DrawerSectionPage.FrequentOnly(
                    apps = chunk,
                    pageNumber = idx + 1,
                    totalPages = chunks.size,
                    totalAppsCount = frequentApps.size
                )
            )
        }
    }
    return pages
}

@Composable
fun DrawerSectionPageContent(
    page: DrawerSectionPage,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    notificationCounts: Map<String, Int>,
    badgeStyle: NotificationBadgeStyle,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    cardSurfaceAlpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (page) {
            is DrawerSectionPage.Combined -> {
                DrawerCustomAppsGridCard(
                    title = "Recent apps",
                    subtitle = "Top ${page.recentApps.size}",
                    apps = page.recentApps,
                    columns = preferences.drawerRecentColumns,
                    preferences = preferences,
                    appRepository = appRepository,
                    notificationCounts = notificationCounts,
                    badgeStyle = badgeStyle,
                    sectionTestTag = "drawer_recent_row",
                    itemTagPrefix = "drawer_recent_",
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    cardSurfaceAlpha = cardSurfaceAlpha
                )
                DrawerCustomAppsGridCard(
                    title = "Frequently used",
                    subtitle = "Top ${page.frequentApps.size}",
                    apps = page.frequentApps,
                    columns = preferences.drawerFrequentColumns,
                    preferences = preferences,
                    appRepository = appRepository,
                    notificationCounts = notificationCounts,
                    badgeStyle = badgeStyle,
                    sectionTestTag = "drawer_frequent_section",
                    itemTagPrefix = "drawer_frequent_",
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    cardSurfaceAlpha = cardSurfaceAlpha
                )
            }
            is DrawerSectionPage.RecentOnly -> {
                val subtitle = if (page.totalPages > 1) {
                    "Page ${page.pageNumber}/${page.totalPages} · Top ${page.totalAppsCount}"
                } else {
                    "Top ${page.totalAppsCount}"
                }
                DrawerCustomAppsGridCard(
                    title = "Recent apps",
                    subtitle = subtitle,
                    apps = page.apps,
                    columns = preferences.drawerRecentColumns,
                    preferences = preferences,
                    appRepository = appRepository,
                    notificationCounts = notificationCounts,
                    badgeStyle = badgeStyle,
                    sectionTestTag = "drawer_recent_row",
                    itemTagPrefix = "drawer_recent_",
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    cardSurfaceAlpha = cardSurfaceAlpha
                )
            }
            is DrawerSectionPage.FrequentOnly -> {
                val subtitle = if (page.totalPages > 1) {
                    "Page ${page.pageNumber}/${page.totalPages} · Top ${page.totalAppsCount}"
                } else {
                    "Top ${page.totalAppsCount}"
                }
                DrawerCustomAppsGridCard(
                    title = "Frequently used",
                    subtitle = subtitle,
                    apps = page.apps,
                    columns = preferences.drawerFrequentColumns,
                    preferences = preferences,
                    appRepository = appRepository,
                    notificationCounts = notificationCounts,
                    badgeStyle = badgeStyle,
                    sectionTestTag = "drawer_frequent_section",
                    itemTagPrefix = "drawer_frequent_",
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    cardSurfaceAlpha = cardSurfaceAlpha
                )
            }
        }
    }
}

@Composable
fun DrawerPageIndicatorBar(
    pageCount: Int,
    currentPage: Int,
    currentLabel: String?,
    onSelectPage: (Int) -> Unit,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    if (pageCount <= 1 && currentLabel.isNullOrBlank()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("drawer_page_indicator"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!currentLabel.isNullOrBlank()) {
            Text(
                text = currentLabel,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (pageCount > 1) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { idx ->
                    val active = idx == currentPage
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectPage(idx) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("drawer_page_dot_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = if (active) 16.dp else 6.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else labelColor.copy(alpha = 0.42f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerCustomAppsGridCard(
    title: String,
    subtitle: String,
    apps: List<InstalledApp>,
    columns: Int,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    notificationCounts: Map<String, Int>,
    badgeStyle: NotificationBadgeStyle,
    sectionTestTag: String,
    itemTagPrefix: String,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    cardSurfaceAlpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    val safeCols = columns.coerceIn(3, 6)
    val rows = remember(apps, safeCols) { apps.chunked(safeCols) }
    val iconSize = when {
        safeCols >= 6 -> 36.dp
        safeCols == 5 -> 40.dp
        else -> 44.dp
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = cardSurfaceAlpha.coerceIn(0.4f, 1f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(sectionTestTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "· $subtitle",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (c in 0 until safeCols) {
                            val app = rowApps.getOrNull(c)
                            if (app != null) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onLongPressApp(app) }
                                        )
                                        .padding(vertical = 4.dp, horizontal = 2.dp)
                                        .testTag("${itemTagPrefix}${app.packageName}")
                                ) {
                                    Box {
                                        AppIconAvatar(
                                            app = app,
                                            appRepository = appRepository,
                                            style = preferences.iconPackStyle,
                                            shape = preferences.iconShape,
                                            size = iconSize,
                                            customIcon = preferences.customAppIcons[app.packageName]
                                        )
                                        OneUiNotificationBadge(
                                            count = notificationCounts[app.packageName] ?: 0,
                                            style = badgeStyle,
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        )
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = app.displayLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = if (safeCols >= 6) 10.sp else 11.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerGridPager(
    apps: List<InstalledApp>,
    leadingPages: List<DrawerSectionPage> = emptyList(),
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    notificationCounts: Map<String, Int>,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onStartDragToHome: (InstalledApp, Offset) -> Unit,
    onUpdateDragToHome: (Offset) -> Unit,
    onEndDragToHome: (InstalledApp, Offset) -> Unit,
    onCancelDragToHome: () -> Unit,
    labelColor: Color = MaterialTheme.colorScheme.onBackground,
    secondaryLabelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    cardSurfaceAlpha: Float = 1f,
    columnsOverride: Int? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val cols = (columnsOverride ?: preferences.drawerGridColumns).coerceIn(3, 7)
    val rows = preferences.drawerGridRows.coerceIn(4, 7)
    val perPage = (cols * rows).coerceAtLeast(12)
    val appPages = remember(apps, perPage) {
        if (apps.isEmpty()) emptyList() else apps.chunked(perPage)
    }
    val totalPages = (leadingPages.size + appPages.size).coerceAtLeast(1)
    val duplicateTags = remember(apps) { computeDuplicateAppTags(apps) }
    val pagerState = rememberPagerState(pageCount = { totalPages })
    val iconSize = when {
        cols >= 5 -> 44.dp
        cols <= 3 -> 52.dp
        else -> 48.dp
    }
    val badgeStyle = if (preferences.showNotificationDots) preferences.notificationBadgeStyle else NotificationBadgeStyle.OFF

    val currentPageLabel = remember(pagerState.currentPage, leadingPages, appPages.size) {
        if (pagerState.currentPage < leadingPages.size) {
            leadingPages[pagerState.currentPage].label
        } else if (appPages.isNotEmpty()) {
            val idx = pagerState.currentPage - leadingPages.size + 1
            if (leadingPages.isNotEmpty() || appPages.size > 1) "All apps · $idx/${appPages.size}" else null
        } else null
    }

    Column(modifier = modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("app_drawer_grid")
        ) { pageIndex ->
            if (pageIndex < leadingPages.size) {
                DrawerSectionPageContent(
                    page = leadingPages[pageIndex],
                    preferences = preferences,
                    appRepository = appRepository,
                    notificationCounts = notificationCounts,
                    badgeStyle = badgeStyle,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    cardSurfaceAlpha = cardSurfaceAlpha
                )
            } else {
                val appPageIndex = pageIndex - leadingPages.size
                val pageApps = appPages.getOrElse(appPageIndex) { emptyList() }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (rowIdx in 0 until rows) {
                        val rowStart = rowIdx * cols
                        if (rowStart >= pageApps.size && rowIdx > 0) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (colIdx in 0 until cols) {
                                    val app = pageApps.getOrNull(rowStart + colIdx)
                                    if (app != null) {
                                        DrawerGridAppTile(
                                            app = app,
                                            preferences = preferences,
                                            appRepository = appRepository,
                                            iconSize = iconSize,
                                            labelColor = labelColor,
                                            duplicateTag = duplicateTags[app.componentKey],
                                            notificationCount = notificationCounts[app.packageName] ?: 0,
                                            badgeStyle = badgeStyle,
                                            onLaunch = { onLaunchApp(app) },
                                            onLongPress = { onLongPressApp(app) },
                                            onStartDragToHome = onStartDragToHome,
                                            onUpdateDragToHome = onUpdateDragToHome,
                                            onEndDragToHome = onEndDragToHome,
                                            onCancelDragToHome = onCancelDragToHome,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        DrawerPageIndicatorBar(
            pageCount = totalPages,
            currentPage = pagerState.currentPage,
            currentLabel = currentPageLabel,
            onSelectPage = { target -> scope.launch { pagerState.animateScrollToPage(target) } },
            labelColor = secondaryLabelColor
        )
    }
}

@Composable
fun DrawerGridAppTile(
    app: InstalledApp,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    iconSize: Dp,
    labelColor: Color,
    duplicateTag: String? = null,
    notificationCount: Int,
    badgeStyle: NotificationBadgeStyle,
    onLaunch: () -> Unit,
    onLongPress: () -> Unit,
    onStartDragToHome: (InstalledApp, Offset) -> Unit,
    onUpdateDragToHome: (Offset) -> Unit,
    onEndDragToHome: (InstalledApp, Offset) -> Unit,
    onCancelDragToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val dragThresholdPx = with(density) { 12.dp.toPx() }
    var tileOriginInRoot by remember(app.componentKey) { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .alpha(if (app.isHidden) 0.55f else 1f)
            .onGloballyPositioned { coords -> tileOriginInRoot = coords.positionInRoot() }
            .clickable(onClick = onLaunch)
            .pointerInput(app.componentKey) {
                var currentRootOffset = Offset.Zero
                var totalMoved = 0f
                var startedDrag = false
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        currentRootOffset = tileOriginInRoot + localOffset
                        totalMoved = 0f
                        startedDrag = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        currentRootOffset += dragAmount
                        totalMoved += dragAmount.getDistance()
                        if (!startedDrag && totalMoved > dragThresholdPx) {
                            startedDrag = true
                            onStartDragToHome(app, currentRootOffset)
                        } else if (startedDrag) {
                            onUpdateDragToHome(currentRootOffset)
                        }
                    },
                    onDragEnd = {
                        if (startedDrag) onEndDragToHome(app, currentRootOffset) else onLongPress()
                    },
                    onDragCancel = {
                        if (startedDrag) onCancelDragToHome()
                    }
                )
            }
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .minimumInteractiveComponentSize()
            .testTag("drawer_grid_app_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box {
            AppIconAvatar(
                app = app,
                appRepository = appRepository,
                style = preferences.iconPackStyle,
                shape = preferences.iconShape,
                size = iconSize,
                customIcon = preferences.customAppIcons[app.packageName]
            )
            OneUiNotificationBadge(
                count = notificationCount,
                style = badgeStyle,
                modifier = Modifier.align(Alignment.TopEnd)
            )
            if (app.isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "On Home screen",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = app.displayLabel,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (duplicateTag != null) {
            Text(
                text = duplicateTag,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
