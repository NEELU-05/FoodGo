package com.foodgo.app.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = OnCrimsonContainer,
    secondary = SaffronSecondary,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffronContainer,
    background = WarmCreamBackground,
    onBackground = CharcoalInk,
    surface = WarmSurface,
    onSurface = CharcoalInk,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedStone,
    outline = OutlineSand,
    error = NonVegCrimson,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonDark,
    onPrimaryContainer = Color.White,
    secondary = SaffronSecondary,
    onSecondary = Color.Black,
    background = Color(0xFF141214),
    onBackground = Color(0xFFF5EFEA),
    surface = Color(0xFF1C191B),
    onSurface = Color(0xFFF5EFEA),
    surfaceVariant = Color(0xFF2B2527),
    onSurfaceVariant = Color(0xFFCBBFB7),
    outline = Color(0xFF534843),
    error = Color(0xFFFF6B6B),
    onError = Color.Black
)

@Composable
fun FoodGoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FoodGoTypography,
        content = content
    )
}
