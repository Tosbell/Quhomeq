package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.R

/**
 * High-resolution curated wallpapers bundled directly with QuHome so they load
 * instantaneously offline, survive backup/restore, and pair seamlessly with
 * every full-suite design preset.
 */
@Immutable
data class CuratedWallpaper(
    val id: String,
    val title: String,
    val subtitle: String,
    val moodTag: String,
    @DrawableRes val drawableResId: Int,
    val luminance: Float,
    val isDark: Boolean,
    val paletteHex: List<Long>
)

object CuratedWallpapers {
    const val AURORA_HORIZON = "wall_aurora_horizon"
    const val KYOTO_DAWN = "wall_kyoto_dawn"
    const val TERRACOTTA_DUNES = "wall_terracotta_dunes"
    const val BOTANICAL_ZEN = "wall_botanical_zen"
    const val COBALT_SILK = "wall_cobalt_silk"

    val all: List<CuratedWallpaper> = listOf(
        CuratedWallpaper(
            id = AURORA_HORIZON,
            title = "Aurora Horizon",
            subtitle = "Arctic emerald ribbons over dark obsidian ridges",
            moodTag = "Atmospheric",
            drawableResId = R.drawable.img_wall_aurora_horizon,
            luminance = 0.16f,
            isDark = true,
            paletteHex = listOf(0xFF0A1424, 0xFF1F7A70, 0xFF38BDF8, 0xFF0E1D34)
        ),
        CuratedWallpaper(
            id = KYOTO_DAWN,
            title = "Kyoto Dawn",
            subtitle = "Warm ivory morning mist and distant sage pines",
            moodTag = "Editorial Zen",
            drawableResId = R.drawable.img_wall_kyoto_dawn,
            luminance = 0.86f,
            isDark = false,
            paletteHex = listOf(0xFFF8F4EE, 0xFFE9C59B, 0xFF9EB09A, 0xFF2B312B)
        ),
        CuratedWallpaper(
            id = TERRACOTTA_DUNES,
            title = "Terracotta Dunes",
            subtitle = "Sculptural golden desert curves beneath twilight indigo",
            moodTag = "Architectural",
            drawableResId = R.drawable.img_wall_terracotta_dunes,
            luminance = 0.24f,
            isDark = true,
            paletteHex = listOf(0xFF172536, 0xFFC56A3F, 0xFFE07A5F, 0xFF3B1F16)
        ),
        CuratedWallpaper(
            id = BOTANICAL_ZEN,
            title = "Botanical Glass",
            subtitle = "Sunlit eucalyptus softly diffused behind frosted glass",
            moodTag = "Organic Calm",
            drawableResId = R.drawable.img_wall_botanical_zen,
            luminance = 0.82f,
            isDark = false,
            paletteHex = listOf(0xFFF2F0E6, 0xFF8FB996, 0xFF5D7A5E, 0xFF263327)
        ),
        CuratedWallpaper(
            id = COBALT_SILK,
            title = "Cobalt Silk",
            subtitle = "Sculpted liquid cobalt and silver waves on obsidian",
            moodTag = "Flagship 3D",
            drawableResId = R.drawable.img_wall_cobalt_silk,
            luminance = 0.14f,
            isDark = true,
            paletteHex = listOf(0xFF060B16, 0xFF1D4ED8, 0xFF818CF8, 0xFFE2E8F0)
        )
    )

    private val byId: Map<String, CuratedWallpaper> = all.associateBy { it.id }

    fun findById(id: String?): CuratedWallpaper? = if (id.isNullOrBlank()) null else byId[id]
}

/**
 * Categories shown on the Inspiration Wall so users can visually inspect how
 * every preset transforms each part of the phone experience.
 */
enum class InspirationScreenCategory(val label: String, val shortLabel: String) {
    ALL_SCREENS("All Screens", "All"),
    HOME("Home", "Home"),
    DRAWER("App Drawer", "Drawer"),
    PHONE("Phone & Call", "Phone"),
    MESSAGES("Messages", "Messages"),
    CONTACTS("Contacts", "Contacts"),
    WALLPAPERS("Wallpapers", "Wallpapers")
}

