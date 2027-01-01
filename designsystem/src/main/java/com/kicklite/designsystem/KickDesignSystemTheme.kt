@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.os.Build
import com.kicklite.designsystem.tokens.KdsPalettes
import com.kicklite.designsystem.tokens.KdsTypography

/** Material 3 Expressive shape scale (28dp extraLarge, 32dp extraLargeIncreased), scaled by the Card corners setting. */
private fun kdsShapes(scale: Float) = Shapes(
    extraSmall = RoundedCornerShape((8 * scale).dp),
    small = RoundedCornerShape((12 * scale).dp),
    medium = RoundedCornerShape((16 * scale).dp),
    large = RoundedCornerShape((24 * scale).dp),
    largeIncreased = RoundedCornerShape((28 * scale).dp),
    extraLarge = RoundedCornerShape((28 * scale).dp),
    extraLargeIncreased = RoundedCornerShape((32 * scale).dp),
    extraExtraLarge = RoundedCornerShape((48 * scale).dp)
)

/** Lerps the scheme colours the UI actually reads, so switching palettes cross-fades. */
@Composable
private fun animatedScheme(target: ColorScheme): ColorScheme {
    val progress = remember { Animatable(1f) }
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    LaunchedEffect(target) {
        if (target != to) {
            from = lerpScheme(from, to, progress.value)
            to = target
            progress.snapTo(0f)
            progress.animateTo(1f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessLow))
        }
    }
    return if (progress.value >= 1f) to else lerpScheme(from, to, progress.value)
}

private fun lerpScheme(a: ColorScheme, b: ColorScheme, f: Float): ColorScheme = b.copy(
    primary = lerp(a.primary, b.primary, f),
    onPrimary = lerp(a.onPrimary, b.onPrimary, f),
    primaryContainer = lerp(a.primaryContainer, b.primaryContainer, f),
    onPrimaryContainer = lerp(a.onPrimaryContainer, b.onPrimaryContainer, f),
    secondary = lerp(a.secondary, b.secondary, f),
    secondaryContainer = lerp(a.secondaryContainer, b.secondaryContainer, f),
    onSecondaryContainer = lerp(a.onSecondaryContainer, b.onSecondaryContainer, f),
    tertiary = lerp(a.tertiary, b.tertiary, f),
    onTertiary = lerp(a.onTertiary, b.onTertiary, f),
    tertiaryContainer = lerp(a.tertiaryContainer, b.tertiaryContainer, f),
    onTertiaryContainer = lerp(a.onTertiaryContainer, b.onTertiaryContainer, f),
    background = lerp(a.background, b.background, f),
    onBackground = lerp(a.onBackground, b.onBackground, f),
    surface = lerp(a.surface, b.surface, f),
    onSurface = lerp(a.onSurface, b.onSurface, f),
    surfaceVariant = lerp(a.surfaceVariant, b.surfaceVariant, f),
    onSurfaceVariant = lerp(a.onSurfaceVariant, b.onSurfaceVariant, f),
    surfaceTint = lerp(a.surfaceTint, b.surfaceTint, f),
    surfaceContainerLowest = lerp(a.surfaceContainerLowest, b.surfaceContainerLowest, f),
    surfaceContainerLow = lerp(a.surfaceContainerLow, b.surfaceContainerLow, f),
    surfaceContainer = lerp(a.surfaceContainer, b.surfaceContainer, f),
    surfaceContainerHigh = lerp(a.surfaceContainerHigh, b.surfaceContainerHigh, f),
    surfaceContainerHighest = lerp(a.surfaceContainerHighest, b.surfaceContainerHighest, f),
    outline = lerp(a.outline, b.outline, f),
    outlineVariant = lerp(a.outlineVariant, b.outlineVariant, f)
)

@Composable
fun KickDesignSystemTheme(
    darkTheme: Boolean,
    paletteId: String = KdsPalettes.DEFAULT_ID,
    dynamicColor: Boolean = false,
    amoled: Boolean = false,
    shapeScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val target = remember(darkTheme, paletteId, dynamicColor, amoled) {
    if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dyn = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (darkTheme && amoled) {
            dyn.copy(background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black)
        } else dyn
    } else {
        KdsPalettes.scheme(KdsPalettes.byId(paletteId), darkTheme, amoled)
    }
    }
    MaterialExpressiveTheme(
        colorScheme = animatedScheme(target),
        motionScheme = MotionScheme.expressive(),
        shapes = remember(shapeScale) { kdsShapes(shapeScale) },
        typography = KdsTypography.material,
        content = content
    )
}
