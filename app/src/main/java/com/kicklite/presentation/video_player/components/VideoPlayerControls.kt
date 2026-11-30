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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kicklite.R
import com.kicklite.data.model.StreamQuality
import com.kicklite.presentation.player.components.QualitySelector

@Composable
fun VideoPlayerControls(isPlaying: Boolean, isBuffering: Boolean, showControls: Boolean, currentPosition: Long, duration: Long, availableQualities: List<StreamQuality>, selectedQuality: StreamQuality, showQualitySelector: Boolean = true, playbackSpeed: Float, onPlayPause: () -> Unit, onSeekTo: (Long) -> Unit, onSeekBack: () -> Unit, onSeekForward: () -> Unit, onQualitySelected: (StreamQuality) -> Unit, onSpeedSelected: (Float) -> Unit, onControlsToggle: () -> Unit, onFullscreenToggle: (() -> Unit)? = null, isFullscreen: Boolean = false, videoTitle: String? = null, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = showControls || isBuffering, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Box(Modifier.fillMaxSize().clickable { onControlsToggle() }) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.88f)))))
            Row(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(Color(0xFFE53935), CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text("NOW PLAYING", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                    }
                    if (!videoTitle.isNullOrBlank()) {
                        Spacer(Modifier.height(7.dp))
                        Text(videoTitle, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (showQualitySelector) QualitySelector(qualities = availableQualities, selectedQuality = selectedQuality, onQualitySelected = onQualitySelected)
                    var showSpeedMenu by remember { mutableStateOf(false) }
                    Box {
                        FilledTonalButton(onClick = { showSpeedMenu = true }, colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.Black.copy(alpha = 0.58f), contentColor = Color.White), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                            Icon(Icons.Default.Speed, stringResource(R.string.playback_speed), modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("${if (playbackSpeed % 1f == 0f) playbackSpeed.toInt() else playbackSpeed}x", fontSize = 12.sp)
                        }
                        DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                            listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { speed ->
                                DropdownMenuItem(text = { Text("${if (speed % 1f == 0f) speed.toInt() else speed}x") }, onClick = { onSpeedSelected(speed); showSpeedMenu = false })
                            }
                        }
                    }
                }
            }
            Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onSeekBack, modifier = Modifier.size(52.dp).background(Color.Black.copy(alpha = 0.42f), CircleShape)) { Icon(Icons.Default.FastRewind, stringResource(R.string.seek_back_15_seconds), tint = Color.White) }
                IconButton(onClick = onPlayPause, modifier = Modifier.size(76.dp).background(Color.Black.copy(alpha = 0.58f), CircleShape)) {
                    if (isBuffering) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(30.dp))
                    else Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, if (isPlaying) stringResource(R.string.pause) else stringResource(R.string.play), tint = Color.White, modifier = Modifier.size(43.dp))
                }
                IconButton(onClick = onSeekForward, modifier = Modifier.size(52.dp).background(Color.Black.copy(alpha = 0.42f), CircleShape)) { Icon(Icons.Default.FastForward, stringResource(R.string.seek_forward_15_seconds), tint = Color.White) }
            }
            if (duration > 0L) {
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 26.dp, vertical = 18.dp)) {
                    Slider(value = currentPosition.coerceIn(0L, duration).toFloat(), onValueChange = { onSeekTo(it.toLong()) }, valueRange = 0f..duration.toFloat(), colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = 0.32f)))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onPlayPause, modifier = Modifier.size(42.dp)) { Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, if (isPlaying) stringResource(R.string.pause) else stringResource(R.string.play), tint = Color.White, modifier = Modifier.size(27.dp)) }
                        Text("${formatPlayerTime(currentPosition)} / ${formatPlayerTime(duration)}", color = Color.White.copy(alpha = 0.86f), fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        if (onFullscreenToggle != null) IconButton(onClick = onFullscreenToggle, modifier = Modifier.size(42.dp)) { Icon(if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, if (isFullscreen) stringResource(R.string.exit_fullscreen) else stringResource(R.string.fullscreen), tint = Color.White, modifier = Modifier.size(25.dp)) }
                    }
                }
            }
        }
    }
}

private fun formatPlayerTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}