package com.kicklite.presentation.video_player.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kicklite.presentation.player.components.QualitySelector
import com.kicklite.R

@Composable
fun VideoPlayerControls(
    isPlaying: Boolean,
    isBuffering: Boolean,
    showControls: Boolean,
    currentPosition: Long,
    duration: Long,
    availableQualities: List<com.kicklite.data.model.StreamQuality>,
    selectedQuality: com.kicklite.data.model.StreamQuality,
    showQualitySelector: Boolean = true,
    playbackSpeed: Float,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onQualitySelected: (com.kicklite.data.model.StreamQuality) -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onControlsToggle: () -> Unit,
    onFullscreenToggle: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = showControls, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Box(Modifier.fillMaxSize().clickable { onControlsToggle() }) {
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.82f)))
            ))

            Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onSeekBack, modifier = Modifier.size(52.dp).background(Color.Black.copy(alpha = 0.48f), CircleShape)) {
                    Icon(Icons.Default.FastRewind, stringResource(R.string.seek_back_15_seconds), tint = Color.White, modifier = Modifier.size(25.dp))
                }
                IconButton(onClick = onPlayPause, modifier = Modifier.size(68.dp).background(Color.White, CircleShape)) {
                    if (isBuffering) CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(25.dp))
                    else Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, if (isPlaying) stringResource(R.string.pause) else stringResource(R.string.play), tint = Color.Black, modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = onSeekForward, modifier = Modifier.size(52.dp).background(Color.Black.copy(alpha = 0.48f), CircleShape)) {
                    Icon(Icons.Default.FastForward, stringResource(R.string.seek_forward_15_seconds), tint = Color.White, modifier = Modifier.size(25.dp))
                }
            }

            Row(Modifier.align(Alignment.TopEnd).padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (showQualitySelector) QualitySelector(qualities = availableQualities, selectedQuality = selectedQuality, onQualitySelected = onQualitySelected)
                var showSpeedMenu by remember { mutableStateOf(false) }
                Box {
                    FilledTonalButton(onClick = { showSpeedMenu = true }, colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.Black.copy(alpha = 0.56f), contentColor = Color.White), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(Icons.Default.Speed, stringResource(R.string.playback_speed), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("${if (playbackSpeed % 1f == 0f) playbackSpeed.toInt() else playbackSpeed}x", style = MaterialTheme.typography.labelMedium)
                    }
                    DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                        listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { speed ->
                            DropdownMenuItem(text = { Text("${if (speed % 1f == 0f) speed.toInt() else speed}x") }, onClick = { onSpeedSelected(speed); showSpeedMenu = false })
                        }
                    }
                }
                if (onFullscreenToggle != null) IconButton(onClick = onFullscreenToggle, modifier = Modifier.size(42.dp).background(Color.Black.copy(alpha = 0.56f), CircleShape)) {
                    Icon(if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, if (isFullscreen) stringResource(R.string.exit_fullscreen) else stringResource(R.string.fullscreen), tint = Color.White)
                }
            }

            if (duration > 0) Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp)) {
                VideoSeekBar(currentPosition, duration, onSeekTo, Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(formatTime(currentPosition), color = Color.White, fontSize = 12.sp)
                    Text(formatTime(duration), color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun VideoSeekBar(currentPosition: Long, duration: Long, onSeekTo: (Long) -> Unit, modifier: Modifier = Modifier) {
    var isDragging by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableFloatStateOf(0f) }
    val progress = if (isDragging) dragPosition else if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f
    Slider(value = progress.coerceIn(0f, 1f), onValueChange = { dragPosition = it; isDragging = true }, onValueChangeFinished = {
        onSeekTo((dragPosition * duration).toLong())
        isDragging = false
    }, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = 0.32f), activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent), modifier = modifier.height(26.dp))
}

private fun formatTime(timeMs: Long): String {
    val totalSeconds = timeMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}