/**
 * Full-suite design preset coordinating Home, App Drawer, Phone Dialer / Incoming Call,
 * Messaging, Contacts Directory, Dynamic Island, Typography, Icons, and Curated Wallpaper.
 */
@Immutable
data class FullSuitePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val aestheticTag: String,
    val curatorNote: String,
    val isFeatured: Boolean = false,
    val isDarkLook: Boolean,
    val curatedWallpaperId: String?,
    val homeDesignTheme: HomeDesignTheme,
    val themeMode: ThemeMode,
    val usePureOledBlack: Boolean = false,
    val accentPalette: AccentPalette,
    val displayFont: FontChoice,
    val bodyFont: FontChoice,
    val clockDateStyle: ClockDateStyle,
    val iconPackStyle: IconPackStyle,
    val iconShape: IconShape,
    val wallpaperDimAlpha: Float,
    val drawerViewMode: DrawerViewMode,
    val drawerBackgroundMode: DrawerBackgroundMode,
    val drawerScrollDirection: DrawerScrollDirection,
    val drawerWallpaperDimAlpha: Float,
    val drawerWallpaperBlurDp: Float,
    val dynamicIslandStyle: DynamicIslandStyle,
    val phoneDesignId: String,
    val messagingDesignId: String,
    val contactDesignId: String,
    val contactsDesignStyle: ContactsDesignStyle,
    val paletteSwatches: List<Long>
)

