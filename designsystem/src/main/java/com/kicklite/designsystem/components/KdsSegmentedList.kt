package com.kicklite.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.kicklite.designsystem.tokens.KdsShape

/**
 * Segmented list shapes (Material 3 Expressive): a group reads as one card with large outer
 * corners (24dp) and tight inner corners (4dp), separated by a 2dp gap.
 */
object KdsSegmentedListDefaults {
    val Gap: Dp = KdsShape.segmentGap

    fun shape(
        index: Int,
        count: Int,
        outer: Dp = KdsShape.segmentOuter,
        inner: Dp = KdsShape.segmentInner
    ): Shape {
        val first = index == 0
        val last = index == count - 1
        return RoundedCornerShape(
            topStart = if (first) outer else inner,
            topEnd = if (first) outer else inner,
            bottomEnd = if (last) outer else inner,
            bottomStart = if (last) outer else inner
        )
    }
}

/** Vertical stack with the 2dp segmented gap. Use with [KdsSegmentedItem]. */
@Composable
fun KdsSegmentedGroup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(KdsSegmentedListDefaults.Gap)
    ) { content() }
}

/** One segment. Pass its [index] within [count] siblings so it gets the right corners. */
@Composable
fun KdsSegmentedItem(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable () -> Unit
) {
    val shape = KdsSegmentedListDefaults.shape(index, count)
    if (onClick != null) {
        KdsPressableSurface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = color,
            pressedScale = 0.985f,
            content = content
        )
    } else {
        val glass = LocalLiquidGlass.current
        Surface(
            modifier = if (glass) modifier.fillMaxWidth().liquidGlass(shape, color, elevated = false, alpha = 0.55f) else modifier.fillMaxWidth(),
            shape = shape,
            color = if (glass) androidx.compose.ui.graphics.Color.Transparent else color,
            contentColor = MaterialTheme.colorScheme.onSurface,
            content = content
        )
    }
}
