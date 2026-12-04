@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.designsystem.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A dot with a soft expanding halo: the "this is live right now" signal. */
@Composable
fun KdsPulsingDot(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    size: Dp = 7.dp
) {
    val transition = rememberInfiniteTransition(label = "live-pulse")
    val halo by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "halo"
    )
    Box(modifier.size(size * 2.2f), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    val s = 1f + halo * 1.2f
                    scaleX = s
                    scaleY = s
                    alpha = (1f - halo) * 0.55f
                }
                .background(color, CircleShape)
        )
        Box(Modifier.size(size).background(color, CircleShape))
    }
}

/** Solid LIVE pill: errorContainer (#FF3B30) with white content and a pulsing dot. */
@Composable
fun KdsLiveBadge(
    label: String = "LIVE",
    modifier: Modifier = Modifier,
    pulse: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (pulse) KdsPulsingDot(color = MaterialTheme.colorScheme.onErrorContainer, size = 6.dp)
        else Box(Modifier.padding(6.dp).size(6.dp).background(MaterialTheme.colorScheme.onErrorContainer, CircleShape))
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.labelMediumEmphasized
        )
    }
}

/** Translucent viewer-count pill. */
@Composable
fun KdsViewerPill(
    text: String,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = CircleShape
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Black.copy(alpha = 0.62f),
        contentColor = Color.White
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
    }
}

/**
 * LIVE + viewer count as two *connected* pills: outer ends are fully round, the joining
 * edges use a tight 4dp radius with a 2dp gap, like a connected button group.
 */
@Composable
fun KdsLiveStatusPills(
    viewersText: String,
    modifier: Modifier = Modifier,
    liveLabel: String = "LIVE"
) {
    val inner = 4.dp
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = CornerSize(50), topEnd = CornerSize(inner), bottomEnd = CornerSize(inner), bottomStart = CornerSize(50)))
                .background(MaterialTheme.colorScheme.errorContainer)
                .padding(start = 6.dp, end = 11.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            KdsPulsingDot(color = MaterialTheme.colorScheme.onErrorContainer, size = 6.dp)
            Text(
                text = liveLabel,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.labelMediumEmphasized
            )
        }
        KdsViewerPill(
            text = viewersText,
            shape = RoundedCornerShape(topStart = CornerSize(inner), topEnd = CornerSize(50), bottomEnd = CornerSize(50), bottomStart = CornerSize(inner))
        )
    }
}

/** Larger status chip for section headers, e.g. "Live Now (1)", with an animated live pulse. */
@Composable
fun KdsLiveStatusChip(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ) {
        Row(
            Modifier.padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KdsPulsingDot(color = MaterialTheme.colorScheme.onErrorContainer, size = 8.dp)
            Text(text = label, style = MaterialTheme.typography.labelLargeEmphasized)
        }
    }
}
