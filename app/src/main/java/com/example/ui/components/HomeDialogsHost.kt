package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.example.data.AppRepository
import com.example.model.AppShortcutItem
import com.example.model.ClockDateStyle
import com.example.model.CustomAppIconSpec
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences

@Composable
fun HomeDialogsHost(
    preferences: LauncherPreferences,
    allApps: List<InstalledApp>,
    appsByPackage: Map<String, InstalledApp>,
    notificationCounts: Map<String, Int>,
    nextAlarmLabel: String?,
    canvasSizePx: IntSize,
    appRepository: AppRepository,
    openFolderId: String?,
    onDismissOpenFolder: () -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onSetFolderColor: (String, Long?) -> Unit,
    onAddAppsToFolder: (String, List<String>) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onRemoveAppFromFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    menuTargetApp: InstalledApp?,
    menuTargetIsDock: Boolean,
    menuAnchorInCanvas: Offset,
    onDismissMenuTarget: () -> Unit,
    onStartMultiSelectApp: (InstalledApp) -> Unit,
    onOpenReplaceDockApp: (InstalledApp) -> Unit,
    onRemoveAppFromDock: (String) -> Unit,
    onLaunchAppShortcut: (AppShortcutItem) -> Unit,
    onEditAppIcon: (InstalledApp) -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    onRemoveAppFromHome: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    editingAppIconTarget: InstalledApp?,
    onDismissEditingAppIconTarget: () -> Unit,
    onPickCustomAppIconPhoto: (String) -> Unit,
    onSaveCustomAppIcon: (String, String?, CustomAppIconSpec?) -> Unit,
    showDockAddDialog: Boolean,
    onDismissDockAddDialog: () -> Unit,
    onAddAppToDock: (String, Int?) -> Unit,
    replacingDockApp: InstalledApp?,
    onDismissReplacingDockApp: () -> Unit,
    onReplaceDockApp: (String, String) -> Unit,
    showClockCustomizer: Boolean,
    onDismissClockCustomizer: () -> Unit,
    onUpdateClockDateStyle: ((ClockDateStyle) -> ClockDateStyle) -> Unit,
    onSetShowClockHeader: (Boolean) -> Unit,
    onSetClock24Hour: (Boolean) -> Unit,
    onSetShowDateOnHome: (Boolean) -> Unit,
    wallpaperBitmap: Bitmap? = null
) {
    openFolderId?.let { fid ->
        val folder = preferences.homeFolders.firstOrNull { it.id == fid }
        if (folder != null) {
            val memberApps = folder.packageNames.mapNotNull { appsByPackage[it] }
            OneUiExpandedFolderOverlay(
                folder = folder,
                memberApps = memberApps,
                allApps = allApps,
                preferences = preferences,
                notificationCounts = notificationCounts,
                appRepository = appRepository,
                onRenameFolder = { newName -> onRenameFolder(folder.id, newName) },
                onSetFolderColor = { color -> onSetFolderColor(folder.id, color) },
                onAddAppsToFolder = { pkgs -> onAddAppsToFolder(folder.id, pkgs) },
                onLaunchApp = onLaunchApp,
                onRemoveAppFromFolder = { pkg -> onRemoveAppFromFolder(folder.id, pkg) },
                onDeleteFolder = { onDeleteFolder(folder.id) },
                onDismiss = onDismissOpenFolder
            )
        } else {
            LaunchedEffect(fid) { onDismissOpenFolder() }
        }
    }

    menuTargetApp?.let { target ->
        val shortcuts = remember(target.componentKey) {
            appRepository.getAppShortcuts(target)
        }
        OneUiIconPopupMenu(
            app = target,
            anchorInCanvas = menuAnchorInCanvas,
            canvasSizePx = canvasSizePx,
            shortcuts = shortcuts,
            showSelectAction = !menuTargetIsDock && !preferences.lockHomeLayout,
            replaceActionLabel = if (menuTargetIsDock && !preferences.lockHomeLayout) "Replace" else null,
            onReplaceAction = if (menuTargetIsDock && !preferences.lockHomeLayout) {
                { onOpenReplaceDockApp(target) }
            } else null,
            onSelectApp = { onStartMultiSelectApp(target) },
            onLaunchShortcut = onLaunchAppShortcut,
            onEditIcon = { onEditAppIcon(target) },
            onAppInfo = { onOpenAppInfo(target) },
            onRemoveFromHome = {
                if (menuTargetIsDock) onRemoveAppFromDock(target.packageName)
                else onRemoveAppFromHome(target.packageName)
            },
            onUninstall = { onUninstallApp(target.packageName) },
            onDismiss = onDismissMenuTarget,
            appRepository = appRepository
        )
    }

    editingAppIconTarget?.let { target ->
        AppIconEditorDialog(
            app = target,
            currentSpec = preferences.customAppIcons[target.packageName],
            appRepository = appRepository,
            iconPackStyle = preferences.iconPackStyle,
            iconShape = preferences.iconShape,
            onPickCustomPhoto = { onPickCustomAppIconPhoto(target.packageName) },
            onSave = { newLabel, spec -> onSaveCustomAppIcon(target.packageName, newLabel, spec) },
            onDismiss = onDismissEditingAppIconTarget
        )
    }

    if (showDockAddDialog) {
        DockAddAppDialog(
            allApps = allApps,
            dockPackages = preferences.dockPackages,
            preferences = preferences,
            appRepository = appRepository,
            title = "Add to Dock",
            onPickApp = { picked -> onAddAppToDock(picked.packageName, null) },
            onDismiss = onDismissDockAddDialog
        )
    }

    replacingDockApp?.let { oldApp ->
        DockAddAppDialog(
            allApps = allApps,
            dockPackages = preferences.dockPackages,
            preferences = preferences,
            appRepository = appRepository,
            title = "Replace \"${oldApp.displayLabel}\"",
            onPickApp = { picked -> onReplaceDockApp(oldApp.packageName, picked.packageName) },
            onDismiss = onDismissReplacingDockApp
        )
    }

    if (showClockCustomizer) {
        ClockDateCustomizerDialog(
            preferences = preferences,
            nextAlarmLabel = nextAlarmLabel,
            wallpaperBitmap = wallpaperBitmap,
            onUpdateStyle = onUpdateClockDateStyle,
            onSetShowClockHeader = onSetShowClockHeader,
            onSetClock24Hour = onSetClock24Hour,
            onSetShowDateOnHome = onSetShowDateOnHome,
            onDismiss = onDismissClockCustomizer
        )
    }
}
