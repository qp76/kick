package com.kicklite.presentation.following

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kicklite.domain.common.Resource
import com.kicklite.domain.model.LiveStream
import com.kicklite.domain.model.StreamChannel
import com.kicklite.domain.model.StreamCategory
import com.kicklite.domain.model.StreamThumbnail
import com.kicklite.domain.usecase.GetFollowedChannelsUseCase
import com.kicklite.domain.usecase.GetPopularStreamsUseCase
import com.kicklite.domain.usecase.GetChannelDetailsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import javax.inject.Inject

@HiltViewModel
class FollowingViewModel @Inject constructor(
    private val getFollowedChannelsUseCase: GetFollowedChannelsUseCase,
    private val getPopularStreamsUseCase: GetPopularStreamsUseCase,
    private val getChannelDetailsUseCase: GetChannelDetailsUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(FollowingState())
    val state: StateFlow<FollowingState> = _state.asStateFlow()

    init { loadFollowedContent() }

    fun loadFollowedContent() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                getFollowedChannelsUseCase.getFollowedChannelsWithUsernames().collect { followedChannels ->
                    _state.value = _state.value.copy(followedChannelIds = followedChannels.map { it.channelId }.toSet())
                    if (followedChannels.isEmpty()) {
                        _state.value = _state.value.copy(isLoading = false, liveStreams = emptyList(), offlineChannels = emptyList())
                        return@collect
                    }
                    loadAllFollowedChannels(followedChannels)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = e.message ?: "Unable to load followed channels")
            }
        }
    }

    private suspend fun loadAllFollowedChannels(followedChannels: List<com.kicklite.data.local.FollowPreferences.FollowedChannel>) {
        try {
            val channelDetailsList = followedChannels.map { followedChannel ->
                viewModelScope.async {
                    try {
                        var details: com.kicklite.domain.model.ChannelDetails? = null
                        getChannelDetailsUseCase(followedChannel.username).collect { resource ->
                            when (resource) {
                                is Resource.Success -> details = resource.data
                                is Resource.Error -> Unit
                                is Resource.Loading -> Unit
                            }
                        }
                        details
                    } catch (_: Exception) { null }
                }
            }.awaitAll().filterNotNull()

            val (liveChannels, offlineChannels) = channelDetailsList.partition { it.livestream?.isLive == true || it.livestream != null }
            val liveStreams = liveChannels.mapNotNull { channel ->
                channel.livestream?.let { live ->
                    val previewUrl = live.thumbnail?.src?.takeIf { it.isNotBlank() }
                        ?: channel.bannerImage?.src?.takeIf { it.isNotBlank() }
                        ?: channel.bannerImage?.url?.takeIf { it.isNotBlank() }
                        ?: channel.offlineBannerImage?.src?.takeIf { it.isNotBlank() }
                        ?: channel.offlineBannerImage?.url?.takeIf { it.isNotBlank() }
                    LiveStream(
                        id = live.id.toString(),
                        title = live.sessionTitle,
                        viewerCount = live.viewerCount,
                        thumbnail = previewUrl?.let { StreamThumbnail(it) },
                        startTime = live.startTime ?: live.createdAt,
                        channel = StreamChannel(
                            id = channel.id,
                            username = channel.user.username,
                            slug = channel.slug,
                            profilePic = channel.user.profilePic
                        ),
                        category = StreamCategory(
                            id = live.categories.firstOrNull()?.id ?: 0,
                            name = live.categories.firstOrNull()?.name ?: "Just Chatting",
                            slug = live.categories.firstOrNull()?.slug ?: "just-chatting"
                        ),
                        language = live.language,
                        isMature = live.isMature,
                        tags = live.tags
                    )
                }
            }.sortedByDescending { it.viewerCount }

            _state.value = _state.value.copy(
                liveStreams = liveStreams,
                offlineChannels = offlineChannels,
                isLoading = false,
                isRefreshing = false,
                error = null
            )
        } catch (e: Exception) {
            _state.value = _state.value.copy(isLoading = false, isRefreshing = false, error = e.message ?: "Unable to load followed channels")
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isRefreshing = true, error = null)
            try {
                getFollowedChannelsUseCase.getFollowedChannelsWithUsernames().collect { followedChannels ->
                    _state.value = _state.value.copy(followedChannelIds = followedChannels.map { it.channelId }.toSet())
                    if (followedChannels.isEmpty()) {
                        _state.value = _state.value.copy(isRefreshing = false, liveStreams = emptyList(), offlineChannels = emptyList())
                        return@collect
                    }
                    loadAllFollowedChannels(followedChannels)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(isRefreshing = false, error = e.message ?: "Unable to refresh followed channels")
            }
        }
    }

    fun retry() = loadFollowedContent()
}
