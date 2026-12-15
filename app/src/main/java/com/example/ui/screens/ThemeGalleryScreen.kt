package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CuratedWallpaper
import com.example.model.CuratedWallpapers
import com.example.model.CustomUserPreset
import com.example.model.FullSuitePreset
import com.example.model.HomeDesignTheme
import com.example.model.InspirationPresets
import com.example.model.InspirationScreenCategory
import com.example.model.LauncherPreferences
import com.example.model.PresetShareCodec
import com.example.model.ThemePresetBlueprints
import com.example.model.WallpaperMode
import com.example.ui.components.CuratedWallpaperImage
import com.example.ui.components.MinimalistThemeBackdrop
import com.example.ui.components.PresetImportCodeDialog
import com.example.ui.components.PresetMultiScreenCollagePreview
import com.example.ui.components.PresetScreenPreviewByCategory
import com.example.ui.components.PresetShareQrDialog
import com.example.ui.components.PresetShowcaseDialog
import com.example.ui.theme.LocalDynamicIslandTopClearance

/**
 * Editorial Preset Inspiration Wall: lets users browse 6 curated full-suite setups
 * across every screen category (All Screens, Home, App Drawer, Phone & Call, Messages,
 * Contacts, and Curated HD Wallpapers), inspect every screen in a full showcase board,
 * save & share their own custom setups, and apply whole suites or individual layers in one tap.
 */
