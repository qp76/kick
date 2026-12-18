/*
 * YumaPlayer (2026) | Original work by MuwMix / GPL-3.0 License
 * Adapted for Kick Lite (package rename, raster logo slots, Kick colours).
 */

package com.kicklite.presentation.splash

sealed interface SplashPhase {
    data object Dust : SplashPhase
    data object Gather : SplashPhase
    data object Ignite : SplashPhase
    data object Burst : SplashPhase
    data object Idle : SplashPhase
    data object Transit : SplashPhase
    data object Success : SplashPhase
    data object Error : SplashPhase
}
