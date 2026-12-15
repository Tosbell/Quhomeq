package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AccentPalette
import com.example.model.HomeDesignTheme
import com.example.model.LauncherPreferences
import com.example.model.ThemeMode
import com.example.system.DevicePerformanceHelper
import com.example.system.DevicePerformanceProfile

private val OneUiShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Immutable
data class QuietSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val onWarning: Color,
    val info: Color,
    val onInfo: Color,
    val glassSurface: Color,
    val glassBorder: Color
)

private val LightSemanticColors = QuietSemanticColors(
    success = StatusEmeraldLight,
    onSuccess = Color.White,
    warning = StatusAmberLight,
    onWarning = Color.White,
    info = StatusCyanLight,
    onInfo = Color.White,
    glassSurface = Color(0xE0F7F9FC),
    glassBorder = Color(0x28000000)
)

private val DarkSemanticColors = QuietSemanticColors(
    success = StatusEmeraldDark,
    onSuccess = Color(0xFF062114),
    warning = StatusAmberDark,
    onWarning = Color(0xFF281702),
    info = StatusCyanDark,
    onInfo = Color(0xFF031F2B),
    glassSurface = Color(0xCC12151C),
    glassBorder = Color(0x28FFFFFF)
)

val LocalQuietSemanticColors = staticCompositionLocalOf { LightSemanticColors }

/**
 * Top extra clearance (dp) reserved whenever the floating Dynamic Island pill is visible,
 * so top bars and page headers across all screens never collide with the pill.
 */
val LocalDynamicIslandTopClearance = staticCompositionLocalOf<Dp> { 0.dp }

/**
 * Resolved hardware & user performance profile (Lite Mode, hardware blur capability,
 * wallpaper RGB_565 decoding, and transition throttling).
 */
val LocalPerformanceProfile = staticCompositionLocalOf { DevicePerformanceProfile.defaultBalanced() }

@Composable
fun isLauncherDarkTheme(preferences: LauncherPreferences): Boolean {
    if (preferences.focusProfileMode == com.example.model.FocusProfileMode.EVENING) return true
    return when (preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
}

private fun buildDarkColors(
    accent: AccentPalette,
    pureOled: Boolean,
    homeTheme: HomeDesignTheme
): ColorScheme {
    val primary = Color(accent.darkPrimaryHex)
    val container = Color(accent.darkContainerHex)
    val onPrimary = bestContrastInk(primary, darkInk = Color(0xFF0B0E14), lightInk = Color.White)
    val onPrimaryContainer = ensureReadableAccent(primary, container, minRatio = 4.5f, fallbackInk = Color(0xFFF3F4F6))

    val tertiary = when (accent) {
        AccentPalette.ONE_UI_BLUE -> StatusCyanDark
        AccentPalette.SAGE -> StatusEmeraldDark
        AccentPalette.AMBER -> StatusAmberDark
        AccentPalette.TERRACOTTA -> Color(0xFFF4A261)
        AccentPalette.PLUM -> Color(0xFFD4B5F7)
        AccentPalette.GRAPHITE -> Color(0xFFA7B0BE)
    }
    val onTertiary = bestContrastInk(tertiary, darkInk = Color(0xFF0B0E14), lightInk = Color.White)

    val bg: Color
    val sLowest: Color
    val sLow: Color
    val sDefault: Color
    val sHigh: Color
    val sHighest: Color
    val outline: Color

    when {
        pureOled -> {
            bg = OledBlack
            sLowest = OledBlack
            sLow = OledSurfaceLow
            sDefault = OledSurface
            sHigh = OledSurfaceHigh
            sHighest = OledSurfaceHighest
            outline = Color(0xFF232730)
        }
        homeTheme == HomeDesignTheme.BOTANICAL_MIST -> {
            bg = SageDarkBg
            sLowest = Color(0xFF0A100C)
            sLow = Color(0xFF111A14)
            sDefault = SageDarkSurface
            sHigh = SageDarkSurfaceHigh
            sHighest = SageDarkSurfaceHighest
            outline = SageDarkOutline
        }
        homeTheme == HomeDesignTheme.SWISS_POSTER || homeTheme == HomeDesignTheme.WARM_PAPER -> {
            bg = SwissDarkBg
            sLowest = Color(0xFF0C0D10)
            sLow = Color(0xFF15171C)
            sDefault = SwissDarkSurface
            sHigh = SwissDarkSurfaceHigh
            sHighest = SwissDarkSurfaceHighest
            outline = SwissDarkOutline
        }
        else -> {
            bg = ObsidianBg
            sLowest = ObsidianSurfaceLowest
            sLow = ObsidianSurfaceLow
            sDefault = ObsidianSurface
            sHigh = ObsidianSurfaceHigh
            sHighest = ObsidianSurfaceHighest
            outline = ObsidianOutline
        }
    }

    val secondary = ensureReadableAccent(primary.copy(alpha = 0.92f), sDefault, minRatio = 3.5f)
    val onSecondary = bestContrastInk(secondary, darkInk = Color(0xFF0B0E14), lightInk = Color.White)

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = sHigh,
        onSecondaryContainer = ObsidianTextPrimary,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = sHighest,
        onTertiaryContainer = ObsidianTextPrimary,
        background = bg,
        onBackground = ObsidianTextPrimary,
        surface = sDefault,
        onSurface = ObsidianTextPrimary,
        surfaceVariant = sHigh,
        onSurfaceVariant = ObsidianTextSecondary,
        surfaceTint = primary,
        surfaceDim = sLowest,
        surfaceBright = sHighest,
        surfaceContainerLowest = sLowest,
        surfaceContainerLow = sLow,
        surfaceContainer = sDefault,
        surfaceContainerHigh = sHigh,
        surfaceContainerHighest = sHighest,
        inverseSurface = PaperSurface,
        inverseOnSurface = PaperTextPrimary,
        inversePrimary = Color(accent.lightPrimaryHex),
        outline = outline,
        outlineVariant = outline.copy(alpha = 0.65f),
        scrim = Color(0xCC000000),
        error = StatusDangerDark,
        onError = Color(0xFF2C0606),
        errorContainer = Color(0xFF4F1614),
        onErrorContainer = Color(0xFFFFDAD6)
    )
}

