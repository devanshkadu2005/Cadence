@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.devansh.cadence.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.devansh.cadence.R

/**
 * App typeface.
 *
 * Manrope is used because it already ships in this project as a single variable
 * font, so all four weights come from one file. It's a geometric humanist sans —
 * close in spirit to Poppins, slightly narrower.
 *
 * ---
 * TO SWITCH TO POPPINS (the reference boards' choice):
 *
 * 1. Download the static TTFs from https://fonts.google.com/specimen/Poppins
 *    (Poppins has no variable build, so weights are separate files).
 * 2. Rename and drop into app/src/main/res/font/ — lowercase with underscores,
 *    because Android resource names reject capitals and hyphens:
 *
 *      Poppins-Regular.ttf   -> poppins_regular.ttf
 *      Poppins-Medium.ttf    -> poppins_medium.ttf
 *      Poppins-SemiBold.ttf  -> poppins_semibold.ttf
 *      Poppins-Bold.ttf      -> poppins_bold.ttf
 *
 * 3. Replace the AppFont declaration below with:
 *
 *      val AppFont = FontFamily(
 *          Font(R.font.poppins_regular, FontWeight.Normal),
 *          Font(R.font.poppins_medium, FontWeight.Medium),
 *          Font(R.font.poppins_semibold, FontWeight.SemiBold),
 *          Font(R.font.poppins_bold, FontWeight.Bold),
 *      )
 *
 * Nothing else changes — the whole type scale references AppFont.
 */
val AppFont = FontFamily(
    Font(R.font.manrope, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.manrope, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.manrope, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.manrope, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
)

/**
 * Numbers carry this design — metrics are set large and heavy, their labels
 * small and muted. Hence the unusually big display sizes.
 *
 * Note `fontFamily` must be passed by name: TextStyle's first positional
 * parameter is `color`, so a bare `TextStyle(AppFont, ...)` resolves to the
 * SpanStyle/ParagraphStyle overload instead and fails to compile.
 */
val CadenceTypography = Typography(
    displayLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-1).sp),
    displayMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    displaySmall = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),

    headlineLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),

    titleLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),

    bodyLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),

    labelLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.8.sp),
)
