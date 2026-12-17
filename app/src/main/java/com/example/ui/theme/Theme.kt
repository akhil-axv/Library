package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.data.repository.AppThemeMode
import com.example.data.repository.ReaderFontFamily
import com.example.data.repository.ReaderSurfaceMode

private val MonochromeDarkScheme = darkColorScheme(
    primary = BoneInk,
    onPrimary = CharcoalBackground,
    primaryContainer = OnyxSurfaceHigh,
    onPrimaryContainer = BoneInk,
    secondary = AshSecondary,
    onSecondary = CharcoalBackground,
    secondaryContainer = OnyxSurfaceLow,
    onSecondaryContainer = BoneInk,
    tertiary = BoneInk,
    onTertiary = CharcoalBackground,
    background = CharcoalBackground,
    onBackground = BoneInk,
    surface = OnyxSurface,
    onSurface = BoneInk,
    surfaceVariant = OnyxSurfaceLow,
    onSurfaceVariant = AshSecondary,
    surfaceContainerLowest = CharcoalBackground,
    surfaceContainerLow = OnyxSurface,
    surfaceContainer = OnyxSurfaceLow,
    surfaceContainerHigh = OnyxSurfaceHigh,
    outline = HairlineDark,
    outlineVariant = HairlineDark
)

private val MonochromeLightScheme = lightColorScheme(
    primary = ObsidianInk,
    onPrimary = PaperSurface,
    primaryContainer = PaperSurfaceHigh,
    onPrimaryContainer = ObsidianInk,
    secondary = GraphiteSecondary,
    onSecondary = PaperSurface,
    secondaryContainer = PaperSurfaceLow,
    onSecondaryContainer = ObsidianInk,
    tertiary = ObsidianInk,
    onTertiary = PaperSurface,
    background = PaperBackground,
    onBackground = ObsidianInk,
    surface = PaperSurface,
    onSurface = ObsidianInk,
    surfaceVariant = PaperSurfaceLow,
    onSurfaceVariant = GraphiteSecondary,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = PaperBackground,
    surfaceContainer = PaperSurfaceLow,
    surfaceContainerHigh = PaperSurfaceHigh,
    outline = HairlineLight,
    outlineVariant = HairlineLight
)

val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Immutable
data class ReaderSurfacePalette(
    val background: Color,
    val surface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val highlightBackground: Color,
    val searchMatchBackground: Color,
    val isDark: Boolean
)

fun resolveReaderPalette(
    surfaceMode: ReaderSurfaceMode,
    appIsDark: Boolean
): ReaderSurfacePalette {
    val effectiveMode = when (surfaceMode) {
        ReaderSurfaceMode.MATCH_APP -> if (appIsDark) ReaderSurfaceMode.DARK else ReaderSurfaceMode.LIGHT
        else -> surfaceMode
    }
    return when (effectiveMode) {
        ReaderSurfaceMode.LIGHT, ReaderSurfaceMode.MATCH_APP -> ReaderSurfacePalette(
            background = PaperSurface,
            surface = PaperBackground,
            textPrimary = ObsidianInk,
            textSecondary = GraphiteSecondary,
            divider = HairlineLight,
            highlightBackground = LightHighlight,
            searchMatchBackground = LightSearchMatch,
            isDark = false
        )
        ReaderSurfaceMode.DARK -> ReaderSurfacePalette(
            background = CharcoalBackground,
            surface = OnyxSurface,
            textPrimary = BoneInk,
            textSecondary = AshSecondary,
            divider = HairlineDark,
            highlightBackground = DarkHighlight,
            searchMatchBackground = DarkSearchMatch,
            isDark = true
        )
        ReaderSurfaceMode.SEPIA -> ReaderSurfacePalette(
            background = SepiaBackground,
            surface = SepiaSurface,
            textPrimary = SepiaInk,
            textSecondary = SepiaSecondary,
            divider = SepiaDivider,
            highlightBackground = SepiaHighlight,
            searchMatchBackground = SepiaSearchMatch,
            isDark = false
        )
    }
}

fun ReaderFontFamily.toComposeFontFamily(): FontFamily = when (this) {
    ReaderFontFamily.SERIF -> NewsreaderFontFamily
    ReaderFontFamily.SANS -> InterFontFamily
    ReaderFontFamily.MONO -> JetBrainsMonoFontFamily
}

@Composable
fun isAppDarkTheme(themeMode: AppThemeMode): Boolean = when (themeMode) {
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
}

@Composable
fun FolioTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = isAppDarkTheme(themeMode)
    val colorScheme = if (darkTheme) MonochromeDarkScheme else MonochromeLightScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FolioTypography,
        shapes = FolioShapes,
        content = content
    )
}
