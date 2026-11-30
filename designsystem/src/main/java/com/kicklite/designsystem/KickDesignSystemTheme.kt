package com.kicklite.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.kicklite.designsystem.tokens.KdsColor
import com.kicklite.designsystem.tokens.KdsShape
import com.kicklite.designsystem.tokens.KdsTypography

private val DarkScheme = darkColorScheme(
    primary = KdsColor.Brand,
    onPrimary = Color(0xFF111318),
    primaryContainer = KdsColor.BrandContainer,
    onPrimaryContainer = Color(0xFFE4E8DD),
    secondary = KdsColor.BrandPressed,
    onSecondary = Color.Black,
    tertiary = KdsColor.Live,
    background = KdsColor.DarkBackground,
    onBackground = KdsColor.DarkText,
    surface = KdsColor.DarkSurface,
    onSurface = KdsColor.DarkText,
    surfaceVariant = KdsColor.DarkSurfaceElevated,
    onSurfaceVariant = KdsColor.DarkTextMuted,
    outline = KdsColor.DarkOutline,
    error = KdsColor.Live
)

private val LightScheme = lightColorScheme(
    primary = KdsColor.BrandContainer,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8D3BD),
    onPrimaryContainer = Color(0xFF111318),
    secondary = KdsColor.BrandPressed,
    onSecondary = Color.Black,
    tertiary = KdsColor.Live,
    background = KdsColor.LightBackground,
    onBackground = KdsColor.LightText,
    surface = KdsColor.LightSurface,
    onSurface = KdsColor.LightText,
    surfaceVariant = KdsColor.LightSurfaceVariant,
    onSurfaceVariant = KdsColor.LightTextMuted,
    error = KdsColor.Live
)

/** Shared theme entry point for Kick Lite. */
@Composable
fun KickDesignSystemTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = KdsTypography.material,
        shapes = KdsShape.material,
        content = content
    )
}
