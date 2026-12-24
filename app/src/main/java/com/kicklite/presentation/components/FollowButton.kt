package com.kicklite.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Follow / Following pill with a springy heart, colour morph and haptic tick.
 * [compact] drops the label to a single heart (used on top of banners).
 */
@Composable
fun FollowButton(
    isFollowed: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (isFollowed) scheme.primaryContainer else scheme.primary, label = "fb-bg")
    val content by animateColorAsState(if (isFollowed) scheme.onPrimaryContainer else scheme.onPrimary, label = "fb-fg")
    val heart by animateFloatAsState(
        if (isFollowed) 1.15f else 1f,
        spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
        label = "fb-heart"
    )
    Surface(
        modifier = modifier.defaultMinSize(minHeight = 44.dp).clickable(enabled = !isLoading) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = CircleShape,
        color = container,
        contentColor = content
    ) {
        Row(
            Modifier.padding(horizontal = if (compact) 14.dp else 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = content)
            } else {
                Icon(
                    if (isFollowed) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    null,
                    Modifier.size(20.dp).graphicsLayer { scaleX = heart; scaleY = heart }
                )
            }
            if (!compact) Text(if (isFollowed) "Following" else "Follow", fontWeight = FontWeight.Bold)
        }
    }
}
