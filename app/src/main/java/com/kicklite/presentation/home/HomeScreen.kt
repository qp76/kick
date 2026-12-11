@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.home

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import com.kicklite.data.repository.KickProfile
import com.kicklite.presentation.settings.KickAuthViewModel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.Search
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
    onProfileClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
    sharedDataViewModel: com.kicklite.presentation.shared.SharedDataViewModel = hiltViewModel(),
    onScrollDirectionChanged: (Boolean) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val authViewModel: KickAuthViewModel = hiltViewModel()
    val signedIn by authViewModel.signedIn.collectAsState()
    val profile by authViewModel.profile.collectAsState()
    val loginStatus by authViewModel.status.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(signedIn) { if (signedIn) authViewModel.clearStatus() }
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

    var crashReport by remember {
        mutableStateOf(
            runCatching {
                java.io.File(context.filesDir, "last_crash.txt").takeIf { it.exists() }?.readText()
            }.getOrNull()
        )
    }
    crashReport?.let { report ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {},
            title = { Text("The app closed unexpectedly") },
            text = {
                Text(
                    report.lines().take(14).joinToString("\n"),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    runCatching { java.io.File(context.filesDir, "last_crash.txt").delete() }
                    crashReport = null
                }) { Text("OK") }
            }
        )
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
                            color = MaterialTheme.colorScheme.tertiary,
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguageFilter(state.selectedLanguage, viewModel::selectLanguage, viewModel::clearLanguageFilter)
                if (state.isRefreshing) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.size(28.dp))
                    }
                } else {
                    KdsActionPill {
                        KdsPillIconButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh streams",
                            onClick = viewModel::refresh
                        )
                    }
                }
            AuthHeaderActions(
                signedIn = signedIn,
                profile = profile,
                onLogin = { authViewModel.startLogin(context) },
                onProfile = onProfileClick
            )
            }
        }

        if (!signedIn && !loginStatus.isNullOrBlank()) {
            Text(
                loginStatus.orEmpty(),
                modifier = Modifier
                    .padding(horizontal = 18.dp, vertical = 4.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "search_pill") {
                KdsPressableSurface(
                    onClick = onSearchClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    pressedScale = 0.98f
                ) {
                    Row(
                        Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Search creators, games",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (selectedCategory == null && visibleStreams.size > 1) item(key = "live_avatars") {
                com.kicklite.presentation.home.components.LiveAvatarsRow(
                    streams = visibleStreams.take(14),
                    onClick = onStreamClick
                )
            }
            if (categories.isNotEmpty()) item {
                com.kicklite.presentation.home.components.SelectMenu(
                    options = categories,
                    selected = selectedCategory,
                    allLabel = "For you",
                    onSelect = { selectedCategory = it }
                )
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
                    val hero = visibleStreams.first()
                    val featured = visibleStreams.drop(1).take(8)
                    val forYou = visibleStreams.drop(1 + featured.size).take(10)
                    val rest = visibleStreams.drop(1 + featured.size + forYou.size)
                    if (selectedCategory == null) {
                        item(key = "hero") {
                            com.kicklite.presentation.home.components.HeroLiveCard(
                                stream = hero,
                                onWatch = { onStreamClick(hero) },
                                onChannelClick = { onChannelClick(hero.channel.slug) },
                                previewPlayer = previewPlayer
                            )
                        }
                        if (shelfCategories.isNotEmpty()) item(key = "shelf_categories_top") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ShelfHeader("Top Live", "Categories")
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(end = 18.dp)
                                ) {
                                    items(shelfCategories, key = { "cat_" + it.name }) { category ->
                                        CategoryShelfCard(category = category, onClick = { selectedCategory = category.name })
                                    }
                                }
                            }
                        }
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
                                            width = 310.dp,
                                            onClick = { onStreamClick(stream) },
                                            onChannelClick = { onChannelClick(stream.channel.slug) },
                                            previewPlayer = null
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
                        if (rest.isNotEmpty()) item {
                            ShelfHeader("More", "Live Channels")
                        }
                        items(rest, key = { "feed_" + it.id }) { stream ->
                            StreamShelfCard(stream = stream, onClick = { onStreamClick(stream) }, onChannelClick = { onChannelClick(stream.channel.slug) }, aspect = 16f / 10f)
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
                            StreamShelfCard(stream = stream, onClick = { onStreamClick(stream) }, onChannelClick = { onChannelClick(stream.channel.slug) }, aspect = 16f / 10f)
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

/** Official-app style account entry: "Log in" + "Sign up" when signed out, the avatar when signed in. */
@Composable
private fun AuthHeaderActions(
    signedIn: Boolean,
    profile: KickProfile?,
    onLogin: () -> Unit,
    onProfile: () -> Unit
) {
    if (signedIn) {
        KdsPressableSurface(
            onClick = onProfile,
            modifier = Modifier.size(46.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            pressedScale = 0.92f
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (!profile?.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = profile?.avatarUrl,
                        contentDescription = "Profile",
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = "Profile",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KdsPressableSurface(
                onClick = onLogin,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiary,
                pressedScale = 0.94f
            ) {
                Text(
                    "Log in",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.onTertiary
                )
            }
        }
    }
}
