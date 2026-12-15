package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// OLED / Obsidian Dark Tokens
val OledBlack = Color(0xFF000000)
val OledSurfaceLowest = Color(0xFF050608)
val OledSurfaceLow = Color(0xFF0B0D11)
val OledSurface = Color(0xFF101217)
val OledSurfaceHigh = Color(0xFF171A21)
val OledSurfaceHighest = Color(0xFF20242D)

val ObsidianBg = Color(0xFF0B0D11)
val ObsidianSurfaceLowest = Color(0xFF080A0D)
val ObsidianSurfaceLow = Color(0xFF101319)
val ObsidianSurface = Color(0xFF13161C)
val ObsidianSurfaceHigh = Color(0xFF1B1F27)
val ObsidianSurfaceHighest = Color(0xFF242934)
val ObsidianOutline = Color(0xFF2A303C)
val ObsidianTextPrimary = Color(0xFFF3F4F6)
val ObsidianTextSecondary = Color(0xFF9CA3AF)

// Swiss / Warm Dark Surface Tokens
val SwissDarkBg = Color(0xFF121316)
val SwissDarkSurface = Color(0xFF191B20)
val SwissDarkSurfaceHigh = Color(0xFF23252C)
val SwissDarkSurfaceHighest = Color(0xFF2C2F38)
val SwissDarkOutline = Color(0xFF343740)

// Cool One UI Light Tokens
val CoolLightBg = Color(0xFFF3F5F8)
val CoolLightSurfaceLowest = Color(0xFFFFFFFF)
val CoolLightSurfaceLow = Color(0xFFF7F9FC)
val CoolLightSurface = Color(0xFFFFFFFF)
val CoolLightSurfaceHigh = Color(0xFFE9EDF3)
val CoolLightSurfaceHighest = Color(0xFFE0E5EE)
val CoolLightOutline = Color(0xFFCFD6E0)
val CoolLightOutlineVariant = Color(0xFFE1E5EC)

// Warm Paper Light Tokens
val PaperBg = Color(0xFFF6F4EE)
val PaperSurfaceLowest = Color(0xFFFFFDF9)
val PaperSurfaceLow = Color(0xFFF9F7F1)
val PaperSurface = Color(0xFFFCFBF7)
val PaperSurfaceHigh = Color(0xFFEDE9DE)
val PaperSurfaceHighest = Color(0xFFE4DFD1)
val PaperOutline = Color(0xFFD6D0C2)
val PaperOutlineVariant = Color(0xFFE6E1D5)
val PaperTextPrimary = Color(0xFF161513)
val PaperTextSecondary = Color(0xFF5D5952)

// Botanical Sage Light Tokens
val SageLightBg = Color(0xFFEEF4EF)
val SageLightSurfaceLowest = Color(0xFFFAFDFA)
val SageLightSurfaceLow = Color(0xFFF3F8F4)
val SageLightSurface = Color(0xFFF7FBF8)
val SageLightSurfaceHigh = Color(0xFFE1ECE3)
val SageLightSurfaceHighest = Color(0xFFD6E4D9)
val SageLightOutline = Color(0xFFC0D3C4)
val SageLightOutlineVariant = Color(0xFFD8E6DB)
val SageTextPrimary = Color(0xFF152219)
val SageTextSecondary = Color(0xFF4F6255)

// Botanical Dark Tokens
val SageDarkBg = Color(0xFF0E1611)
val SageDarkSurface = Color(0xFF141F18)
val SageDarkSurfaceHigh = Color(0xFF1C2A21)
val SageDarkSurfaceHighest = Color(0xFF24362B)
val SageDarkOutline = Color(0xFF2E4336)

// Semantic Status Tokens
val StatusEmeraldDark = Color(0xFF74C69D)
val StatusEmeraldLight = Color(0xFF1E7E4E)
val StatusAmberDark = Color(0xFFF4B961)
val StatusAmberLight = Color(0xFFB45309)
val StatusCyanDark = Color(0xFF67E8F9)
val StatusCyanLight = Color(0xFF0369A1)
val StatusDangerDark = Color(0xFFF28B82)
val StatusDangerLight = Color(0xFFB3261E)

/**
 * WCAG relative luminance contrast ratio between two opaque colors (1.0 .. 21.0).
 */
fun contrastRatio(foreground: Color, background: Color): Float {
    val l1 = foreground.luminance()
    val l2 = background.luminance()
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * Returns true when the given color is bright enough to require dark ink for WCAG readability.
 */
fun isBrightColor(color: Color): Boolean = color.luminance() > 0.44f

/**
 * Picks crisp dark or light foreground ink with guaranteed maximum contrast against [background].
 */
fun bestContrastInk(
    background: Color,
    darkInk: Color = Color(0xFF111418),
    lightInk: Color = Color(0xFFFFFFFF)
): Color {
    val darkContrast = contrastRatio(darkInk, background)
    val lightContrast = contrastRatio(lightInk, background)
    return if (darkContrast >= lightContrast) darkInk else lightInk
}

/**
 * Adjusts [accent] toward [fallbackInk] if its contrast against [background] is below [minRatio],
 * keeping accents legible on bright, pastel, or dark surfaces alike.
 */
fun ensureReadableAccent(
    accent: Color,
    background: Color,
    minRatio: Float = 3.2f,
    fallbackInk: Color = bestContrastInk(background)
): Color {
    if (contrastRatio(accent, background) >= minRatio) return accent
    for (step in 1..6) {
        val t = step * 0.14f
        val candidate = Color(
            red = accent.red + (fallbackInk.red - accent.red) * t,
            green = accent.green + (fallbackInk.green - accent.green) * t,
            blue = accent.blue + (fallbackInk.blue - accent.blue) * t,
            alpha = 1f
        )
        if (contrastRatio(candidate, background) >= minRatio) return candidate
    }
    return fallbackInk
}
