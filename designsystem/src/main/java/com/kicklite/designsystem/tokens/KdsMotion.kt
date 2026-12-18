package com.kicklite.designsystem.tokens

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

/**
 * Motion tokens.
 *
 * The theme installs `MotionScheme.expressive()`, which Material components use on their own.
 * For our custom surfaces (nav pill, chips, overlays, press states) we use the same family of
 * springs, tuned slightly bouncier so layout and shape changes feel organic.
 */
object KdsMotion {
    /** Bouncy spatial spring: movement, size and shape. */
    const val SpatialDamping = 0.7f
    const val SpatialStiffness = Spring.StiffnessMediumLow

    /** Effects spring: opacity and colour. Never overshoots. */
    const val EffectsDamping = 1f
    const val EffectsStiffness = Spring.StiffnessMedium

    /** Press feedback is snappier than a layout transition. */
    const val PressDamping = 0.6f
    const val PressStiffness = Spring.StiffnessMedium
    const val PressedScale = 0.96f

    fun <T> spatial(): FiniteAnimationSpec<T> = spring(SpatialDamping, SpatialStiffness)
    fun <T> effects(): FiniteAnimationSpec<T> = spring(EffectsDamping, EffectsStiffness)
    fun <T> press(): FiniteAnimationSpec<T> = spring(PressDamping, PressStiffness)
}
