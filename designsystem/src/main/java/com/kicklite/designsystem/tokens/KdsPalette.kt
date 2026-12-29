package com.kicklite.designsystem.tokens

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

/**
 * A user-selectable colour theme. Every palette is described by two hues; the full tonal
 * ladder (background, containers, text, outlines) is derived from them so each theme keeps
 * the same dark, calm character as the default forest scheme.
 */
data class KdsPalette(
    val id: String,
    val name: String,
    val hue: Float,
    val accentHue: Float,
    val saturation: Float = 0.5f
)

object KdsPalettes {
    const val DEFAULT_ID = "forest"

    val Forest = KdsPalette("forest", "Forest", 140f, 107f)
    val all: List<KdsPalette> = listOf(
        Forest,
        KdsPalette("ocean", "Ocean", 208f, 190f),
        KdsPalette("violet", "Violet", 265f, 290f),
        KdsPalette("rose", "Rose", 342f, 20f),
        KdsPalette("amber", "Amber", 36f, 50f),
        KdsPalette("mint", "Mint", 165f, 150f),
        KdsPalette("slate", "Slate", 215f, 200f, 0.18f),
        KdsPalette("ember", "Ember", 12f, 28f)
    )

    fun byId(id: String?): KdsPalette = all.firstOrNull { it.id == id } ?: Forest

    /** Dark / light colour scheme for [palette]. [amoled] pushes dark surfaces to true black. */
    fun scheme(palette: KdsPalette, dark: Boolean, amoled: Boolean = false): ColorScheme {
        val base = if (palette.id == Forest.id) forestScheme(dark) else generated(palette, dark)
        return if (dark && amoled) base.pureBlack() else base
    }

    private fun hsl(h: Float, s: Float, l: Float): Color {
        val hue = ((h % 360f) + 360f) % 360f
        val sat = s.coerceIn(0f, 1f)
        val lig = l.coerceIn(0f, 1f)
        val c = (1f - abs(2f * lig - 1f)) * sat
        val x = c * (1f - abs((hue / 60f) % 2f - 1f))
        val m = lig - c / 2f
        val (r, g, b) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(r + m, g + m, b + m)
    }

    private fun generated(p: KdsPalette, dark: Boolean): ColorScheme {
        val h = p.hue
        val s = p.saturation
        val live = KdsColor.Live
        return if (dark) {
            val primary = hsl(h, s * 0.55f, 0.86f)
            val onPrimary = hsl(h, s * 0.6f, 0.08f)
            darkColorScheme(
                primary = primary, onPrimary = onPrimary,
                primaryContainer = hsl(h, s * 0.45f, 0.22f), onPrimaryContainer = primary,
                inversePrimary = hsl(h, s * 0.5f, 0.35f),
                secondary = hsl(h, s * 0.35f, 0.76f), onSecondary = onPrimary,
                secondaryContainer = primary, onSecondaryContainer = onPrimary,
                tertiary = hsl(p.accentHue, 0.9f, 0.58f), onTertiary = hsl(p.accentHue, 0.8f, 0.07f),
                tertiaryContainer = hsl(p.accentHue, 0.6f, 0.2f),
                onTertiaryContainer = hsl(p.accentHue, 0.9f, 0.85f),
                background = hsl(h, s * 0.42f, 0.065f), onBackground = hsl(h, s * 0.25f, 0.9f),
                surface = hsl(h, s * 0.4f, 0.08f), onSurface = hsl(h, s * 0.25f, 0.9f),
                surfaceVariant = hsl(h, s * 0.35f, 0.17f),
                onSurfaceVariant = hsl(h, s * 0.2f, 0.74f),
                surfaceTint = primary,
                inverseSurface = hsl(h, s * 0.2f, 0.9f), inverseOnSurface = hsl(h, s * 0.4f, 0.08f),
                surfaceDim = hsl(h, s * 0.45f, 0.045f), surfaceBright = hsl(h, s * 0.3f, 0.22f),
                surfaceContainerLowest = hsl(h, s * 0.45f, 0.045f),
                surfaceContainerLow = hsl(h, s * 0.4f, 0.085f),
                surfaceContainer = hsl(h, s * 0.38f, 0.115f),
                surfaceContainerHigh = hsl(h, s * 0.36f, 0.15f),
                surfaceContainerHighest = hsl(h, s * 0.34f, 0.185f),
                outline = hsl(h, s * 0.15f, 0.5f), outlineVariant = hsl(h, s * 0.3f, 0.22f),
                error = live, onError = KdsColor.OnLive,
                errorContainer = live, onErrorContainer = KdsColor.OnLive
            )
        } else {
            val primary = hsl(h, s * 0.8f, 0.28f)
            lightColorScheme(
                primary = primary, onPrimary = Color.White,
                primaryContainer = hsl(h, s * 0.6f, 0.88f), onPrimaryContainer = hsl(h, s, 0.1f),
                secondary = hsl(h, s * 0.4f, 0.36f), onSecondary = Color.White,
                secondaryContainer = hsl(h, s * 0.6f, 0.88f), onSecondaryContainer = hsl(h, s, 0.1f),
                tertiary = hsl(p.accentHue, 0.7f, 0.34f), onTertiary = Color.White,
                tertiaryContainer = hsl(p.accentHue, 0.8f, 0.86f),
                onTertiaryContainer = hsl(p.accentHue, 0.9f, 0.1f),
                background = hsl(h, s * 0.35f, 0.965f), onBackground = hsl(h, s * 0.5f, 0.08f),
                surface = hsl(h, s * 0.3f, 0.985f), onSurface = hsl(h, s * 0.5f, 0.08f),
                surfaceVariant = hsl(h, s * 0.3f, 0.91f),
                onSurfaceVariant = hsl(h, s * 0.25f, 0.32f),
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = hsl(h, s * 0.3f, 0.965f),
                surfaceContainer = hsl(h, s * 0.3f, 0.94f),
                surfaceContainerHigh = hsl(h, s * 0.3f, 0.915f),
                surfaceContainerHighest = hsl(h, s * 0.3f, 0.89f),
                outline = hsl(h, s * 0.2f, 0.45f), outlineVariant = hsl(h, s * 0.25f, 0.82f),
                error = Color(0xFFD92D20), onError = Color.White,
                errorContainer = live, onErrorContainer = Color.White
            )
        }
    }

