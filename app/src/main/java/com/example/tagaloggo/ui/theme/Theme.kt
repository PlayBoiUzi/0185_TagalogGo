package com.example.tagaloggo.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * Mode tema tampilan sesuai SRS REQ-59 ('light', 'dark', 'system').
 */
enum class ThemeMode(val storageValue: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromStorage(value: String?): ThemeMode {
            return entries.firstOrNull { it.storageValue == value } ?: SYSTEM
        }
    }
}

private val DarkColorScheme = darkColorScheme(
    primary = RoyalBlueDark,
    onPrimary = OnRoyalBlueDark,
    primaryContainer = RoyalBlueContainerDark,
    onPrimaryContainer = OnRoyalBlueContainerDark,
    secondary = TealSecondaryDark,
    onSecondary = OnTealSecondaryDark,
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = OnTealContainerDark,
    tertiary = SunGoldTertiaryDark,
    onTertiary = OnSunGoldTertiaryDark,
    tertiaryContainer = SunGoldContainerDark,
    onTertiaryContainer = OnSunGoldContainerDark,
    background = BackgroundDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onBackground = OnSurfaceDark,
    onSurface = OnSurfaceDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    error = EmergencyRedDark,
    errorContainer = EmergencyContainerDark,
    onErrorContainer = OnEmergencyContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlueLight,
    onPrimary = OnRoyalBlueLight,
    primaryContainer = RoyalBlueContainerLight,
    onPrimaryContainer = OnRoyalBlueContainerLight,
    secondary = TealSecondaryLight,
    onSecondary = OnTealSecondaryLight,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = OnTealContainerLight,
    tertiary = SunGoldTertiaryLight,
    onTertiary = OnSunGoldTertiaryLight,
    tertiaryContainer = SunGoldContainerLight,
    onTertiaryContainer = OnSunGoldContainerLight,
    background = BackgroundLight,
    surface = SurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onBackground = OnSurfaceLight,
    onSurface = OnSurfaceLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    error = EmergencyRedLight,
    errorContainer = EmergencyContainerLight,
    onErrorContainer = OnEmergencyContainerLight
)

@Composable
fun TagalogGoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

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
        typography = Typography,
        content = content
    )
}
