package com.kicklite.presentation.channel_profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kicklite.domain.model.ChannelDetails
import com.kicklite.domain.model.ChannelVideo
import com.kicklite.domain.usecase.GetChannelDetailsUseCase
import com.kicklite.domain.usecase.GetChannelVideosUseCase
import com.kicklite.domain.usecase.ToggleFollowChannelUseCase
import com.kicklite.domain.usecase.IsChannelFollowedUseCase
import com.kicklite.domain.usecase.GetChannelClipsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChannelProfileViewModel @Inject constructor(
    private val getChannelDetailsUseCase: GetChannelDetailsUseCase,
    private val getChannelVideosUseCase: GetChannelVideosUseCase,
    private val toggleFollowChannelUseCase: ToggleFollowChannelUseCase,
    private val isChannelFollowedUseCase: IsChannelFollowedUseCase,
    private val getChannelClipsUseCase: GetChannelClipsUseCase,
    private val watchHistoryManager: com.kicklite.data.local.VideoWatchHistoryManager,
    private val channelApi: com.kicklite.data.remote.KickChannelApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChannelProfileUiState())
    val uiState: StateFlow<ChannelProfileUiState> = _uiState.asStateFlow()

    /** Links, chat rules and top gifters shown on the About tab. */
    private fun loadExtras(slug: String) {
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
                _uiState.value = _uiState.value.copy(links = links)
            }
        }
        viewModelScope.launch {
            runCatching {
                val root = channelApi.getChatroomRules(slug).body() ?: return@runCatching
                val j = root.getAsJsonObject("data") ?: root
                val rules = j.get("rules")?.takeIf { !it.isJsonNull }?.asString?.trim()
                if (!rules.isNullOrBlank()) _uiState.value = _uiState.value.copy(rules = rules)
            }
        }
        viewModelScope.launch {
            runCatching {
                val j = channelApi.getLeaderboards(slug).body() ?: return@runCatching
                val top = j.getAsJsonArray("gifts")?.mapNotNull {
                    val o = it.asJsonObject
                    (o.get("username")?.asString ?: return@mapNotNull null) to (o.get("quantity")?.asInt ?: 0)
                }.orEmpty().sortedByDescending { it.second }.take(5)
                _uiState.value = _uiState.value.copy(topGifters = top)
            }
        }
    }

    fun loadChannelProfile(username: String) {
        com.kicklite.util.debugLog("DEBUG: Loading channel profile for: $username")
        
        // Reset follow state
        _uiState.value = _uiState.value.copy(isFollowed = false)
        
        // Load channel details
        viewModelScope.launch {
            getChannelDetailsUseCase(username).collect { resource ->
                when (resource) {
                    is com.kicklite.domain.common.Resource.Loading -> {
                        _uiState.value = _uiState.value.copy(
                            isLoadingChannel = true,
                            channelError = null
                        )
                    }
                    is com.kicklite.domain.common.Resource.Success -> {
                        com.kicklite.util.debugLog("DEBUG: Channel details loaded: ${resource.data?.slug}")
                        _uiState.value = _uiState.value.copy(
                            isLoadingChannel = false,
                            channelDetails = resource.data,
                            channelError = null
                        )
                        
                        resource.data?.slug?.let { loadExtras(it) }
                        // Check follow status when channel details are loaded
                        resource.data?.let { channelDetails ->
                            checkFollowStatus(channelDetails.id)
                        }
                    }
                    is com.kicklite.domain.common.Resource.Error -> {
                        com.kicklite.util.debugLog("DEBUG: Channel details error: ${resource.message}")
                        _uiState.value = _uiState.value.copy(
                            isLoadingChannel = false,
                            channelError = resource.message
                        )
                    }
                }
            }
        }

        // Load channel videos
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingVideos = true, videosError = null)
            
            try {
                getChannelVideosUseCase(username).collect { result ->
                    if (result.isSuccess) {
                        val videos = result.getOrNull() ?: emptyList()
                        com.kicklite.util.debugLog("DEBUG: Channel videos loaded: ${videos.size} videos")
                        _uiState.value = _uiState.value.copy(
                            isLoadingVideos = false,
                            videos = videos,
                            videosError = null
                        )
                    } else {
                        val exception = result.exceptionOrNull()
                        com.kicklite.util.debugLog("DEBUG: Channel videos error: ${exception?.message}")
                        _uiState.value = _uiState.value.copy(
                            isLoadingVideos = false,
                            videosError = exception?.message ?: "Failed to load videos"
                        )
                    }
                }
            } catch (exception: Exception) {
                com.kicklite.util.debugLog("DEBUG: Channel videos exception: ${exception.message}")
                _uiState.value = _uiState.value.copy(
                    isLoadingVideos = false,
                    videosError = exception.message ?: "Failed to load videos"
                )
            }
        }
        
        // Load channel clips (initial)
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingClips = true, clipsError = null)
            try {
                getChannelClipsUseCase(username, sort = clipsSort, time = clipsTime, cursor = null).collect { result ->
                    if (result.isSuccess) {
                        val (clips, nextCursor) = result.getOrNull() ?: Pair(emptyList(), null)
                        com.kicklite.util.debugLog("DEBUG: Channel clips loaded: ${clips.size} clips")
                        _uiState.value = _uiState.value.copy(
                            isLoadingClips = false,
                            clips = clips,
                            clipsNextCursor = nextCursor,
                            clipsError = null
                        )
                    } else {
                        val exception = result.exceptionOrNull()
                        com.kicklite.util.debugLog("DEBUG: Channel clips error: ${exception?.message}")
                        _uiState.value = _uiState.value.copy(
                            isLoadingClips = false,
                            clipsError = exception?.message ?: "Failed to load clips"
                        )
                    }
                }
            } catch (e: Exception) {
                com.kicklite.util.debugLog("DEBUG: Channel clips exception: ${e.message}")
                _uiState.value = _uiState.value.copy(
                    isLoadingClips = false,
                    clipsError = e.message ?: "Failed to load clips"
                )
            }
        }
    }
    
    private fun checkFollowStatus(channelId: Long) {
        viewModelScope.launch {
            try {
                com.kicklite.util.debugLog("DEBUG: Checking follow status for channelId: $channelId")
                val isFollowed = isChannelFollowedUseCase(channelId)
                com.kicklite.util.debugLog("DEBUG: Channel $channelId follow status: $isFollowed")
                _uiState.value = _uiState.value.copy(isFollowed = isFollowed)
            } catch (e: Exception) {
                com.kicklite.util.debugLog("DEBUG: Error checking follow status: ${e.message}")
                // Don't show error for follow status check
            }
        }
    }
    
    fun toggleFollowStatus() {
        val channelDetails = _uiState.value.channelDetails ?: return
        val isCurrentlyFollowed = _uiState.value.isFollowed
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isFollowLoading = true)
            
            try {
                toggleFollowChannelUseCase(
                    channelId = channelDetails.id.toString(),
                    isCurrentlyFollowed = isCurrentlyFollowed,
                    username = channelDetails.user.username
                )
                
                // Update the UI state immediately
                _uiState.value = _uiState.value.copy(
                    isFollowed = !isCurrentlyFollowed,
                    isFollowLoading = false
                )
                
                com.kicklite.util.debugLog("DEBUG: Successfully ${if (isCurrentlyFollowed) "unfollowed" else "followed"} channel")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isFollowLoading = false)
                com.kicklite.util.debugLog("DEBUG: Exception during follow toggle: ${e.message}")
            }
        }
    }
    
    fun refreshFollowStatus() {
        val channelDetails = _uiState.value.channelDetails
        if (channelDetails != null) {
            checkFollowStatus(channelDetails.id)
        }
    }

    fun getCurrentChannelDetails(): ChannelDetails? {
        return _uiState.value.channelDetails
    }

    // Expose current clips sort/time
    private val clipsSort: String
        get() = _uiState.value.clipsSort
    private val clipsTime: String
        get() = _uiState.value.clipsTime

    fun setClipsFilter(sort: String, time: String) {
        val username = _uiState.value.channelDetails?.user?.username ?: return
        _uiState.value = _uiState.value.copy(clipsSort = sort, clipsTime = time)
        refreshClips(username)
    }

    fun refreshClips(username: String? = null) {
        val user = username ?: _uiState.value.channelDetails?.user?.username ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingClips = true, clipsError = null)
            try {
                getChannelClipsUseCase(user, sort = clipsSort, time = clipsTime, cursor = null).collect { result ->
                    if (result.isSuccess) {
                        val (clips, nextCursor) = result.getOrNull() ?: Pair(emptyList(), null)
                        _uiState.value = _uiState.value.copy(
                            isLoadingClips = false,
                            clips = clips,
                            clipsNextCursor = nextCursor,
                            clipsError = null
                        )
                    } else {
                        val exception = result.exceptionOrNull()
                        _uiState.value = _uiState.value.copy(
                            isLoadingClips = false,
                            clipsError = exception?.message ?: "Failed to load clips"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingClips = false,
                    clipsError = e.message ?: "Failed to load clips"
                )
            }
        }
    }

    fun loadMoreClips() {
        val username = _uiState.value.channelDetails?.user?.username ?: return
        val cursor = _uiState.value.clipsNextCursor ?: return
        if (_uiState.value.isLoadingClips) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingClips = true)
            try {
                getChannelClipsUseCase(username, sort = clipsSort, time = clipsTime, cursor = cursor).collect { result ->
                    if (result.isSuccess) {
                        val (newClips, nextCursor) = result.getOrNull() ?: Pair(emptyList(), null)
                        _uiState.value = _uiState.value.copy(
                            isLoadingClips = false,
                            clips = _uiState.value.clips + newClips,
                            clipsNextCursor = nextCursor
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoadingClips = false
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoadingClips = false)
            }
        }
    }
    
    /**
     * Get video watch progress for a specific video
     * Returns percentage (0.0 to 1.0) of how much the video has been watched
     */
    fun getVideoWatchProgress(videoId: String, username: String): Float {
        return try {
            val watchHistory = watchHistoryManager.getWatchPosition(videoId, username)
            if (watchHistory != null && watchHistory.totalDuration > 0) {
                // If video is marked as completed, don't show progress bar
                if (watchHistory.isCompleted) {
                    com.kicklite.util.debugLog("DEBUG: Video $videoId is completed - no progress bar shown")
                    return 0f
                }
                
                val progress = watchHistory.lastWatchedPosition.toFloat() / watchHistory.totalDuration.toFloat()
                val clampedProgress = progress.coerceIn(0f, 1f)
                
                com.kicklite.util.debugLog("DEBUG: Video $videoId progress: ${(clampedProgress * 100).toInt()}% (${watchHistory.lastWatchedPosition}ms/${watchHistory.totalDuration}ms)")
                
                clampedProgress
            } else {
                com.kicklite.util.debugLog("DEBUG: No watch history for video $videoId")
                0f
            }
        } catch (e: Exception) {
            com.kicklite.util.debugLog("DEBUG: Error getting watch progress for video $videoId: ${e.message}")
            0f
        }
    }
    
    /**
     * Check if video has been completed (watched more than 90%)
     */
    fun isVideoCompleted(videoId: String, username: String): Boolean {
        return try {
            val isCompleted = watchHistoryManager.isVideoCompleted(videoId, username)
            com.kicklite.util.debugLog("DEBUG: Video $videoId completion status: $isCompleted")
            isCompleted
        } catch (e: Exception) {
            com.kicklite.util.debugLog("DEBUG: Error checking completion for video $videoId: ${e.message}")
            false
        }
    }
}

data class ChannelProfileUiState(
    val links: List<Pair<String, String>> = emptyList(),
    val rules: String? = null,
    val topGifters: List<Pair<String, Int>> = emptyList(),
    val isLoadingChannel: Boolean = false,
    val isLoadingVideos: Boolean = false,
    val isLoadingClips: Boolean = false,
    val channelDetails: ChannelDetails? = null,
    val videos: List<ChannelVideo> = emptyList(),
    val clips: List<com.kicklite.domain.model.ChannelClip> = emptyList(),
    val channelError: String? = null,
    val videosError: String? = null,
    val clipsError: String? = null,
    val clipsNextCursor: String? = null,
    val clipsSort: String = "view",
    val clipsTime: String = "week",
    val isFollowed: Boolean = false,
    val isFollowLoading: Boolean = false
)