    private fun forestScheme(dark: Boolean): ColorScheme = if (dark) {
        darkColorScheme(
            primary = KdsColor.Sage, onPrimary = KdsColor.OnSage,
            primaryContainer = KdsColor.SageContainer, onPrimaryContainer = KdsColor.Sage,
            inversePrimary = Color(0xFF4A6650),
            secondary = Color(0xFFB9C9B4), onSecondary = Color(0xFF16241D),
            secondaryContainer = KdsColor.Sage, onSecondaryContainer = KdsColor.OnSage,
            tertiary = KdsColor.Brand, onTertiary = KdsColor.OnSage,
            tertiaryContainer = Color(0xFF1F4A1B), onTertiaryContainer = Color(0xFFB8FFA0),
            background = KdsColor.DarkBackground, onBackground = KdsColor.DarkText,
            surface = KdsColor.DarkSurfaceLow, onSurface = KdsColor.DarkText,
            surfaceVariant = KdsColor.DarkSurfaceHigh, onSurfaceVariant = KdsColor.DarkTextMuted,
            surfaceTint = KdsColor.Sage,
            inverseSurface = KdsColor.DarkText, inverseOnSurface = KdsColor.DarkBackground,
            surfaceDim = KdsColor.DarkSurfaceLowest, surfaceBright = Color(0xFF223A24),
            surfaceContainerLowest = KdsColor.DarkSurfaceLowest,
            surfaceContainerLow = KdsColor.DarkSurfaceLow,
            surfaceContainer = KdsColor.DarkSurface,
            surfaceContainerHigh = KdsColor.DarkSurfaceHigh,
            surfaceContainerHighest = KdsColor.DarkSurfaceHighest,
            outline = KdsColor.DarkOutline, outlineVariant = KdsColor.DarkOutlineVariant,
            scrim = Color.Black,
            error = KdsColor.Live, onError = KdsColor.OnLive,
            errorContainer = KdsColor.Live, onErrorContainer = KdsColor.OnLive
        )
    } else {
        lightColorScheme(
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
    }

    private fun ColorScheme.pureBlack(): ColorScheme = copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0A0A0A),
        surfaceContainer = Color(0xFF111111),
        surfaceContainerHigh = Color(0xFF181818),
        surfaceContainerHighest = Color(0xFF202020)
    )
}
