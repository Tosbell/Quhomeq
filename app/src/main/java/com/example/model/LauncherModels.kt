package com.example.model

import androidx.compose.runtime.Immutable

enum class LauncherDestination {
    HOME,
    APP_DRAWER,
    THEME_GALLERY,
    SETTINGS,
    PHONE,
    RECENT_CALLS,
    MESSAGES,
    CONTACTS,
    ONBOARDING,
    OEM_SURVIVAL,
    DYNAMIC_ISLAND
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class HomeDesignTheme(
    val title: String,
    val subtitle: String,
    val defaultAccent: AccentPalette,
    val prefersDark: Boolean
) {
    ONE_UI_CLEAN(
        title = "One UI Clean",
        subtitle = "Signature balanced grid, crisp typography, thumb-friendly dock",
        defaultAccent = AccentPalette.ONE_UI_BLUE,
        prefersDark = false
    ),
    OLED_MINIMAL(
        title = "AMOLED Pure",
        subtitle = "True black battery-saving canvas with sharp contrast",
        defaultAccent = AccentPalette.GRAPHITE,
        prefersDark = true
    ),
    FROST_GLASS(
        title = "Frost Glass",
        subtitle = "Cool atmospheric sky gradient with translucent surfaces",
        defaultAccent = AccentPalette.ONE_UI_BLUE,
        prefersDark = true
    ),
    WARM_PAPER(
        title = "Warm Paper",
        subtitle = "Soft daylight paper canvas with refined editorial serif clock",
        defaultAccent = AccentPalette.AMBER,
        prefersDark = false
    ),
    BOTANICAL_MIST(
        title = "Botanical Sage",
        subtitle = "Calm sage horizon with organic tones and natural clarity",
        defaultAccent = AccentPalette.SAGE,
        prefersDark = false
    ),
    SWISS_POSTER(
        title = "Swiss Graphite",
        subtitle = "Architectural charcoal canvas with warm terracotta accent",
        defaultAccent = AccentPalette.TERRACOTTA,
        prefersDark = true
    )
}

enum class AccentPalette(
    val label: String,
    val darkPrimaryHex: Long,
    val lightPrimaryHex: Long,
    val darkContainerHex: Long,
    val lightContainerHex: Long
) {
    ONE_UI_BLUE("One UI Blue", 0xFF6BA6FF, 0xFF0381FE, 0xFF142A47, 0xFFDCEBFF),
    SAGE("Calm Sage", 0xFF8FB996, 0xFF3E6B48, 0xFF1E3224, 0xFFDFEFE2),
    GRAPHITE("Monochrome", 0xFFD1D5DB, 0xFF1F2937, 0xFF262A32, 0xFFE5E7EB),
    TERRACOTTA("Terracotta", 0xFFE07A5F, 0xFFB84A32, 0xFF3A1D16, 0xFFFADFD8),
    AMBER("Warm Amber", 0xFFE9C46A, 0xFF9C6B16, 0xFF352811, 0xFFF9EED2),
    PLUM("Muted Plum", 0xFFB8A1D9, 0xFF6B4E9B, 0xFF2B203B, 0xFFECE4F8)
}

enum class FontChoice(val label: String) {
    INTER("Inter"),
    PLUS_JAKARTA_SANS("Plus Jakarta Sans"),
    SPACE_GROTESK("Space Grotesk"),
    PLAYFAIR_DISPLAY("Playfair Display"),
    JETBRAINS_MONO("JetBrains Mono")
}

enum class IconPackStyle(val label: String) {
    SYSTEM("System"),
    MONOCHROME_INK("Monochrome"),
    MINIMAL_ADAPTIVE("Minimal"),
    FROSTED_GLASS("Frosted Glass"),
    PASTEL_TONE("Soft Pastel"),
    ACCENT_TINT("Accent Tint"),
    EXTERNAL_PACK("Icon Pack"),
    TEXT_ONLY("Text Only")
}

enum class IconShape(val label: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded"),
    PEBBLE("Pebble")
}

enum class WallpaperMode(val label: String) {
    THEME_ARTWORK("Theme Backdrop"),
    CUSTOM_PHOTO("Personal Photo"),
    SYSTEM_TRANSPARENT("System Wallpaper")
}

enum class SearchBarPosition(val label: String) {
    HIDDEN("Hidden"),
    TOP("Top"),
    BOTTOM("Bottom")
}

enum class DrawerSearchBarPosition(val label: String) {
    BOTTOM("Bottom (One-Handed)"),
    TOP("Top")
}

enum class DrawerScrollDirection(val label: String) {
    VERTICAL("Vertical"),
    HORIZONTAL("Horizontal")
}

enum class DrawerBackgroundMode(val label: String) {
    THEME_SURFACE("Theme"),
    MATCH_HOME("Home Wallpaper"),
    CUSTOM_PHOTO("Custom Photo"),
    SYSTEM_TRANSPARENT("System Wallpaper")
}

enum class DrawerSortOrder(val label: String) {
    ALPHABETICAL_AZ("A–Z"),
    ALPHABETICAL_ZA("Z–A"),
    MOST_USED("Most Used"),
    RECENTLY_INSTALLED("Newest")
}

@Immutable
data class DrawerCustomFolder(
    val id: String,
    val name: String,
    val packageNames: List<String>,
    val colorHex: Long? = null
)

enum class NotificationBadgeStyle(val label: String) {
    OFF("Off"),
    DOT("Dot"),
    NUMBER("Number")
}

enum class ClockLayoutStyle(val label: String) {
    STACKED("Time Over Date"),
    DATE_ABOVE("Date Over Time"),
    SIDE_BY_SIDE("Side by Side"),
    VERTICAL_BIG("Stacked Hours"),
    MINIMAL_PILL("Frosted Card")
}

enum class ClockHorizontalAlign(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right")
}

enum class ClockWeight(val label: String) {
    LIGHT("Light"),
    REGULAR("Regular"),
    MEDIUM("Medium"),
    BOLD("Bold")
}

enum class DateFormatStyle(val label: String, val pattern: String) {
    SHORT("Wed, Nov 18", "EEE, MMM d"),
    LONG("Wednesday, Nov 18", "EEEE, MMM d"),
    FULL("Wednesday, November 18", "EEEE, MMMM d"),
    NUMERIC("11/18/2026", "MM/dd/yyyy"),
    COMPACT("18 NOV · WED", "dd MMM · EEE")
}

@Immutable
data class ClockDateStyle(
    val layoutStyle: ClockLayoutStyle = ClockLayoutStyle.STACKED,
    val horizontalAlign: ClockHorizontalAlign = ClockHorizontalAlign.START,
    val offsetXFraction: Float = 0.04f,
    val offsetYFraction: Float = 0.02f,
    val timeFont: FontChoice = FontChoice.PLUS_JAKARTA_SANS,
    val dateFont: FontChoice = FontChoice.INTER,
    val timeSizeSp: Int = 56,
    val dateSizeSp: Int = 14,
    val timeWeight: ClockWeight = ClockWeight.LIGHT,
    val timeColorHex: Long? = null,
    val dateColorHex: Long? = null,
    val dateFormat: DateFormatStyle = DateFormatStyle.SHORT,
    val showSeconds: Boolean = false,
    val showBackdropCard: Boolean = false
)

enum class GestureTrigger(val label: String) {
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right"),
    DOUBLE_TAP("Double Tap")
}

enum class GestureAction(val label: String) {
    OPEN_APP_DRAWER("Open App Drawer"),
    OPEN_SEARCH("Open Search"),
    EXPAND_NOTIFICATIONS("Notification Shade"),
    OPEN_SETTINGS("Launcher Settings"),
    LOCK_SCREEN("Lock Screen"),
    LAUNCH_APP("Launch App"),
    NONE("Do Nothing")
}

enum class BuiltInIconGlyph(val label: String) {
    NONE("App Icon"),
    MONOGRAM("Letter"),
    PHONE("Phone"),
    MESSAGE("Chat"),
    CAMERA("Camera"),
    MUSIC("Music"),
    BOOK("Read"),
    COMPASS("Web"),
    TERMINAL("Code"),
    CALENDAR("Calendar"),
    LOCK("Shield"),
    WALLET("Wallet"),
    HEART("Heart"),
    STAR("Star"),
    BOLT("Focus"),
    LEAF("Calm"),
    GLOBE("Globe"),
    HOME("Home")
}

@Immutable
data class CustomAppIconSpec(
    val glyph: BuiltInIconGlyph = BuiltInIconGlyph.NONE,
    val tintHex: Long? = null,
    val containerHex: Long? = null,
    val customImageFile: String? = null
)

@Immutable
data class ExternalIconPack(
    val packageName: String,
    val label: String
)

@Immutable
data class ImportedIconPack(
    val id: String,
    val label: String,
    val iconCount: Int = 0
)

@Immutable
data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String? = null,
    val userSerial: Long? = null
)

