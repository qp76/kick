@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kicklite.designsystem.tokens.KdsMotion

/**
 * Expressive filter chip.
 *
 * The container is 44dp tall, so an unselected radius of 22dp is a perfect pill (circle ends);
 * on selection the corners spring down to a 16dp squircle. Selected chips use the sage
 * secondaryContainer with near-black text; unselected chips sit on surfaceContainerHigh.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KdsFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val corner by animateDpAsState(
        targetValue = if (selected) 16.dp else 22.dp,
        animationSpec = KdsMotion.spatial(),
        label = "chip-corner"
    )
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLargeEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
            .height(44.dp)
            .kdsPressScale(interactionSource),
        leadingIcon = if (selected) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
        } else null,
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = scheme.surfaceContainerHigh,
            labelColor = scheme.onSurfaceVariant,
            iconColor = scheme.onSurfaceVariant,
            selectedContainerColor = scheme.secondaryContainer,
            selectedLabelColor = scheme.onSecondaryContainer,
            selectedLeadingIconColor = scheme.onSecondaryContainer
        ),
        border = if (selected) null else BorderStroke(1.dp, scheme.outlineVariant),
        interactionSource = interactionSource
    )
}
