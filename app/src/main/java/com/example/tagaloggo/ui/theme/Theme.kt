package com.example.tagaloggo.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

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
    primary = DuoGreenDark,
    onPrimary = OnDuoGreenDark,
    primaryContainer = DuoGreenContainerDark,
    onPrimaryContainer = DuoGreenSoft,
    secondary = DuoSkyBlueDark,
    onSecondary = OnDuoSkyBlueDark,
    secondaryContainer = DuoSkyBlueContainerDark,
    onSecondaryContainer = DuoSkyBlueSoft,
    tertiary = DuoGoldDark,
    onTertiary = OnDuoGoldDark,
    tertiaryContainer = DuoGoldContainerDark,
    onTertiaryContainer = DuoGoldSoft,
    background = CanvasDark,
    surface = CardDark,
    surfaceVariant = CardVariantDark,
    onBackground = InkLight,
    onSurface = InkLight,
    onSurfaceVariant = InkMutedDark,
    outline = OutlineDark,
    outlineVariant = OutlineDark.copy(alpha = 0.6f),
    error = EmergencyRedDark,
    onError = Color(0xFF410002),
    errorContainer = EmergencyContainerDark,
    onErrorContainer = OnEmergencyContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = DuoGreen,
    onPrimary = Color.White,
    primaryContainer = DuoGreenSoft,
    onPrimaryContainer = OnDuoGreenSoft,
    secondary = DuoSkyBlue,
    onSecondary = Color.White,
    secondaryContainer = DuoSkyBlueSoft,
    onSecondaryContainer = OnDuoSkyBlueSoft,
    tertiary = DuoGold,
    onTertiary = Color.White,
    tertiaryContainer = DuoGoldSoft,
    onTertiaryContainer = OnDuoGoldSoft,
    background = CanvasLight,
    surface = CardLight,
    surfaceVariant = CardVariantLight,
    onBackground = InkDark,
    onSurface = InkDark,
    onSurfaceVariant = InkMutedLight,
    outline = OutlineLight,
    outlineVariant = OutlineLight.copy(alpha = 0.7f),
    error = DuoCardinalRed,
    onError = Color.White,
    errorContainer = DuoCardinalSoft,
    onErrorContainer = OnDuoCardinalSoft
)

@Composable
fun TagalogGoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
