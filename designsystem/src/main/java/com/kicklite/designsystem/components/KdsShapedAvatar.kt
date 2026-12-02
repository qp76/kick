@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.designsystem.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.kicklite.designsystem.tokens.KdsMotion

/**
 * Creator avatar framed by a Material expressive shape instead of a plain circle.
 *
 * Offline  -> calm [idleShape] (Squircle).
 * Live     -> the frame morphs (bouncy spring) into [liveShape] (7-sided cookie), gains a live ring
 *             and breathes gently so live creators stand out in a list of avatars.
 */
@Composable
fun KdsShapedAvatar(
    isLive: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    idleShape: RoundedPolygon = MaterialShapes.Squircle,
    liveShape: RoundedPolygon = MaterialShapes.Cookie7Sided,
    ringColor: Color = MaterialTheme.colorScheme.errorContainer,
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    content: @Composable BoxScope.() -> Unit
) {
    val morph = remember(idleShape, liveShape) { Morph(idleShape, liveShape) }
    val progress by animateFloatAsState(
        targetValue = if (isLive) 1f else 0f,
        animationSpec = KdsMotion.spatial(),
        label = "avatar-morph"
    )
    val inset by animateDpAsState(
        targetValue = if (isLive) 3.dp else 0.dp,
        animationSpec = KdsMotion.spatial(),
        label = "avatar-inset"
    )
    val breathe = if (isLive) {
        val t = rememberInfiniteTransition(label = "avatar-breathe")
        t.animateFloat(
            initialValue = 1f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "breathe"
        ).value
    } else 1f

    val shape: Shape = morph.toShape(progress.coerceIn(-0.2f, 1.2f))
    val ring = if (isLive) Modifier.border(2.dp, ringColor, shape) else Modifier

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = breathe
                scaleY = breathe
            }
            .then(ring),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(inset)
                .size(size - inset * 2)
                .clip(shape)
                .background(placeholderColor),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/** Icon inside an expressive shaped badge (as in the settings rows). */
@Composable
fun KdsShapedIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    polygon: RoundedPolygon = MaterialShapes.Cookie9Sided,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(polygon.toShape())
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(size * 0.46f))
    }
}
