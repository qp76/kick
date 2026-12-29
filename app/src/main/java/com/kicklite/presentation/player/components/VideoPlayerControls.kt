@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.player.components

import androidx.compose.animation.AnimatedVisibility
import com.kicklite.presentation.shared.formatCount
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kicklite.R
import com.kicklite.data.model.StreamQuality
import com.kicklite.designsystem.components.KdsPressableSurface
import com.kicklite.designsystem.components.KdsPulsingDot
import com.kicklite.designsystem.components.kdsPressScale
import com.kicklite.designsystem.tokens.KdsMotion
import com.kicklite.domain.model.ChannelDetails
import com.kicklite.domain.model.LiveStream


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
    // Portrait: the bottom buttons live in a card that slides down under the video instead
    showBottomBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val showOverlay = showControls || isBuffering || alwaysShowBottomBar
    if (!showOverlay) return

    // Glass follows the app theme so the player recolours with the palette.
    
    val channelName = channelDetails?.user?.username ?: stream?.channel?.username.orEmpty()
    val viewers = channelDetails?.livestream?.viewerCount ?: stream?.viewerCount

    val white = Color.White
    Box(modifier = modifier.fillMaxSize()) {
        // Official-style scrims: controls float on a soft gradient, no pills.
        AnimatedVisibility(
            visible = showControls || isBuffering,
            enter = fadeIn(KdsMotion.effects()),
            exit = fadeOut(KdsMotion.effects())
        ) {
            Box(
                Modifier.fillMaxSize().background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.62f),
                        0.35f to Color.Transparent,
                        0.65f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.7f)
                    )
                )
            )
        }

        // ── Top: back + channel name + viewers (left) ──
        AnimatedVisibility(
            visible = showControls || isBuffering,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp).safeDrawingPadding(),
            enter = fadeIn(KdsMotion.effects()),
            exit = fadeOut(KdsMotion.effects())
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (!isFullscreen) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.ArrowBack, stringResource(R.string.back), tint = white, modifier = Modifier.size(24.dp))
                    }
                } else Spacer(Modifier.width(12.dp))
                Column(
                    Modifier.weight(1f).clickable { if (channelName.isNotEmpty()) onChannelClick(channelName) }
                ) {
                    Text(channelName, color = white, style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (viewers != null) {
                        Text(
                            stringResource(R.string.live_viewers_count, formatCount(viewers)).removePrefix("LIVE • "),
                            color = white.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
                IconButton(onClick = onFollowClick, modifier = Modifier.size(44.dp)) {
                    Icon(
                        if (isFollowed) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        stringResource(if (isFollowed) R.string.unfollow else R.string.follow),
                        tint = if (isFollowed) Color(0xFFFF5964) else white,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // ── Centre: big play / pause ──
        AnimatedVisibility(
            visible = showControls || isBuffering,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(KdsMotion.effects()) + scaleIn(KdsMotion.spatial(), initialScale = 0.7f),
            exit = fadeOut(KdsMotion.effects()) + scaleOut(KdsMotion.spatial(), targetScale = 0.7f)
        ) {
            if (isBuffering) {
                LoadingIndicator(Modifier.size(56.dp), color = Color.White)
            } else {
                IconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.size(64.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape)
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        stringResource(if (isPlaying) R.string.pause else R.string.play),
                        tint = white,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
        }

        // ── Bottom: LIVE badge (left); volume, quality, fullscreen (right) ──
        AnimatedVisibility(
            visible = showBottomBar && (alwaysShowBottomBar || showControls || isBuffering),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 12.dp, end = 4.dp, bottom = 4.dp).safeDrawingPadding(),
            enter = fadeIn(KdsMotion.effects()),
            exit = fadeOut(KdsMotion.effects())
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (channelDetails?.livestream?.isLive == true || stream != null) {
                    LivePill(isLiveBehind = isLiveBehind, liveBehindSeconds = liveBehindSeconds, onClick = onLiveClick)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onMuteToggle, modifier = Modifier.size(44.dp)) {
                    Icon(
                        if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        if (isMuted) "Unmute" else "Mute",
                        tint = white, modifier = Modifier.size(24.dp)
                    )
                }
                if (availableQualities.isNotEmpty()) {
                    QualitySelector(
                        qualities = availableQualities,
                        selectedQuality = selectedQuality,
                        onQualitySelected = onQualitySelected,
                        onSelectChatOnly = onSelectChatOnly,
                        onSelectAudioWithChat = onSelectAudioWithChat,
                        currentMode = currentMode,
                        asHdIcon = true
                    )
                }
                IconButton(onClick = onFullscreenToggle, modifier = Modifier.size(44.dp)) {
                    Icon(
                        if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        stringResource(if (isFullscreen) R.string.exit_fullscreen else R.string.fullscreen),
                        tint = white, modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

/** "LIVE" status pill; turns neutral and shows latency when the viewer is behind the live edge. */
@Composable
internal fun LivePill(
    isLiveBehind: Boolean,
    liveBehindSeconds: Long,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val OverlayGlass = scheme.surfaceContainerHigh.copy(alpha = 0.82f)
    val OverlayContent = scheme.onSurface
    KdsPressableSurface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isLiveBehind) OverlayGlass else scheme.error,
        contentColor = if (isLiveBehind) OverlayContent else scheme.onError,
        pressedScale = 0.92f
    ) {
        Row(
            Modifier.padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isLiveBehind) {
                Box(Modifier.padding(5.dp).size(8.dp).background(OverlayContent, CircleShape))
            } else {
                KdsPulsingDot(color = scheme.onError, size = 8.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    if (isLiveBehind) stringResource(R.string.go_to_live) else stringResource(R.string.live),
                    style = MaterialTheme.typography.labelLargeEmphasized
                )
                if (isLiveBehind && liveBehindSeconds > 0) {
                    Text(
                        stringResource(R.string.live_latency_seconds, liveBehindSeconds),
                        color = OverlayContent.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
