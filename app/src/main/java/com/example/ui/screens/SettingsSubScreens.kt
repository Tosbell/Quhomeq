package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppRepository
import com.example.model.ExternalIconPack
import com.example.model.GestureAction
import com.example.model.GestureTrigger
import com.example.model.IconPackStyle
import com.example.model.IconShape
import com.example.model.InstalledApp
import com.example.model.LauncherPreferences
import com.example.ui.components.AppIconAvatar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun SettingsIconsSubScreen(
    preferences: LauncherPreferences,
    externalIconPacks: List<ExternalIconPack>,
    onSetIconPackStyle: (IconPackStyle) -> Unit,
    onSetIconShape: (IconShape) -> Unit,
    onSetIconSizeDp: (Int) -> Unit,
    onSelectExternalIconPack: (String) -> Unit,
    onSelectImportedIconPack: (String) -> Unit,
    onImportIconPack: () -> Unit,
    onDeleteImportedIconPack: (String) -> Unit,
    onBack: () -> Unit
) {
    SettingsSubScaffold(title = "Icons & icon packs", onBack = onBack, testTag = "settings_icons_subscreen") {
        item(key = "icon_style") {
            OneUiSettingsCard {
                OneUiChipGroupRow(
                    title = "Icon style",
                    subtitle = preferences.iconPackStyle.label,
                    options = IconPackStyle.entries.map { it.label to it },
                    isSelected = { (_, s) -> preferences.iconPackStyle == s },
                    onSelect = { (_, s) -> onSetIconPackStyle(s) },
                    tagPrefix = "icon_style"
                )
                OneUiDivider()
                OneUiChipGroupRow(
                    title = "Icon shape",
                    subtitle = preferences.iconShape.label,
                    options = IconShape.entries.map { it.label to it },
                    isSelected = { (_, s) -> preferences.iconShape == s },
                    onSelect = { (_, s) -> onSetIconShape(s) },
                    tagPrefix = "icon_shape"
                )
                OneUiDivider()
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = "Icon size (${preferences.iconSizeDp} dp)",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = preferences.iconSizeDp.toFloat(),
                        onValueChange = { onSetIconSizeDp(it.roundToInt()) },
                        valueRange = 36f..58f,
                        modifier = Modifier.testTag("settings_icon_size_slider")
                    )
                }
            }
        }

        item(key = "icon_packs") {
            OneUiSectionLabel("Icon packs")
            OneUiSettingsCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onImportIconPack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_import_icon_pack")
                    ) {
                        Text("Import icon pack (.zip / .apk)")
                    }

                    if (preferences.importedIconPacks.isEmpty() && externalIconPacks.isEmpty()) {
                        Text(
                            text = "No external or imported icon packs yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        preferences.importedIconPacks.forEach { pack ->
                            val selected = preferences.iconPackStyle == IconPackStyle.EXTERNAL_PACK &&
                                preferences.selectedImportedIconPackId == pack.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectImportedIconPack(pack.id) }
                                    .minimumInteractiveComponentSize()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pack.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${pack.iconCount} icons · Imported",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteImportedIconPack(pack.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete ${pack.label}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        externalIconPacks.forEach { pack ->
                            val selected = preferences.iconPackStyle == IconPackStyle.EXTERNAL_PACK &&
                                preferences.selectedImportedIconPackId == null &&
                                preferences.externalIconPackPackage == pack.packageName
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectExternalIconPack(pack.packageName) }
                                    .minimumInteractiveComponentSize()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pack.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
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
internal fun SettingsHiddenAppsSubScreen(
    allApps: List<InstalledApp>,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    onToggleAppHidden: (String) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query) {
        val q = query.trim().lowercase(Locale.getDefault())
        allApps.filter { q.isEmpty() || it.displayLabel.lowercase(Locale.getDefault()).contains(q) }
            .sortedWith(compareByDescending<InstalledApp> { it.isHidden }.thenBy { it.displayLabel.lowercase(Locale.getDefault()) })
    }

    SettingsSubScaffold(title = "Hide apps", onBack = onBack, testTag = "settings_hidden_apps_subscreen") {
        item(key = "search_hidden") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search apps…") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hidden_apps_search_input")
            )
        }
        items(filtered, key = { it.componentKey }) { app ->
            OneUiSettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleAppHidden(app.packageName) }
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("hide_app_row_${app.packageName}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconAvatar(
                        app = app,
                        appRepository = appRepository,
                        style = preferences.iconPackStyle,
                        shape = preferences.iconShape,
                        size = 34.dp,
                        customIcon = preferences.customAppIcons[app.packageName]
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Checkbox(
                        checked = app.isHidden,
                        onCheckedChange = { onToggleAppHidden(app.packageName) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsGesturesSubScreen(
    preferences: LauncherPreferences,
    allApps: List<InstalledApp>,
    appRepository: AppRepository,
    onSetGestureBinding: (GestureTrigger, GestureAction) -> Unit,
    onSetGestureAppPackage: (GestureTrigger, String) -> Unit,
    onSetSwipeSensitivity: (Float) -> Unit,
    onBack: () -> Unit
) {
    var pickingAppForTrigger by remember { mutableStateOf<GestureTrigger?>(null) }
    val appByPkg = remember(allApps) { allApps.associateBy { it.packageName } }

    SettingsSubScaffold(title = "Home gestures", onBack = onBack, testTag = "settings_gestures_subscreen") {
        item(key = "gestures_card") {
            OneUiSettingsCard {
                GestureTrigger.entries.forEachIndexed { idx, trigger ->
                    if (idx > 0) OneUiDivider()
                    val current = preferences.gestureBindings[trigger] ?: GestureAction.NONE
                    val boundPkg = preferences.gestureAppPackages[trigger]
                    val boundApp = boundPkg?.let { appByPkg[it] }
                    val subtitleText = if (current == GestureAction.LAUNCH_APP) {
                        boundApp?.displayLabel ?: "Select app…"
                    } else {
                        current.label
                    }

                    OneUiChipGroupRow(
                        title = trigger.label,
                        subtitle = subtitleText,
                        options = GestureAction.entries.map { it.label to it },
                        isSelected = { (_, action) -> action == current },
                        onSelect = { (_, action) ->
                            onSetGestureBinding(trigger, action)
                            if (action == GestureAction.LAUNCH_APP && boundApp == null) {
                                pickingAppForTrigger = trigger
                            }
                        },
                        tagPrefix = "gesture_${trigger.name}"
                    )

                    if (current == GestureAction.LAUNCH_APP) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { pickingAppForTrigger = trigger }
                                .minimumInteractiveComponentSize()
                                .testTag("gesture_pick_app_${trigger.name}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (boundApp != null) {
                                        AppIconAvatar(
                                            app = boundApp,
                                            appRepository = appRepository,
                                            style = preferences.iconPackStyle,
                                            shape = preferences.iconShape,
                                            size = 30.dp,
                                            customIcon = preferences.customAppIcons[boundApp.packageName]
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = boundApp?.displayLabel ?: "Choose app to launch",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (boundApp != null) "Tap to change app" else "Required for Launch App gesture",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Choose app",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                OneUiDivider()
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = "Swipe sensitivity (${(preferences.swipeSensitivity * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = preferences.swipeSensitivity,
                        onValueChange = onSetSwipeSensitivity,
                        valueRange = 0.6f..1.5f,
                        modifier = Modifier.testTag("settings_swipe_sensitivity_slider")
                    )
                }
            }
        }
    }

    pickingAppForTrigger?.let { trigger ->
        GestureAppPickerDialog(
            trigger = trigger,
            allApps = allApps,
            preferences = preferences,
            appRepository = appRepository,
            onSelectApp = { pkg ->
                onSetGestureAppPackage(trigger, pkg)
                pickingAppForTrigger = null
            },
            onDismiss = { pickingAppForTrigger = null }
        )
    }
}

@Composable
private fun GestureAppPickerDialog(
    trigger: GestureTrigger,
    allApps: List<InstalledApp>,
    preferences: LauncherPreferences,
    appRepository: AppRepository,
    onSelectApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query) {
        val q = query.trim().lowercase(Locale.getDefault())
        allApps.filter { q.isEmpty() || it.displayLabel.lowercase(Locale.getDefault()).contains(q) }
            .sortedBy { it.displayLabel.lowercase(Locale.getDefault()) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("gesture_app_picker_dialog"),
        title = { Text("App for ${trigger.label}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search apps…") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gesture_app_picker_search")
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.componentKey }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectApp(app.packageName) }
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("gesture_app_option_${app.packageName}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconAvatar(
                                app = app,
                                appRepository = appRepository,
                                style = preferences.iconPackStyle,
                                shape = preferences.iconShape,
                                size = 34.dp,
                                customIcon = preferences.customAppIcons[app.packageName]
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SettingsSubScaffold(
    title: String,
    onBack: () -> Unit,
    testTag: String,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag(testTag),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTag}_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }
}
