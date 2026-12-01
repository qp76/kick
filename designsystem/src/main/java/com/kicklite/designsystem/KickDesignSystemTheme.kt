package com.kicklite.designsystem

import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.kicklite.designsystem.tokens.KdsColor
import com.kicklite.designsystem.tokens.KdsShape
import com.kicklite.designsystem.tokens.KdsTypography

private val DarkScheme = darkColorScheme(
    primary = KdsColor.Brand,
    onPrimary = KdsColor.DarkBackground,
    primaryContainer = KdsColor.BrandContainer,
    onPrimaryContainer = KdsColor.OnBrandContainer,
    secondary = KdsColor.BrandPressed,
    onSecondary = Color.White,
    secondaryContainer = KdsColor.DarkSurfaceHigh,
    onSecondaryContainer = KdsColor.DarkText,
    tertiary = KdsColor.Brand,
    onTertiary = KdsColor.DarkBackground,
    background = KdsColor.DarkBackground,
    onBackground = KdsColor.DarkText,
    surface = KdsColor.DarkSurface,
    onSurface = KdsColor.DarkText,
    surfaceVariant = KdsColor.DarkSurfaceElevated,
    onSurfaceVariant = KdsColor.DarkTextMuted,
    outline = KdsColor.DarkOutline,
    outlineVariant = Color(0xFF2B4035),
    error = KdsColor.Live,
    onError = Color.White
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF3F5D48),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7D8),
    onPrimaryContainer = KdsColor.DarkBackground,
    secondary = KdsColor.BrandPressed,
    onSecondary = Color.White,
    secondaryContainer = KdsColor.LightSurfaceVariant,
    onSecondaryContainer = KdsColor.DarkBackground,
    tertiary = KdsColor.BrandContainer,
    onTertiary = Color.White,
    background = KdsColor.LightBackground,
    onBackground = KdsColor.LightText,
    surface = KdsColor.LightSurface,
    onSurface = KdsColor.LightText,
    surfaceVariant = KdsColor.LightSurfaceVariant,
    onSurfaceVariant = KdsColor.LightTextMuted,
    outline = Color(0xFF8A9A87),
    outlineVariant = Color(0xFFD5DED2),
    error = KdsColor.Live,
    onError = Color.White
)

/** Kick Lite's branded Material 3 Expressive system: expressive motion, shape scale and type. */
@Composable
fun KickDesignSystemTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialExpressiveTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        motionScheme = MotionScheme.expressive(),
        typography = KdsTypography.material,
        shapes = KdsShape.material,
        content = content
    )
}
