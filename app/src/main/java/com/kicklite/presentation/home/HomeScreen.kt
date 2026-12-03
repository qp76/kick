@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.kicklite.designsystem.components.KdsActionPill
import com.kicklite.designsystem.components.KdsFilterChip
import com.kicklite.designsystem.components.KdsLiveStatusPills
import com.kicklite.designsystem.components.KdsPillIconButton
import com.kicklite.designsystem.components.KdsPressableSurface
import com.kicklite.designsystem.components.KdsPrimaryButton
import com.kicklite.designsystem.components.KdsShapedAvatar
import com.kicklite.designsystem.components.KdsWatchButton
import com.kicklite.designsystem.tokens.KdsMotion
import com.kicklite.domain.model.LiveStream
import com.kicklite.presentation.home.components.LanguageFilter
import com.kicklite.presentation.home.components.CategoryShelfCard
import com.kicklite.presentation.home.components.ShelfHeader
import com.kicklite.presentation.home.components.StreamItem
import com.kicklite.presentation.home.components.StreamShelfCard
import com.kicklite.presentation.home.components.buildHomeCategories
import com.kicklite.presentation.home.components.formatViewers

@Composable
fun HomeScreen(
    onStreamClick: (LiveStream) -> Unit,
    onChannelClick: (String) -> Unit = {},
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
    sharedDataViewModel: com.kicklite.presentation.shared.SharedDataViewModel = hiltViewModel(),
    onScrollDirectionChanged: (Boolean) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val previewViewModel: PreviewViewModel = hiltViewModel()
    val previewsEnabled by previewViewModel.settings.previews.collectAsState()
    val dataSaverEnabled by previewViewModel.settings.enabled.collectAsState()
    val previewPlayer by previewViewModel.manager.player.collectAsState()
    val listState = rememberLazyListState()
    val headerCollapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 72
        }
    }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val categories = remember(state.streams) { state.streams.map { it.category.name }.distinct().filter { it.isNotBlank() }.take(12) }
    val shelfCategories = remember(state.streams) { buildHomeCategories(state.streams) }
    val visibleStreams = remember(state.streams, selectedCategory) {
        state.streams.filter { selectedCategory == null || it.category.name == selectedCategory }
            .distinctBy { it.channel.slug }.sortedByDescending { it.viewerCount }
    }
    val previewSlug = visibleStreams.firstOrNull()?.channel?.slug
    LaunchedEffect(previewSlug, previewsEnabled, dataSaverEnabled) {
        if (previewsEnabled && !dataSaverEnabled && !previewSlug.isNullOrBlank()) {
            previewViewModel.manager.start(previewSlug)
        } else {
            previewViewModel.manager.stop()
        }
    }
    DisposableEffect(previewViewModel.manager) {
        onDispose { previewViewModel.manager.stopNow() }
    }
    LaunchedEffect(listState) {
        var previousIndex = 0
        var previousOffset = 0
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }.collect { (index, offset) ->
            if (index == 0 && offset < 8) onScrollDirectionChanged(false)
            else if (index > previousIndex || (index == previousIndex && offset > previousOffset + 8)) onScrollDirectionChanged(true)
            else if (index < previousIndex || (index == previousIndex && offset < previousOffset - 8)) onScrollDirectionChanged(false)
            previousIndex = index
            previousOffset = offset
        }
    }
    LaunchedEffect(state.streams.size, state.nextCursor, state.isLoadingMore) {
        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        if (state.streams.isNotEmpty() && !state.isLoadingMore && listState.layoutInfo.totalItemsCount > 0 &&
            lastVisible >= listState.layoutInfo.totalItemsCount - 3) viewModel.loadMoreStreams()
    }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // ── Top bar: brand, language pill, grouped actions ──
        Row(
            Modifier
                .fillMaxWidth()
                .animateContentSize(KdsMotion.spatial())
                .padding(start = 22.dp, end = 14.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                AnimatedVisibility(
                    visible = !headerCollapsed,
                    enter = fadeIn(KdsMotion.effects()),
                    exit = fadeOut(KdsMotion.effects())
                ) {
                    Column {
                        Text(
                            "KICK",
                            color = MaterialTheme.colorScheme.onBackground,
                            style = MaterialTheme.typography.headlineSmallEmphasized.copy(letterSpacing = 1.2.sp)
                        )
                        Text(
                            "DISCOVER",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmallEmphasized.copy(letterSpacing = 2.sp)
                        )
                    }
                }
                AnimatedVisibility(
                    visible = headerCollapsed,
                    enter = fadeIn(KdsMotion.effects()),
                    exit = fadeOut(KdsMotion.effects())
                ) {
                    Text(
                        "Discover",
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.titleLargeEmphasized
                    )
                }
            }
            LanguageFilter(state.selectedLanguage, viewModel::selectLanguage, viewModel::clearLanguageFilter)
            Spacer(Modifier.width(8.dp))
            KdsActionPill {
                KdsPillIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = "Settings",
                    onClick = onSettingsClick
                )
                if (state.isRefreshing) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.size(30.dp))
                    }
                } else {
                    KdsPillIconButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Refresh streams",
                        onClick = viewModel::refresh
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Find your next live",
                        style = MaterialTheme.typography.headlineLargeEmphasized,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Creators and communities streaming now",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (categories.isNotEmpty()) item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    item {
                        KdsFilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = "For you"
                        )
                    }
                    items(categories, key = { "category_$it" }) { category ->
                        KdsFilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = if (selectedCategory == category) null else category },
                            label = category
                        )
                    }
                }
            }
            when {
                state.isLoading && state.streams.isEmpty() -> item {
                    Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.size(64.dp))
                    }
                }
                state.error != null && state.streams.isEmpty() -> item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("We couldn't load the live feed", style = MaterialTheme.typography.titleLargeEmphasized)
                        Text(
                            state.error ?: "Check your connection and try again.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        KdsPrimaryButton(text = "Try again", onClick = viewModel::refresh)
                    }
                }
                visibleStreams.isEmpty() -> item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Nothing live in this category", style = MaterialTheme.typography.titleMediumEmphasized)
                        Text("Choose another category to explore.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                else -> {
                    val featured = visibleStreams.take(8)
                    val forYou = visibleStreams.drop(featured.size).take(10)
                    val rest = visibleStreams.drop(featured.size + forYou.size)
                    if (selectedCategory == null) {
                        item(key = "shelf_featured") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ShelfHeader("Featured", "Creators")
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    contentPadding = PaddingValues(end = 18.dp)
                                ) {
                                    itemsIndexed(featured, key = { _, item -> "feat_" + item.id }) { index, stream ->
                                        StreamShelfCard(
                                            stream = stream,
                                            width = 300.dp,
                                            onClick = { onStreamClick(stream) },
                                            onChannelClick = { onChannelClick(stream.channel.slug) },
                                            previewPlayer = if (index == 0) previewPlayer else null
                                        )
                                    }
                                }
                            }
                        }
                        if (forYou.isNotEmpty()) item(key = "shelf_foryou") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ShelfHeader("Streams", "For You")
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    contentPadding = PaddingValues(end = 18.dp)
                                ) {
                                    items(forYou, key = { "fy_" + it.id }) { stream ->
                                        StreamShelfCard(
                                            stream = stream,
                                            width = 280.dp,
                                            onClick = { onStreamClick(stream) },
                                            onChannelClick = { onChannelClick(stream.channel.slug) }
                                        )
                                    }
                                }
                            }
                        }
                        if (shelfCategories.isNotEmpty()) item(key = "shelf_categories") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ShelfHeader("Categories", "For You")
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(end = 18.dp)
                                ) {
                                    items(shelfCategories, key = { "cat_" + it.name }) { category ->
                                        CategoryShelfCard(
                                            category = category,
                                            onClick = { selectedCategory = category.name }
                                        )
                                    }
                                }
                            }
                        }
                        if (rest.isNotEmpty()) item {
                            ShelfHeader("More", "Live Channels")
                        }
                        items(rest, key = { "feed_" + it.id }) { stream ->
                            StreamItem(stream, { onStreamClick(stream) }, { onChannelClick(stream.channel.slug) })
                        }
                    } else {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                ShelfHeader(selectedCategory!!, "")
                                Text(
                                    "${visibleStreams.size} live now",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(visibleStreams, key = { "cat_feed_" + it.id }) { stream ->
                            StreamItem(stream, { onStreamClick(stream) }, { onChannelClick(stream.channel.slug) })
                        }
                    }
                    if (state.isLoadingMore) item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            LoadingIndicator(Modifier.size(40.dp))
                        }
                    }
                }
            }
        }
    }
}
