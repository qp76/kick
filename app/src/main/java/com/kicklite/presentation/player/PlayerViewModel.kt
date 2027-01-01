package com.kicklite.presentation.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kicklite.domain.common.Resource
import com.kicklite.domain.model.LiveStream
import com.kicklite.domain.model.ChatMessage
import com.kicklite.data.remote.KickChatSocket
import com.kicklite.domain.model.ChannelDetails
import com.kicklite.domain.model.ChannelUser
import com.kicklite.domain.model.ChannelImage
import com.kicklite.domain.model.ChannelLivestream
import com.kicklite.domain.usecase.GetChannelDetailsUseCase
import com.kicklite.domain.usecase.GetChatHistoryUseCase
import com.kicklite.domain.usecase.IsChannelFollowedUseCase
import com.kicklite.domain.usecase.ToggleFollowChannelUseCase
import com.kicklite.data.repository.StreamQualityRepository
import com.kicklite.data.model.StreamQuality
import com.kicklite.data.local.QualityPreferences
import com.kicklite.presentation.player.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import javax.inject.Inject

@UnstableApi
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val getChannelDetailsUseCase: GetChannelDetailsUseCase,
    private val getChatHistoryUseCase: GetChatHistoryUseCase,
    private val isChannelFollowedUseCase: IsChannelFollowedUseCase,
    private val toggleFollowChannelUseCase: ToggleFollowChannelUseCase,
    private val pipModeManager: PipModeManager,
    private val streamQualityRepository: StreamQualityRepository,
    private val qualityPreferences: QualityPreferences,
    private val playerManager: PlayerManager,
    private val chatSocket: KickChatSocket,
    private val channelApi: com.kicklite.data.remote.KickChannelApi,
    private val dataSaverPrefs: com.kicklite.data.local.DataSaverPreferences,
    private val chatPrefs: com.kicklite.data.local.ChatPreferences
) : ViewModel() {

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var chatHistoryJob: Job? = null
    private var liveStatusJob: Job? = null
    private var currentChannelId: Long? = null
    private var isFirstChatLoad = true
    private var latestMessageTimestamp: String? = null
    private var cachedNormalQuality: StreamQuality? = null
    private var socketJob: Job? = null
    @Volatile private var socketConnected = false
    private var chatroomId: Long? = null
    
    init {
        // Load saved quality preference
        val savedQuality = qualityPreferences.getSavedQuality()
        _state.value = _state.value.copy(selectedQuality = savedQuality)
        
        // Load saved playback mode preference
        val savedModeName = qualityPreferences.getSavedPlaybackMode()
        val savedMode = try { savedModeName?.let { PlaybackMode.valueOf(it) } } catch (e: Exception) { null }
        if (savedMode != null) {
            _state.value = _state.value.copy(playbackMode = savedMode)
        }
        
        // Data saver: caps Auto quality at 480p
        viewModelScope.launch {
            dataSaverPrefs.enabled.collect { playerManager.setDataSaver(it) }
        }

        // Listen for PiP mode changes
        viewModelScope.launch {
            pipModeManager.pipModeEvents.collect { isInPip ->
                _state.value = _state.value.copy(isPipMode = isInPip)
            }
        }
    }
    
    companion object {
        private const val MAX_CHAT_MESSAGES = 300 // Maximum chat messages to keep
    }

    fun loadChannelData(channelSlug: String) {
        resetChatState()
        loadChannelDetails(channelSlug)
        // For PlayerScreen (without stream data), we'll use channel slug for follow status
        checkFollowStatus(channelSlug)
        // Ensure chat is enabled by default for fresh loads
        if (!_state.value.isChatEnabled) {
            _state.value = _state.value.copy(isChatEnabled = true)
        }
    }

    fun initializeWithStream(stream: LiveStream) {
        _state.value = _state.value.copy(
            stream = stream,
            isLoading = true,
            error = null
        )
        
        // Reset the previous room/socket BEFORE starting async channel loading.
        // Otherwise a fast channel-details response can set chatroomId and then be
        // erased by resetChatState(), leaving the first chat view disconnected.
        resetChatState()

        // Load real channel details to get playback URL.
        val username = stream.channel.username.lowercase()
        loadChannelDetails(username)

        // Load history independently; realtime starts as soon as channel metadata
        // provides the chatroom ID and does not wait for history to finish.
        if (_state.value.isChatEnabled) {
            loadChatHistory(stream.channel.id)
        }
        
        // Start auto refresh for live status
        startLiveStatusRefresh()
        
        // Check if channel is followed
        checkFollowStatus(stream.channel.id.toString())
    }

    private fun loadChannelDetails(channelSlug: String) {
        viewModelScope.launch {
            com.kicklite.util.debugLog("DEBUG: Loading channel details for slug: $channelSlug")
            getChannelDetailsUseCase(channelSlug).collect { resource ->
                when (resource) {
                    is Resource.Loading -> {
                        com.kicklite.util.debugLog("DEBUG: Channel details loading...")
                        _state.value = _state.value.copy(isLoading = true, error = null)
                    }
                    is Resource.Success -> {
                        resource.data?.let { channel ->
                            com.kicklite.util.debugLog("DEBUG: Channel details loaded successfully")
                            com.kicklite.util.debugLog("DEBUG: Playback URL: ${channel.playbackUrl}")
                            _state.value = _state.value.copy(
                                isLoading = false,
                                channelDetails = channel,
                                streamUrl = channel.playbackUrl, // Use real playback URL from API
                                manifestUrl = channel.playbackUrl, // Store manifest URL for quality loading
                                isPlaying = true, // Auto-start playback
                                error = null
                            )
                            // The chatroom ID is separate from the channel ID. Resolve it from
                            // channel metadata so live chat still connects when history is empty
                            // (for example, a quiet or newly opened chat).
                            loadChannelExtras(channel.slug)
                            channel.chatroomId?.let { roomId ->
                                // The chatroom from channel metadata is authoritative. If chat was
                                // started earlier from a history-derived id and it differs, reconnect.
                                if (chatroomId != null && chatroomId != roomId) stopSocket()
                                chatroomId = roomId
                                if (_state.value.isChatEnabled) ensureSocket()
                            }
                            com.kicklite.util.debugLog("DEBUG: Auto-starting playback")
                            
                            // Load available qualities
                            channel.playbackUrl?.let { url ->
                                loadStreamQualities(url)
                            }
                            // Apply current playback mode after URL is set
                            applyPlaybackModeForCurrentState()
                        }
                    }
                    is Resource.Error -> {
                        com.kicklite.util.debugLog("DEBUG: Channel details error: ${resource.message}")
                        // Fallback to mock URL if API fails
                        val currentStream = _state.value.stream
                        val fallbackUrl = if (currentStream != null) {
                            "https://ingest.kick.com/live/${currentStream.channel.slug}_source/playlist.m3u8"
                        } else {
                            null
                        }
                        com.kicklite.util.debugLog("DEBUG: Using fallback URL: $fallbackUrl")
                        
                        _state.value = _state.value.copy(
                            isLoading = false,
                            streamUrl = fallbackUrl,
                            manifestUrl = fallbackUrl, // Store manifest URL for quality loading
                            isPlaying = fallbackUrl != null, // Auto-start if we have a URL
                            error = if (fallbackUrl == null) resource.message else null
                        )
                        
                        if (fallbackUrl != null) {
                            com.kicklite.util.debugLog("DEBUG: Auto-starting playback with fallback URL")
                            // Load available qualities for fallback URL too
                            loadStreamQualities(fallbackUrl)
                            // Apply current playback mode after URL is set
                            applyPlaybackModeForCurrentState()
                        }
                    }
                }
            }
        }
    }

    private fun systemMessage(text: String) = ChatMessage(
        id = "sys-" + java.util.UUID.randomUUID(),
        chatId = 0, userId = 0, content = text, type = "system", metadata = null,
        sender = com.kicklite.domain.model.ChatSender(0, "", "", com.kicklite.domain.model.ChatIdentity("", emptyList())),
        createdAt = ""
    )

    /** Real gifted-sub leaderboards, chat restrictions, rules and links from the channel's public endpoints. */
    private fun loadChannelExtras(slug: String) {
        viewModelScope.launch {
            runCatching {
                val j = channelApi.getLeaderboards(slug).body() ?: return@runCatching
                fun list(key: String): List<Pair<String, Int>> =
                    j.getAsJsonArray(key)?.mapNotNull {
                        val o = it.asJsonObject
                        val n = o.get("username")?.asString ?: return@mapNotNull null
                        n to (o.get("quantity")?.asInt ?: 0)
                    }.orEmpty().sortedByDescending { it.second }
                val boards = GiftBoards(list("gifts"), list("gifts_week"), list("gifts_month"))
                if (!boards.isEmpty) _state.value = _state.value.copy(giftBoards = boards)
            }
        }
        viewModelScope.launch {
            runCatching {
                val root = channelApi.getChatroom(slug).body() ?: return@runCatching
                val j = root.getAsJsonObject("data") ?: root
                // The pinned message already in place when we join (the socket only announces new pins).
                runCatching {
                    val pm = j.get("pinned_message")?.takeIf { it.isJsonObject }?.asJsonObject
                    val msg = pm?.get("message")?.takeIf { it.isJsonObject }?.asJsonObject ?: pm
                    if (msg != null && _state.value.pinnedMessage == null) {
                        chatSocket.parseMessageJson(msg.toString())?.let {
                            _state.value = _state.value.copy(pinnedMessage = it)
                        }
                    }
                }
                fun on(key: String) = j.getAsJsonObject(key)?.get("enabled")?.asBoolean == true
                _state.value = _state.value.copy(
                    chatModes = ChatModes(
                        slowSeconds = if (on("slow_mode")) j.getAsJsonObject("slow_mode").get("message_interval")?.asInt ?: 0 else 0,
                        followersOnly = on("followers_mode"),
                        followersMinutes = j.getAsJsonObject("followers_mode")?.get("min_duration")?.asInt ?: 0,
                        subsOnly = on("subscribers_mode"),
                        emotesOnly = on("emotes_mode")
                    )
                )
            }
        }
        viewModelScope.launch {
            runCatching {
                val root = channelApi.getChatroomRules(slug).body() ?: return@runCatching
                val j = root.getAsJsonObject("data") ?: root
                val rules = j.get("rules")?.takeIf { !it.isJsonNull }?.asString?.trim()
                if (!rules.isNullOrBlank()) _state.value = _state.value.copy(rules = rules)
            }
        }
        viewModelScope.launch {
            runCatching {
                val el = channelApi.getLinks(slug).body() ?: return@runCatching
                val arr = when {
                    el.isJsonArray -> el.asJsonArray
                    el.isJsonObject -> el.asJsonObject.getAsJsonArray("data")
                    else -> null
                } ?: return@runCatching
                val links = arr.mapNotNull {
                    val o = it.asJsonObject
                    val url = o.get("link")?.asString?.takeIf { u -> u.isNotBlank() } ?: return@mapNotNull null
                    (o.get("description")?.takeIf { d -> !d.isJsonNull }?.asString?.takeIf { d -> d.isNotBlank() } ?: url) to url
                }
                _state.value = _state.value.copy(links = links)
            }
        }
    }

    private fun stopSocket() {
        socketJob?.cancel()
        socketJob = null
        socketConnected = false
    }

    private fun appendChatMessages(newOnes: List<ChatMessage>) {
        if (newOnes.isEmpty()) return
        val current = _state.value.chatMessages
        val ids = HashSet<String>(current.size * 2)
        current.forEach { ids.add(it.id) }
        val fresh = newOnes.filter { ids.add(it.id) }
        if (fresh.isEmpty()) return
        _state.value = _state.value.copy(chatMessages = (current + fresh).takeLast(chatPrefs.effectiveMaxMessages()))
    }

    // Live chat is delivered event-by-event over the WebSocket
    private fun ensureSocket() {
        val room = chatroomId ?: return
        if (socketJob != null) return
        val job = viewModelScope.launch {
            launch {
                val channelId = _state.value.stream?.channel?.id
            ?: _state.value.channelDetails?.user?.id
            ?: room
        chatSocket.connect(room, channelId).collect { ev ->
                    when (ev) {
                        is KickChatSocket.Event.Connected -> socketConnected = true
                        is KickChatSocket.Event.Disconnected -> socketConnected = false
                        is KickChatSocket.Event.Message -> appendChatMessages(listOf(ev.message))
                        is KickChatSocket.Event.Pinned -> _state.value = _state.value.copy(pinnedMessage = ev.message)
                        is KickChatSocket.Event.Gift -> {
                            val cur = _state.value
                            if (ev.kicks > 0) _state.value = cur.copy(
                                kickLeaders = cur.kickLeaders + (ev.username to ((cur.kickLeaders[ev.username] ?: 0) + ev.kicks))
                            )
                        }
                        is KickChatSocket.Event.Leaderboard -> _state.value = _state.value.copy(
                            giftBoards = GiftBoards(ev.all, ev.week, ev.month)
                        )
                        is KickChatSocket.Event.Deleted -> {
                            val cur = _state.value
                            _state.value = cur.copy(chatMessages = cur.chatMessages.filterNot { it.id == ev.messageId })
                        }
                        is KickChatSocket.Event.Banned -> {
                            val cur = _state.value
                            val label = if (ev.permanent) "${ev.username} was banned" else "${ev.username} was timed out" + if (ev.minutes > 0) " for ${ev.minutes} min" else ""
                            _state.value = cur.copy(chatMessages = cur.chatMessages.filterNot { it.sender.username.equals(ev.username, true) && it.type != "system" })
                            appendChatMessages(listOf(systemMessage(label)))
                        }
                        is KickChatSocket.Event.KicksGift -> appendChatMessages(listOf(
                            ChatMessage(
                                id = "kicks-" + java.util.UUID.randomUUID(),
                                chatId = 0, userId = 0, content = ev.text, type = "kicks",
                                metadata = org.json.JSONObject().put("amount", ev.amount).put("name", ev.giftName).toString(),
                                sender = com.kicklite.domain.model.ChatSender(0, "", ev.username, com.kicklite.domain.model.ChatIdentity(ev.color, emptyList())),
                                createdAt = ""
                            )
                        ))
                        is KickChatSocket.Event.Notice -> appendChatMessages(listOf(systemMessage(ev.text)))
                        is KickChatSocket.Event.Followers -> _state.value = _state.value.copy(liveFollowers = ev.count)
                        is KickChatSocket.Event.Live -> if (!ev.isLive) appendChatMessages(listOf(systemMessage("Stream ended")))
                    }
                }
            }
            kotlinx.coroutines.awaitCancellation()
        }
        socketJob = job
        startChatWatchdog()
        // The socket flow owns reconnects; completion only clears the job reference.
        job.invokeOnCompletion {
            socketConnected = false
            if (socketJob === job) socketJob = null
        }
    }

    private var chatWatchJob: Job? = null

    /** If live chat has not come up shortly after entering (or drops for good), restart it. */
    private fun startChatWatchdog() {
        if (chatWatchJob?.isActive == true) return
        chatWatchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(12_000)
            while (true) {
                if (_state.value.isChatEnabled && chatroomId != null && !socketConnected) {
                    stopSocket()
                    ensureSocket()
                }
                kotlinx.coroutines.delay(20_000)
            }
        }
    }

    /** Called when the player screen comes back to the foreground. */
    fun onScreenResumed() {
        if (_state.value.isChatEnabled && chatroomId != null && !socketConnected) {
            stopSocket()
            ensureSocket()
        }
    }

    private fun resetChatState() {
        chatWatchJob?.cancel()
        chatWatchJob = null
        chatHistoryJob?.cancel()
        chatHistoryJob = null
        stopSocket()
        chatroomId = null
        isFirstChatLoad = true
        latestMessageTimestamp = null
        _state.value = _state.value.copy(chatMessages = emptyList(), pinnedMessage = null, giftBoards = GiftBoards(), kickLeaders = emptyMap(), chatModes = ChatModes(), rules = null, links = emptyList(), liveFollowers = null)
    }
    
    private fun loadChatHistory(channelId: Long) {
        // Never stack slow history requests; a stalled request must not create an ever-growing
        // queue of refresh jobs and make the chat appear frozen.
        if (chatHistoryJob?.isActive == true) return
        chatHistoryJob = viewModelScope.launch {
            getChatHistoryUseCase(channelId).collect { resource ->
                when (resource) {
                    is Resource.Success -> {
                        resource.data?.let { chatResponse ->
                            val newMessages = chatResponse.messages
                            com.kicklite.util.debugLog("DEBUG: Chat loaded - ${newMessages.size} messages, first load: $isFirstChatLoad")
                            
                            if (isFirstChatLoad) {
                                // İlk yükleme - tüm mesajları created_at'e göre sırala
                                val sortedMessages = newMessages.sortedBy { it.createdAt }
                                com.kicklite.util.debugLog("DEBUG: First load - sorted ${sortedMessages.size} messages")
                                _state.value = _state.value.copy(
                                    chatMessages = sortedMessages.takeLast(MAX_CHAT_MESSAGES)
                                )
                                
                                // En son mesajın timestamp'ini kaydet
                                latestMessageTimestamp = sortedMessages.lastOrNull()?.createdAt
                                if (chatroomId == null) chatroomId = sortedMessages.lastOrNull()?.chatId?.takeIf { it > 0 }
                                com.kicklite.util.debugLog("DEBUG: Latest timestamp set to: $latestMessageTimestamp")
                                isFirstChatLoad = false
                            } else {
                                appendChatMessages(newMessages.sortedBy { it.createdAt })
                                if (chatroomId == null) chatroomId = newMessages.lastOrNull()?.chatId?.takeIf { it > 0 }
                            }
                            ensureSocket()
                        }
                    }
                    is Resource.Error -> {
                        com.kicklite.util.debugLog("DEBUG: Chat loading error: ${resource.message}")
                        // Chat errors are not critical, don't show to user
                    }
                    is Resource.Loading -> {
                        // Don't show chat loading
                    }
                }
            }
        }
    }

    fun onPlayPause() {
        val newPlaying = !_state.value.isPlaying
        _state.value = _state.value.copy(isPlaying = newPlaying)
        // Ensure playback toggles even when no VideoPlayer is present (e.g., AUDIO_WITH_CHAT portrait)
        when (_state.value.playbackMode) {
            PlaybackMode.AUDIO_WITH_CHAT -> {
                if (newPlaying) playerManager.play() else playerManager.pause()
            }
            else -> { /* NORMAL handled by VideoPlayer, CHAT_ONLY stays paused */ }
        }
    }

    fun onFullscreenToggle() {
        _state.value = _state.value.copy(
            isFullscreen = !_state.value.isFullscreen
        )
    }
    
    fun prepareForPipMode() {
        // First enter fullscreen if not already
        if (!_state.value.isFullscreen) {
            _state.value = _state.value.copy(isFullscreen = true)
        }
    }

    fun onPipModeEnter() {
        _state.value = _state.value.copy(
            isPipMode = true,
            showControls = false
        )
    }

    fun onPipModeExit() {
        _state.value = _state.value.copy(
            isPipMode = false,
            showControls = true
        )
    }

    fun onControlsToggle() {
        _state.value = _state.value.copy(
            showControls = !_state.value.showControls
        )
    }

    fun onMuteToggle() {
        _state.value = _state.value.copy(
            isMuted = !_state.value.isMuted
        )
    }

    fun seekToLive() {
        playerManager.seekToLive()
    }

    fun updateLiveStatus() {
        val isLiveBehind = playerManager.isLiveBehind()
        val liveBehindSeconds = playerManager.getLiveBehindSeconds()
        
        _state.value = _state.value.copy(
            isLiveBehind = isLiveBehind,
            liveBehindSeconds = liveBehindSeconds
        )
    }

    fun setBuffering(isBuffering: Boolean) {
        _state.value = _state.value.copy(isBuffering = isBuffering)
    }

    fun retry() {
        val channelSlug = _state.value.stream?.channel?.slug ?: _state.value.channelDetails?.slug
        if (channelSlug != null) {
            val mode = _state.value.playbackMode
            _state.value = PlayerState(playbackMode = mode)
            loadChannelData(channelSlug)
        }
    }

    fun onCleanup() {
        // Don't stop video when mini player is showing
        // Just hide controls and keep playing in background
        _state.value = _state.value.copy(
            showControls = false,
            isBuffering = false
            // Keep isPlaying = true to continue audio playback
        )
    }
    
    fun forceCleanup() {
        // Force cleanup when mini player is also closed
        _state.value = _state.value.copy(
            isPlaying = false,
            showControls = false,
            isBuffering = false
        )
    }

    // region Playback modes
    fun setPlaybackMode(mode: PlaybackMode) {
        val previous = _state.value.playbackMode
        if (previous == mode) return

        _state.value = _state.value.copy(playbackMode = mode)
        // Persist playback mode selection
        qualityPreferences.savePlaybackMode(mode.name)

        when (mode) {
            PlaybackMode.CHAT_ONLY -> {
                // Stop playback entirely and show chat only
                _state.value = _state.value.copy(isPlaying = false, isFullscreen = false)
                playerManager.pause()
                playerManager.setVideoEnabled(false)
            }
            PlaybackMode.AUDIO_WITH_CHAT -> {
                // Keep audio playing, hide video track
                _state.value = _state.value.copy(isFullscreen = false)
                playerManager.setVideoEnabled(false)
                // Ensure playback is on if we had a stream
                if (_state.value.streamUrl != null) {
                    // Cache current selected quality to restore on NORMAL
                    if (cachedNormalQuality == null) cachedNormalQuality = _state.value.selectedQuality

                    // Choose lowest bandwidth quality for minimal data usage
                    val lowQuality = _state.value.availableQualities
                        .filter { it.id != "auto" }
                        .minByOrNull { it.bandwidth }
                        ?: _state.value.selectedQuality

                    // Switch player to low quality without saving preference
                    _state.value.manifestUrl?.let { manifest ->
                        playerManager.setStreamQuality(lowQuality, manifest, PlayerManager.StreamType.LIVE_STREAM, savePreference = false)
                    }

                    // Keep audio playing
                    _state.value = _state.value.copy(isPlaying = true, selectedQuality = lowQuality)
                    playerManager.play()
                }
            }
            PlaybackMode.NORMAL -> {
                // Restore video and normal behavior
                playerManager.setVideoEnabled(true)
                // Restore previous quality if cached
                val restore = cachedNormalQuality
                if (restore != null && _state.value.manifestUrl != null) {
                    playerManager.setStreamQuality(restore, _state.value.manifestUrl!!, PlayerManager.StreamType.LIVE_STREAM, savePreference = false)
                    _state.value = _state.value.copy(selectedQuality = restore)
                }
                cachedNormalQuality = null
                // If we have a stream, auto-resume playback when leaving chat-only
                if (_state.value.streamUrl != null) {
                    _state.value = _state.value.copy(isPlaying = true)
                    playerManager.play()
                }
            }
        }
    }
    // endregion

    private fun checkFollowStatus(channelId: String) {
        viewModelScope.launch {
            isChannelFollowedUseCase(channelId).collect { isFollowed ->
                _state.value = _state.value.copy(isFollowed = isFollowed)
            }
        }
    }

    fun toggleFollow() {
        val currentState = _state.value
        val stream = currentState.stream
        val channelDetails = currentState.channelDetails
        
        val channelId = when {
            stream != null -> stream.channel.id.toString()
            channelDetails != null -> channelDetails.user.id.toString()
            else -> return
        }
        
        val username = when {
            stream != null -> stream.channel.username
            channelDetails != null -> channelDetails.user.username
            else -> ""
        }

        viewModelScope.launch {
            try {
                toggleFollowChannelUseCase(channelId, currentState.isFollowed, username)
                // State will be updated automatically through the flow from checkFollowStatus
            } catch (e: Exception) {
                // Handle error if needed
                com.kicklite.util.debugLog("DEBUG: Error toggling follow: ${e.message}")
            }
        }
    }
    
    /**
     * The websocket is the live delivery path. Do not poll chat history on a timer:
     * polling creates visible bursts and duplicates the event stream. History is
     * loaded once on entry; the socket reconnect loop owns subsequent delivery.
     */
    private fun stopChatAutoRefresh() {
        stopSocket()
        currentChannelId = null
    }

    fun setChatEnabled(enabled: Boolean) {
        val wasEnabled = _state.value.isChatEnabled
        if (wasEnabled == enabled) return

        _state.value = _state.value.copy(isChatEnabled = enabled)
        val channelId = _state.value.stream?.channel?.id
        if (!enabled) {
            // Stop live delivery and clear retained messages while chat is hidden.
            stopChatAutoRefresh()
            chatHistoryJob?.cancel()
            chatHistoryJob = null
            _state.value = _state.value.copy(chatMessages = emptyList())
        } else if (channelId != null) {
            // Reconnect realtime immediately when chat becomes visible. History is
            // a one-time backfill and must never gate the live event stream.
            isFirstChatLoad = true
            latestMessageTimestamp = null
            if (chatroomId != null) ensureSocket()
            loadChatHistory(channelId)
        }
    }
    
    private fun startLiveStatusRefresh() {
        // Cancel previous refresh job if exists
        liveStatusJob?.cancel()
        
        liveStatusJob = viewModelScope.launch {
            while (coroutineContext[Job]?.isActive == true) {
                delay(2000) // 2 saniyede bir güncelle
                updateLiveStatus()
            }
        }
    }
    
    private fun stopLiveStatusRefresh() {
        liveStatusJob?.cancel()
        liveStatusJob = null
    }
    
    fun loadStreamQualities(manifestUrl: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoadingQualities = true)
            
            try {
                val streamManifest = streamQualityRepository.getStreamQualities(manifestUrl)
                val savedQuality = qualityPreferences.getSavedQuality()
                
                // Try to find the saved quality in available qualities
                val selectedQuality = if (savedQuality.id != "auto") {
                    streamManifest.qualities.find { it.id == savedQuality.id }
                        ?: streamManifest.qualities.find { it.name == savedQuality.name }
                        ?: StreamQuality.AUTO
                } else {
                    StreamQuality.AUTO
                }
                
                _state.value = _state.value.copy(
                    availableQualities = streamManifest.qualities,
                    selectedQuality = selectedQuality,
                    isLoadingQualities = false
                )
                com.kicklite.util.debugLog("DEBUG: Loaded ${streamManifest.qualities.size} stream qualities")
                com.kicklite.util.debugLog("DEBUG: Selected quality: ${selectedQuality.name} (from preferences)")
                
                // If mode is non-normal, adjust behavior now that we know qualities
                when (_state.value.playbackMode) {
                    PlaybackMode.AUDIO_WITH_CHAT -> {
                        // Cache current selected to restore when back to NORMAL
                        if (cachedNormalQuality == null) cachedNormalQuality = selectedQuality
                        val lowQuality = streamManifest.qualities
                            .filter { it.id != "auto" }
                            .minByOrNull { it.bandwidth }
                            ?: selectedQuality
                        _state.value.manifestUrl?.let { manifest ->
                            playerManager.setStreamQuality(lowQuality, manifest, PlayerManager.StreamType.LIVE_STREAM, savePreference = false)
                        }
                        _state.value = _state.value.copy(selectedQuality = lowQuality)
                        playerManager.setVideoEnabled(false)
                        _state.value = _state.value.copy(isPlaying = true)
                        playerManager.play()
                    }
                    PlaybackMode.CHAT_ONLY -> {
                        playerManager.setVideoEnabled(false)
                        _state.value = _state.value.copy(isPlaying = false)
                        playerManager.pause()
                    }
                    else -> Unit
                }
            } catch (e: Exception) {
                com.kicklite.util.debugLog("DEBUG: Failed to load stream qualities: ${e.message}")
                _state.value = _state.value.copy(
                    availableQualities = listOf(StreamQuality.AUTO),
                    selectedQuality = StreamQuality.AUTO,
                    isLoadingQualities = false
                )
            }
        }
    }
    
    fun onQualitySelected(quality: StreamQuality) {
        val manifestUrl = _state.value.manifestUrl
        if (manifestUrl != null) {
            _state.value = _state.value.copy(selectedQuality = quality)
            // Save the selected quality preference
            qualityPreferences.saveSelectedQuality(quality)
            com.kicklite.util.debugLog("DEBUG: Quality selected and saved: ${quality.name}")
            // Quality change will be handled by VideoPlayer component
        }
    }

    override fun onCleared() {
        super.onCleared()
        chatWatchJob?.cancel()
        stopChatAutoRefresh()
        stopLiveStatusRefresh()
    }

    private fun applyPlaybackModeForCurrentState() {
        when (_state.value.playbackMode) {
            PlaybackMode.CHAT_ONLY -> {
                _state.value = _state.value.copy(isPlaying = false, isFullscreen = false)
                playerManager.pause()
                playerManager.setVideoEnabled(false)
            }
            PlaybackMode.AUDIO_WITH_CHAT -> {
                _state.value = _state.value.copy(isFullscreen = false)
                playerManager.setVideoEnabled(false)
                if (_state.value.streamUrl != null) {
                    _state.value = _state.value.copy(isPlaying = true)
                    playerManager.play()
                }
            }
            else -> Unit
        }
    }
}
