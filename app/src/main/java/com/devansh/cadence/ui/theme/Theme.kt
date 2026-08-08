package com.devansh.cadence.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Each area of the app owns an accent family. Screens never hardcode colours —
 * they wrap in [SectionTheme] and read `MaterialTheme.colorScheme`, so the same
 * composable renders in whatever palette its section defines.
 */
enum class Section {
    Home, Meals, Gym, Budget, History, Settings,
}

private fun lightSection(
    accent: Color,
    container: Color,
    onContainer: Color,
    secondary: Color = accent,
    secondaryContainer: Color = container,
): ColorScheme = lightColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = container,
    onPrimaryContainer = onContainer,
    secondary = secondary,
    onSecondary = Color.White,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onContainer,
    tertiary = accent,
    onTertiary = Color.White,
    tertiaryContainer = container,
    onTertiaryContainer = onContainer,
    background = Paper,
    onBackground = Ink,
    surface = PaperSurface,
    onSurface = Ink,
    surfaceVariant = PaperRecessed,
    onSurfaceVariant = InkMuted,
    outline = OutlineLight,
    outlineVariant = OutlineLight,
    error = Danger,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = Color(0xFF410002),
)

private fun darkSection(
    accent: Color,
    onAccent: Color = NightBg,
    container: Color = NightRecessed,
    onContainer: Color = NightText,
): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = container,
    onPrimaryContainer = onContainer,
    secondary = accent,
    onSecondary = onAccent,
    secondaryContainer = container,
    onSecondaryContainer = onContainer,
    tertiary = accent,
    onTertiary = onAccent,
    tertiaryContainer = container,
    onTertiaryContainer = onContainer,
    background = NightBg,
    onBackground = NightText,
    surface = NightSurface,
    onSurface = NightText,
    surfaceVariant = NightRecessed,
    onSurfaceVariant = NightMuted,
    outline = OutlineDark,
    outlineVariant = OutlineDark,
    error = Danger,
    onError = Color.White,
    errorContainer = Color(0xFF5C1A12),
    onErrorContainer = DangerContainer,
)

private val HomeLight = lightSection(GreenAccent, GreenSoft, GreenDeep)
private val MealsLight = lightSection(GreenAccent, GreenContainer, GreenDeep)
private val BudgetLight = lightSection(Lavender, LavenderContainer, InkViolet, secondaryContainer = SkyBlue)
private val HistoryLight = lightSection(Coral, CoralContainer, CoralDeep)
private val SettingsLight = lightSection(Teal, TealContainer, Ink)

private val HomeDark = darkSection(GreenAccentDark)
private val MealsDark = darkSection(GreenAccentDark)
private val BudgetDark = darkSection(SkyBlue, onAccent = InkViolet)
private val HistoryDark = darkSection(CoralDark)
private val SettingsDark = darkSection(TealDark)

/**
 * Gym is deliberately dark in both modes. It's the screen used mid-workout,
 * where a bright display is unhelpful and the intensity is the point.
 */
private val GymScheme = darkColorScheme(
    primary = Lime,
    onPrimary = Color(0xFF12160F),
    primaryContainer = Color(0xFF2A3316),
    onPrimaryContainer = Lime,
    secondary = LimeDim,
    onSecondary = Color(0xFF12160F),
    secondaryContainer = Charcoal,
    onSecondaryContainer = NightText,
    tertiary = Lime,
    onTertiary = Color(0xFF12160F),
    tertiaryContainer = Color(0xFF2A3316),
    onTertiaryContainer = Lime,
    background = NightBg,
    onBackground = NightText,
    surface = Charcoal,
    onSurface = NightText,
    surfaceVariant = NightRecessed,
    onSurfaceVariant = NightMuted,
    outline = OutlineDark,
    outlineVariant = OutlineDark,
    error = Danger,
    onError = Color.White,
    errorContainer = Color(0xFF5C1A12),
    onErrorContainer = DangerContainer,
)

fun schemeFor(section: Section, dark: Boolean): ColorScheme = when (section) {
    Section.Gym -> GymScheme
    Section.Home -> if (dark) HomeDark else HomeLight
    Section.Meals -> if (dark) MealsDark else MealsLight
    Section.Budget -> if (dark) BudgetDark else BudgetLight
    Section.History -> if (dark) HistoryDark else HistoryLight
    Section.Settings -> if (dark) SettingsDark else SettingsLight
}

/** App-level theme. Individual screens override the scheme via [SectionTheme]. */
@Composable
fun CadenceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = schemeFor(Section.Home, darkTheme),
        typography = CadenceTypography,
        shapes = CadenceShapes,
        content = content,
    )
}

@Composable
fun SectionTheme(
    section: Section,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = schemeFor(section, darkTheme),
        typography = CadenceTypography,
        shapes = CadenceShapes,
        content = content,
    )
}
