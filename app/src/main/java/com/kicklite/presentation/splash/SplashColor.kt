/*
 * YumaPlayer (2026) | Original work by MuwMix / GPL-3.0 License
 * Adapted for Kick Lite (package rename, raster logo slots, Kick colours).
 */

package com.kicklite.presentation.splash

import androidx.compose.ui.graphics.Color

object Fu {
    data class ColorScheme(val r: Int, val g: Int, val b: Int, val coreHex: Long) {
        val color: Color = Color(r, g, b)
        val coreColor: Color = Color(coreHex)
    }

    val ok: ColorScheme = ColorScheme(83, 252, 24, 0xFFD9FFC2)
    val fail: ColorScheme = ColorScheme(255, 120, 110, 0xFFFFDEDB)
}
