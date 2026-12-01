package com.kicklite.presentation.player.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.kicklite.domain.model.ChannelDetails
import com.kicklite.domain.model.LiveStream
import com.kicklite.data.model.StreamQuality
import com.kicklite.R

@Composable
fun VideoPlayerControls(
    isPlaying: Boolean,
    isBuffering: Boolean,
    showControls: Boolean,
    isFullscreen: Boolean,
    stream: LiveStream? = null,
    channelDetails: ChannelDetails? = null,
    isFollowed: Boolean = false,
    isMuted: Boolean = false,
    isLiveBehind: Boolean = false,
    liveBehindSeconds: Long = 0,
    availableQualities: List<StreamQuality> = emptyList(),
    selectedQuality: StreamQuality = StreamQuality.AUTO,
    onPlayPause: () -> Unit,
    onFullscreenToggle: () -> Unit,
    onMuteToggle: () -> Unit,
    onBackClick: () -> Unit,
    onFollowClick: () -> Unit,
    onQualitySelected: (StreamQuality) -> Unit = {},
    onSelectChatOnly: (() -> Unit)? = null,
    onSelectAudioWithChat: (() -> Unit)? = null,
    currentMode: com.kicklite.presentation.player.PlaybackMode = com.kicklite.presentation.player.PlaybackMode.NORMAL,
    onChannelClick: (String) -> Unit = {},
    onLiveClick: () -> Unit = {},
    // When true, the bottom bar (LIVE + Quality) stays visible regardless of showControls
    alwaysShowBottomBar: Boolean = false,
    modifier: Modifier = Modifier
) {
    val showOverlay = showControls || isBuffering || alwaysShowBottomBar
    if (showOverlay) {
        Box(modifier = modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = showControls || isBuffering,
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp).safeDrawingPadding(),
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 3 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { -it / 3 }
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xE916251F),
                    shadowElevation = 10.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFA9B69A).copy(alpha = 0.18f))
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (!isFullscreen) {
                            IconButton(onClick = onBackClick, modifier = Modifier.size(42.dp)) {
                                Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back), tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                        } else Spacer(Modifier.size(42.dp))
                        Column(
                            Modifier.weight(1f).clickable {
                                val name = channelDetails?.user?.username ?: stream?.channel?.username
                                if (name != null) onChannelClick(name)
                            }.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(channelDetails?.user?.username ?: stream?.channel?.username.orEmpty(), color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(Modifier.size(6.dp).background(Color(0xFFE5484D), CircleShape))
                                Text(if (isLiveBehind) stringResource(R.string.go_to_live) else stringResource(R.string.live), color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                                val viewers = channelDetails?.livestream?.viewerCount ?: stream?.viewerCount
                                if (viewers != null) {
                                    Text("·", color = Color.White.copy(alpha = 0.45f))
                                    Text(stringResource(R.string.live_viewers_count, viewers), color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        IconButton(onClick = onFollowClick, modifier = Modifier.size(40.dp)) {
                            Icon(if (isFollowed) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = if (isFollowed) stringResource(R.string.unfollow) else stringResource(R.string.follow), tint = if (isFollowed) Color(0xFFFF5964) else Color.White, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onMuteToggle, modifier = Modifier.size(40.dp)) {
                            Icon(if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp, contentDescription = "Mute", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onFullscreenToggle, modifier = Modifier.size(40.dp)) {
                            Icon(if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, contentDescription = if (isFullscreen) stringResource(R.string.exit_fullscreen) else stringResource(R.string.fullscreen), tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = showControls || isBuffering,
                modifier = Modifier.align(Alignment.Center),
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(140))
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(Modifier.size(48.dp), color = Color.White, strokeWidth = 3.dp)
                } else {
                    IconButton(onClick = onPlayPause, modifier = Modifier.size(62.dp).background(Color.White.copy(alpha = 0.94f), CircleShape).border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (isPlaying) stringResource(R.string.pause) else stringResource(R.string.play), tint = Color.Black, modifier = Modifier.size(32.dp))
                    }
                }
            }
            AnimatedVisibility(
                visible = alwaysShowBottomBar || showControls || isBuffering,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp).safeDrawingPadding(),
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 3 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 3 }
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xE9161616),
                    shadowElevation = 8.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFA9B69A).copy(alpha = 0.16f))
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        if (channelDetails?.livestream?.isLive == true || stream != null) {
                            Surface(
                                modifier = Modifier.clickable { onLiveClick() },
                                shape = RoundedCornerShape(13.dp),
                                color = if (isLiveBehind) Color(0xFF393939) else Color(0xFF3B1719)
                            ) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(6.dp).background(if (isLiveBehind) Color.White else Color(0xFFFF5964), CircleShape))
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(if (isLiveBehind) stringResource(R.string.go_to_live) else stringResource(R.string.live), color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        if (isLiveBehind && liveBehindSeconds > 0) Text(stringResource(R.string.live_latency_seconds, liveBehindSeconds), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        } else Spacer(Modifier.width(1.dp))
                        if (availableQualities.isNotEmpty()) {
                            QualitySelector(
                                qualities = availableQualities,
                                selectedQuality = selectedQuality,
                                onQualitySelected = onQualitySelected,
                                onSelectChatOnly = onSelectChatOnly,
                                onSelectAudioWithChat = onSelectAudioWithChat,
                                currentMode = currentMode
                            )
                        }
                    }
                }
            }
        }
    }
}
