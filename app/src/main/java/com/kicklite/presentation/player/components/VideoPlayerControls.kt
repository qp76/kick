@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.player.components

import androidx.compose.animation.AnimatedVisibility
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
    modifier: Modifier = Modifier
) {
    val showOverlay = showControls || isBuffering || alwaysShowBottomBar
    if (!showOverlay) return

    // Glass follows the app theme so the player recolours with the palette.
    val OverlayGlass = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
    val OverlayContent = MaterialTheme.colorScheme.onSurface
    val glassBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    val channelName = channelDetails?.user?.username ?: stream?.channel?.username.orEmpty()
    val viewers = channelDetails?.livestream?.viewerCount ?: stream?.viewerCount

    Box(modifier = modifier.fillMaxSize()) {
        // ── Top: channel pill (left) + floating toolbar with Favorite / Mute / Fullscreen (right) ──
        AnimatedVisibility(
            visible = showControls || isBuffering,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .safeDrawingPadding(),
            enter = fadeIn(KdsMotion.effects()) + slideInVertically(KdsMotion.spatial()) { -it / 2 } + scaleIn(KdsMotion.spatial(), initialScale = 0.9f),
            exit = fadeOut(KdsMotion.effects()) + slideOutVertically(KdsMotion.spatial()) { -it / 2 } + scaleOut(KdsMotion.spatial(), targetScale = 0.9f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.weight(1f, fill = false),
                    shape = CircleShape,
                    color = OverlayGlass,
                    contentColor = OverlayContent,
                    border = BorderStroke(1.dp, glassBorder)
                ) {
                    Row(
                        Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isFullscreen) {
                            IconButton(onClick = onBackClick, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    Icons.Default.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else Spacer(Modifier.width(10.dp))
                        Column(
                            Modifier
                                .weight(1f, fill = false)
                                .clickable { if (channelName.isNotEmpty()) onChannelClick(channelName) }
                                .padding(start = 2.dp, end = 14.dp, top = 2.dp, bottom = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                channelName,
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(7.dp).background(if (isLiveBehind) OverlayContent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.error, CircleShape))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (isLiveBehind) stringResource(R.string.go_to_live) else stringResource(R.string.live),
                                    color = OverlayContent.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.clickable(onClick = onLiveClick)
                                )
                                if (viewers != null) {
                                    Text(
                                        "  ·  " + stringResource(R.string.live_viewers_count, viewers).removePrefix("LIVE • "),
                                        color = OverlayContent.copy(alpha = 0.6f),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = OverlayGlass,
                    contentColor = OverlayContent,
                    border = BorderStroke(1.dp, glassBorder)
                ) {
                    Row(
                        Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onFollowClick, modifier = Modifier.size(40.dp)) {
                            Icon(
                                if (isFollowed) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFollowed) stringResource(R.string.unfollow) else stringResource(R.string.follow),
                                tint = if (isFollowed) Color(0xFFFF5964) else OverlayContent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onMuteToggle, modifier = Modifier.size(40.dp)) {
                            Icon(
                                if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = if (isMuted) "Unmute" else "Mute",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onFullscreenToggle, modifier = Modifier.size(40.dp)) {
                            Icon(
                                if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = if (isFullscreen) stringResource(R.string.exit_fullscreen) else stringResource(R.string.fullscreen),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                if (availableQualities.isNotEmpty() && !alwaysShowBottomBar) {
                    Spacer(Modifier.width(8.dp))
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
            }
        }

        // ── Centre: play / pause or buffering ──
        AnimatedVisibility(
            visible = showControls || isBuffering,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(KdsMotion.effects()) + scaleIn(KdsMotion.spatial(), initialScale = 0.6f),
            exit = fadeOut(KdsMotion.effects()) + scaleOut(KdsMotion.spatial(), targetScale = 0.6f)
        ) {
            if (isBuffering) {
                LoadingIndicator(Modifier.size(56.dp), color = Color.White)
            } else {
                KdsPressableSurface(
                    onClick = onPlayPause,
                    modifier = Modifier.size(68.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    pressedScale = 0.9f
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) stringResource(R.string.pause) else stringResource(R.string.play),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }

        // ── Bottom: LIVE pill and quality chip, two separate floating controls that spring in/out ──
        AnimatedVisibility(
            visible = alwaysShowBottomBar || showControls || isBuffering,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .safeDrawingPadding(),
            enter = fadeIn(KdsMotion.effects()) + slideInVertically(KdsMotion.spatial()) { it / 2 } + scaleIn(KdsMotion.spatial(), initialScale = 0.9f),
            exit = fadeOut(KdsMotion.effects()) + slideOutVertically(KdsMotion.spatial()) { it / 2 } + scaleOut(KdsMotion.spatial(), targetScale = 0.9f)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (channelDetails?.livestream?.isLive == true || stream != null) {
                    LivePill(
                        isLiveBehind = isLiveBehind,
                        liveBehindSeconds = liveBehindSeconds,
                        onClick = onLiveClick
                    )
                }
                // Live-edge track: full when you are at the live edge, shorter the further behind you are.
                val fraction = if (isLiveBehind) (1f - (liveBehindSeconds.coerceIn(0, 60) / 60f)).coerceIn(0.05f, 0.95f) else 1f
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(OverlayContent.copy(alpha = 0.25f), CircleShape)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(4.dp)
                            .background(if (isLiveBehind) OverlayContent else MaterialTheme.colorScheme.error, CircleShape)
                    )
                }
                if (alwaysShowBottomBar && availableQualities.isNotEmpty()) {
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
            }
        }
    }
}

/** "LIVE" status pill; turns neutral and shows latency when the viewer is behind the live edge. */
@Composable
private fun LivePill(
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
