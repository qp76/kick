@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.designsystem.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** High-emphasis pill button. Spring press feedback + labelLargeEmphasized. */
@Composable
fun KdsPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .kdsPressScale(interactionSource)
            .let { if (LocalLiquidGlass.current) it.liquidGlass(CircleShape, MaterialTheme.colorScheme.primary, elevated = false, alpha = 0.78f) else it },
        enabled = enabled,
        shape = CircleShape,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (LocalLiquidGlass.current) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Text(text, style = MaterialTheme.typography.labelLargeEmphasized)
    }
}

@Composable
fun KdsOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .kdsPressScale(interactionSource),
        enabled = enabled,
        shape = CircleShape,
        interactionSource = interactionSource
    ) {
        Text(text, style = MaterialTheme.typography.labelLargeEmphasized)
    }
}

/**
 * "WATCH" call-to-action: tonal sage pill, labelLargeEmphasized, bouncy press.
 */
@Composable
fun KdsWatchButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = "WATCH"
) {
    val interactionSource = remember { MutableInteractionSource() }
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.kdsPressScale(interactionSource, 0.92f)
            .let { if (LocalLiquidGlass.current) it.liquidGlass(CircleShape, MaterialTheme.colorScheme.secondaryContainer, elevated = false, alpha = 0.72f) else it },
        shape = CircleShape,
        interactionSource = interactionSource,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (LocalLiquidGlass.current) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Text(text, style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
    }
}
