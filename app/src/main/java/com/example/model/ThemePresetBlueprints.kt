package com.example.model

enum class ThemeClockVariant {
    ONE_UI_CLEAN,
    OLED_BOLD,
    FROST_CENTERED,
    PAPER_EDITORIAL,
    BOTANICAL_SPLIT,
    SWISS_MONO
}

data class ThemePresetBlueprint(
    val theme: HomeDesignTheme,
    val tagline: String,
    val mode: ThemeMode,
    val pureOled: Boolean,
    val accent: AccentPalette,
    val displayFont: FontChoice,
    val bodyFont: FontChoice,
    val iconStyle: IconPackStyle,
    val iconShape: IconShape,
    val clockVariant: ThemeClockVariant,
    val previewTopHex: Long,
    val previewBottomHex: Long,
    val previewInkHex: Long,
    val previewAccentHex: Long
)

object ThemePresetBlueprints {

    val all: List<ThemePresetBlueprint> = listOf(
        ThemePresetBlueprint(
            theme = HomeDesignTheme.ONE_UI_CLEAN,
            tagline = "Clean One UI",
            mode = ThemeMode.LIGHT,
            pureOled = false,
            accent = AccentPalette.ONE_UI_BLUE,
            displayFont = FontChoice.PLUS_JAKARTA_SANS,
            bodyFont = FontChoice.INTER,
            iconStyle = IconPackStyle.SYSTEM,
            iconShape = IconShape.SQUIRCLE,
            clockVariant = ThemeClockVariant.ONE_UI_CLEAN,
            previewTopHex = 0xFFEAF2FF,
            previewBottomHex = 0xFFF7F9FC,
            previewInkHex = 0xFF14181F,
            previewAccentHex = 0xFF0381FE
        ),
        ThemePresetBlueprint(
            theme = HomeDesignTheme.OLED_MINIMAL,
            tagline = "True Black",
            mode = ThemeMode.DARK,
            pureOled = true,
            accent = AccentPalette.GRAPHITE,
            displayFont = FontChoice.SPACE_GROTESK,
            bodyFont = FontChoice.INTER,
            iconStyle = IconPackStyle.MONOCHROME_INK,
            iconShape = IconShape.SQUIRCLE,
            clockVariant = ThemeClockVariant.OLED_BOLD,
            previewTopHex = 0xFF0A0C10,
            previewBottomHex = 0xFF000000,
            previewInkHex = 0xFFF3F4F6,
            previewAccentHex = 0xFFD1D5DB
        ),
        ThemePresetBlueprint(
            theme = HomeDesignTheme.FROST_GLASS,
            tagline = "Cool Mist",
            mode = ThemeMode.DARK,
            pureOled = false,
            accent = AccentPalette.ONE_UI_BLUE,
            displayFont = FontChoice.PLUS_JAKARTA_SANS,
            bodyFont = FontChoice.INTER,
            iconStyle = IconPackStyle.SYSTEM,
            iconShape = IconShape.SQUIRCLE,
            clockVariant = ThemeClockVariant.FROST_CENTERED,
            previewTopHex = 0xFF2C4259,
            previewBottomHex = 0xFF0E151E,
            previewInkHex = 0xFFF1F5FA,
            previewAccentHex = 0xFF6BA6FF
        ),
        ThemePresetBlueprint(
            theme = HomeDesignTheme.WARM_PAPER,
            tagline = "Editorial Light",
            mode = ThemeMode.LIGHT,
            pureOled = false,
            accent = AccentPalette.AMBER,
            displayFont = FontChoice.PLAYFAIR_DISPLAY,
            bodyFont = FontChoice.INTER,
            iconStyle = IconPackStyle.SYSTEM,
            iconShape = IconShape.ROUNDED_SQUARE,
            clockVariant = ThemeClockVariant.PAPER_EDITORIAL,
            previewTopHex = 0xFFF9F6EE,
            previewBottomHex = 0xFFEDE8DB,
            previewInkHex = 0xFF1C1915,
            previewAccentHex = 0xFF9C6B16
        ),
        ThemePresetBlueprint(
            theme = HomeDesignTheme.BOTANICAL_MIST,
            tagline = "Calm Sage",
            mode = ThemeMode.LIGHT,
            pureOled = false,
            accent = AccentPalette.SAGE,
            displayFont = FontChoice.PLUS_JAKARTA_SANS,
            bodyFont = FontChoice.INTER,
            iconStyle = IconPackStyle.SYSTEM,
            iconShape = IconShape.SQUIRCLE,
            clockVariant = ThemeClockVariant.BOTANICAL_SPLIT,
            previewTopHex = 0xFFEAF2EC,
            previewBottomHex = 0xFFDDE8E0,
            previewInkHex = 0xFF17261C,
            previewAccentHex = 0xFF3E6B48
        ),
        ThemePresetBlueprint(
            theme = HomeDesignTheme.SWISS_POSTER,
            tagline = "Graphite Grid",
            mode = ThemeMode.DARK,
            pureOled = false,
            accent = AccentPalette.TERRACOTTA,
            displayFont = FontChoice.JETBRAINS_MONO,
            bodyFont = FontChoice.INTER,
            iconStyle = IconPackStyle.MINIMAL_ADAPTIVE,
            iconShape = IconShape.ROUNDED_SQUARE,
            clockVariant = ThemeClockVariant.SWISS_MONO,
            previewTopHex = 0xFF1C1F26,
            previewBottomHex = 0xFF101217,
            previewInkHex = 0xFFF5F2EC,
            previewAccentHex = 0xFFE07A5F
        )
    )