@Immutable
data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val customLabel: String? = null,
    val category: AppCategory = AppCategory.OTHER,
    val systemCategory: Int = -1,
    val isGameFlag: Boolean = false,
    val isHidden: Boolean = false,
    val isPinned: Boolean = false,
    val userSerial: Long? = null,
    val isWorkProfile: Boolean = false,
    val firstInstallTime: Long = 0L
) {
    val displayLabel: String get() = customLabel?.takeIf { it.isNotBlank() } ?: label
    val rawComponentName: String get() = "$packageName/$activityName"
    val componentKey: String
        get() = if (userSerial != null && userSerial != 0L) {
            "$packageName/$activityName#u$userSerial"
        } else {
            "$packageName/$activityName"
        }
}

fun computeDuplicateAppTags(apps: List<InstalledApp>): Map<String, String> {
    if (apps.isEmpty()) return emptyMap()
    val grouped = apps.groupBy { it.displayLabel.trim().lowercase() }
    val result = mutableMapOf<String, String>()
    for ((_, group) in grouped) {
        if (group.size <= 1) continue
        val distinctProfiles = group.map { it.isWorkProfile }.toSet().size > 1
        for (app in group) {
            val tag = when {
                app.isWorkProfile -> "Work"
                distinctProfiles -> "Personal"
                else -> {
                    val pkgSeg = app.packageName.substringAfterLast('.').ifBlank { app.packageName }
                    val actSeg = app.activityName.substringAfterLast('.')
                        .removeSuffix("Activity")
                        .removeSuffix("Launcher")
                        .ifBlank { pkgSeg }
                    val candidate = if (group.map { it.packageName }.toSet().size > 1) pkgSeg else actSeg
                    candidate.take(14)
                }
            }
            result[app.componentKey] = tag
        }
    }
    return result
}

