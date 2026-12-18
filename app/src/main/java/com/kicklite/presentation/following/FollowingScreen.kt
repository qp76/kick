@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.following

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.kicklite.designsystem.components.KdsShapedAvatar
import com.kicklite.presentation.home.components.StreamShelfCard
import com.kicklite.presentation.settings.KickAuthViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kicklite.R
import com.kicklite.designsystem.components.KdsLiveStatusChip
import com.kicklite.designsystem.components.KdsPrimaryButton
import com.kicklite.designsystem.components.KdsSectionHeader
import com.kicklite.designsystem.components.KdsShapedIconBadge
import com.kicklite.designsystem.components.KdsSurfaceCard
import com.kicklite.domain.model.LiveStream
import com.kicklite.presentation.following.components.OfflineChannelItem
import com.kicklite.presentation.home.components.StreamItem

@Composable
fun FollowingScreen(
    onStreamClick: (LiveStream) -> Unit,
    onChannelClick: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: FollowingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val authViewModel: KickAuthViewModel = hiltViewModel()
    val signedIn by authViewModel.signedIn.collectAsStateWithLifecycle()
    val profile by authViewModel.profile.collectAsStateWithLifecycle()

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = modifier.fillMaxSize()
    ) {
        when {
            state.isLoading && state.followedChannelIds.isEmpty() -> {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.size(64.dp))
                }
            }
            state.error != null && state.followedChannelIds.isEmpty() -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.error ?: stringResource(R.string.error_unknown),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    KdsPrimaryButton(text = stringResource(R.string.retry), onClick = { viewModel.retry() })
                }
            }
            else -> {
                // The list uses a 2dp arrangement so offline creators form a segmented list;
                // every other block adds its own bottom padding to keep the usual rhythm.
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 132.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                stringResource(R.string.following),
                                style = MaterialTheme.typography.displaySmallEmphasized,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                "Your creators, all in one place",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (signedIn) {
                                Row(
                                    Modifier
                                        .padding(top = 12.dp)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    KdsShapedAvatar(isLive = false, size = 40.dp) {
                                        AsyncImage(
                                            model = profile?.avatarUrl,
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "Signed in as ${profile?.name ?: "your Kick account"}",
                                            style = MaterialTheme.typography.titleSmallEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            "Kick doesn't share account follows with other apps yet. Tap the heart on a channel here to keep it in this list.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.followedChannelIds.isEmpty()) {
                        item {
                            KdsSurfaceCard(Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 34.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    KdsShapedIconBadge(
                                        icon = Icons.Default.Favorite,
                                        size = 72.dp,
                                        polygon = MaterialShapes.Clover4Leaf
                                    )
                                    Text(
                                        stringResource(R.string.no_followed_channels),
                                        style = MaterialTheme.typography.titleLargeEmphasized,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        stringResource(R.string.following_empty_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    if (state.liveStreams.isNotEmpty()) {
                        item {
                            KdsLiveStatusChip(
                                label = stringResource(R.string.live_now_count, state.liveStreams.size),
                                modifier = Modifier.padding(bottom = 14.dp)
                            )
                        }
                        itemsIndexed(state.liveStreams, key = { i, it -> "live_${i}_${it.id}" }) { _, stream ->
                            StreamShelfCard(
                                stream = stream,
                                onClick = { onStreamClick(stream) },
                                onChannelClick = { onChannelClick(stream.channel.username) },
                                modifier = Modifier.padding(bottom = 14.dp),
                                aspect = 16f / 10f
                            )
                        }
                    }

                    if (state.offlineChannels.isNotEmpty()) {
                        item {
                            KdsSectionHeader(
                                title = stringResource(R.string.offline_count, state.offlineChannels.size),
                                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)
                            )
                        }
                        val offline = state.offlineChannels
                        itemsIndexed(offline, key = { i, channel -> "offline_${i}_${channel.user.id}" }) { index, channel ->
                            OfflineChannelItem(
                                channel = channel,
                                onClick = { onChannelClick(channel.user.username) },
                                index = index,
                                count = offline.size
                            )
                        }
                    }

                    if (
                        state.followedChannelIds.isNotEmpty() &&
                        state.liveStreams.isEmpty() &&
                        state.offlineChannels.isEmpty()
                    ) {
                        item {
                            KdsSurfaceCard(Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.no_live_streams_title),
                                        style = MaterialTheme.typography.titleMediumEmphasized
                                    )
                                    Text(
                                        stringResource(R.string.no_live_streams_message),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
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
