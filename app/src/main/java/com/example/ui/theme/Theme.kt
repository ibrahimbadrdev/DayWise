package com.example.ui.theme

import android.app.Activity
import android.content.res.Configuration
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import java.util.Locale

@Immutable
data class DayWiseColors(
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val cardBorder: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val heroText: Color,
    val heroSubtleText: Color,
    val heroTrack: Color,
    val chartPalette: List<Color>,
    val isDark: Boolean
)

private val LightDayWiseColors = DayWiseColors(
    warning = WarningLight,
    warningContainer = WarningContainerLight,
    onWarningContainer = OnWarningContainerLight,
    cardBorder = LightOutlineVariant,
    heroGradientStart = TealPrimary,
    heroGradientEnd = TealPrimaryDeep,
    heroText = Color(0xFFFFFFFF),
    heroSubtleText = Color(0xFFD5F5F0),
    heroTrack = Color(0x3DFFFFFF),
    chartPalette = ChartPaletteLight,
    isDark = false
)

private val DarkDayWiseColors = DayWiseColors(
    warning = WarningDark,
    warningContainer = WarningContainerDark,
    onWarningContainer = OnWarningContainerDark,
    cardBorder = DarkOutlineVariant,
    heroGradientStart = Color(0xFF134E4A),
    heroGradientEnd = Color(0xFF0A2E2B),
    heroText = Color(0xFFF0FDFA),
    heroSubtleText = Color(0xFF99F6E4),
    heroTrack = Color(0x33FFFFFF),
    chartPalette = ChartPaletteDark,
    isDark = true
)

val LocalDayWiseColors = staticCompositionLocalOf { LightDayWiseColors }

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = TealOnPrimaryContainer,
    secondary = TealPrimaryBright,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = LightSurfaceContainerHigh,
    onSecondaryContainer = TealOnPrimaryContainer,
    tertiary = TealPrimaryDeep,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightOutlineVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = DarkTealOnPrimary,
    primaryContainer = DarkTealPrimaryContainer,
    onPrimaryContainer = DarkTealOnPrimaryContainer,
    secondary = TealPrimaryBright,
    onSecondary = DarkTealOnPrimary,
    secondaryContainer = DarkSurfaceContainerHigh,
    onSecondaryContainer = DarkTealOnPrimaryContainer,
    tertiary = TealPrimaryBright,
    onTertiary = DarkTealOnPrimary,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkOutlineVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorDark,
    onError = Color(0xFF450A0A),
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

val DayWiseShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DayWiseTheme(
    darkTheme: Boolean,
    languageCode: String,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkDayWiseColors else LightDayWiseColors
    val typography = remember(languageCode) { dayWiseTypography(languageCode) }

    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val locale = remember(languageCode) { Locale.forLanguageTag(languageCode) }
    val localizedConfig = remember(baseConfig, locale) {
        Configuration(baseConfig).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }
    val localizedContext = remember(baseContext, localizedConfig) {
        baseContext.createConfigurationContext(localizedConfig)
    }
    val layoutDirection = if (languageCode == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalLayoutDirection provides layoutDirection,
        LocalDayWiseColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = DayWiseShapes,
            content = content
        )
    }
}

object DayWiseThemeExtras {
    val colors: DayWiseColors
        @Composable get() = LocalDayWiseColors.current
}
