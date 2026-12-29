@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kicklite.data.model.StreamQuality
import com.kicklite.presentation.player.PlaybackMode
import com.kicklite.R
import com.kicklite.designsystem.components.kdsPressScale

@Composable
fun QualitySelector(
    qualities: List<StreamQuality>,
    selectedQuality: StreamQuality,
    onQualitySelected: (StreamQuality) -> Unit,
    onSelectChatOnly: (() -> Unit)? = null,
    onSelectAudioWithChat: (() -> Unit)? = null,
    currentMode: PlaybackMode = PlaybackMode.NORMAL,
    modifier: Modifier = Modifier,
    asHdIcon: Boolean = false
) {
    var showDialog by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    if (asHdIcon) {
        val glass = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
        Surface(
            onClick = { showDialog = true },
            modifier = modifier.size(44.dp),
            shape = CircleShape,
            color = glass,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.HighQuality, contentDescription = "Quality", modifier = Modifier.size(24.dp))
            }
        }
    } else FilledTonalButton(
        onClick = { showDialog = true },
        modifier = modifier.kdsPressScale(interactionSource, 0.92f),
        shape = CircleShape,
        interactionSource = interactionSource,
        contentPadding = PaddingValues(start = 14.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
        colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f), contentColor = MaterialTheme.colorScheme.onSurface)
    ) {
        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(
            when (currentMode) {
                PlaybackMode.CHAT_ONLY -> stringResource(R.string.mode_chat_only)
                PlaybackMode.AUDIO_WITH_CHAT -> stringResource(R.string.mode_audio_chat)
                else -> selectedQuality.name
            },
            style = MaterialTheme.typography.labelLargeEmphasized,
            maxLines = 1
        )
        Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
    }
    if (showDialog) {
        QualitySelectionDialog(
            qualities, selectedQuality,
            onQualitySelected = { onQualitySelected(it); showDialog = false },
            onSelectChatOnly = onSelectChatOnly?.let { action -> { action(); showDialog = false } },
            onSelectAudioWithChat = onSelectAudioWithChat?.let { action -> { action(); showDialog = false } },
            currentMode = currentMode,
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
private fun QualitySelectionDialog(
    qualities: List<StreamQuality>,
    selectedQuality: StreamQuality,
    onQualitySelected: (StreamQuality) -> Unit,
    onSelectChatOnly: (() -> Unit)? = null,
    onSelectAudioWithChat: (() -> Unit)? = null,
    currentMode: PlaybackMode = PlaybackMode.NORMAL,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            Modifier.fillMaxWidth().padding(8.dp),
            shape = MaterialTheme.shapes.extraLargeIncreased,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Playback", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Choose your experience", style = MaterialTheme.typography.headlineSmallEmphasized)
                if (onSelectChatOnly != null || onSelectAudioWithChat != null) {
                    if (onSelectChatOnly != null) ModeItem(stringResource(R.string.mode_chat_only), stringResource(R.string.mode_chat_only_description), currentMode == PlaybackMode.CHAT_ONLY, onSelectChatOnly)
                    if (onSelectAudioWithChat != null) ModeItem(stringResource(R.string.mode_audio_chat), stringResource(R.string.mode_audio_chat_description), currentMode == PlaybackMode.AUDIO_WITH_CHAT, onSelectAudioWithChat)
                    Text("VIDEO QUALITY", Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp)
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(qualities) { quality ->
                        QualityItem(quality, currentMode == PlaybackMode.NORMAL && quality.id == selectedQuality.id) { onQualitySelected(quality) }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
}

@Composable
private fun QualityItem(quality: StreamQuality, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(quality.name, style = MaterialTheme.typography.titleMediumEmphasized, color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface)
            val detail = if (quality.id == "auto") stringResource(R.string.automatically_adjust_quality) else buildString {
                append(quality.resolution)
                if (quality.frameRate > 30) append(" · " + quality.frameRate.toInt() + "fps")
                if (quality.bandwidth > 0) append(" · " + "%.1f".format(quality.bandwidth / 1000000.0) + " Mbps")
            }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (isSelected) Icon(Icons.Default.Check, contentDescription = stringResource(R.string.selected), tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun ModeItem(title: String, subtitle: String, isSelected: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick).padding(15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleMediumEmphasized, color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (isSelected) Icon(Icons.Default.Check, contentDescription = stringResource(R.string.selected), tint = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}
