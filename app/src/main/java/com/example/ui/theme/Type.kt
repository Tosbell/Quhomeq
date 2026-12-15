package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FontChoice

val InterFontFamily by lazy { FontFamily(Font(R.font.inter, FontWeight.Normal)) }
val SpaceGroteskFontFamily by lazy { FontFamily(Font(R.font.space_grotesk, FontWeight.Normal)) }
val JetBrainsMonoFontFamily by lazy { FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal)) }
val PlayfairDisplayFontFamily by lazy { FontFamily(Font(R.font.playfair_display, FontWeight.Normal)) }
val PlusJakartaSansFontFamily by lazy { FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal)) }

fun FontChoice.toFontFamily(): FontFamily = when (this) {
    FontChoice.INTER -> InterFontFamily
    FontChoice.SPACE_GROTESK -> SpaceGroteskFontFamily
    FontChoice.JETBRAINS_MONO -> JetBrainsMonoFontFamily
    FontChoice.PLAYFAIR_DISPLAY -> PlayfairDisplayFontFamily
    FontChoice.PLUS_JAKARTA_SANS -> PlusJakartaSansFontFamily
}

fun buildQuietTypography(
    displayFont: FontChoice,
    bodyFont: FontChoice,
    textScale: Float
): Typography {
    val display = displayFont.toFontFamily()
    val body = bodyFont.toFontFamily()
    val s = textScale.coerceIn(0.85f, 1.35f)

    return Typography(
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Light,
            fontSynthesis = FontSynthesis.All,
            fontSize = (56f * s).sp,
            lineHeight = (62f * s).sp,
            letterSpacing = (-1.5f).sp
        ),
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Normal,
            fontSynthesis = FontSynthesis.All,
            fontSize = (40f * s).sp,
            lineHeight = (46f * s).sp,
            letterSpacing = (-0.8f).sp
        ),
        displaySmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Normal,
            fontSynthesis = FontSynthesis.All,
            fontSize = (32f * s).sp,
            lineHeight = (38f * s).sp,
            letterSpacing = (-0.4f).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (28f * s).sp,
            lineHeight = (34f * s).sp,
            letterSpacing = (-0.35f).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (24f * s).sp,
            lineHeight = (30f * s).sp,
            letterSpacing = (-0.25f).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (21f * s).sp,
            lineHeight = (27f * s).sp,
            letterSpacing = (-0.2f).sp
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (20f * s).sp,
            lineHeight = (26f * s).sp,
            letterSpacing = (-0.2f).sp
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = 0.sp
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSynthesis = FontSynthesis.All,
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp,
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSynthesis = FontSynthesis.All,
            fontSize = (16f * s).sp,
            lineHeight = (23f * s).sp,
            letterSpacing = 0.1.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSynthesis = FontSynthesis.All,
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp,
            letterSpacing = 0.15.sp
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSynthesis = FontSynthesis.All,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            letterSpacing = 0.25.sp
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSynthesis = FontSynthesis.All,
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp,
            letterSpacing = 0.25.sp
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSynthesis = FontSynthesis.All,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            letterSpacing = 0.4.sp
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSynthesis = FontSynthesis.All,
            fontSize = (11f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = 0.5.sp
        )
    )
}
