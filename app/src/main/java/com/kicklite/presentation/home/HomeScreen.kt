package com.kicklite.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import kotlinx.coroutines.flow.collect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kicklite.designsystem.tokens.KdsColor
import com.kicklite.domain.model.LiveStream
import com.kicklite.domain.model.StreamCategory
import com.kicklite.presentation.home.components.LanguageFilter

private val KickAccent = KdsColor.Brand
private val PageText = Color.White
private val MutedText = Color(0xFF969BA3)

@OptIn(ExperimentalMaterial3Api::class)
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
        Row(
            Modifier
                .fillMaxWidth()
                .animateContentSize()
                .padding(start = 22.dp, end = 14.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                AnimatedVisibility(
                    visible = !headerCollapsed,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(120))
                ) {
                    Column {
                        Text(
                            "KICK",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.headlineSmall,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            "DISCOVER",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 2.sp
                        )
                    }
                }
                AnimatedVisibility(
                    visible = headerCollapsed,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(100))
                ) {
                    Text(
                        "Discover",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
            LanguageFilter(state.selectedLanguage, viewModel::selectLanguage, viewModel::clearLanguageFilter)
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = viewModel::refresh, enabled = !state.isRefreshing) {
                if (state.isRefreshing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, contentDescription = "Refresh streams", tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        LazyColumn(
            state = listState, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Find your next live", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                    Text("Creators and communities streaming now", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (categories.isNotEmpty()) item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                    item {
                        FilterChip(selectedCategory == null, { selectedCategory = null }, label = { Text("For you") }, shape = RoundedCornerShape(16.dp),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary, containerColor = MaterialTheme.colorScheme.surfaceVariant, labelColor = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                    items(categories, key = { "category_" + it }) { category ->
                        FilterChip(selectedCategory == category, { selectedCategory = if (selectedCategory == category) null else category }, label = { Text(category, maxLines = 1) }, shape = RoundedCornerShape(16.dp),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary, containerColor = MaterialTheme.colorScheme.surfaceVariant, labelColor = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                }
            }
            when {
                state.isLoading && state.streams.isEmpty() -> item { Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) } }
                state.error != null && state.streams.isEmpty() -> item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("We couldn't load the live feed", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(state.error ?: "Check your connection and try again.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = viewModel::refresh, shape = RoundedCornerShape(18.dp)) { Text("Try again") }
                    }
                }
                visibleStreams.isEmpty() -> item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Nothing live in this category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Choose another category to explore.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                else -> {
                    val lead = visibleStreams.first()
                    item(key = "lead_" + lead.id) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("SPOTLIGHT", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                                Spacer(Modifier.weight(1f))
                                Text(visibleStreams.size.toString() + " LIVE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            }
                            HeroStreamCard(
                                stream = lead,
                                onClick = { onStreamClick(lead) },
                                onChannelClick = { onChannelClick(lead.channel.slug) },
                                previewPlayer = previewPlayer
                            )
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (selectedCategory == null) "More live channels" else selectedCategory!!, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("A live-first feed, without duplicate shelves", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("LIVE", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    items(visibleStreams.drop(1), key = { "feed_" + it.id }) { stream ->
                        com.kicklite.presentation.home.components.StreamItem(stream, { onStreamClick(stream) }, { onChannelClick(stream.channel.slug) })
                    }
                    if (state.isLoadingMore) item { Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp)) } }
                }
            }
        }
    }
}

@Composable
private fun LibraryStreamTile(
    stream: LiveStream,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onChannelClick: () -> Unit
) {
    Column(modifier = modifier.clip(RoundedCornerShape(28.dp)).background(Color(0xFF111111)).clickable(onClick = onClick).padding(9.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.22f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF25282D))) {
            AsyncImage(model = stream.thumbnail?.src, contentDescription = stream.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            LivePill()
            ViewerPill(stream.viewerCount, modifier = Modifier.align(Alignment.BottomStart).padding(8.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(stream.title, color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth().clickable(onClick = onChannelClick), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(model = stream.channel.profilePic, contentDescription = null, modifier = Modifier.size(25.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f)) {
                Text(stream.channel.username, color = Color(0xFFE3E5E8), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stream.category.name, color = Color(0xFF9298A1), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        Text(title, color = PageText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        Text(subtitle, color = MutedText, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun HeroStreamCard(
    stream: LiveStream,
    onClick: () -> Unit,
    onChannelClick: () -> Unit,
    previewPlayer: ExoPlayer? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .animateContentSize()
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xFF0B0B0B))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = stream.thumbnail?.src,
            contentDescription = stream.title,
            modifier = Modifier.fillMaxWidth().aspectRatio(1.58f),
            contentScale = ContentScale.Crop
        )
        if (previewPlayer != null) {
            AndroidView(
                factory = { context ->
                    PlayerView(context).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        player = previewPlayer
                    }
                },
                update = { it.player = previewPlayer },
                modifier = Modifier.fillMaxWidth().aspectRatio(1.58f)
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.42f to Color.Black.copy(alpha = 0.08f),
                        1f to Color.Black.copy(alpha = 0.88f)
                    )
                )
        )
        Row(
            Modifier.align(Alignment.TopStart).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LivePill()
            Spacer(Modifier.width(8.dp))
            ViewerPill(stream.viewerCount)
        }
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(18.dp)
        ) {
            Text(
                stream.title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.clickable(onClick = onChannelClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = stream.channel.profilePic,
                    contentDescription = null,
                    modifier = Modifier.size(38.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(stream.channel.username, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(stream.category.name, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KickAccent)
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    Text("WATCH", color = Color(0xFF101C18), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun LiveStreamCard(stream: LiveStream, onClick: () -> Unit, onChannelClick: () -> Unit) {
    Column(
        modifier = Modifier.width(264.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF0B0B0B))
            .clickable(onClick = onClick)
    ) {
        Box {
            AsyncImage(
                model = stream.thumbnail?.src,
                contentDescription = stream.title,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp)),
                contentScale = ContentScale.Crop
            )
            Row(Modifier.align(Alignment.TopStart).padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                LivePill()
                Spacer(Modifier.width(6.dp))
                ViewerPill(stream.viewerCount)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onChannelClick)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = stream.channel.profilePic,
                contentDescription = null,
                modifier = Modifier.size(38.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(stream.title, color = PageText, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(stream.channel.username, color = MutedText, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun LivePill() {
    Row(
        Modifier.clip(RoundedCornerShape(7.dp)).background(Color.Black.copy(alpha = 0.72f)).padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFE53935)))
        Spacer(Modifier.width(5.dp))
        Text("LIVE", color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ViewerPill(count: Int, modifier: Modifier = Modifier) {
    Text(
        text = "${formatViewers(count)} watching",
        modifier = modifier.clip(RoundedCornerShape(7.dp)).background(Color.Black.copy(alpha = 0.66f)).padding(horizontal = 8.dp, vertical = 5.dp),
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.labelSmall
    )
}

private fun formatViewers(value: Int): String = when {
    value >= 1_000_000 -> "%.1fM".format(value / 1_000_000f)
    value >= 1_000 -> "%.1fK".format(value / 1_000f)
    else -> value.toString()
}
