package com.kicklite.designsystem.tokens

import androidx.compose.ui.graphics.Color

/**
 * Kick Lite palette: deep forest/emerald surfaces with a soft sage accent.
 * The neon Kick green ([Brand]) is kept only as a small tertiary spark (live pulse, waves).
 */
object KdsColor {
    // Accents
    val Brand = Color(0xFF53FC18)
    val BrandPressed = Color(0xFF3BCB12)
    val BrandContainer = Color(0xFF233B30)
    val Sage = Color(0xFFDCE6D5)            // primary / secondaryContainer accent
    val SageContainer = Color(0xFF2B4035)
    val OnSage = Color(0xFF0D1512)
    val OnBrandContainer = Color(0xFFE1E8DC)

    // Dark forest surfaces (tonal ladder)
    val DarkBackground = Color(0xFF0D1512)
    val DarkSurfaceLowest = Color(0xFF09100D)
    val DarkSurfaceLow = Color(0xFF121C18)
    val DarkSurface = Color(0xFF17221E)          // surfaceContainer
    val DarkSurfaceElevated = Color(0xFF1C2925)
    val DarkSurfaceHigh = Color(0xFF21302B)      // surfaceContainerHigh
    val DarkSurfaceHighest = Color(0xFF293A34)
    val DarkOutline = Color(0xFF6F8176)
    val DarkOutlineVariant = Color(0xFF2B4035)
    val DarkText = Color(0xFFE6EDE2)
    val DarkTextMuted = Color(0xFFB4C1AE)

    // Light fallback
    val LightBackground = Color(0xFFF4F6F1)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFE8EDE5)
    val LightText = Color(0xFF101C18)
    val LightTextMuted = Color(0xFF536354)

    // Status
    val Live = Color(0xFFFF3B30)
    val OnLive = Color(0xFFFFFFFF)
    val Success = Color(0xFF71866B)
    val Warning = Color(0xFFE0B45A)
}
