@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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

/**
 * Dark forest/emerald scheme.
 *
 * Tonal ladder:  background #0D1512 -> container #17221E -> containerHigh #21302B.
 * Sage #DCE6D5 is the active accent (primary + secondaryContainer) and always carries
 * near-black content (#0D1512) for >10:1 contrast. LIVE uses #FF3B30 with white content.
 */
private val DarkScheme = darkColorScheme(
    primary = KdsColor.Sage,
    onPrimary = KdsColor.OnSage,
    primaryContainer = KdsColor.SageContainer,
    onPrimaryContainer = KdsColor.Sage,
    inversePrimary = Color(0xFF4A6650),

    secondary = Color(0xFFB9C9B4),
    onSecondary = Color(0xFF16241D),
    secondaryContainer = KdsColor.Sage,
    onSecondaryContainer = KdsColor.OnSage,

    tertiary = KdsColor.Brand,
    onTertiary = KdsColor.OnSage,
    tertiaryContainer = Color(0xFF1F4A1B),
    onTertiaryContainer = Color(0xFFB8FFA0),

    background = KdsColor.DarkBackground,
    onBackground = KdsColor.DarkText,

    surface = KdsColor.DarkSurfaceLow,
    onSurface = KdsColor.DarkText,
    surfaceVariant = KdsColor.DarkSurfaceHigh,
    onSurfaceVariant = KdsColor.DarkTextMuted,
    surfaceTint = KdsColor.Sage,
    inverseSurface = KdsColor.DarkText,
    inverseOnSurface = KdsColor.DarkBackground,

    surfaceDim = KdsColor.DarkSurfaceLowest,
    surfaceBright = Color(0xFF2E403A),
    surfaceContainerLowest = KdsColor.DarkSurfaceLowest,
    surfaceContainerLow = KdsColor.DarkSurfaceLow,
    surfaceContainer = KdsColor.DarkSurface,
    surfaceContainerHigh = KdsColor.DarkSurfaceHigh,
    surfaceContainerHighest = KdsColor.DarkSurfaceHighest,

    outline = KdsColor.DarkOutline,
    outlineVariant = KdsColor.DarkOutlineVariant,
    scrim = Color.Black,

    error = KdsColor.Live,
    onError = KdsColor.OnLive,
    errorContainer = KdsColor.Live,
    onErrorContainer = KdsColor.OnLive
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF31583B), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6D5), onPrimaryContainer = KdsColor.DarkBackground,
    secondary = Color(0xFF536B56), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE6D5), onSecondaryContainer = KdsColor.DarkBackground,
    tertiary = Color(0xFF2E7D1E), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC9F5B8), onTertiaryContainer = Color(0xFF0A2A05),
    background = KdsColor.LightBackground, onBackground = KdsColor.LightText,
    surface = KdsColor.LightSurface, onSurface = KdsColor.LightText,
    surfaceVariant = KdsColor.LightSurfaceVariant, onSurfaceVariant = KdsColor.LightTextMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F9F5),
    surfaceContainer = Color(0xFFEDF1EA),
    surfaceContainerHigh = Color(0xFFE3EAE0),
    surfaceContainerHighest = Color(0xFFD9E2D6),
    outline = Color(0xFF6E7F6C), outlineVariant = Color(0xFFD0DACD),
    error = Color(0xFFD92D20), onError = Color.White,
    errorContainer = KdsColor.Live, onErrorContainer = Color.White
)

/** Material 3 Expressive shape scale (28dp extraLarge, 32dp extraLargeIncreased). */
private val KdsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    largeIncreased = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(32.dp),
    extraExtraLarge = RoundedCornerShape(48.dp)
)

@Composable
fun KickDesignSystemTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = KdsShapes,
        typography = KdsTypography.material,
        content = content
    )
}
