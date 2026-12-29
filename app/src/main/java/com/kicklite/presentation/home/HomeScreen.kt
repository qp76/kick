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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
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
    onAboutClick: () -> Unit = {},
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
    val density = androidx.compose.ui.platform.LocalDensity.current
    var listWidth by remember { mutableStateOf(360.dp) }
    val cols = (listWidth / 340.dp).toInt().coerceIn(1, 3)
    val shelfW = ((listWidth - 36.dp - 14.dp * cols) / (cols + 0.2f)).coerceAtLeast(200.dp)
    val headerCollapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 72
        }
    }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    // Back closes an opened category first instead of leaving the app.
    androidx.activity.compose.BackHandler(enabled = selectedCategory != null) { selectedCategory = null }
    val prefsVm: com.kicklite.presentation.settings.DataSaverViewModel = hiltViewModel()
    val topRefresh by prefsVm.prefs.topRefresh.collectAsState()
    val topLanguage by prefsVm.prefs.topLanguage.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }
    val glass = com.kicklite.designsystem.components.LocalGlassStrength.current
    val pageBlur by androidx.compose.animation.core.animateDpAsState(
        if (menuOpen) (18f * glass).dp else 0.dp, androidx.compose.animation.core.tween(260), label = "page-blur"
    )
    val categories = remember(state.streams) { state.streams.map { it.category.name }.distinct().filter { it.isNotBlank() }.take(12) }
    val shelfCategories = remember(state.streams) { buildHomeCategories(state.streams) }
    val visibleStreams = remember(state.streams, selectedCategory) {
        state.streams.filter { selectedCategory == null || it.category.name == selectedCategory }
            .distinctBy { it.channel.slug }.sortedByDescending { it.viewerCount }
    }
    var heroSlug by remember { mutableStateOf<String?>(null) }
    val heroList = remember(visibleStreams) { visibleStreams.take(6) }
    val previewSlug = (heroSlug?.takeIf { s -> heroList.any { it.channel.slug == s } } ?: heroList.firstOrNull()?.channel?.slug)
    var screenActive by remember { mutableStateOf(true) }
    LaunchedEffect(screenActive) {
        while (screenActive) {
            kotlinx.coroutines.delay(60_000L)
            viewModel.silentRefresh()
        }
    }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) { screenActive = false }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_START) { screenActive = true }
    val heroOnScreen by remember(listState) {
        derivedStateOf { listState.layoutInfo.visibleItemsInfo.any { it.key == "hero" } }
    }
    LaunchedEffect(previewSlug, previewsEnabled, dataSaverEnabled, screenActive, heroOnScreen) {
        if (previewsEnabled && !dataSaverEnabled && screenActive && heroOnScreen && !previewSlug.isNullOrBlank()) {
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

    Column(modifier = modifier.fillMaxSize()) {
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (topLanguage) LanguageFilter(state.selectedLanguage, viewModel::selectLanguage, viewModel::clearLanguageFilter)
                if (state.isRefreshing) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.size(28.dp))
                    }
                } else if (topRefresh) {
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
                onMyChannel = { slug -> onChannelClick(slug) },
                onProfile = onProfileClick,
                onSettings = onSettingsClick,
                onAbout = onAboutClick,
                onSignOut = { authViewModel.signOut() },
                onMenuOpenChange = { menuOpen = it }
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
            modifier = Modifier.fillMaxSize()
                .onSizeChanged { listWidth = with(density) { it.width.toDp() } }
                .then(if (pageBlur > 0.dp) Modifier.blur(pageBlur) else Modifier),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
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
                    val heroCount = heroList.size
                    val featured = visibleStreams.drop(heroCount).take(8)
                    val forYou = visibleStreams.drop(heroCount + featured.size).take(10)
                    val rest = visibleStreams.drop(heroCount + featured.size + forYou.size)
                    if (selectedCategory == null) {
                        item(key = "hero") {
                            com.kicklite.presentation.home.components.HeroCarousel(
                                streams = heroList,
                                onWatch = { onStreamClick(it) },
                                onChannelClick = { onChannelClick(it) },
                                onActiveChanged = { heroSlug = it.channel.slug },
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
                                            width = shelfW,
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
                                            width = shelfW,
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
                        items(rest.chunked(cols), key = { row -> "feed_" + row.first().id }) { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                row.forEach { stream ->
                                    StreamShelfCard(stream = stream, modifier = Modifier.weight(1f), onClick = { onStreamClick(stream) }, onChannelClick = { onChannelClick(stream.channel.slug) }, aspect = 16f / 9f)
                                }
                                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                            }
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
                        items(visibleStreams.chunked(cols), key = { row -> "cat_feed_" + row.first().id }) { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                row.forEach { stream ->
                                    StreamShelfCard(stream = stream, modifier = Modifier.weight(1f), onClick = { onStreamClick(stream) }, onChannelClick = { onChannelClick(stream.channel.slug) }, aspect = 16f / 9f)
                                }
                                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                            }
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

/** Official-app style account entry: "Log in" when signed out, an avatar that pulls down a menu when signed in. */
@Composable
private fun AuthHeaderActions(
    signedIn: Boolean,
    profile: KickProfile?,
    onLogin: () -> Unit,
    onMyChannel: (String) -> Unit,
    onProfile: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onSignOut: () -> Unit,
    onMenuOpenChange: (Boolean) -> Unit = {}
) {
    if (signedIn) {
        var open by remember { mutableStateOf(false) }
        androidx.compose.runtime.LaunchedEffect(open) { onMenuOpenChange(open) }
        val state = remember { androidx.compose.animation.core.MutableTransitionState(false) }
        state.targetState = open
        val density = androidx.compose.ui.platform.LocalDensity.current
        val avatarTilt by androidx.compose.animation.core.animateFloatAsState(
            if (open) 1f else 0f, androidx.compose.animation.core.spring(0.6f, 500f), label = "avatar-open"
        )
        Box {
            KdsPressableSurface(
                onClick = { open = !open },
                modifier = Modifier
                    .size(46.dp)
                    .graphicsLayer { scaleX = 1f - 0.06f * avatarTilt; scaleY = 1f - 0.06f * avatarTilt },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                pressedScale = 0.92f
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (!profile?.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.avatarUrl,
                            contentDescription = "Account menu",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Account menu",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (state.currentState || state.targetState) {
                androidx.compose.ui.window.Popup(
                    alignment = Alignment.TopEnd,
                    offset = androidx.compose.ui.unit.IntOffset(0, with(density) { 54.dp.roundToPx() }),
                    onDismissRequest = { open = false },
                    properties = androidx.compose.ui.window.PopupProperties(focusable = true)
                ) {
                    AnimatedVisibility(
                        visibleState = state,
                        enter = fadeIn(androidx.compose.animation.core.tween(140)) +
                            androidx.compose.animation.scaleIn(
                                androidx.compose.animation.core.spring(0.72f, 420f),
                                initialScale = 0.5f,
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f)
                            ) +
                            androidx.compose.animation.expandVertically(
                                androidx.compose.animation.core.spring(0.78f, 380f),
                                expandFrom = Alignment.Top
                            ),
                        exit = fadeOut(androidx.compose.animation.core.tween(120)) +
                            androidx.compose.animation.scaleOut(
                                androidx.compose.animation.core.tween(160),
                                targetScale = 0.7f,
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f)
                            ) +
                            androidx.compose.animation.shrinkVertically(
                                androidx.compose.animation.core.tween(180),
                                shrinkTowards = Alignment.Top
                            )
                    ) {
                        AccountMenu(
                            profile = profile,
                            open = open,
                            onDismiss = { open = false },
                            onMyChannel = { profile?.slug?.takeIf { it.isNotBlank() }?.let(onMyChannel) ?: onProfile() },
                            onProfile = onProfile,
                            onSettings = onSettings,
                            onAbout = onAbout,
                            onSignOut = onSignOut
                        )
                    }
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

@Composable
private fun AccountMenu(
    profile: KickProfile?,
    open: Boolean,
    onDismiss: () -> Unit,
    onMyChannel: () -> Unit,
    onProfile: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onSignOut: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    data class MenuRow(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val danger: Boolean, val run: () -> Unit)
    val rows = listOf(
        MenuRow("My channel", Icons.Default.AccountCircle, false, onMyChannel),
        MenuRow("Profile", Icons.Default.Person, false, onProfile),
        MenuRow("Settings", Icons.Default.Settings, false, onSettings),
        MenuRow("About & updates", Icons.Default.Info, false, onAbout),
        MenuRow("Log out", Icons.AutoMirrored.Filled.ExitToApp, true, onSignOut)
    )
    Column(
        Modifier
            .width(260.dp)
            .shadow(18.dp, shape)
            .clip(shape)
            .background(com.kicklite.designsystem.components.glassColor(scheme.surfaceContainerHigh, 0.5f))
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.5f), shape)
            .padding(10.dp)
    ) {
        // Staggered entrance: every row eases in a little after the one above it.
        @Composable
        fun stagger(index: Int): Pair<Float, Float> {
            val t by androidx.compose.animation.core.animateFloatAsState(
                if (open) 1f else 0f,
                androidx.compose.animation.core.tween(280, delayMillis = if (open) 70 + index * 45 else 0),
                label = "menu-row"
            )
            return t to (1f - t)
        }
        val (ha, hb) = stagger(0)
        Row(
            Modifier.fillMaxWidth().graphicsLayer { alpha = ha; translationY = -18f * hb }.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(scheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                if (!profile?.avatarUrl.isNullOrBlank()) {
                    AsyncImage(profile?.avatarUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icons.Default.Person, null, tint = scheme.onSurfaceVariant)
                }
            }
            Column {
                Text(profile?.name ?: "Account", style = MaterialTheme.typography.titleSmallEmphasized, color = scheme.onSurface, maxLines = 1)
                profile?.slug?.takeIf { it.isNotBlank() }?.let {
                    Text("kick.com/$it", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 10.dp).height(1.dp)
                .background(scheme.outlineVariant.copy(alpha = 0.5f))
        )
        rows.forEachIndexed { i, r ->
            val (a, b) = stagger(i + 1)
            KdsPressableSurface(
                onClick = { onDismiss(); r.run() },
                modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = a; translationY = -18f * b },
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                pressedScale = 0.97f
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(r.icon, null, tint = if (r.danger) scheme.error else scheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    Text(
                        r.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (r.danger) scheme.error else scheme.onSurface
                    )
                }
            }
        }
    }
}
