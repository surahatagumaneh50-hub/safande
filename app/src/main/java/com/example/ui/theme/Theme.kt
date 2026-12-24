package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.models.AppThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = SgSkyBlue,
    onPrimary = SgDarkNavy,
    primaryContainer = SgSkyBlueDarkContainer,
    onPrimaryContainer = SgSkyBlueSoft,
    secondary = SgDeepPink,
    onSecondary = SgWhite,
    secondaryContainer = SgDeepPinkDarkContainer,
    onSecondaryContainer = SgDeepPinkSoft,
    tertiary = SgSkyBlue,
    onTertiary = SgDarkNavy,
    background = SgDarkNavy,
    onBackground = SgWhite,
    surface = SgNavyElevated,
    onSurface = SgWhite,
    surfaceVariant = SgNavyCard,
    onSurfaceVariant = SgMutedDarkText,
    surfaceContainerLowest = SgDeepestNavy,
    surfaceContainerLow = SgDarkNavy,
    surfaceContainer = SgNavyElevated,
    surfaceContainerHigh = SgNavyCard,
    surfaceContainerHighest = Color(0xFF23324D),
    outline = SgNavyBorder,
    outlineVariant = Color(0xFF1F2B40),
    error = Color(0xFFFB7185),
    onError = SgDarkNavy
)

private val LightColorScheme = lightColorScheme(
    primary = SgSkyBlueDeep,
    onPrimary = SgWhite,
    primaryContainer = SgSkyBlueSoft,
    onPrimaryContainer = SgDarkNavy,
    secondary = SgDeepPink,
    onSecondary = SgWhite,
    secondaryContainer = SgDeepPinkSoft,
    onSecondaryContainer = Color(0xFF830C4C),
    tertiary = SgSkyBlue,
    onTertiary = SgDarkNavy,
    background = SgLightBackground,
    onBackground = SgDarkNavy,
    surface = SgWhite,
    onSurface = SgDarkNavy,
    surfaceVariant = SgLightSurfaceVariant,
    onSurfaceVariant = SgSlateText,
    surfaceContainerLowest = SgWhite,
    surfaceContainerLow = SgLightBackground,
    surfaceContainer = SgWhite,
    surfaceContainerHigh = SgLightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE2EBF4),
    outline = SgLightBorder,
    outlineVariant = Color(0xFFE6EEF6),
    error = Color(0xFFE11D48),
    onError = SgWhite
)

val SoninkeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SoninkeTextTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SoninkeTypography,
        shapes = SoninkeShapes,
        content = content
    )
}