    fun forTheme(theme: HomeDesignTheme): ThemePresetBlueprint {
        return all.firstOrNull { it.theme == theme } ?: all.first()
    }

    fun clockStyleForBlueprint(blueprint: ThemePresetBlueprint): ClockDateStyle {
        return when (blueprint.clockVariant) {
            ThemeClockVariant.ONE_UI_CLEAN -> ClockDateStyle(
                layoutStyle = ClockLayoutStyle.STACKED,
                horizontalAlign = ClockHorizontalAlign.START,
                offsetXFraction = 0.04f,
                offsetYFraction = 0.02f,
                timeFont = blueprint.displayFont,
                dateFont = blueprint.bodyFont,
                timeSizeSp = 56,
                dateSizeSp = 14,
                timeWeight = ClockWeight.LIGHT,
                dateFormat = DateFormatStyle.SHORT,
                showBackdropCard = false
            )
            ThemeClockVariant.OLED_BOLD -> ClockDateStyle(
                layoutStyle = ClockLayoutStyle.VERTICAL_BIG,
                horizontalAlign = ClockHorizontalAlign.START,
                offsetXFraction = 0.04f,
                offsetYFraction = 0.02f,
                timeFont = blueprint.displayFont,
                dateFont = blueprint.bodyFont,
                timeSizeSp = 60,
                dateSizeSp = 13,
                timeWeight = ClockWeight.BOLD,
                dateFormat = DateFormatStyle.COMPACT,
                showBackdropCard = false
            )
            ThemeClockVariant.FROST_CENTERED -> ClockDateStyle(
                layoutStyle = ClockLayoutStyle.MINIMAL_PILL,
                horizontalAlign = ClockHorizontalAlign.CENTER,
                offsetXFraction = 0.0f,
                offsetYFraction = 0.02f,
                timeFont = blueprint.displayFont,
                dateFont = blueprint.bodyFont,
                timeSizeSp = 52,
                dateSizeSp = 13,
                timeWeight = ClockWeight.MEDIUM,
                dateFormat = DateFormatStyle.LONG,
                showBackdropCard = true
            )
            ThemeClockVariant.PAPER_EDITORIAL -> ClockDateStyle(
                layoutStyle = ClockLayoutStyle.DATE_ABOVE,
                horizontalAlign = ClockHorizontalAlign.START,
                offsetXFraction = 0.04f,
                offsetYFraction = 0.02f,
                timeFont = blueprint.displayFont,
                dateFont = blueprint.bodyFont,
                timeSizeSp = 56,
                dateSizeSp = 14,
                timeWeight = ClockWeight.REGULAR,
                dateFormat = DateFormatStyle.FULL,
                showBackdropCard = false
            )
            ThemeClockVariant.BOTANICAL_SPLIT -> ClockDateStyle(
                layoutStyle = ClockLayoutStyle.SIDE_BY_SIDE,
                horizontalAlign = ClockHorizontalAlign.START,
                offsetXFraction = 0.04f,
                offsetYFraction = 0.02f,
                timeFont = blueprint.displayFont,
                dateFont = blueprint.bodyFont,
                timeSizeSp = 50,
                dateSizeSp = 14,
                timeWeight = ClockWeight.MEDIUM,
                dateFormat = DateFormatStyle.LONG,
                showBackdropCard = false
            )
            ThemeClockVariant.SWISS_MONO -> ClockDateStyle(
                layoutStyle = ClockLayoutStyle.STACKED,
                horizontalAlign = ClockHorizontalAlign.START,
                offsetXFraction = 0.04f,
                offsetYFraction = 0.02f,
                timeFont = blueprint.displayFont,
                dateFont = blueprint.bodyFont,
                timeSizeSp = 54,
                dateSizeSp = 13,
                timeWeight = ClockWeight.BOLD,
                dateFormat = DateFormatStyle.COMPACT,
                showBackdropCard = false
            )
        }
    }
}
