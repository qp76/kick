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
    onPrimary = Color.Black,
    primaryContainer = KdsColor.BrandContainer,
    onPrimaryContainer = Color.White,
    secondary = KdsColor.BrandPressed,
    onSecondary = Color.Black,
    tertiary = Color.White,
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
    primary = Color(0xFF171717),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAEAEA),
    onPrimaryContainer = Color(0xFF111111),
    secondary = Color(0xFF555555),
    onSecondary = Color.White,
    tertiary = Color(0xFF333333),
    background = KdsColor.LightBackground,
    onBackground = KdsColor.LightText,
    surface = KdsColor.LightSurface,
    onSurface = KdsColor.LightText,
    surfaceVariant = KdsColor.LightSurfaceVariant,
    onSurfaceVariant = KdsColor.LightTextMuted,
    outline = Color(0xFFCCCCCC),
    error = KdsColor.Live
)

/** Shared monochrome theme entry point for Kick Lite. */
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