@Immutable
data class HomeAppPlacement(
    val packageName: String,
    val page: Int = 0,
    val gridCol: Int = 0,
    val gridRow: Int = 0
)

@Immutable
data class HomeFolder(
    val id: String,
    val name: String,
    val packageNames: List<String>,
    val page: Int = 0,
    val gridCol: Int = 0,
    val gridRow: Int = 0,
    val colorHex: Long? = null
)

@Immutable
data class HostedWidgetRecord(
    val appWidgetId: Int,
    val providerLabel: String,
    val page: Int = 0,
    val gridCol: Int = 0,
    val gridRow: Int = 0,
    val colSpan: Int = 4,
    val rowSpan: Int = 2,
    val heightDp: Int = 156,
    val stackId: String? = null,
    val stackOrder: Int = 0
)

@Immutable
data class QuickSystemAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>,
    val settingsAction: String? = null,
    val destination: LauncherDestination? = null
)

@Immutable
data class LauncherPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val usePureOledBlack: Boolean = false,
    val useDynamicColor: Boolean = false,
    val accentPalette: AccentPalette = AccentPalette.ONE_UI_BLUE,
    val homeDesignTheme: HomeDesignTheme = HomeDesignTheme.ONE_UI_CLEAN,
    val displayFont: FontChoice = FontChoice.PLUS_JAKARTA_SANS,
    val bodyFont: FontChoice = FontChoice.INTER,
    val textScale: Float = 1.0f,
    val wallpaperMode: WallpaperMode = WallpaperMode.THEME_ARTWORK,
    val curatedWallpaperId: String? = null,
    val customWallpaperFile: String? = null,
    val wallpaperDimAlpha: Float = 0.24f,
    val wallpaperBlurDp: Float = 0f,
    val homePageCount: Int = 2,
    val defaultHomePage: Int = 0,
    val lockHomeLayout: Boolean = false,
    val homeGridColumns: Int = 4,
    val homeGridRows: Int = 5,
    val iconPackStyle: IconPackStyle = IconPackStyle.SYSTEM,
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val iconSizeDp: Int = 48,
    val showHomeIconLabels: Boolean = true,
    val externalIconPackPackage: String? = null,
    val importedIconPacks: List<ImportedIconPack> = emptyList(),
    val selectedImportedIconPackId: String? = null,
    val customAppIcons: Map<String, CustomAppIconSpec> = emptyMap(),
    val showClockHeader: Boolean = true,
    val clock24Hour: Boolean = true,
    val showDateOnHome: Boolean = true,
    val clockDateStyle: ClockDateStyle = ClockDateStyle(),
    val showHomeBottomDock: Boolean = true,
    val dockPackages: List<String> = emptyList(),
    val homeAppPlacements: List<HomeAppPlacement> = emptyList(),
    val homeFolders: List<HomeFolder> = emptyList(),
    val hostedWidgets: List<HostedWidgetRecord> = emptyList(),
    val searchBarPosition: SearchBarPosition = SearchBarPosition.HIDDEN,
    val drawerViewMode: DrawerViewMode = DrawerViewMode.GRID,
    val drawerGridScrollDirection: DrawerScrollDirection = DrawerScrollDirection.HORIZONTAL,
    val drawerListScrollDirection: DrawerScrollDirection = DrawerScrollDirection.VERTICAL,
    val drawerFoldersScrollDirection: DrawerScrollDirection = DrawerScrollDirection.VERTICAL,
    val drawerShowLayoutSwitcher: Boolean = true,
    val drawerShowMainApps: Boolean = true,
    val drawerGridColumns: Int = 4,
    val drawerGridRows: Int = 5,
    val drawerSearchBarPosition: DrawerSearchBarPosition = DrawerSearchBarPosition.BOTTOM,
    val drawerShowRecentApps: Boolean = true,
    val drawerRecentCount: Int = 8,
    val drawerRecentColumns: Int = 4,
    val drawerShowFrequentApps: Boolean = false,
    val drawerFrequentCount: Int = 8,
    val drawerFrequentColumns: Int = 4,
    val drawerAutoOpenKeyboard: Boolean = false,
    val drawerBackgroundMode: DrawerBackgroundMode = DrawerBackgroundMode.THEME_SURFACE,
    val drawerCustomWallpaperFile: String? = null,
    val drawerWallpaperDimAlpha: Float = 0.42f,
    val drawerWallpaperBlurDp: Float = 8f,
    val drawerSortOrder: DrawerSortOrder = DrawerSortOrder.ALPHABETICAL_AZ,
    val drawerCustomFolders: List<DrawerCustomFolder> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val requireBiometricForHiddenApps: Boolean = false,
    val customLabels: Map<String, String> = emptyMap(),
    val categoryOverrides: Map<String, AppCategory> = emptyMap(),
    val recentPackages: List<String> = emptyList(),
    val appLaunchCounts: Map<String, Int> = emptyMap(),
    val gestureBindings: Map<GestureTrigger, GestureAction> = defaultGestureBindings(),
    val gestureAppPackages: Map<GestureTrigger, String> = emptyMap(),
    val swipeSensitivity: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val showNotificationDots: Boolean = true,
    val notificationBadgeStyle: NotificationBadgeStyle = NotificationBadgeStyle.NUMBER,
    val hasSeededDefaults: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val dismissedHomeSetupCard: Boolean = false,
    val completedOemSteps: Set<String> = emptySet(),
    val dynamicIslandEnabled: Boolean = true,
    val dynamicIslandShowWhenIdle: Boolean = true,
    val dynamicIslandStyle: DynamicIslandStyle = DynamicIslandStyle.CLASSIC_OBSIDIAN,
    val dynamicIslandTopOffsetDp: Int = 6,
    val builtInWidgets: List<BuiltInWidgetKind> = emptyList(),
    val quickNoteText: String = "",
    val focusProfileMode: FocusProfileMode = FocusProfileMode.STANDARD,
    val autoScheduleFocusMode: Boolean = false,
    val mindfulPausePackages: Set<String> = emptySet(),
    val dailyLaunchDateKey: String = "",
    val dailyAppLaunches: Map<String, Int> = emptyMap(),
    val lockedPackages: Set<String> = emptySet(),
    val homePageTransition: HomePageTransitionEffect = HomePageTransitionEffect.PARALLAX,
    val timeOfDayWallpaperTint: Boolean = false,
    val wallpaperParallaxEnabled: Boolean = true,
    val highContrastMode: Boolean = false,
    val lastBackupTimestampMs: Long = 0L,
    val backupReminderEnabled: Boolean = true,
    val appLanguageTag: String = "",
    val customUserPresets: List<CustomUserPreset> = emptyList(),
    val performanceMode: PerformanceMode = PerformanceMode.AUTO
) {
    val pinnedPackages: List<String>
        get() = homeAppPlacements.map { it.packageName }.distinct()

    companion object {
        const val MAX_HOME_PAGES = 7
        const val MAX_TRACKED_APPS = 30

        fun defaultGestureBindings(): Map<GestureTrigger, GestureAction> = mapOf(
            GestureTrigger.SWIPE_UP to GestureAction.OPEN_APP_DRAWER,
            GestureTrigger.SWIPE_DOWN to GestureAction.EXPAND_NOTIFICATIONS,
            GestureTrigger.SWIPE_LEFT to GestureAction.NONE,
            GestureTrigger.SWIPE_RIGHT to GestureAction.OPEN_SEARCH,
            GestureTrigger.DOUBLE_TAP to GestureAction.LOCK_SCREEN
        )
    }
}

