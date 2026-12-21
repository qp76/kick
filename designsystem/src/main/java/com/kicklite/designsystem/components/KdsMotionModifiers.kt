package com.kicklite.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import com.kicklite.designsystem.tokens.KdsMotion

/**
 * Spring press feedback: the element squeezes slightly while pressed and bounces back on release.
 * The scale is read inside graphicsLayer so presses never trigger recomposition.
 */
@Composable
fun Modifier.kdsPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = KdsMotion.PressedScale
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = KdsMotion.press(),
        label = "kds-press-scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Clickable [Surface] with ripple and spring press scale. */
@Composable
fun KdsPressableSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    border: BorderStroke? = null,
    pressedScale: Float = 0.975f,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val glass = LocalLiquidGlass.current && color.alpha > 0f
    Surface(
        onClick = onClick,
        modifier = modifier.kdsPressScale(interactionSource, pressedScale)
            .let { if (glass) it.liquidGlass(shape, color, elevated = false, alpha = 0.55f) else it },
        shape = shape,
        color = if (glass) Color.Transparent else color,
        contentColor = contentColor,
        border = if (glass) null else border,
        interactionSource = interactionSource,
        content = content
    )
}
