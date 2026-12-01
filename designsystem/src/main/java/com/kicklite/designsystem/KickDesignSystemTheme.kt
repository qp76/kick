package com.kicklite.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kicklite.designsystem.tokens.KdsColor
import com.kicklite.designsystem.tokens.KdsTypography

private val DarkScheme = darkColorScheme(
    primary = KdsColor.Brand, onPrimary = KdsColor.DarkBackground,
    primaryContainer = KdsColor.SageContainer, onPrimaryContainer = KdsColor.DarkText,
    secondary = KdsColor.Sage, onSecondary = KdsColor.DarkBackground,
    secondaryContainer = KdsColor.DarkSurfaceHigh, onSecondaryContainer = KdsColor.DarkText,
    tertiary = KdsColor.Brand, onTertiary = KdsColor.DarkBackground,
    background = KdsColor.DarkBackground, onBackground = KdsColor.DarkText,
    surface = KdsColor.DarkSurface, onSurface = KdsColor.DarkText,
    surfaceVariant = KdsColor.DarkSurfaceHigh, onSurfaceVariant = KdsColor.DarkTextMuted,
    surfaceContainerLowest = KdsColor.DarkBackground,
    surfaceContainerLow = KdsColor.DarkSurfaceLow,
    surfaceContainer = KdsColor.DarkSurface,
    surfaceContainerHigh = KdsColor.DarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF26372F),
    outline = KdsColor.DarkOutline, outlineVariant = Color(0xFF2B4035),
    error = KdsColor.Live, onError = Color.White
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF31583B), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6D5), onPrimaryContainer = KdsColor.DarkBackground,
    secondary = Color(0xFF536B56), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E9DC), onSecondaryContainer = KdsColor.DarkBackground,
    tertiary = KdsColor.BrandContainer, onTertiary = Color.White,
    background = KdsColor.LightBackground, onBackground = KdsColor.LightText,
    surface = KdsColor.LightSurface, onSurface = KdsColor.LightText,
    surfaceVariant = KdsColor.LightSurfaceVariant, onSurfaceVariant = KdsColor.LightTextMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F9F5),
    surfaceContainer = KdsColor.LightSurfaceVariant,
    surfaceContainerHigh = Color(0xFFDDE6DA),
    surfaceContainerHighest = Color(0xFFD2DDD0),
    outline = Color(0xFF8A9A87), outlineVariant = Color(0xFFD5DED2),
    error = KdsColor.Live, onError = Color.White
)

@Composable
fun KickDesignSystemTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        motionScheme = MotionScheme.expressive(),
        typography = KdsTypography.material,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(28.dp)
        ),
        content = content
    )
}