enum class FocusProfileMode(val label: String, val subtitle: String) {
    STANDARD("Standard", "Full access to badges, apps & daily theme"),
    WORK("Work Focus", "Mutes notification badges & encourages mindful launches"),
    EVENING("Evening Wind-Down", "True-black OLED calm & muted badges for nighttime")
}

enum class BuiltInWidgetKind(val label: String, val subtitle: String) {
    BATTERY_STORAGE("Battery & Storage", "Live charge level, status & free device storage ring"),
    QUICK_NOTES("Quick Notes", "Instant private scratchpad saved on-device"),
    AGENDA_FOCUS("Agenda & Focus", "Today's date, next alarm & 1-tap Focus Mode switcher"),
    SCREEN_TIME("Screen Time Pulse", "Today's app launch insights & mindful focus status")
}

enum class HomePageTransitionEffect(val label: String) {
    DEFAULT("Standard"),
    FADE("Soft Fade"),
    DEPTH("Depth Scale"),
    PARALLAX("Parallax Glide")
}

enum class PerformanceMode(val label: String, val subtitle: String) {
    AUTO("Auto", "Automatically enables Lite Mode on ≤ 4 GB RAM or Android 7–11 devices"),
    BALANCED("Full Visuals", "Keep hardware blur, parallax, frosted glass & page transitions on"),
    ULTRA_LITE("Ultra-Fast Lite", "Disable live blur, parallax & heavy effects for max speed & battery")
}

@Immutable
data class CustomUserPreset(
    val id: String,
    val name: String,
    val createdAtMillis: Long,
    val homeDesignTheme: HomeDesignTheme,
    val themeMode: ThemeMode,
    val usePureOledBlack: Boolean,
    val accentPalette: AccentPalette,
    val displayFont: FontChoice,
    val bodyFont: FontChoice,
    val iconPackStyle: IconPackStyle,
    val iconShape: IconShape,
    val curatedWallpaperId: String?,
    val wallpaperDimAlpha: Float,
    val drawerViewMode: DrawerViewMode,
    val drawerBackgroundMode: DrawerBackgroundMode,
    val dynamicIslandStyle: DynamicIslandStyle,
    val phoneDesignId: String,
    val messagingDesignId: String,
    val contactDesignId: String,
    val contactsDesignStyle: ContactsDesignStyle
)