@Composable
fun ThemeGalleryScreen(
    preferences: LauncherPreferences,
    onSelectTheme: (HomeDesignTheme) -> Unit,
    onSetWallpaperMode: (WallpaperMode) -> Unit,
    onPickWallpaperPhoto: () -> Unit,
    onClearPersonalWallpaper: () -> Unit,
    onBack: () -> Unit,
    onApplyFullSuitePreset: (FullSuitePreset) -> Unit = { onSelectTheme(it.homeDesignTheme) },
    onApplyHomePresetOnly: (FullSuitePreset) -> Unit = { onSelectTheme(it.homeDesignTheme) },
    onApplyCommPresetOnly: (FullSuitePreset) -> Unit = {},
    onApplyCuratedWallpaper: (wallpaperId: String, applyToDrawer: Boolean) -> Unit = { _, _ -> },
    onSaveCustomPreset: (String) -> Unit = {},
    onApplyCustomPreset: (CustomUserPreset) -> Unit = {},
    onDeleteCustomPreset: (String) -> Unit = {},
    onShareCustomPreset: (CustomUserPreset) -> Unit = {},
    onImportCustomPreset: (CustomUserPreset, Boolean) -> Unit = { _, _ -> },
    onSystemSharePresetCode: (title: String, code: String) -> Unit = { _, _ -> }
) {
    BackHandler { onBack() }

    val islandTopClearance = LocalDynamicIslandTopClearance.current
    var selectedCategory by remember { mutableStateOf(InspirationScreenCategory.ALL_SCREENS) }
    var inspectedPreset by remember { mutableStateOf<FullSuitePreset?>(null) }
    var showSaveSetupDialog by remember { mutableStateOf(false) }
    var showImportCodeDialog by remember { mutableStateOf(false) }
    var shareQrPayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var customSetupNameDraft by remember { mutableStateOf("") }

    val allPresets = remember { InspirationPresets.all }
    val featuredPreset = remember { allPresets.firstOrNull { it.isFeatured } ?: allPresets.first() }
    val curatedWallpapers = remember { CuratedWallpapers.all }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("theme_gallery_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = islandTopClearance)
                .navigationBarsPadding()
        ) {
            // Editorial Header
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
                        .testTag("theme_gallery_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Inspiration Wall",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${allPresets.size} full-suite setups · ${curatedWallpapers.size} curated HD wallpapers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showImportCodeDialog = true },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .height(40.dp)
                        .testTag("theme_import_setup_btn")
                ) {
                    Text("Import", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = {
                        customSetupNameDraft = ""
                        showSaveSetupDialog = true
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .height(40.dp)
                        .testTag("theme_save_setup_btn")
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = onPickWallpaperPhoto,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .height(40.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Photo", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Screen Category Filter Rail — flips every card on the wall live!
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(InspirationScreenCategory.entries, key = { it.name }) { category ->
                    val selected = selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                text = category.label,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Done,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("inspiration_category_${category.name.lowercase()}")
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val gridColumns = if (maxWidth >= 680.dp) 3 else 2
                val presetRows = remember(allPresets, gridColumns) { allPresets.chunked(gridColumns) }
                val wallpaperRows = remember(curatedWallpapers, gridColumns) { curatedWallpapers.chunked(gridColumns) }
                val classicThemeRows = remember(gridColumns) { HomeDesignTheme.entries.toList().chunked(gridColumns) }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 980.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (selectedCategory == InspirationScreenCategory.WALLPAPERS) {
                        item(key = "wallpapers_intro") {
                            SectionHeading(
                                title = "Curated HD Wallpapers",
                                subtitle = "Crafted with serene negative space for effortless clock & icon clarity"
                            )
                        }

                        items(wallpaperRows, key = { row -> row.joinToString("_") { it.id } }) { rowWalls ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowWalls.forEach { wall ->
                                    val isActive = preferences.wallpaperMode == WallpaperMode.THEME_ARTWORK &&
                                        preferences.curatedWallpaperId == wall.id
                                    CuratedWallpaperWallCard(
                                        wallpaper = wall,
                                        isActive = isActive,
                                        onApplyHome = { onApplyCuratedWallpaper(wall.id, false) },
                                        onApplyBoth = { onApplyCuratedWallpaper(wall.id, true) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(gridColumns - rowWalls.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        item(key = "wallpaper_source_controls") {
                            WallpaperSourceCard(
                                preferences = preferences,
                                onSetWallpaperMode = onSetWallpaperMode,
                                onPickWallpaperPhoto = onPickWallpaperPhoto,
                                onClearPersonalWallpaper = onClearPersonalWallpaper
                            )
                        }
                    } else {
                        // Featured Spotlight Hero Banner (on All Screens view)
                        if (selectedCategory == InspirationScreenCategory.ALL_SCREENS) {
                            item(key = "featured_spotlight") {
                                FeaturedSpotlightCard(
                                    preset = featuredPreset,
                                    isActive = InspirationPresets.matchesCurrentPreferences(featuredPreset, preferences),
                                    onInspect = { inspectedPreset = featuredPreset },
                                    onApplySuite = { onApplyFullSuitePreset(featuredPreset) }
                                )
                            }

                            // My Saved Setups Section
                            item(key = "my_saved_setups") {
                                MySavedSetupsSection(
                                    savedSetups = preferences.customUserPresets,
                                    onSaveCurrent = {
                                        customSetupNameDraft = ""
                                        showSaveSetupDialog = true
                                    },
                                    onApply = onApplyCustomPreset,
                                    onShare = { custom ->
                                        shareQrPayload = custom.name to PresetShareCodec.encodeCustomPreset(custom)
                                    },
                                    onDelete = onDeleteCustomPreset
                                )
                            }
                        }

                        // Inspiration Wall Heading reflecting active screen filter
                        item(key = "wall_heading") {
                            val subtitle = when (selectedCategory) {
                                InspirationScreenCategory.ALL_SCREENS ->
                                    "Tap any setup to explore all 6 coordinated screens & Design Recipe"
                                InspirationScreenCategory.HOME ->
                                    "Showing Home Screen wallpaper, clock, typography & icon shapes"
                                InspirationScreenCategory.DRAWER ->
                                    "Showing App Drawer layout, blur backdrop & navigation rhythm"
                                InspirationScreenCategory.PHONE ->
                                    "Showing Phone Dialer keypad & Incoming Call aesthetics"
                                InspirationScreenCategory.MESSAGES ->
                                    "Showing Messaging header wave, chat bubbles & accent ink"
                                InspirationScreenCategory.CONTACTS ->
                                    "Showing Contacts Directory cards, avatars & favorites strip"
                                InspirationScreenCategory.WALLPAPERS -> ""
                            }
                            SectionHeading(
                                title = if (selectedCategory == InspirationScreenCategory.ALL_SCREENS) {
                                    "Full-Suite Preset Wall"
                                } else {
                                    "${selectedCategory.label} Showcase"
                                },
                                subtitle = subtitle
                            )
                        }

                        // 2- or 3-column Preset Inspiration Wall cards
                        items(presetRows, key = { row -> "${selectedCategory.name}_${row.joinToString("_") { it.id }}" }) { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowPresets.forEach { preset ->
                                    val isActive = InspirationPresets.matchesCurrentPreferences(preset, preferences)
                                    InspirationPresetWallCard(
                                        preset = preset,
                                        category = selectedCategory,
                                        isActive = isActive,
                                        onInspect = { inspectedPreset = preset },
                                        onQuickApply = { onApplyFullSuitePreset(preset) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(gridColumns - rowPresets.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        // Curated Wallpapers Horizontal Gallery Teaser
                        item(key = "wallpapers_strip") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Curated Wallpapers",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Mix any HD wallpaper onto your current setup",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = { selectedCategory = InspirationScreenCategory.WALLPAPERS }) {
                                        Text("View all")
                                    }
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(curatedWallpapers, key = { it.id }) { wall ->
                                        val isWallActive = preferences.wallpaperMode == WallpaperMode.THEME_ARTWORK &&
                                            preferences.curatedWallpaperId == wall.id
                                        MiniWallpaperStripItem(
                                            wallpaper = wall,
                                            isActive = isWallActive,
                                            onClick = { onApplyCuratedWallpaper(wall.id, true) }
                                        )
                                    }
                                }
                            }
                        }

                        // Personal & System Wallpaper Source Card
                        item(key = "wallpaper_source_main") {
                            WallpaperSourceCard(
                                preferences = preferences,
                                onSetWallpaperMode = onSetWallpaperMode,
                                onPickWallpaperPhoto = onPickWallpaperPhoto,
                                onClearPersonalWallpaper = onClearPersonalWallpaper
                            )
                        }

                        // Classic Minimal Procedural Themes (preserves original theme_card_* controls)
                        item(key = "classic_themes_header") {
                            SectionHeading(
                                title = "Minimal Procedural Canvases",
                                subtitle = "Zero-image architectural gradients & pure monochrome presets"
                            )
                        }

                        items(classicThemeRows, key = { row -> "classic_${row.joinToString("_") { it.name }}" }) { rowThemes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowThemes.forEach { theme ->
                                    val selected = preferences.homeDesignTheme == theme &&
                                        preferences.curatedWallpaperId == null
                                    ClassicMinimalThemeCard(
                                        theme = theme,
                                        selected = selected,
                                        onClick = { onSelectTheme(theme) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(gridColumns - rowThemes.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    inspectedPreset?.let { activePreset ->
        PresetShowcaseDialog(
            preset = activePreset,
            initialCategory = selectedCategory,
            isActive = InspirationPresets.matchesCurrentPreferences(activePreset, preferences),
            onApplyFullSuite = { onApplyFullSuitePreset(activePreset) },
            onApplyHomeOnly = { onApplyHomePresetOnly(activePreset) },
            onApplyCommOnly = { onApplyCommPresetOnly(activePreset) },
            onDismiss = { inspectedPreset = null },
            onSharePreset = {
                val code = PresetShareCodec.encodeFullSuitePreset(activePreset)
                inspectedPreset = null
                shareQrPayload = activePreset.title to code
            }
        )
    }

    if (showSaveSetupDialog) {
        AlertDialog(
            onDismissRequest = { showSaveSetupDialog = false },
            title = { Text("Save Current Setup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Snapshot your current wallpaper, icon style, shape, fonts, theme mode, and grid so you can re-apply or share it anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = customSetupNameDraft,
                        onValueChange = { customSetupNameDraft = it.take(32) },
                        label = { Text("Setup name") },
                        placeholder = { Text("e.g. Morning Linen") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_setup_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomPreset(customSetupNameDraft.trim().ifBlank { "My Setup" })
                        showSaveSetupDialog = false
                    },
                    modifier = Modifier.testTag("save_setup_confirm_btn")
                ) {
                    Text("Save Setup")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveSetupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showImportCodeDialog) {
        PresetImportCodeDialog(
            onImportPreset = onImportCustomPreset,
            onDismiss = { showImportCodeDialog = false }
        )
    }

    shareQrPayload?.let { (title, code) ->
        PresetShareQrDialog(
            presetTitle = title,
            shareCode = code,
            onSystemShare = { sharedCode -> onSystemSharePresetCode(title, sharedCode) },
            onDismiss = { shareQrPayload = null }
        )
    }
}

@Composable
private fun MySavedSetupsSection(
    savedSetups: List<CustomUserPreset>,
    onSaveCurrent: () -> Unit,
    onApply: (CustomUserPreset) -> Unit,
    onShare: (CustomUserPreset) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("my_saved_setups_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "My Setups",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (savedSetups.isEmpty()) {
                        "Save your own wallpaper, icons & fonts as a reusable preset"
                    } else {
                        "${savedSetups.size} saved · tap to apply or share"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onSaveCurrent,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(38.dp)
                    .testTag("my_setups_add_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Current", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (savedSetups.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(savedSetups, key = { it.id }) { preset ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .width(204.dp)
                            .clickable { onApply(preset) }
                            .testTag("custom_preset_card_${preset.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            ) {
                                MinimalistThemeBackdrop(
                                    theme = preset.homeDesignTheme,
                                    isDark = preset.homeDesignTheme.prefersDark,
                                    wallpaperMode = WallpaperMode.THEME_ARTWORK,
                                    curatedWallpaperId = preset.curatedWallpaperId,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "${preset.themeMode.label} · ${preset.iconShape.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${preset.iconPackStyle.label} · ${preset.displayFont.label.substringBefore(' ')}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = { onApply(preset) },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                ) {
                                    Text("Apply", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(
                                    onClick = { onShare(preset) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("custom_preset_share_${preset.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Share,
                                        contentDescription = "Share ${preset.name}",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(preset.id) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("custom_preset_delete_${preset.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete ${preset.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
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
private fun SectionHeading(
    title: String,
    subtitle: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FeaturedSpotlightCard(
    preset: FullSuitePreset,
    isActive: Boolean,
    onInspect: () -> Unit,
    onApplySuite: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
            .testTag("featured_preset_hero")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            ) {
                PresetMultiScreenCollagePreview(
                    preset = preset,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF0A1220).copy(alpha = 0.76f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "FEATURED FULL SUITE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${preset.aestheticTag} · 6 Coordinated Screens",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        preset.paletteSwatches.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            )
                        }
                    }
                }

                Text(
                    text = preset.curatorNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onInspect,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Explore 6 Screens")
                    }
                    Button(
                        onClick = onApplySuite,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isActive) Icons.Rounded.Check else Icons.Rounded.Star,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isActive) "Active" else "Apply Suite")
                    }
                }
            }
        }
    }
}

@Composable
private fun InspirationPresetWallCard(
    preset: FullSuitePreset,
    category: InspirationScreenCategory,
    isActive: Boolean,
    onInspect: () -> Unit,
    onQuickApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        modifier = modifier
            .clickable(onClick = onInspect)
            .testTag("preset_wall_card_${preset.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (category == InspirationScreenCategory.ALL_SCREENS) 174.dp else 196.dp)
            ) {
                PresetScreenPreviewByCategory(
                    preset = preset,
                    category = category,
                    detailed = false,
                    modifier = Modifier.fillMaxSize()
                )

                if (isActive) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Active preset",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = preset.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onQuickApply)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isActive) Icons.Rounded.Check else Icons.Rounded.Star,
                                contentDescription = "Apply ${preset.title}",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Text(
                    text = preset.aestheticTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        preset.paletteSwatches.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            )
                        }
                    }
                    Text(
                        text = "6 screens",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniWallpaperStripItem(
    wallpaper: CuratedWallpaper,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(104.dp)
            .height(152.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (isActive) 2.5.dp else 1.dp,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .testTag("strip_wallpaper_${wallpaper.id}")
    ) {
        CuratedWallpaperImage(
            drawableResId = wallpaper.drawableResId,
            contentDescription = wallpaper.title,
            maxEdgePx = 320,
            fallbackColor = Color(wallpaper.paletteHex.firstOrNull() ?: 0xFF141824),
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.72f)
                    )
                )
        )
        if (isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Active wallpaper",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                text = wallpaper.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = wallpaper.moodTag,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CuratedWallpaperWallCard(
    wallpaper: CuratedWallpaper,
    isActive: Boolean,
    onApplyHome: () -> Unit,
    onApplyBoth: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = modifier.testTag("curated_wallpaper_card_${wallpaper.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(9f / 13f)
            ) {
                CuratedWallpaperImage(
                    drawableResId = wallpaper.drawableResId,
                    contentDescription = wallpaper.title,
                    maxEdgePx = 460,
                    fallbackColor = Color(wallpaper.paletteHex.firstOrNull() ?: 0xFF141824),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.55f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.68f)
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.52f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = wallpaper.moodTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active wallpaper",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = wallpaper.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        wallpaper.paletteHex.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = wallpaper.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = onApplyHome,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Text("Home", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    Button(
                        onClick = onApplyBoth,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Text("Both", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperSourceCard(
    preferences: LauncherPreferences,
    onSetWallpaperMode: (WallpaperMode) -> Unit,
    onPickWallpaperPhoto: () -> Unit,
    onClearPersonalWallpaper: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Wallpaper Source",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WallpaperMode.entries.forEach { mode ->
                    FilterChip(
                        selected = preferences.wallpaperMode == mode,
                        onClick = { onSetWallpaperMode(mode) },
                        label = {
                            Text(
                                text = when (mode) {
                                    WallpaperMode.THEME_ARTWORK -> "Curated"
                                    WallpaperMode.CUSTOM_PHOTO -> "Photo"
                                    WallpaperMode.SYSTEM_TRANSPARENT -> "System"
                                },
                                maxLines = 1
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wallpaper_mode_${mode.name.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickWallpaperPhoto,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("theme_pick_photo_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Your Photo")
                }
                if (preferences.customWallpaperFile != null) {
                    OutlinedButton(
                        onClick = onClearPersonalWallpaper,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("theme_clear_photo_button")
                    ) {
                        Text("Clear")
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassicMinimalThemeCard(
    theme: HomeDesignTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bp = remember(theme) { ThemePresetBlueprints.forTheme(theme) }
    val isDarkPreview = theme.prefersDark
    val previewInk = if (isDarkPreview) Color(0xFFF6F8FC) else Color(0xFF15181F)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("theme_card_${theme.name.lowercase()}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                MinimalistThemeBackdrop(
                    theme = theme,
                    isDark = isDarkPreview,
                    wallpaperMode = WallpaperMode.THEME_ARTWORK,
                    curatedWallpaperId = null,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "09:41",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Light,
                        color = previewInk
                    )
                    Text(
                        text = bp.tagline,
                        style = MaterialTheme.typography.labelSmall,
                        color = previewInk.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected theme",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = theme.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${bp.displayFont.label} · ${bp.iconShape.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