private fun buildLightColors(
    accent: AccentPalette,
    homeTheme: HomeDesignTheme
): ColorScheme {
    val primary = Color(accent.lightPrimaryHex)
    val container = Color(accent.lightContainerHex)
    val onPrimary = bestContrastInk(primary, darkInk = Color(0xFF101318), lightInk = Color.White)
    val onPrimaryContainer = ensureReadableAccent(primary, container, minRatio = 4.5f, fallbackInk = Color(0xFF14171D))

    val tertiary = when (accent) {
        AccentPalette.ONE_UI_BLUE -> StatusCyanLight
        AccentPalette.SAGE -> StatusEmeraldLight
        AccentPalette.AMBER -> StatusAmberLight
        AccentPalette.TERRACOTTA -> Color(0xFF9A3412)
        AccentPalette.PLUM -> Color(0xFF5B21B6)
        AccentPalette.GRAPHITE -> Color(0xFF4B5563)
    }
    val onTertiary = bestContrastInk(tertiary, darkInk = Color(0xFF101318), lightInk = Color.White)

    val bg: Color
    val sLowest: Color
    val sLow: Color
    val sDefault: Color
    val sHigh: Color
    val sHighest: Color
    val outline: Color
    val outlineVariant: Color
    val textPrimary: Color
    val textSecondary: Color

    when (homeTheme) {
        HomeDesignTheme.WARM_PAPER, HomeDesignTheme.SWISS_POSTER -> {
            bg = PaperBg
            sLowest = PaperSurfaceLowest
            sLow = PaperSurfaceLow
            sDefault = PaperSurface
            sHigh = PaperSurfaceHigh
            sHighest = PaperSurfaceHighest
            outline = PaperOutline
            outlineVariant = PaperOutlineVariant
            textPrimary = PaperTextPrimary
            textSecondary = PaperTextSecondary
        }
        HomeDesignTheme.BOTANICAL_MIST -> {
            bg = SageLightBg
            sLowest = SageLightSurfaceLowest
            sLow = SageLightSurfaceLow
            sDefault = SageLightSurface
            sHigh = SageLightSurfaceHigh
            sHighest = SageLightSurfaceHighest
            outline = SageLightOutline
            outlineVariant = SageLightOutlineVariant
            textPrimary = SageTextPrimary
            textSecondary = SageTextSecondary
        }
        else -> {
            bg = CoolLightBg
            sLowest = CoolLightSurfaceLowest
            sLow = CoolLightSurfaceLow
            sDefault = CoolLightSurface
            sHigh = CoolLightSurfaceHigh
            sHighest = CoolLightSurfaceHighest
            outline = CoolLightOutline
            outlineVariant = CoolLightOutlineVariant
            textPrimary = Color(0xFF141619)
            textSecondary = Color(0xFF5A616E)
        }
    }

    val secondary = ensureReadableAccent(primary, sDefault, minRatio = 3.5f)
    val onSecondary = bestContrastInk(secondary, darkInk = Color(0xFF101318), lightInk = Color.White)

    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = sHigh,
        onSecondaryContainer = textPrimary,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = sHighest,
        onTertiaryContainer = textPrimary,
        background = bg,
        onBackground = textPrimary,
        surface = sDefault,
        onSurface = textPrimary,
        surfaceVariant = sHigh,
        onSurfaceVariant = textSecondary,
        surfaceTint = primary,
        surfaceDim = sHighest,
        surfaceBright = sLowest,
        surfaceContainerLowest = sLowest,
        surfaceContainerLow = sLow,
        surfaceContainer = sDefault,
        surfaceContainerHigh = sHigh,
        surfaceContainerHighest = sHighest,
        inverseSurface = ObsidianSurface,
        inverseOnSurface = ObsidianTextPrimary,
        inversePrimary = Color(accent.darkPrimaryHex),
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = Color(0x99000000),
        error = StatusDangerLight,
        onError = Color.White,
        errorContainer = Color(0xFFFCE8E6),
        onErrorContainer = Color(0xFF690005)
    )
}

