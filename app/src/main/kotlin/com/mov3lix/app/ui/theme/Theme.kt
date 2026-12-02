package com.mov3lix.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.mov3lix.app.data.settings.AppThemeStyle
import com.mov3lix.app.data.settings.ThemeMode

private val LiquidGlassDark = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF002636),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFFA5B4FC),
    secondaryContainer = Color(0xFF2B3049),
    tertiary = Color(0xFFC084FC),
    background = Color(0xFF0B0E17),
    surface = Color(0xFF0B0E17),
    surfaceContainer = Color(0xFF161B28),
    surfaceContainerHigh = Color(0xFF202638)
)

private val LiquidGlassLight = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF4F46E5),
    secondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFF9333EA),
    background = Color(0xFFF0F4FA),
    surface = Color(0xFFF0F4FA),
    surfaceContainer = Color(0xFFE4EBF5),
    surfaceContainerHigh = Color(0xFFFFFFFF)
)

private val OledMidnightDark = darkColorScheme(
    primary = Color(0xFFC084FC),
    onPrimary = Color(0xFF2E004E),
    primaryContainer = Color(0xFF3B0764),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFFA78BFA),
    secondaryContainer = Color(0xFF18181B),
    tertiary = Color(0xFF38BDF8),
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainer = Color(0xFF0C0C0E),
    surfaceContainerHigh = Color(0xFF18181B)
)

private val CrimsonCinemaDark = darkColorScheme(
    primary = Color(0xFFE50914),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF5F0A10),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFFF8A80),
    secondaryContainer = Color(0xFF2B1719),
    tertiary = Color(0xFFFFB74D),
    background = Color(0xFF0E0B0C),
    surface = Color(0xFF0E0B0C),
    surfaceContainer = Color(0xFF1A1416),
    surfaceContainerHigh = Color(0xFF271E21)
)

private val CrimsonCinemaLight = lightColorScheme(
    primary = Color(0xFFC62828),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFCDD2),
    onPrimaryContainer = Color(0xFF410002),
    secondary = Color(0xFF795548),
    secondaryContainer = Color(0xFFEFEBE9),
    tertiary = Color(0xFFEF6C00)
)

private val OceanicFrostDark = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF002538),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF2DD4BF),
    secondaryContainer = Color(0xFF112636),
    tertiary = Color(0xFF818CF8),
    background = Color(0xFF07111C),
    surface = Color(0xFF07111C),
    surfaceContainer = Color(0xFF0E1D2D),
    surfaceContainerHigh = Color(0xFF162A40)
)

private val SunsetAmberDark = darkColorScheme(
    primary = Color(0xFFF59E0B),
    onPrimary = Color(0xFF2A1800),
    primaryContainer = Color(0xFF78350F),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = Color(0xFFFB7185),
    secondaryContainer = Color(0xFF2B1E17),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF140F0B),
    surface = Color(0xFF140F0B),
    surfaceContainer = Color(0xFF211812),
    surfaceContainerHigh = Color(0xFF2E221A)
)

private val FallbackDarkColors = darkColorScheme(
    primary = PurplePrimaryDark,
    onPrimary = OnPurplePrimaryDark,
    primaryContainer = PurpleContainerDark,
    onPrimaryContainer = OnPurpleContainerDark,
    secondary = SecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    background = SurfaceDark,
    surface = SurfaceDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark
)

private val FallbackLightColors = lightColorScheme(
    primary = PurplePrimaryLight,
    onPrimary = OnPurplePrimaryLight,
    primaryContainer = PurpleContainerLight,
    onPrimaryContainer = OnPurpleContainerLight,
    secondary = SecondaryLight,
    secondaryContainer = SecondaryContainerLight
)

@Composable
fun Mov3LixTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.LIQUID_GLASS,
    themeMode: ThemeMode = ThemeMode.DARK,
    glassEffectsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val context = LocalContext.current
    val colorScheme: ColorScheme = when (themeStyle) {
        AppThemeStyle.LIQUID_GLASS -> if (darkTheme) LiquidGlassDark else LiquidGlassLight
        AppThemeStyle.MATERIAL_YOU -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkTheme) FallbackDarkColors else FallbackLightColors
            }
        }
        AppThemeStyle.OLED_MIDNIGHT -> if (darkTheme) OledMidnightDark else FallbackLightColors
        AppThemeStyle.CRIMSON_CINEMA -> if (darkTheme) CrimsonCinemaDark else CrimsonCinemaLight
        AppThemeStyle.OCEANIC_FROST -> if (darkTheme) OceanicFrostDark else LiquidGlassLight
        AppThemeStyle.SUNSET_AMBER -> if (darkTheme) SunsetAmberDark else FallbackLightColors
    }

    val useGlass = glassEffectsEnabled || themeStyle == AppThemeStyle.LIQUID_GLASS

    CompositionLocalProvider(
        LocalGlassConfig provides GlassConfig(enabled = useGlass, isDark = darkTheme)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Mov3LixTypography,
            content = content
        )
    }
}
