@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.player

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material.icons.filled.Share
import androidx.compose.animation.core.animateFloat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import com.kicklite.designsystem.tokens.KdsMotion
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kicklite.R
import com.kicklite.domain.model.LiveStream
import com.kicklite.presentation.MainActivity
import com.kicklite.presentation.player.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreenWithStream(
    stream: LiveStream,
    onBackClick: () -> Unit,
    onChannelClick: (String) -> Unit = {},
    onFullscreenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showSideChat by remember(stream.channel.slug) { mutableStateOf(false) }
    var portraitChatVisible by remember(stream.channel.slug) { mutableStateOf(true) }

    // Track player screen state in MainActivity
    DisposableEffect(Unit) {
        val mainActivity = context as? MainActivity
        // Note: We don't set isOnPlayerScreen here since we handle it differently
        // PlayerScreen is for live streams, we handle PiP differently
        onDispose {
            // Cleanup if needed
        }
    }

    // Initialize with stream data instead of loading from API
    // Keyed by channel (not the whole stream object) so a viewer-count refresh on Home can never
    // restart the player and tear down live chat.
    LaunchedEffect(stream.channel.slug) {
        viewModel.initializeWithStream(stream)
    }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        viewModel.onScreenResumed()
    }

    // Notify MainActivity about video playing state
    LaunchedEffect(state.isPlaying, state.streamUrl) {
        val mainActivity = context as? MainActivity
        mainActivity?.setVideoPlayingState(
            isPlaying = state.isPlaying && state.streamUrl != null,
            isOnPlayer = true
        )
        
        // Also update SharedDataViewModel for mini player
        mainActivity?.sharedDataViewModel?.setVideoState(
            isPlaying = state.isPlaying && state.streamUrl != null,
            streamUrl = state.streamUrl
        )

        // Show/hide playback notification with live metadata
        if (state.isPlaying && state.streamUrl != null && state.stream != null) {
            mainActivity?.requestNotificationPermissionIfNeeded()
            mainActivity?.playbackNotificationManager?.showLive(state.stream!!)
        } else if (!state.isPlaying) {
            mainActivity?.playbackNotificationManager?.hide()
        }
    }

    // Handle back button
    BackHandler {
        if (state.isFullscreen && showSideChat) {
            showSideChat = false
        } else if (state.isFullscreen) {
            viewModel.onFullscreenToggle()
            // Orientation will be handled by LaunchedEffect
        } else {
            // Show mini player if stream is playing
            if (state.isPlaying && state.streamUrl != null) {
                val mainActivity = context as? MainActivity
                mainActivity?.sharedDataViewModel?.showMiniPlayer(stream)
                // Keep video playing when showing mini player
                mainActivity?.setVideoPlayingState(true, false)
                // Don't cleanup video - let it continue playing
            } else {
                // Only clean up player state if not showing mini player
                val mainActivity = context as? MainActivity
                mainActivity?.setVideoPlayingState(false, false)
                viewModel.forceCleanup()
            }
            onBackClick()
        }
    }

    // Handle fullscreen orientation changes
    LaunchedEffect(state.isFullscreen) {
        onFullscreenChange(state.isFullscreen)
        if (!state.isFullscreen) showSideChat = false
    }

    // Auto-hide controls after 3 seconds
    LaunchedEffect(state.showControls) {
        if (state.showControls && !state.isBuffering) {
            kotlinx.coroutines.delay(3000)
            viewModel.onControlsToggle()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Ambient mode: a soft glow tinted with the stream's own colours, gently pulsing behind the player.
        val ambientCtx = androidx.compose.ui.platform.LocalContext.current
        val fallbackGlow = MaterialTheme.colorScheme.primary
        val glowColor by androidx.compose.runtime.produceState(fallbackGlow, stream.thumbnail?.src) {
            val url = stream.thumbnail?.src ?: return@produceState
            runCatching {
                val request = coil.request.ImageRequest.Builder(ambientCtx).data(url).allowHardware(false).size(24, 24).build()
                val bmp = (coil.Coil.imageLoader(ambientCtx).execute(request).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                if (bmp != null) {
                    var r = 0L; var g = 0L; var b = 0L; var n = 0
                    for (x in 0 until bmp.width) for (y in 0 until bmp.height) {
                        val px = bmp.getPixel(x, y)
                        r += android.graphics.Color.red(px); g += android.graphics.Color.green(px); b += android.graphics.Color.blue(px); n++
                    }
                    if (n > 0) {
                        val hsv = FloatArray(3)
                        android.graphics.Color.RGBToHSV((r / n).toInt(), (g / n).toInt(), (b / n).toInt(), hsv)
                        hsv[1] = (hsv[1] * 1.4f).coerceIn(0.45f, 1f)
                        hsv[2] = hsv[2].coerceIn(0.65f, 1f)
                        value = Color(android.graphics.Color.HSVToColor(hsv))
                    }
                }
            }
        }
        val pulse by androidx.compose.animation.core.rememberInfiniteTransition(label = "ambient").animateFloat(
            initialValue = 0.30f,
            targetValue = 0.50f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(3200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "ambientPulse"
        )
        val fxVm: com.kicklite.presentation.settings.DataSaverViewModel = hiltViewModel()
        val fxKind by fxVm.prefs.backgroundEffect.collectAsState()
        if (!state.isFullscreen) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(560.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(glowColor.copy(alpha = pulse), glowColor.copy(alpha = pulse * 0.35f), Color.Transparent)
                        )
                    )
            )
            com.kicklite.presentation.shared.AmbientEffect(fxKind)
        }
        when {
            state.isPipMode -> {
                // Picture-in-Picture mode - video only without any controls or chat
                VideoPlayer(
                    streamUrl = state.streamUrl,
                    manifestUrl = state.manifestUrl,
                    selectedQuality = state.selectedQuality,
                    isPlaying = state.isPlaying,
                    isMuted = state.isMuted,
                    onBufferingChanged = { viewModel.setBuffering(it) },
                    onPlayerClick = { 
                        // On PiP click, exit PiP mode and return to normal player
                        // This will be handled by the system automatically
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            state.isLoading && state.streamUrl == null -> {
                androidx.compose.material3.LoadingIndicator(
                    modifier = Modifier.align(Alignment.Center).size(64.dp)
                )
            }
            state.error != null && state.streamUrl == null -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.error ?: stringResource(R.string.error_unknown),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { viewModel.retry() }) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }
            else -> {
                if (state.isFullscreen) {
                    // Fullscreen mode - video, with an optional chat panel on the side (like the official app)
                    val chatPrefs = hiltViewModel<ChatSettingsViewModel>().prefs
                    val sideWidth by chatPrefs.sideWidth.collectAsState()
                    val chatLeft by chatPrefs.chatLeft.collectAsState()
                    val sideChatContent: @Composable () -> Unit = {
                        ChatSection(
                            chatMessages = state.chatMessages,
                            pinnedMessage = state.pinnedMessage,
                            channelName = state.stream?.channel?.username ?: stringResource(R.string.channel_default_name),
                            modifier = Modifier
                                .width(sideWidth.dp)
                                .fillMaxHeight(),
                            giftBoards = state.giftBoards,
                            kickLeaders = state.kickLeaders,
                            chatModes = state.chatModes,
                            rules = state.rules,
                            links = state.links,
                            subBadges = state.channelDetails?.subscriberBadges.orEmpty(),
                            viewerCount = state.stream?.viewerCount,
                            showHeader = true,
                            onClose = { showSideChat = false }
                        )
                    }
                    val chatEnterLeft = slideInHorizontally(
                        animationSpec = KdsMotion.spatial()
                    ) { -it } + fadeIn(animationSpec = KdsMotion.effects())
                    val chatExitLeft = slideOutHorizontally(
                        animationSpec = KdsMotion.spatial()
                    ) { -it } + fadeOut(animationSpec = KdsMotion.effects())
                    val chatEnterRight = slideInHorizontally(
                        animationSpec = KdsMotion.spatial()
                    ) { it } + fadeIn(animationSpec = KdsMotion.effects())
                    val chatExitRight = slideOutHorizontally(
                        animationSpec = KdsMotion.spatial()
                    ) { it } + fadeOut(animationSpec = KdsMotion.effects())
                    Row(modifier = Modifier.fillMaxSize()) {
                    if (chatLeft) {
                        AnimatedVisibility(
                            visible = showSideChat,
                            enter = chatEnterLeft,
                            exit = chatExitLeft
                        ) { sideChatContent() }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        VideoPlayer(
                            streamUrl = state.streamUrl,
                            manifestUrl = state.manifestUrl,
                            selectedQuality = state.selectedQuality,
                            isPlaying = state.isPlaying,
                            isMuted = state.isMuted,
                            showVideo = state.playbackMode == PlaybackMode.NORMAL,
                            onBufferingChanged = { viewModel.setBuffering(it) },
                            onPlayerClick = { viewModel.onControlsToggle() },
                            modifier = Modifier.fillMaxSize()
                        )

                        val gesturePrefs: com.kicklite.presentation.settings.DataSaverViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                        val swipeAdjust by gesturePrefs.prefs.swipeGestures.collectAsState()
                        PlayerGestureLayer(
                            onTap = { viewModel.onControlsToggle() },
                            onDoubleTap = { viewModel.onPlayPause() },
                            swipeAdjustEnabled = swipeAdjust,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Fullscreen video controls
                        VideoPlayerControls(
                            isPlaying = state.isPlaying,
                            isBuffering = state.isBuffering,
                            showControls = state.showControls,
                            isFullscreen = state.isFullscreen,
                            stream = state.stream,
                            channelDetails = state.channelDetails,
                            isFollowed = state.isFollowed,
                            isMuted = state.isMuted,
                            isLiveBehind = state.isLiveBehind,
                            liveBehindSeconds = state.liveBehindSeconds,
                            availableQualities = state.availableQualities,
                            selectedQuality = state.selectedQuality,
                            onPlayPause = { viewModel.onPlayPause() },
                            onFullscreenToggle = { viewModel.onFullscreenToggle() },
                            onMuteToggle = { viewModel.onMuteToggle() },
                            onBackClick = onBackClick,
                            onFollowClick = { viewModel.toggleFollow() },
                            onQualitySelected = { quality ->
                                viewModel.setPlaybackMode(PlaybackMode.NORMAL)
                                viewModel.onQualitySelected(quality)
                            },
                            onSelectChatOnly = { viewModel.setPlaybackMode(PlaybackMode.CHAT_ONLY) },
                            onSelectAudioWithChat = { viewModel.setPlaybackMode(PlaybackMode.AUDIO_WITH_CHAT) },
                            currentMode = state.playbackMode,
                            onChannelClick = onChannelClick,
                            onLiveClick = { viewModel.seekToLive() },
                            alwaysShowBottomBar = state.playbackMode != PlaybackMode.NORMAL,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Official-Kick style viewer pill (top-left of the landscape video)
                        state.stream?.viewerCount?.let { vc ->
                            if (state.showControls) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 56.dp, top = 12.dp)
                                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.size(8.dp).background(Color(0xFF53FC18), CircleShape))
                                    Spacer(Modifier.width(6.dp))
                                    Text(com.kicklite.presentation.shared.formatCount(vc), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }

                        // Open / close the side chat
                        if (!showSideChat && state.showControls) {
                            IconButton(
                                onClick = { showSideChat = true },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 12.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Chat,
                                    contentDescription = stringResource(R.string.show_chat),
                                    tint = Color.White
                                )
                            }
                        }
                    }
                    if (!chatLeft) {
                        AnimatedVisibility(
                            visible = showSideChat,
                            enter = chatEnterRight,
                            exit = chatExitRight
                        ) { sideChatContent() }
                    }
                    }
                } else {
                    when (state.playbackMode) {
                        PlaybackMode.CHAT_ONLY -> {
                            // Only chat visible, but keep a small top bar with QualitySelector to switch modes
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // No spinner in Chat-only (video is off by design)
                                    if (state.availableQualities.isNotEmpty()) {
                                        QualitySelector(
                                            qualities = state.availableQualities,
                                            selectedQuality = state.selectedQuality,
                                            onQualitySelected = { q ->
                                                viewModel.setPlaybackMode(PlaybackMode.NORMAL)
                                                viewModel.onQualitySelected(q)
                                            },
                                            onSelectChatOnly = { viewModel.setPlaybackMode(PlaybackMode.CHAT_ONLY) },
                                            onSelectAudioWithChat = { viewModel.setPlaybackMode(PlaybackMode.AUDIO_WITH_CHAT) },
                                            currentMode = state.playbackMode
                                        )
                                    }
                                }

                                ChatSection(
                                    chatMessages = state.chatMessages,

                                    pinnedMessage = state.pinnedMessage,
                                    channelName = state.stream?.channel?.username ?: stringResource(R.string.channel_default_name),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                            giftBoards = state.giftBoards,
                            kickLeaders = state.kickLeaders,
                            chatModes = state.chatModes,
                            rules = state.rules,
                            links = state.links,
                            subBadges = state.channelDetails?.subscriberBadges.orEmpty(),
                            viewerCount = state.stream?.viewerCount,
                            onClose = {
                                        viewModel.setChatEnabled(false)
                                    }
                                )
                                if (!state.isChatEnabled) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Button(onClick = { viewModel.setChatEnabled(true) }) {
                                            Text(stringResource(R.string.show_chat))
                                        }
                                    }
                                }
                            }
                        }
                        PlaybackMode.AUDIO_WITH_CHAT -> {
                            // Top bar with LIVE + Quality, then chat below (no video area)
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // LIVE indicator / GO TO LIVE
                                        if (state.channelDetails?.livestream?.isLive == true || state.stream != null) {
                                            Card(
                                                colors = CardDefaults.cardColors(
                                                    containerColor = if (state.isLiveBehind)
                                                        Color.Gray.copy(alpha = 0.8f)
                                                    else
                                                        Color.Red.copy(alpha = 0.8f)
                                                ),
                                                modifier = Modifier.clickable { viewModel.seekToLive() }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = if (state.isLiveBehind) stringResource(R.string.go_to_live) else stringResource(R.string.live),
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                    if (state.isLiveBehind && state.liveBehindSeconds > 0) {
                                                        Text(
                                                            text = stringResource(R.string.live_latency_seconds, state.liveBehindSeconds),
                                                            color = Color.White,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = MaterialTheme.typography.labelSmall.fontSize * 0.8f
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Play/Pause button for audio-only mode
                                        Spacer(modifier = Modifier.width(8.dp))
                                        IconButton(onClick = { viewModel.onPlayPause() }) {
                                            Icon(
                                                imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (state.isPlaying) stringResource(R.string.pause) else stringResource(R.string.play)
                                            )
                                        }
                                        // Audio-only: mimic normal player's initial loading (no URL yet)
                                        if (state.isLoading && state.streamUrl == null) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (state.availableQualities.isNotEmpty()) {
                                            QualitySelector(
                                                qualities = state.availableQualities,
                                                selectedQuality = state.selectedQuality,
                                                onQualitySelected = { q ->
                                                    viewModel.setPlaybackMode(PlaybackMode.NORMAL)
                                                    viewModel.onQualitySelected(q)
                                                },
                                                onSelectChatOnly = { viewModel.setPlaybackMode(PlaybackMode.CHAT_ONLY) },
                                                onSelectAudioWithChat = { viewModel.setPlaybackMode(PlaybackMode.AUDIO_WITH_CHAT) },
                                                currentMode = state.playbackMode
                                            )
                                        }
                                    }
                                }

                                // Chat fills the rest
                                ChatSection(
                                    chatMessages = state.chatMessages,
                                    pinnedMessage = state.pinnedMessage,
                                    channelName = state.stream?.channel?.username ?: stringResource(R.string.channel_default_name),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                            giftBoards = state.giftBoards,
                            kickLeaders = state.kickLeaders,
                            chatModes = state.chatModes,
                            rules = state.rules,
                            links = state.links,
                            subBadges = state.channelDetails?.subscriberBadges.orEmpty(),
                            viewerCount = state.stream?.viewerCount,
                            onClose = { viewModel.setChatEnabled(false) }
                                )
                                if (!state.isChatEnabled) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Button(onClick = { viewModel.setChatEnabled(true) }) {
                                            Text(stringResource(R.string.show_chat))
                                        }
                                    }
                                }
                            }
                        }
                        PlaybackMode.NORMAL -> {
                            // Portrait mode - video on top, chat on bottom
                            androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize().imePadding()) {
                            val videoHeight = maxWidth * 9f / 16f
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Video player section (1/3 of screen)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .background(Color.Black)
                                ) {
                                    VideoPlayer(
                                        streamUrl = state.streamUrl,
                                        manifestUrl = state.manifestUrl,
                                        selectedQuality = state.selectedQuality,
                                        isPlaying = state.isPlaying,
                                        isMuted = state.isMuted,
                                        onBufferingChanged = { viewModel.setBuffering(it) },
                                        onPlayerClick = { viewModel.onControlsToggle() },
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Video controls overlay
                                    VideoPlayerControls(
                                        isPlaying = state.isPlaying,
                                        isBuffering = state.isBuffering,
                                        showControls = state.showControls,
                                        isFullscreen = state.isFullscreen,
                                        stream = state.stream,
                                        channelDetails = state.channelDetails,
                                        isFollowed = state.isFollowed,
                                        isMuted = state.isMuted,
                                        isLiveBehind = state.isLiveBehind,
                                        liveBehindSeconds = state.liveBehindSeconds,
                                        availableQualities = state.availableQualities,
                                        selectedQuality = state.selectedQuality,
                                        onPlayPause = { viewModel.onPlayPause() },
                                        onFullscreenToggle = { viewModel.onFullscreenToggle() },
                                        onMuteToggle = { viewModel.onMuteToggle() },
                                        onBackClick = onBackClick,
                                        onFollowClick = { viewModel.toggleFollow() },
                                        onQualitySelected = { quality -> viewModel.onQualitySelected(quality) },
                                        onSelectChatOnly = { viewModel.setPlaybackMode(PlaybackMode.CHAT_ONLY) },
                                        onSelectAudioWithChat = { viewModel.setPlaybackMode(PlaybackMode.AUDIO_WITH_CHAT) },
                                        onChannelClick = onChannelClick,
                                        onLiveClick = { viewModel.seekToLive() },
                                        showBottomBar = false,
                                        modifier = Modifier.fillMaxSize()
                                    )
// Minimal handle appears only after the chat has fully slid away.
                                if (!portraitChatVisible) {
                                    IconButton(
                                        onClick = {
                                            portraitChatVisible = true
                                            viewModel.setChatEnabled(true)
                                        },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 14.dp)
                                            .size(44.dp)
                                            .background(Color.Black.copy(alpha = 0.68f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.show_chat),
                                            tint = Color.White,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                }

                                // Chat slides completely below the player when dismissed.
                                AnimatedVisibility(
                                    visible = portraitChatVisible,
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    enter = slideInVertically(
                                        animationSpec = KdsMotion.spatial()
                                    ) { fullHeight -> fullHeight } + fadeIn(animationSpec = KdsMotion.effects()),
                                    exit = slideOutVertically(
                                        animationSpec = KdsMotion.spatial()
                                    ) { fullHeight -> fullHeight } + fadeOut(animationSpec = KdsMotion.effects())
                                ) {
                                    ChatSection(
                                        chatMessages = state.chatMessages,
                                        pinnedMessage = state.pinnedMessage,
                                        channelName = state.stream?.channel?.username ?: stringResource(R.string.channel_default_name),
                                        modifier = Modifier.fillMaxSize(),
                            islandHidden = state.showControls,
                            giftBoards = state.giftBoards,
                            kickLeaders = state.kickLeaders,
                            chatModes = state.chatModes,
                            rules = state.rules,
                            links = state.links,
                            subBadges = state.channelDetails?.subscriberBadges.orEmpty(),
                            viewerCount = state.stream?.viewerCount,
                            onClose = {
                                            portraitChatVisible = false
                                            viewModel.setChatEnabled(false)
                                        }
                                    )
                                }


                            }
                            // Controls card: slides down from the video over the top of the chat,
                            // covering the activity island until the controls hide again.
                            androidx.compose.animation.AnimatedVisibility(
                                visible = state.showControls,
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = videoHeight).clipToBounds(),
                                enter = slideInVertically(animationSpec = KdsMotion.spatial()) { -it } + fadeIn(KdsMotion.effects()),
                                exit = slideOutVertically(animationSpec = KdsMotion.spatial()) { -it } + fadeOut(KdsMotion.effects())
                            ) {
                                PortraitControlsCard(
                                    title = state.stream?.title.orEmpty(),
                                    channel = state.channelDetails?.user?.username ?: state.stream?.channel?.username.orEmpty(),
                                    viewers = state.channelDetails?.livestream?.viewerCount ?: state.stream?.viewerCount,
                                    isFollowed = state.isFollowed,
                                    isMuted = state.isMuted,
                                    isLiveBehind = state.isLiveBehind,
                                    liveBehindSeconds = state.liveBehindSeconds,
                                    qualities = state.availableQualities,
                                    selectedQuality = state.selectedQuality,
                                    playbackMode = state.playbackMode,
                                    onFollow = { viewModel.toggleFollow() },
                                    onMute = { viewModel.onMuteToggle() },
                                    onFullscreen = { viewModel.onFullscreenToggle() },
                                    onLive = { viewModel.seekToLive() },
                                    onQuality = { q -> viewModel.onQualitySelected(q) },
                                    onChatOnly = { viewModel.setPlaybackMode(PlaybackMode.CHAT_ONLY) },
                                    onAudioWithChat = { viewModel.setPlaybackMode(PlaybackMode.AUDIO_WITH_CHAT) }
                                )
                            }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Official-site style dropdown card with the player buttons (portrait). */
@Composable
private fun PortraitControlsCard(
    title: String,
    channel: String,
    viewers: Int?,
    isFollowed: Boolean,
    isMuted: Boolean,
    isLiveBehind: Boolean,
    liveBehindSeconds: Long,
    qualities: List<com.kicklite.data.model.StreamQuality>,
    selectedQuality: com.kicklite.data.model.StreamQuality,
    playbackMode: PlaybackMode,
    onFollow: () -> Unit,
    onMute: () -> Unit,
    onFullscreen: () -> Unit,
    onLive: () -> Unit,
    onQuality: (com.kicklite.data.model.StreamQuality) -> Unit,
    onChatOnly: () -> Unit,
    onAudioWithChat: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
    Column(
        Modifier.fillMaxWidth()
            .shadow(14.dp, shape)
            .clip(shape)
            .background(scheme.surfaceContainerHigh)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(channel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                if (title.isNotBlank()) {
                    Text(title, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
            if (viewers != null) {
                Text(com.kicklite.presentation.shared.formatCount(viewers), style = MaterialTheme.typography.labelLarge, color = scheme.tertiary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
            }
            IconButton(onClick = onFollow) {
                Icon(
                    if (isFollowed) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null,
                    tint = if (isFollowed) Color(0xFFFF5964) else scheme.onSurface
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            com.kicklite.presentation.player.components.LivePill(isLiveBehind = isLiveBehind, liveBehindSeconds = liveBehindSeconds, onClick = onLive)
            Spacer(Modifier.weight(1f))
            val shareContext = androidx.compose.ui.platform.LocalContext.current
            IconButton(onClick = {
                val slug = channel.lowercase().replace('_', '-')
                val text = "$channel is live on Kick: https://kick.com/$slug"
                shareContext.startActivity(
                    android.content.Intent.createChooser(
                        android.content.Intent(android.content.Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(android.content.Intent.EXTRA_TEXT, text),
                        null
                    )
                )
            }) {
                Icon(androidx.compose.material.icons.Icons.Default.Share, "Share stream", tint = scheme.onSurface)
            }
            IconButton(onClick = onMute) {
                Icon(if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp, if (isMuted) "Unmute" else "Mute", tint = scheme.onSurface)
            }
            if (qualities.isNotEmpty()) {
                QualitySelector(
                    qualities = qualities,
                    selectedQuality = selectedQuality,
                    onQualitySelected = onQuality,
                    onSelectChatOnly = onChatOnly,
                    onSelectAudioWithChat = onAudioWithChat,
                    currentMode = playbackMode,
                    asHdIcon = true
                )
            }
            IconButton(onClick = onFullscreen) {
                Icon(Icons.Default.Fullscreen, "Fullscreen", tint = scheme.onSurface)
            }
        }
    }
}