@Composable
fun QuietHomeTheme(
    preferences: LauncherPreferences,
    content: @Composable () -> Unit
) {
    val darkTheme = isLauncherDarkTheme(preferences)
    val context = LocalContext.current

    val effectivePureOled = preferences.usePureOledBlack ||
        preferences.focusProfileMode == com.example.model.FocusProfileMode.EVENING

    val colorScheme = remember(
        darkTheme,
        preferences.useDynamicColor,
        effectivePureOled,
        preferences.accentPalette,
        preferences.homeDesignTheme,
        preferences.highContrastMode
    ) {
        val baseScheme = if (preferences.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val base = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (darkTheme && effectivePureOled) {
                base.copy(
                    background = OledBlack,
                    surface = OledSurface,
                    surfaceVariant = OledSurfaceHigh,
                    surfaceDim = OledBlack,
                    surfaceBright = OledSurfaceHighest,
                    surfaceContainerLowest = OledBlack,
                    surfaceContainerLow = OledSurfaceLow,
                    surfaceContainer = OledSurface,
                    surfaceContainerHigh = OledSurfaceHigh,
                    surfaceContainerHighest = OledSurfaceHighest
                )
            } else {
                base
            }
        } else {
            if (darkTheme) {
                buildDarkColors(
                    accent = preferences.accentPalette,
                    pureOled = effectivePureOled,
                    homeTheme = preferences.homeDesignTheme
                )
            } else {
                buildLightColors(
                    accent = preferences.accentPalette,
                    homeTheme = preferences.homeDesignTheme
                )
            }
        }
        if (preferences.highContrastMode) {
            if (darkTheme) {
                baseScheme.copy(
                    background = Color.Black,
                    onBackground = Color.White,
                    onSurface = Color.White,
                    onSurfaceVariant = Color(0xFFE5E7EB),
                    outline = Color(0xFFD1D5DB),
                    outlineVariant = Color(0xFF9CA3AF)
                )
            } else {
                baseScheme.copy(
                    background = Color.White,
                    onBackground = Color.Black,
                    onSurface = Color.Black,
                    onSurfaceVariant = Color(0xFF1F2937),
                    outline = Color(0xFF111827),
                    outlineVariant = Color(0xFF374151)
                )
            }
        } else {
            baseScheme
        }
    }

    val typography = remember(preferences.displayFont, preferences.bodyFont, preferences.textScale) {
        buildQuietTypography(
            displayFont = preferences.displayFont,
            bodyFont = preferences.bodyFont,
            textScale = preferences.textScale
        )
    }

    val semanticColors = remember(darkTheme, colorScheme.surface) {
        if (darkTheme) {
            DarkSemanticColors.copy(glassSurface = colorScheme.surface.copy(alpha = 0.84f))
        } else {
            LightSemanticColors.copy(glassSurface = colorScheme.surface.copy(alpha = 0.88f))
        }
    }

    val performanceProfile = remember(preferences.performanceMode) {
        DevicePerformanceHelper.resolveProfile(context, preferences.performanceMode)
    }

    CompositionLocalProvider(
        LocalQuietSemanticColors provides semanticColors,
        LocalPerformanceProfile provides performanceProfile
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = OneUiShapes,
            content = content
        )
    }
}