object InspirationPresets {
    val all: List<FullSuitePreset> = listOf(
        FullSuitePreset(
            id = "suite_aurora_horizon",
            title = "Aurora Horizon",
            subtitle = "Luminous arctic glass across every screen",
            aestheticTag = "Glass & Atmospheric",
            curatorNote = "Silky northern lights over midnight ridges paired with frosted glass surfaces, Adaptive Glow island, and oceanic chat bubbles.",
            isFeatured = true,
            isDarkLook = true,
            curatedWallpaperId = CuratedWallpapers.AURORA_HORIZON,
            homeDesignTheme = HomeDesignTheme.FROST_GLASS,
            themeMode = ThemeMode.DARK,
            usePureOledBlack = false,
            accentPalette = AccentPalette.ONE_UI_BLUE,
            displayFont = FontChoice.SPACE_GROTESK,
            bodyFont = FontChoice.INTER,
            clockDateStyle = ClockDateStyle(
                layoutStyle = ClockLayoutStyle.VERTICAL_BIG,
                horizontalAlign = ClockHorizontalAlign.CENTER,
                offsetXFraction = 0f,
                offsetYFraction = 0.02f,
                timeFont = FontChoice.SPACE_GROTESK,
                dateFont = FontChoice.INTER,
                timeSizeSp = 60,
                dateSizeSp = 13,
                timeWeight = ClockWeight.LIGHT,
                dateFormat = DateFormatStyle.COMPACT,
                showBackdropCard = false
            ),
            iconPackStyle = IconPackStyle.MINIMAL_ADAPTIVE,
            iconShape = IconShape.SQUIRCLE,
            wallpaperDimAlpha = 0.14f,
            drawerViewMode = DrawerViewMode.GRID,
            drawerBackgroundMode = DrawerBackgroundMode.MATCH_HOME,
            drawerScrollDirection = DrawerScrollDirection.HORIZONTAL,
            drawerWallpaperDimAlpha = 0.44f,
            drawerWallpaperBlurDp = 12f,
            dynamicIslandStyle = DynamicIslandStyle.ADAPTIVE_GLOW,
            phoneDesignId = DefaultPhoneDesigns.AURORA_GLASS_ID,
            messagingDesignId = DefaultMessagingDesigns.AURORA_FROST_ID,
            contactDesignId = DefaultContactDisplayDesigns.OBSIDIAN_DARK_ID,
            contactsDesignStyle = ContactsDesignStyle.OBSIDIAN_DARK,
            paletteSwatches = listOf(0xFF0A1424, 0xFF1F7A70, 0xFF38BDF8, 0xFFE6F4FA)
        ),
        FullSuitePreset(
            id = "suite_kyoto_morning",
            title = "Kyoto Morning",
            subtitle = "Warm daylight paper & editorial serif calm",
            aestheticTag = "Editorial Daylight",
            curatorNote = "Misty ivory hills with a Playfair serif timepiece, folder-organized drawer, editorial ink dialer, and sage paper messages.",
            isDarkLook = false,
            curatedWallpaperId = CuratedWallpapers.KYOTO_DAWN,
            homeDesignTheme = HomeDesignTheme.WARM_PAPER,
            themeMode = ThemeMode.LIGHT,
            usePureOledBlack = false,
            accentPalette = AccentPalette.AMBER,
            displayFont = FontChoice.PLAYFAIR_DISPLAY,
            bodyFont = FontChoice.INTER,
            clockDateStyle = ClockDateStyle(
                layoutStyle = ClockLayoutStyle.DATE_ABOVE,
                horizontalAlign = ClockHorizontalAlign.CENTER,
                offsetXFraction = 0f,
                offsetYFraction = 0.02f,
                timeFont = FontChoice.PLAYFAIR_DISPLAY,
                dateFont = FontChoice.INTER,
                timeSizeSp = 58,
                dateSizeSp = 13,
                timeWeight = ClockWeight.REGULAR,
                dateFormat = DateFormatStyle.FULL,
                showBackdropCard = false
            ),
            iconPackStyle = IconPackStyle.MONOCHROME_INK,
            iconShape = IconShape.PEBBLE,
            wallpaperDimAlpha = 0.04f,
            drawerViewMode = DrawerViewMode.FOLDERS,
            drawerBackgroundMode = DrawerBackgroundMode.MATCH_HOME,
            drawerScrollDirection = DrawerScrollDirection.VERTICAL,
            drawerWallpaperDimAlpha = 0.22f,
            drawerWallpaperBlurDp = 10f,
            dynamicIslandStyle = DynamicIslandStyle.LIGHT_FROST,
            phoneDesignId = DefaultPhoneDesigns.EDITORIAL_INK_ID,
            messagingDesignId = DefaultMessagingDesigns.WARM_SAGE_ID,
            contactDesignId = DefaultContactDisplayDesigns.EDITORIAL_INK_ID,
            contactsDesignStyle = ContactsDesignStyle.EDITORIAL_INDEX,
            paletteSwatches = listOf(0xFFF7F4EE, 0xFFE9C46A, 0xFF3E6B48, 0xFF1F1B18)
        ),
        FullSuitePreset(
            id = "suite_desert_mirage",
            title = "Desert Mirage",
            subtitle = "Architectural dusk dunes & terracotta contrast",
            aestheticTag = "Architectural Warm",
            curatorNote = "Golden-hour desert geometry meets Swiss poster typography, A–Z focus drawer, Midnight Coral calls, and curved navy messaging.",
            isDarkLook = true,
            curatedWallpaperId = CuratedWallpapers.TERRACOTTA_DUNES,
            homeDesignTheme = HomeDesignTheme.SWISS_POSTER,
            themeMode = ThemeMode.DARK,
            usePureOledBlack = false,
            accentPalette = AccentPalette.TERRACOTTA,
            displayFont = FontChoice.SPACE_GROTESK,
            bodyFont = FontChoice.INTER,
            clockDateStyle = ClockDateStyle(
                layoutStyle = ClockLayoutStyle.STACKED,
                horizontalAlign = ClockHorizontalAlign.START,
                offsetXFraction = 0.02f,
                offsetYFraction = 0.02f,
                timeFont = FontChoice.SPACE_GROTESK,
                dateFont = FontChoice.INTER,
                timeSizeSp = 62,
                dateSizeSp = 13,
                timeWeight = ClockWeight.BOLD,
                dateFormat = DateFormatStyle.COMPACT,
                showBackdropCard = false
            ),
            iconPackStyle = IconPackStyle.MINIMAL_ADAPTIVE,
            iconShape = IconShape.ROUNDED_SQUARE,
            wallpaperDimAlpha = 0.16f,
            drawerViewMode = DrawerViewMode.ALPHABETICAL,
            drawerBackgroundMode = DrawerBackgroundMode.MATCH_HOME,
            drawerScrollDirection = DrawerScrollDirection.VERTICAL,
            drawerWallpaperDimAlpha = 0.48f,
            drawerWallpaperBlurDp = 10f,
            dynamicIslandStyle = DynamicIslandStyle.FROST_CARBON,
            phoneDesignId = DefaultPhoneDesigns.MIDNIGHT_CORAL_ID,
            messagingDesignId = DefaultMessagingDesigns.MODYCHAT_ID,
            contactDesignId = DefaultContactDisplayDesigns.MODYCHAT_NAVY_ID,
            contactsDesignStyle = ContactsDesignStyle.MODYCHAT_WAVE,
            paletteSwatches = listOf(0xFF172536, 0xFFE07A5F, 0xFFF44D5A, 0xFFF4F6FB)
        ),
        FullSuitePreset(
            id = "suite_botanical_glass",
            title = "Botanical Glass",
            subtitle = "Sunlit frosted flora & airy tactile controls",
            aestheticTag = "Organic Calm",
            curatorNote = "Diffused morning eucalyptus leaves with circular icons, 3D white paper keypad, airy favorites carousel, and serene daylight tone.",
            isDarkLook = false,
            curatedWallpaperId = CuratedWallpapers.BOTANICAL_ZEN,
            homeDesignTheme = HomeDesignTheme.BOTANICAL_MIST,
            themeMode = ThemeMode.LIGHT,
            usePureOledBlack = false,
            accentPalette = AccentPalette.SAGE,
            displayFont = FontChoice.PLUS_JAKARTA_SANS,
            bodyFont = FontChoice.INTER,
            clockDateStyle = ClockDateStyle(
                layoutStyle = ClockLayoutStyle.SIDE_BY_SIDE,
                horizontalAlign = ClockHorizontalAlign.START,
                offsetXFraction = 0.02f,
                offsetYFraction = 0.02f,
                timeFont = FontChoice.PLUS_JAKARTA_SANS,
                dateFont = FontChoice.INTER,
                timeSizeSp = 54,
                dateSizeSp = 14,
                timeWeight = ClockWeight.LIGHT,
                dateFormat = DateFormatStyle.LONG,
                showBackdropCard = false
            ),
            iconPackStyle = IconPackStyle.MINIMAL_ADAPTIVE,
            iconShape = IconShape.CIRCLE,
            wallpaperDimAlpha = 0.04f,
            drawerViewMode = DrawerViewMode.GRID,
            drawerBackgroundMode = DrawerBackgroundMode.MATCH_HOME,
            drawerScrollDirection = DrawerScrollDirection.VERTICAL,
            drawerWallpaperDimAlpha = 0.22f,
            drawerWallpaperBlurDp = 12f,
            dynamicIslandStyle = DynamicIslandStyle.LIGHT_FROST,
            phoneDesignId = DefaultPhoneDesigns.PAPER_3D_ID,
            messagingDesignId = DefaultMessagingDesigns.WARM_SAGE_ID,
            contactDesignId = DefaultContactDisplayDesigns.AIRY_CAROUSEL_ID,
            contactsDesignStyle = ContactsDesignStyle.AIRY_CAROUSEL,
            paletteSwatches = listOf(0xFFF2F0E6, 0xFF8FB996, 0xFF3E6B48, 0xFF1E2433)
        ),
        FullSuitePreset(
            id = "suite_cobalt_silk",
            title = "Cobalt Silk",
            subtitle = "Sculpted liquid silk & flagship dark clarity",
            aestheticTag = "Flagship Modern",
            curatorNote = "Flowing cobalt and pearl silk waves on deep midnight studio canvas with frosted pill clock, One UI rhythm, and slate messaging.",
            isDarkLook = true,
            curatedWallpaperId = CuratedWallpapers.COBALT_SILK,
            homeDesignTheme = HomeDesignTheme.ONE_UI_CLEAN,
            themeMode = ThemeMode.DARK,
            usePureOledBlack = false,
            accentPalette = AccentPalette.ONE_UI_BLUE,
            displayFont = FontChoice.PLUS_JAKARTA_SANS,
            bodyFont = FontChoice.INTER,
            clockDateStyle = ClockDateStyle(
                layoutStyle = ClockLayoutStyle.MINIMAL_PILL,
                horizontalAlign = ClockHorizontalAlign.CENTER,
                offsetXFraction = 0f,
                offsetYFraction = 0.02f,
                timeFont = FontChoice.PLUS_JAKARTA_SANS,
                dateFont = FontChoice.INTER,
                timeSizeSp = 52,
                dateSizeSp = 13,
                timeWeight = ClockWeight.MEDIUM,
                dateFormat = DateFormatStyle.SHORT,
                showBackdropCard = true
            ),
            iconPackStyle = IconPackStyle.SYSTEM,
            iconShape = IconShape.SQUIRCLE,
            wallpaperDimAlpha = 0.12f,
            drawerViewMode = DrawerViewMode.GRID,
            drawerBackgroundMode = DrawerBackgroundMode.MATCH_HOME,
            drawerScrollDirection = DrawerScrollDirection.HORIZONTAL,
            drawerWallpaperDimAlpha = 0.45f,
            drawerWallpaperBlurDp = 14f,
            dynamicIslandStyle = DynamicIslandStyle.CLASSIC_OBSIDIAN,
            phoneDesignId = DefaultPhoneDesigns.OBSIDIAN_ID,
            messagingDesignId = DefaultMessagingDesigns.OBSIDIAN_SLATE_ID,
            contactDesignId = DefaultContactDisplayDesigns.OBSIDIAN_DARK_ID,
            contactsDesignStyle = ContactsDesignStyle.OBSIDIAN_DARK,
            paletteSwatches = listOf(0xFF060B16, 0xFF2563EB, 0xFF818CF8, 0xFFF8FAFC)
        ),
        FullSuitePreset(
            id = "suite_obsidian_mono",
            title = "Obsidian Mono",
            subtitle = "True-black AMOLED precision & zero noise",
            aestheticTag = "AMOLED Precision",
            curatorNote = "Battery-saving pure black canvas with JetBrains Mono timepiece, monochrome ink icons, A–Z list drawer, and terminal messaging.",
            isDarkLook = true,
            curatedWallpaperId = null,
            homeDesignTheme = HomeDesignTheme.OLED_MINIMAL,
            themeMode = ThemeMode.DARK,
            usePureOledBlack = true,
            accentPalette = AccentPalette.GRAPHITE,
            displayFont = FontChoice.JETBRAINS_MONO,
            bodyFont = FontChoice.INTER,
            clockDateStyle = ClockDateStyle(
                layoutStyle = ClockLayoutStyle.STACKED,
                horizontalAlign = ClockHorizontalAlign.CENTER,
                offsetXFraction = 0f,
                offsetYFraction = 0.03f,
                timeFont = FontChoice.JETBRAINS_MONO,
                dateFont = FontChoice.JETBRAINS_MONO,
                timeSizeSp = 52,
                dateSizeSp = 12,
                timeWeight = ClockWeight.LIGHT,
                dateFormat = DateFormatStyle.NUMERIC,
                showBackdropCard = false
            ),
            iconPackStyle = IconPackStyle.MONOCHROME_INK,
            iconShape = IconShape.CIRCLE,
            wallpaperDimAlpha = 0f,
            drawerViewMode = DrawerViewMode.ALPHABETICAL,
            drawerBackgroundMode = DrawerBackgroundMode.THEME_SURFACE,
            drawerScrollDirection = DrawerScrollDirection.VERTICAL,
            drawerWallpaperDimAlpha = 0f,
            drawerWallpaperBlurDp = 0f,
            dynamicIslandStyle = DynamicIslandStyle.CLASSIC_OBSIDIAN,
            phoneDesignId = DefaultPhoneDesigns.OBSIDIAN_ID,
            messagingDesignId = DefaultMessagingDesigns.MONO_TERMINAL_ID,
            contactDesignId = DefaultContactDisplayDesigns.OBSIDIAN_DARK_ID,
            contactsDesignStyle = ContactsDesignStyle.OBSIDIAN_DARK,
            paletteSwatches = listOf(0xFF000000, 0xFF161920, 0xFF10B981, 0xFFE5E7EB)
        )
    )

    fun matchesCurrentPreferences(
        preset: FullSuitePreset,
        preferences: LauncherPreferences
    ): Boolean {
        return preferences.homeDesignTheme == preset.homeDesignTheme &&
            preferences.wallpaperMode == WallpaperMode.THEME_ARTWORK &&
            preferences.curatedWallpaperId == preset.curatedWallpaperId &&
            preferences.accentPalette == preset.accentPalette
    }
}
