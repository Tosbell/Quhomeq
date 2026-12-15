package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AccentPalette
import com.example.model.AppCategory
import com.example.model.BuiltInIconGlyph
import com.example.model.BuiltInWidgetKind
import com.example.model.ClockDateStyle
import com.example.model.ClockHorizontalAlign
import com.example.model.ClockLayoutStyle
import com.example.model.ClockWeight
import com.example.model.ContactsDesignStyle
import com.example.model.CustomAppIconSpec
import com.example.model.CustomUserPreset
import com.example.model.DateFormatStyle
import com.example.model.DefaultContactDisplayDesigns
import com.example.model.DefaultMessagingDesigns
import com.example.model.DefaultPhoneDesigns
import com.example.model.DrawerCustomFolder
import com.example.model.DrawerSearchBarPosition
import com.example.model.DrawerSortOrder
import com.example.model.DrawerViewMode
import com.example.model.DynamicIslandStyle
import com.example.model.FocusProfileMode
import com.example.model.FontChoice
import com.example.model.GestureAction
import com.example.model.GestureTrigger
import com.example.model.HomeAppPlacement
import com.example.model.HomeDesignTheme
import com.example.model.HomeFolder
import com.example.model.HomePageTransitionEffect
import com.example.model.HostedWidgetRecord
import com.example.model.IconPackStyle
import com.example.model.IconShape
import com.example.model.ImportedIconPack
import com.example.model.LauncherPreferences
import com.example.model.NotificationBadgeStyle
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import com.example.model.WallpaperMode
import kotlin.enums.enumEntries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class LauncherRepository(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    suspend fun loadPreferences(): LauncherPreferences = withContext(Dispatchers.IO) {
        val raw = prefs.getString(KEY_PREFS_JSON, null)
        val base = if (raw != null) parsePreferences(raw) else LauncherPreferences()
        val statsRaw = prefs.getString(KEY_LAUNCH_STATS_JSON, null) ?: return@withContext base
        try {
            val so = JSONObject(statsRaw)
            val recent = readStringList(so.optJSONArray("recentPackages")).take(LauncherPreferences.MAX_TRACKED_APPS)
            val counts = mutableMapOf<String, Int>()
            so.optJSONObject("appLaunchCounts")?.let { obj ->
                obj.keys().forEach { k ->
                    val count = obj.optInt(k, 0)
                    if (count > 0) counts[k] = count
                }
            }
            base.copy(
                recentPackages = if (recent.isNotEmpty() || so.has("recentPackages")) recent else base.recentPackages,
                appLaunchCounts = if (counts.isNotEmpty() || so.has("appLaunchCounts")) counts else base.appLaunchCounts
            )
        } catch (_: Exception) {
            base
        }
    }

    suspend fun savePreferences(value: LauncherPreferences) = withContext(Dispatchers.IO) {
        prefs.edit()
            .putString(KEY_PREFS_JSON, serializePreferences(value))
            .putString(KEY_LAUNCH_STATS_JSON, serializeLaunchStats(value.recentPackages, value.appLaunchCounts))
            .apply()
    }

    suspend fun saveLaunchStats(
        recentPackages: List<String>,
        appLaunchCounts: Map<String, Int>
    ) = withContext(Dispatchers.IO) {
        prefs.edit()
            .putString(KEY_LAUNCH_STATS_JSON, serializeLaunchStats(recentPackages, appLaunchCounts))
            .apply()
    }

    private fun serializeLaunchStats(
        recentPackages: List<String>,
        appLaunchCounts: Map<String, Int>
    ): String {
        return JSONObject().apply {
            put("recentPackages", JSONArray(recentPackages))
            put("appLaunchCounts", JSONObject().apply {
                appLaunchCounts.forEach { (k, v) -> put(k, v) }
            })
        }.toString()
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        prefs.edit().clear().apply()
    }

    fun serializePreferences(p: LauncherPreferences): String {
        val root = JSONObject().apply {
            put("themeMode", p.themeMode.name)
            put("usePureOledBlack", p.usePureOledBlack)
            put("useDynamicColor", p.useDynamicColor)
            put("accentPalette", p.accentPalette.name)
            put("homeDesignTheme", p.homeDesignTheme.name)
            put("displayFont", p.displayFont.name)
            put("bodyFont", p.bodyFont.name)
            put("textScale", p.textScale.toDouble())
            put("wallpaperMode", p.wallpaperMode.name)
            put("curatedWallpaperId", p.curatedWallpaperId ?: JSONObject.NULL)
            put("customWallpaperFile", p.customWallpaperFile ?: JSONObject.NULL)
            put("wallpaperDimAlpha", p.wallpaperDimAlpha.toDouble())
            put("wallpaperBlurDp", p.wallpaperBlurDp.toDouble())
            put("homePageCount", p.homePageCount)
            put("defaultHomePage", p.defaultHomePage)
            put("lockHomeLayout", p.lockHomeLayout)
            put("homeGridColumns", p.homeGridColumns)
            put("homeGridRows", p.homeGridRows)
            put("iconPackStyle", p.iconPackStyle.name)
            put("iconShape", p.iconShape.name)
            put("iconSizeDp", p.iconSizeDp)
            put("showHomeIconLabels", p.showHomeIconLabels)
            put("externalIconPackPackage", p.externalIconPackPackage ?: JSONObject.NULL)
            put("selectedImportedIconPackId", p.selectedImportedIconPackId ?: JSONObject.NULL)
            put("showClockHeader", p.showClockHeader)
            put("clock24Hour", p.clock24Hour)
            put("showDateOnHome", p.showDateOnHome)
            put("clockDateStyle", JSONObject().apply {
                val c = p.clockDateStyle
                put("layoutStyle", c.layoutStyle.name)
                put("horizontalAlign", c.horizontalAlign.name)
                put("offsetXFraction", c.offsetXFraction.toDouble())
                put("offsetYFraction", c.offsetYFraction.toDouble())
                put("timeFont", c.timeFont.name)
                put("dateFont", c.dateFont.name)
                put("timeSizeSp", c.timeSizeSp)
                put("dateSizeSp", c.dateSizeSp)
                put("timeWeight", c.timeWeight.name)
                if (c.timeColorHex != null) put("timeColorHex", c.timeColorHex)
                if (c.dateColorHex != null) put("dateColorHex", c.dateColorHex)
                put("dateFormat", c.dateFormat.name)
                put("showSeconds", c.showSeconds)
                put("showBackdropCard", c.showBackdropCard)
            })
            put("showHomeBottomDock", p.showHomeBottomDock)
            put("dockPackages", JSONArray(p.dockPackages))
            put("searchBarPosition", p.searchBarPosition.name)
            put("drawerViewMode", p.drawerViewMode.name)
            put("drawerGridScrollDirection", p.drawerGridScrollDirection.name)
            put("drawerListScrollDirection", p.drawerListScrollDirection.name)
            put("drawerFoldersScrollDirection", p.drawerFoldersScrollDirection.name)
            put("drawerShowLayoutSwitcher", p.drawerShowLayoutSwitcher)
            put("drawerShowMainApps", p.drawerShowMainApps)
            put("drawerGridColumns", p.drawerGridColumns)
            put("drawerGridRows", p.drawerGridRows)
            put("drawerSearchBarPosition", p.drawerSearchBarPosition.name)
            put("drawerShowRecentApps", p.drawerShowRecentApps)
            put("drawerRecentCount", p.drawerRecentCount)
            put("drawerRecentColumns", p.drawerRecentColumns)
            put("drawerShowFrequentApps", p.drawerShowFrequentApps)
            put("drawerFrequentCount", p.drawerFrequentCount)
            put("drawerFrequentColumns", p.drawerFrequentColumns)
            put("drawerAutoOpenKeyboard", p.drawerAutoOpenKeyboard)
            put("drawerBackgroundMode", p.drawerBackgroundMode.name)
            put("drawerCustomWallpaperFile", p.drawerCustomWallpaperFile ?: JSONObject.NULL)
            put("drawerWallpaperDimAlpha", p.drawerWallpaperDimAlpha.toDouble())
            put("drawerWallpaperBlurDp", p.drawerWallpaperBlurDp.toDouble())
            put("drawerSortOrder", p.drawerSortOrder.name)
            put("drawerCustomFolders", JSONArray().apply {
                p.drawerCustomFolders.forEach { folder ->
                    put(JSONObject().apply {
                        put("id", folder.id)
                        put("name", folder.name)
                        put("packageNames", JSONArray(folder.packageNames))
                        if (folder.colorHex != null) put("colorHex", folder.colorHex)
                    })
                }
            })
            put("hiddenPackages", JSONArray(p.hiddenPackages.toList()))
            put("requireBiometricForHiddenApps", p.requireBiometricForHiddenApps)
            put("recentPackages", JSONArray(p.recentPackages))
            put("appLaunchCounts", JSONObject().apply {
                p.appLaunchCounts.forEach { (k, v) -> put(k, v) }
            })
            put("swipeSensitivity", p.swipeSensitivity.toDouble())
            put("hapticsEnabled", p.hapticsEnabled)
            put("showNotificationDots", p.showNotificationDots)
            put("notificationBadgeStyle", p.notificationBadgeStyle.name)
            put("hasSeededDefaults", p.hasSeededDefaults)
            put("hasCompletedOnboarding", p.hasCompletedOnboarding)
            put("dismissedHomeSetupCard", p.dismissedHomeSetupCard)
            put("completedOemSteps", JSONArray(p.completedOemSteps.toList()))
            put("dynamicIslandEnabled", p.dynamicIslandEnabled)
            put("dynamicIslandShowWhenIdle", p.dynamicIslandShowWhenIdle)
            put("dynamicIslandStyle", p.dynamicIslandStyle.name)
            put("dynamicIslandTopOffsetDp", p.dynamicIslandTopOffsetDp)

            put("importedIconPacks", JSONArray().apply {
                p.importedIconPacks.forEach { pack ->
                    put(JSONObject().apply {
                        put("id", pack.id)
                        put("label", pack.label)
                        put("iconCount", pack.iconCount)
                    })
                }
            })

            put("customAppIcons", JSONObject().apply {
                p.customAppIcons.forEach { (pkg, spec) ->
                    put(pkg, JSONObject().apply {
                        put("glyph", spec.glyph.name)
                        if (spec.tintHex != null) put("tintHex", spec.tintHex)
                        if (spec.containerHex != null) put("containerHex", spec.containerHex)
                        if (spec.customImageFile != null) put("customImageFile", spec.customImageFile)
                    })
                }
            })

            put("homeAppPlacements", JSONArray().apply {
                p.homeAppPlacements.forEach { item ->
                    put(JSONObject().apply {
                        put("packageName", item.packageName)
                        put("page", item.page)
                        put("gridCol", item.gridCol)
                        put("gridRow", item.gridRow)
                    })
                }
            })

            put("homeFolders", JSONArray().apply {
                p.homeFolders.forEach { folder ->
                    put(JSONObject().apply {
                        put("id", folder.id)
                        put("name", folder.name)
                        put("packageNames", JSONArray(folder.packageNames))
                        put("page", folder.page)
                        put("gridCol", folder.gridCol)
                        put("gridRow", folder.gridRow)
                        if (folder.colorHex != null) put("colorHex", folder.colorHex)
                    })
                }
            })

            put("hostedWidgets", JSONArray().apply {
                p.hostedWidgets.forEach { widget ->
                    put(JSONObject().apply {
                        put("appWidgetId", widget.appWidgetId)
                        put("providerLabel", widget.providerLabel)
                        put("page", widget.page)
                        put("gridCol", widget.gridCol)
                        put("gridRow", widget.gridRow)
                        put("colSpan", widget.colSpan)
                        put("rowSpan", widget.rowSpan)
                        put("heightDp", widget.heightDp)
                        if (widget.stackId != null) put("stackId", widget.stackId)
                        put("stackOrder", widget.stackOrder)
                    })
                }
            })

            put("customLabels", JSONObject().apply {
                p.customLabels.forEach { (k, v) -> put(k, v) }
            })

            put("categoryOverrides", JSONObject().apply {
                p.categoryOverrides.forEach { (k, v) -> put(k, v.name) }
            })

            put("gestureBindings", JSONObject().apply {
                p.gestureBindings.forEach { (k, v) -> put(k.name, v.name) }
            })

            put("gestureAppPackages", JSONObject().apply {
                p.gestureAppPackages.forEach { (k, v) -> put(k.name, v) }
            })

            put("builtInWidgets", JSONArray(p.builtInWidgets.map { it.name }))
            put("quickNoteText", p.quickNoteText)
            put("focusProfileMode", p.focusProfileMode.name)
            put("autoScheduleFocusMode", p.autoScheduleFocusMode)
            put("mindfulPausePackages", JSONArray(p.mindfulPausePackages.toList()))
            put("dailyLaunchDateKey", p.dailyLaunchDateKey)
            put("dailyAppLaunches", JSONObject().apply {
                p.dailyAppLaunches.forEach { (k, v) -> put(k, v) }
            })
            put("lockedPackages", JSONArray(p.lockedPackages.toList()))
            put("homePageTransition", p.homePageTransition.name)
            put("timeOfDayWallpaperTint", p.timeOfDayWallpaperTint)
            put("wallpaperParallaxEnabled", p.wallpaperParallaxEnabled)
            put("highContrastMode", p.highContrastMode)
            put("lastBackupTimestampMs", p.lastBackupTimestampMs)
            put("backupReminderEnabled", p.backupReminderEnabled)
            put("appLanguageTag", p.appLanguageTag)
            put("performanceMode", p.performanceMode.name)
            put("customUserPresets", JSONArray().apply {
                p.customUserPresets.forEach { cp ->
                    put(JSONObject().apply {
                        put("id", cp.id)
                        put("name", cp.name)
                        put("createdAtMillis", cp.createdAtMillis)
                        put("homeDesignTheme", cp.homeDesignTheme.name)
                        put("themeMode", cp.themeMode.name)
                        put("usePureOledBlack", cp.usePureOledBlack)
                        put("accentPalette", cp.accentPalette.name)
                        put("displayFont", cp.displayFont.name)
                        put("bodyFont", cp.bodyFont.name)
                        put("iconPackStyle", cp.iconPackStyle.name)
                        put("iconShape", cp.iconShape.name)
                        put("curatedWallpaperId", cp.curatedWallpaperId ?: JSONObject.NULL)
                        put("wallpaperDimAlpha", cp.wallpaperDimAlpha.toDouble())
                        put("drawerViewMode", cp.drawerViewMode.name)
                        put("drawerBackgroundMode", cp.drawerBackgroundMode.name)
                        put("dynamicIslandStyle", cp.dynamicIslandStyle.name)
                        put("phoneDesignId", cp.phoneDesignId)
                        put("messagingDesignId", cp.messagingDesignId)
                        put("contactDesignId", cp.contactDesignId)
                        put("contactsDesignStyle", cp.contactsDesignStyle.name)
                    })
                }
            })
        }
        return root.toString()
    }

    fun parsePreferences(raw: String): LauncherPreferences {
        return try {
            val o = JSONObject(raw)
            val defaults = LauncherPreferences()
            val pageCount = o.optInt("homePageCount", defaults.homePageCount).coerceIn(1, LauncherPreferences.MAX_HOME_PAGES)
            val defaultPage = o.optInt("defaultHomePage", defaults.defaultHomePage).coerceIn(0, pageCount - 1)

            val clockStyle = o.optJSONObject("clockDateStyle")?.let { co ->
                val cd = ClockDateStyle()
                ClockDateStyle(
                    layoutStyle = enumOrDefault(co.optString("layoutStyle"), cd.layoutStyle),
                    horizontalAlign = enumOrDefault(co.optString("horizontalAlign"), cd.horizontalAlign),
                    offsetXFraction = co.optDouble("offsetXFraction", cd.offsetXFraction.toDouble()).toFloat().coerceIn(0f, 1f),
                    offsetYFraction = co.optDouble("offsetYFraction", cd.offsetYFraction.toDouble()).toFloat().coerceIn(0f, 1f),
                    timeFont = enumOrDefault(co.optString("timeFont"), cd.timeFont),
                    dateFont = enumOrDefault(co.optString("dateFont"), cd.dateFont),
                    timeSizeSp = co.optInt("timeSizeSp", cd.timeSizeSp).coerceIn(28, 88),
                    dateSizeSp = co.optInt("dateSizeSp", cd.dateSizeSp).coerceIn(11, 24),
                    timeWeight = enumOrDefault(co.optString("timeWeight"), cd.timeWeight),
                    timeColorHex = if (co.has("timeColorHex") && !co.isNull("timeColorHex")) co.optLong("timeColorHex") else null,
                    dateColorHex = if (co.has("dateColorHex") && !co.isNull("dateColorHex")) co.optLong("dateColorHex") else null,
                    dateFormat = enumOrDefault(co.optString("dateFormat"), cd.dateFormat),
                    showSeconds = co.optBoolean("showSeconds", cd.showSeconds),
                    showBackdropCard = co.optBoolean("showBackdropCard", cd.showBackdropCard)
                )
            } ?: defaults.clockDateStyle

            val importedPacks = mutableListOf<ImportedIconPack>()
            o.optJSONArray("importedIconPacks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val label = obj.optString("label")
                    if (id.isNotBlank() && label.isNotBlank()) {
                        importedPacks.add(ImportedIconPack(id, label, obj.optInt("iconCount", 0)))
                    }
                }
            }

            val customIcons = mutableMapOf<String, CustomAppIconSpec>()
            o.optJSONObject("customAppIcons")?.let { obj ->
                obj.keys().forEach { pkg ->
                    val specObj = obj.optJSONObject(pkg) ?: return@forEach
                    customIcons[pkg] = CustomAppIconSpec(
                        glyph = enumOrDefault(specObj.optString("glyph"), BuiltInIconGlyph.NONE),
                        tintHex = if (specObj.has("tintHex") && !specObj.isNull("tintHex")) specObj.optLong("tintHex") else null,
                        containerHex = if (specObj.has("containerHex") && !specObj.isNull("containerHex")) specObj.optLong("containerHex") else null,
                        customImageFile = specObj.optString("customImageFile").takeIf { it.isNotBlank() && it != "null" }
                    )
                }
            }

            val placements = mutableListOf<HomeAppPlacement>()
            o.optJSONArray("homeAppPlacements")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pkg = obj.optString("packageName")
                    if (pkg.isNotBlank()) {
                        placements.add(
                            HomeAppPlacement(
                                packageName = pkg,
                                page = obj.optInt("page", 0).coerceIn(0, pageCount - 1),
                                gridCol = obj.optInt("gridCol", 0).coerceAtLeast(0),
                                gridRow = obj.optInt("gridRow", 0).coerceAtLeast(0)
                            )
                        )
                    }
                }
            }

            val folders = mutableListOf<HomeFolder>()
            o.optJSONArray("homeFolders")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name", "Folder")
                    val pkgs = readStringList(obj.optJSONArray("packageNames"))
                    if (id.isNotBlank() && pkgs.isNotEmpty()) {
                        folders.add(
                            HomeFolder(
                                id = id,
                                name = name,
                                packageNames = pkgs,
                                page = obj.optInt("page", 0).coerceIn(0, pageCount - 1),
                                gridCol = obj.optInt("gridCol", 0).coerceAtLeast(0),
                                gridRow = obj.optInt("gridRow", 0).coerceAtLeast(0),
                                colorHex = if (obj.has("colorHex") && !obj.isNull("colorHex")) obj.optLong("colorHex") else null
                            )
                        )
                    }
                }
            }

            val drawerCustomFolders = mutableListOf<DrawerCustomFolder>()
            o.optJSONArray("drawerCustomFolders")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name", "Folder")
                    val pkgs = readStringList(obj.optJSONArray("packageNames")).distinct()
                    if (id.isNotBlank()) {
                        drawerCustomFolders.add(
                            DrawerCustomFolder(
                                id = id,
                                name = name.ifBlank { "Folder" },
                                packageNames = pkgs,
                                colorHex = if (obj.has("colorHex") && !obj.isNull("colorHex")) obj.optLong("colorHex") else null
                            )
                        )
                    }
                }
            }

            val widgets = mutableListOf<HostedWidgetRecord>()
            o.optJSONArray("hostedWidgets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val wid = obj.optInt("appWidgetId", -1)
                    if (wid != -1) {
                        widgets.add(
                            HostedWidgetRecord(
                                appWidgetId = wid,
                                providerLabel = obj.optString("providerLabel", "Widget"),
                                page = obj.optInt("page", 0).coerceIn(0, pageCount - 1),
                                gridCol = obj.optInt("gridCol", 0).coerceAtLeast(0),
                                gridRow = obj.optInt("gridRow", 0).coerceAtLeast(0),
                                colSpan = obj.optInt("colSpan", 4).coerceIn(1, 5),
                                rowSpan = obj.optInt("rowSpan", 2).coerceIn(1, 6),
                                heightDp = obj.optInt("heightDp", 156).coerceIn(96, 360),
                                stackId = obj.optString("stackId").takeIf { it.isNotBlank() && it != "null" },
                                stackOrder = obj.optInt("stackOrder", 0).coerceAtLeast(0)
                            )
                        )
                    }
                }
            }

            val customLabels = mutableMapOf<String, String>()
            o.optJSONObject("customLabels")?.let { obj ->
                obj.keys().forEach { k ->
                    val v = obj.optString(k)
                    if (v.isNotBlank()) customLabels[k] = v
                }
            }

            val catOverrides = mutableMapOf<String, AppCategory>()
            o.optJSONObject("categoryOverrides")?.let { obj ->
                obj.keys().forEach { k ->
                    catOverrides[k] = enumOrDefault(obj.optString(k), AppCategory.OTHER)
                }
            }

            val launchCounts = mutableMapOf<String, Int>()
            o.optJSONObject("appLaunchCounts")?.let { obj ->
                obj.keys().forEach { k ->
                    val count = obj.optInt(k, 0)
                    if (count > 0) launchCounts[k] = count
                }
            }

            val gestures = LauncherPreferences.defaultGestureBindings().toMutableMap()
            o.optJSONObject("gestureBindings")?.let { obj ->
                obj.keys().forEach { k ->
                    val trigger = enumOrNull<GestureTrigger>(k) ?: return@forEach
                    val action = enumOrNull<GestureAction>(obj.optString(k)) ?: return@forEach
                    gestures[trigger] = action
                }
            }

            val gestureApps = mutableMapOf<GestureTrigger, String>()
            o.optJSONObject("gestureAppPackages")?.let { obj ->
                obj.keys().forEach { k ->
                    val trigger = enumOrNull<GestureTrigger>(k) ?: return@forEach
                    val pkg = obj.optString(k)
                    if (pkg.isNotBlank()) gestureApps[trigger] = pkg
                }
            }

            LauncherPreferences(
                themeMode = enumOrDefault(o.optString("themeMode"), defaults.themeMode),
                usePureOledBlack = o.optBoolean("usePureOledBlack", defaults.usePureOledBlack),
                useDynamicColor = o.optBoolean("useDynamicColor", defaults.useDynamicColor),
                accentPalette = enumOrDefault(o.optString("accentPalette"), defaults.accentPalette),
                homeDesignTheme = enumOrDefault(o.optString("homeDesignTheme"), defaults.homeDesignTheme),
                displayFont = enumOrDefault(o.optString("displayFont"), defaults.displayFont),
                bodyFont = enumOrDefault(o.optString("bodyFont"), defaults.bodyFont),
                textScale = o.optDouble("textScale", defaults.textScale.toDouble()).toFloat().coerceIn(0.85f, 1.3f),
                wallpaperMode = enumOrDefault(o.optString("wallpaperMode"), defaults.wallpaperMode),
                curatedWallpaperId = o.optString("curatedWallpaperId").takeIf { it.isNotBlank() && it != "null" },
                customWallpaperFile = o.optString("customWallpaperFile").takeIf { it.isNotBlank() && it != "null" },
                wallpaperDimAlpha = o.optDouble("wallpaperDimAlpha", defaults.wallpaperDimAlpha.toDouble()).toFloat().coerceIn(0f, 0.85f),
                wallpaperBlurDp = o.optDouble("wallpaperBlurDp", defaults.wallpaperBlurDp.toDouble()).toFloat().coerceIn(0f, 24f),
                homePageCount = pageCount,
                defaultHomePage = defaultPage,
                lockHomeLayout = o.optBoolean("lockHomeLayout", defaults.lockHomeLayout),
                homeGridColumns = o.optInt("homeGridColumns", defaults.homeGridColumns).coerceIn(4, 5),
                homeGridRows = o.optInt("homeGridRows", defaults.homeGridRows).coerceIn(5, 6),
                iconPackStyle = enumOrDefault(o.optString("iconPackStyle"), defaults.iconPackStyle),
                iconShape = enumOrDefault(o.optString("iconShape"), defaults.iconShape),
                iconSizeDp = o.optInt("iconSizeDp", defaults.iconSizeDp).coerceIn(36, 58),
                showHomeIconLabels = o.optBoolean("showHomeIconLabels", defaults.showHomeIconLabels),
                externalIconPackPackage = o.optString("externalIconPackPackage").takeIf { it.isNotBlank() && it != "null" },
                importedIconPacks = importedPacks,
                selectedImportedIconPackId = o.optString("selectedImportedIconPackId").takeIf { it.isNotBlank() && it != "null" },
                customAppIcons = customIcons,
                showClockHeader = o.optBoolean("showClockHeader", defaults.showClockHeader),
                clock24Hour = o.optBoolean("clock24Hour", defaults.clock24Hour),
                showDateOnHome = o.optBoolean("showDateOnHome", defaults.showDateOnHome),
                clockDateStyle = clockStyle,
                showHomeBottomDock = o.optBoolean("showHomeBottomDock", defaults.showHomeBottomDock),
                dockPackages = readStringList(o.optJSONArray("dockPackages")).distinct().take(5),
                homeAppPlacements = placements,
                homeFolders = folders,
                hostedWidgets = widgets,
                searchBarPosition = enumOrDefault(o.optString("searchBarPosition"), defaults.searchBarPosition),
                drawerViewMode = enumOrDefault(o.optString("drawerViewMode"), defaults.drawerViewMode),
                drawerGridScrollDirection = enumOrDefault(o.optString("drawerGridScrollDirection"), defaults.drawerGridScrollDirection),
                drawerListScrollDirection = enumOrDefault(o.optString("drawerListScrollDirection"), defaults.drawerListScrollDirection),
                drawerFoldersScrollDirection = enumOrDefault(o.optString("drawerFoldersScrollDirection"), defaults.drawerFoldersScrollDirection),
                drawerShowLayoutSwitcher = o.optBoolean("drawerShowLayoutSwitcher", defaults.drawerShowLayoutSwitcher),
                drawerShowMainApps = o.optBoolean("drawerShowMainApps", defaults.drawerShowMainApps),
                drawerGridColumns = o.optInt("drawerGridColumns", defaults.drawerGridColumns).coerceIn(3, 5),
                drawerGridRows = o.optInt("drawerGridRows", defaults.drawerGridRows).coerceIn(4, 7),
                drawerSearchBarPosition = enumOrDefault(o.optString("drawerSearchBarPosition"), defaults.drawerSearchBarPosition),
                drawerShowRecentApps = o.optBoolean("drawerShowRecentApps", defaults.drawerShowRecentApps),
                drawerRecentCount = o.optInt("drawerRecentCount", defaults.drawerRecentCount).coerceIn(1, LauncherPreferences.MAX_TRACKED_APPS),
                drawerRecentColumns = o.optInt("drawerRecentColumns", defaults.drawerRecentColumns).coerceIn(3, 6),
                drawerShowFrequentApps = o.optBoolean("drawerShowFrequentApps", defaults.drawerShowFrequentApps),
                drawerFrequentCount = o.optInt("drawerFrequentCount", defaults.drawerFrequentCount).coerceIn(1, LauncherPreferences.MAX_TRACKED_APPS),
                drawerFrequentColumns = o.optInt("drawerFrequentColumns", defaults.drawerFrequentColumns).coerceIn(3, 6),
                drawerAutoOpenKeyboard = o.optBoolean("drawerAutoOpenKeyboard", defaults.drawerAutoOpenKeyboard),
                drawerBackgroundMode = enumOrDefault(o.optString("drawerBackgroundMode"), defaults.drawerBackgroundMode),
                drawerCustomWallpaperFile = o.optString("drawerCustomWallpaperFile").takeIf { it.isNotBlank() && it != "null" },
                drawerWallpaperDimAlpha = o.optDouble("drawerWallpaperDimAlpha", defaults.drawerWallpaperDimAlpha.toDouble()).toFloat().coerceIn(0f, 0.88f),
                drawerWallpaperBlurDp = o.optDouble("drawerWallpaperBlurDp", defaults.drawerWallpaperBlurDp.toDouble()).toFloat().coerceIn(0f, 24f),
                drawerSortOrder = enumOrDefault(o.optString("drawerSortOrder"), defaults.drawerSortOrder),
                drawerCustomFolders = drawerCustomFolders,
                hiddenPackages = readStringList(o.optJSONArray("hiddenPackages")).toSet(),
                requireBiometricForHiddenApps = o.optBoolean("requireBiometricForHiddenApps", defaults.requireBiometricForHiddenApps),
                customLabels = customLabels,
                categoryOverrides = catOverrides,
                recentPackages = readStringList(o.optJSONArray("recentPackages")).take(LauncherPreferences.MAX_TRACKED_APPS),
                appLaunchCounts = launchCounts,
                gestureBindings = gestures,
                gestureAppPackages = gestureApps,
                swipeSensitivity = o.optDouble("swipeSensitivity", defaults.swipeSensitivity.toDouble()).toFloat().coerceIn(0.6f, 1.5f),
                hapticsEnabled = o.optBoolean("hapticsEnabled", defaults.hapticsEnabled),
                showNotificationDots = o.optBoolean("showNotificationDots", defaults.showNotificationDots),
                notificationBadgeStyle = enumOrDefault(o.optString("notificationBadgeStyle"), defaults.notificationBadgeStyle),
                hasSeededDefaults = o.optBoolean("hasSeededDefaults", false),
                hasCompletedOnboarding = o.optBoolean("hasCompletedOnboarding", false),
                dismissedHomeSetupCard = o.optBoolean("dismissedHomeSetupCard", false),
                completedOemSteps = readStringList(o.optJSONArray("completedOemSteps")).toSet(),
                dynamicIslandEnabled = o.optBoolean("dynamicIslandEnabled", defaults.dynamicIslandEnabled),
                dynamicIslandShowWhenIdle = o.optBoolean("dynamicIslandShowWhenIdle", defaults.dynamicIslandShowWhenIdle),
                dynamicIslandStyle = enumOrDefault(o.optString("dynamicIslandStyle"), defaults.dynamicIslandStyle),
                dynamicIslandTopOffsetDp = o.optInt("dynamicIslandTopOffsetDp", defaults.dynamicIslandTopOffsetDp).coerceIn(0, 28),
                builtInWidgets = readStringList(o.optJSONArray("builtInWidgets"))
                    .mapNotNull { enumOrNull<BuiltInWidgetKind>(it) }
                    .distinct(),
                quickNoteText = o.optString("quickNoteText", ""),
                focusProfileMode = enumOrDefault(o.optString("focusProfileMode"), defaults.focusProfileMode),
                autoScheduleFocusMode = o.optBoolean("autoScheduleFocusMode", defaults.autoScheduleFocusMode),
                mindfulPausePackages = readStringList(o.optJSONArray("mindfulPausePackages")).toSet(),
                dailyLaunchDateKey = o.optString("dailyLaunchDateKey", ""),
                dailyAppLaunches = buildMap {
                    o.optJSONObject("dailyAppLaunches")?.let { obj ->
                        obj.keys().forEach { k ->
                            val c = obj.optInt(k, 0)
                            if (c > 0) put(k, c)
                        }
                    }
                },
                lockedPackages = readStringList(o.optJSONArray("lockedPackages")).toSet(),
                homePageTransition = enumOrDefault(o.optString("homePageTransition"), defaults.homePageTransition),
                timeOfDayWallpaperTint = o.optBoolean("timeOfDayWallpaperTint", defaults.timeOfDayWallpaperTint),
                wallpaperParallaxEnabled = o.optBoolean("wallpaperParallaxEnabled", defaults.wallpaperParallaxEnabled),
                highContrastMode = o.optBoolean("highContrastMode", defaults.highContrastMode),
                lastBackupTimestampMs = o.optLong("lastBackupTimestampMs", 0L),
                backupReminderEnabled = o.optBoolean("backupReminderEnabled", defaults.backupReminderEnabled),
                appLanguageTag = o.optString("appLanguageTag", ""),
                performanceMode = enumOrDefault(o.optString("performanceMode"), defaults.performanceMode),
                customUserPresets = buildList {
                    val arr = o.optJSONArray("customUserPresets")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                            val name = item.optString("name").takeIf { it.isNotBlank() } ?: "My Setup"
                            add(
                                CustomUserPreset(
                                    id = id,
                                    name = name,
                                    createdAtMillis = item.optLong("createdAtMillis", 0L),
                                    homeDesignTheme = enumOrDefault(item.optString("homeDesignTheme"), defaults.homeDesignTheme),
                                    themeMode = enumOrDefault(item.optString("themeMode"), defaults.themeMode),
                                    usePureOledBlack = item.optBoolean("usePureOledBlack", false),
                                    accentPalette = enumOrDefault(item.optString("accentPalette"), defaults.accentPalette),
                                    displayFont = enumOrDefault(item.optString("displayFont"), defaults.displayFont),
                                    bodyFont = enumOrDefault(item.optString("bodyFont"), defaults.bodyFont),
                                    iconPackStyle = enumOrDefault(item.optString("iconPackStyle"), defaults.iconPackStyle),
                                    iconShape = enumOrDefault(item.optString("iconShape"), defaults.iconShape),
                                    curatedWallpaperId = item.optString("curatedWallpaperId").takeIf { it.isNotBlank() && it != "null" },
                                    wallpaperDimAlpha = item.optDouble("wallpaperDimAlpha", 0.16).toFloat().coerceIn(0f, 0.85f),
                                    drawerViewMode = enumOrDefault(item.optString("drawerViewMode"), defaults.drawerViewMode),
                                    drawerBackgroundMode = enumOrDefault(item.optString("drawerBackgroundMode"), defaults.drawerBackgroundMode),
                                    dynamicIslandStyle = enumOrDefault(item.optString("dynamicIslandStyle"), defaults.dynamicIslandStyle),
                                    phoneDesignId = item.optString("phoneDesignId", DefaultPhoneDesigns.PAPER_3D_ID),
                                    messagingDesignId = item.optString("messagingDesignId", DefaultMessagingDesigns.MODYCHAT_ID),
                                    contactDesignId = item.optString("contactDesignId", DefaultContactDisplayDesigns.AIRY_CAROUSEL_ID),
                                    contactsDesignStyle = enumOrDefault(item.optString("contactsDesignStyle"), ContactsDesignStyle.AIRY_CAROUSEL)
                                )
                            )
                        }
                    }
                }
            )
        } catch (_: Exception) {
            LauncherPreferences()
        }
    }

    fun exportBackupJson(
        p: LauncherPreferences,
        communicationThemes: JSONObject? = null
    ): String {
        val wrapper = JSONObject().apply {
            put("app", "QuHome")
            put("schemaVersion", if (communicationThemes != null) 2 else 1)
            put("exportedAt", System.currentTimeMillis())
            put("preferences", JSONObject(serializePreferences(p)))
            if (communicationThemes != null) {
                put("communicationThemes", communicationThemes)
            }
        }
        return wrapper.toString(2)
    }

    fun extractCommunicationThemesFromBackup(raw: String): JSONObject? {
        return try {
            val root = JSONObject(raw)
            root.optJSONObject("communicationThemes")
        } catch (_: Exception) {
            null
        }
    }

    fun importBackupJson(raw: String): LauncherPreferences? {
        return try {
            val root = JSONObject(raw)
            val prefsObj = when {
                root.has("preferences") && root.optJSONObject("preferences") != null -> root.getJSONObject("preferences")
                root.has("homeGridColumns") || root.has("homeDesignTheme") -> root
                else -> return null
            }
            val parsed = parsePreferences(prefsObj.toString())
            // Clear device-bound local file paths and system AppWidget IDs that cannot transfer across installs
            parsed.copy(
                customWallpaperFile = null,
                wallpaperMode = if (parsed.wallpaperMode == WallpaperMode.CUSTOM_PHOTO) WallpaperMode.THEME_ARTWORK else parsed.wallpaperMode,
                drawerCustomWallpaperFile = null,
                drawerBackgroundMode = if (parsed.drawerBackgroundMode == com.example.model.DrawerBackgroundMode.CUSTOM_PHOTO) {
                    com.example.model.DrawerBackgroundMode.THEME_SURFACE
                } else parsed.drawerBackgroundMode,
                importedIconPacks = emptyList(),
                selectedImportedIconPackId = null,
                hostedWidgets = emptyList(),
                customAppIcons = parsed.customAppIcons.mapValues { (_, spec) -> spec.copy(customImageFile = null) },
                hasSeededDefaults = true
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun readStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i)
            if (s.isNotBlank()) list.add(s)
        }
        return list
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T {
        if (name.isNullOrBlank()) return fallback
        return enumEntries<T>().firstOrNull { it.name == name } ?: fallback
    }

    private inline fun <reified T : Enum<T>> enumOrNull(name: String?): T? {
        if (name.isNullOrBlank()) return null
        return enumEntries<T>().firstOrNull { it.name == name }
    }

    data class LayoutSnapshot(
        val id: String,
        val label: String,
        val createdAtMillis: Long,
        val prefsJson: String
    )

    fun loadLayoutSnapshots(): List<LayoutSnapshot> {
        val raw = prefs.getString(KEY_SNAPSHOTS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val label = o.optString("label").ifBlank { "Saved Snapshot" }
                    val ts = o.optLong("ts", 0L)
                    val json = o.optString("prefsJson").ifBlank { continue }
                    add(LayoutSnapshot(id = id, label = label, createdAtMillis = ts, prefsJson = json))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveLayoutSnapshot(label: String, preferences: LauncherPreferences): List<LayoutSnapshot> {
        val current = loadLayoutSnapshots()
        val entry = LayoutSnapshot(
            id = "snap_${System.currentTimeMillis()}_${(100..999).random()}",
            label = label.trim().ifBlank { "Layout Snapshot" }.take(44),
            createdAtMillis = System.currentTimeMillis(),
            prefsJson = serializePreferences(preferences)
        )
        val updated = (listOf(entry) + current).take(MAX_SNAPSHOTS)
        persistSnapshots(updated)
        return updated
    }

    fun deleteLayoutSnapshot(snapshotId: String): List<LayoutSnapshot> {
        val updated = loadLayoutSnapshots().filterNot { it.id == snapshotId }
        persistSnapshots(updated)
        return updated
    }

    fun restoreSnapshotPreferences(snapshot: LayoutSnapshot): LauncherPreferences? {
        return try {
            parsePreferences(snapshot.prefsJson)
        } catch (_: Exception) {
            null
        }
    }

    private fun persistSnapshots(list: List<LayoutSnapshot>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("label", s.label)
                put("ts", s.createdAtMillis)
                put("prefsJson", s.prefsJson)
            })
        }
        prefs.edit().putString(KEY_SNAPSHOTS_JSON, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "quiethome_oneui_prefs"
        private const val KEY_PREFS_JSON = "launcher_prefs_v2"
        private const val KEY_LAUNCH_STATS_JSON = "launcher_launch_stats_v1"
        private const val KEY_SNAPSHOTS_JSON = "launcher_layout_snapshots_v1"
        private const val MAX_SNAPSHOTS = 3
    }
}
