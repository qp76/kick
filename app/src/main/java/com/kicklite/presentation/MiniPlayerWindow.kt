package com.kicklite.presentation

import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.kicklite.presentation.shared.MiniPlayerContent
import kotlin.math.roundToInt

/**
 * Floating mini player: a small rounded window with the live video, a pause button at the top-left
 * and a close button at the top-right. Drag it anywhere; tap it to go back to the full player.
 */
@Composable
fun FloatingMiniPlayer(
    content: MiniPlayerContent,
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mainActivity = context as? MainActivity
    val sharedDataViewModel = mainActivity?.sharedDataViewModel
    val playerManager = mainActivity?.playerManager
    val window = mainActivity?.window
    val isVideoPlaying by (sharedDataViewModel?.isVideoPlaying?.collectAsStateWithLifecycle()
        ?: remember { androidx.compose.runtime.mutableStateOf(false) })
    val streamUrl = sharedDataViewModel?.getStreamUrl()

    // Keep the screen on while something is actually playing.
    DisposableEffect(playerManager, window) {
        fun update() {
            val p = playerManager?.exoPlayer
            val on = p != null && p.playWhenReady &&
                (p.playbackState == Player.STATE_READY || p.playbackState == Player.STATE_BUFFERING)
            if (on) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) = update()
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = update()
            override fun onIsPlayingChanged(isPlaying: Boolean) = update()
        }
        playerManager?.addListener(listener)
        update()
        onDispose {
            playerManager?.removeListener(listener)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier,
        enter = fadeIn() + scaleIn(initialScale = 0.8f),
        exit = fadeOut() + scaleOut(targetScale = 0.8f)
    ) {
        Surface(
            modifier = Modifier
                .padding(end = 12.dp, bottom = 12.dp)
                .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                .width(232.dp)
                .aspectRatio(16f / 9f)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        dragX += drag.x
                        dragY += drag.y
                    }
                }
                .clickable { onTap() },
            shape = RoundedCornerShape(20.dp),
            color = Color.Black,
            shadowElevation = 14.dp
        ) {
            Box(Modifier.clip(RoundedCornerShape(20.dp))) {
                val thumbnailUrl = when (content) {
                    is MiniPlayerContent.LiveStreamContent -> content.stream.thumbnail?.src
                    is MiniPlayerContent.VideoContent -> content.video.thumbnail?.src
                    is MiniPlayerContent.ClipContent -> content.thumbnailUrl
                }
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier.matchParentSizeCompat(),
                    contentScale = ContentScale.Crop
                )
                if (streamUrl != null && playerManager != null) {
                    AndroidView(
                        factory = { viewContext ->
                            PlayerView(viewContext).apply {
                                player = playerManager.exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                            }
                        },
                        update = { it.player = playerManager.exoPlayer },
                        modifier = Modifier.matchParentSizeCompat()
                    )
                }
                // Pause / play, top-left
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable {
                            if (isVideoPlaying) playerManager?.pause() else playerManager?.play()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isVideoPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isVideoPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                // Close, top-right
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

private fun Modifier.matchParentSizeCompat(): Modifier = this.then(Modifier.size(232.dp, 130.5.dp))
