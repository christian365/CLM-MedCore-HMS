package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = SkyDeep,
    onPrimary = Color.White,
    primaryContainer = SkyMistSoft,
    onPrimaryContainer = Color(0xFF082F49),
    secondary = SkyPrimary,
    onSecondary = Color.White,
    secondaryContainer = SkyContainerSoft,
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = SkyCerulean,
    onTertiary = Color.White,
    tertiaryContainer = SkyMistSoft,
    onTertiaryContainer = Color(0xFF075985),
    background = SkyMistBackground,
    onBackground = Color(0xFF0B253B),
    surface = CrispSurface,
    onSurface = Color(0xFF0B253B),
    surfaceVariant = SoftSkyContainer,
    onSurfaceVariant = Color(0xFF3E5C76),
    outline = OutlineSky,
    error = ClinicalCritical,
    onError = Color.White,
    errorContainer = ClinicalCriticalContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = SkyLightBright,
    onPrimary = Color(0xFF06283D),
    primaryContainer = Color(0xFF0E4A73),
    onPrimaryContainer = SkyMistSoft,
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF133B5C),
    onSecondaryContainer = SkyMistSoft,
    tertiary = SkyCerulean,
    onTertiary = Color(0xFF06283D),
    background = DarkSkyBackground,
    onBackground = Color(0xFFE6F3FC),
    surface = DarkSkySurface,
    onSurface = Color(0xFFE6F3FC),
    surfaceVariant = DarkSkySurfaceElevated,
    onSurfaceVariant = Color(0xFF9AC2DC),
    outline = DarkSkyOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

@Composable
fun MedCoreHmsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
