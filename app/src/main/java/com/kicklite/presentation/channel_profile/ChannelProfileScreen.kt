package com.kicklite.presentation.channel_profile

import androidx.compose.foundation.layout.aspectRatio
import com.kicklite.presentation.shared.formatCount
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kicklite.domain.model.ChannelDetails
import com.kicklite.domain.model.ChannelVideo
import com.kicklite.domain.model.ChannelClip
import com.kicklite.R
import com.kicklite.designsystem.components.KdsSegmentedControl
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelProfileScreen(
    username: String,
    onNavigateBack: () -> Unit,
    onVideoClick: (String) -> Unit = {},
    onLiveStreamClick: (ChannelDetails) -> Unit = {},
    onClipClick: (title: String, url: String, views: Int?, durationSec: Int?, date: String?) -> Unit = { _, _, _, _, _ -> },
    viewModel: ChannelProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(username) {
        viewModel.loadChannelProfile(username)
    }
    
    // Refresh follow status when channelDetails is loaded
    LaunchedEffect(uiState.channelDetails) {
        if (uiState.channelDetails != null) {
            viewModel.refreshFollowStatus()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        var selectedTab by rememberSaveable { mutableStateOf(0) }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Channel Profile Header
            item {
                ChannelProfileHeader(
                    channelDetails = uiState.channelDetails,
                    isLoading = uiState.isLoadingChannel,
                    error = uiState.channelError,
                    isFollowed = uiState.isFollowed,
                    isFollowLoading = uiState.isFollowLoading,
                    onBack = onNavigateBack,
                    onFollowClick = { viewModel.toggleFollowStatus() },
                    onLiveStreamClick = onLiveStreamClick
                )
            }

            // Tabs for Videos / Clips
            item {
                Column {
                    KdsSegmentedControl(
                        options = listOf(
                            stringResource(R.string.channel_tab_videos),
                            stringResource(R.string.channel_tab_clips),
                            "About"
                        ),
                        selectedIndex = selectedTab,
                        onSelectionChanged = { selectedTab = it },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    // Quick filter chips shown only for Clips tab
                    if (selectedTab == 1) {
                        ClipsFilterBar(
                            selectedSort = uiState.clipsSort,
                            selectedTime = uiState.clipsTime,
                            onSortChange = { newSort ->
                                viewModel.setClipsFilter(sort = newSort, time = uiState.clipsTime)
                            },
                            onTimeChange = { newTime ->
                                viewModel.setClipsFilter(sort = uiState.clipsSort, time = newTime)
                            }
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                // Videos Content
                when {
                    uiState.isLoadingVideos -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    uiState.videosError != null -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = uiState.videosError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { viewModel.loadChannelProfile(username) }
                                ) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }
                    uiState.videos.isEmpty() -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.channel_no_videos),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                    else -> {
                        items(uiState.videos) { video ->
                            VideoItem(
                                video = video,
                                username = username,
                                viewModel = viewModel,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                onClick = {
                                    onVideoClick(video.id.toString())
                                }
                            )
                        }
                    }
                }
            } else if (selectedTab == 2) {
                item {
                    val d = uiState.channelDetails
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("About ${d?.user?.username ?: username}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            d?.user?.bio?.takeIf { it.isNotBlank() } ?: "This channel hasn't added a bio yet.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (d != null) {
                            Text("${formatCount(d.followersCount)} followers", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            if (d.verified) Text("Verified channel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (d.isAffiliate) Text("Kick affiliate", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (d.subscriptionEnabled) "Subscriptions enabled" else "Subscriptions not enabled", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (uiState.links.isNotEmpty()) {
                    item {
                        val ctx = LocalContext.current
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer).padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Links", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            uiState.links.forEach { (label, url) ->
                                Text(
                                    label, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                        runCatching {
                                            ctx.startActivity(
                                                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
                if (uiState.topGifters.isNotEmpty()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer).padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Top gifters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            uiState.topGifters.forEachIndexed { i, (name, qty) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${i + 1}", Modifier.width(24.dp), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                    Text(name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatCount(qty), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                if (!uiState.rules.isNullOrBlank()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer).padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Chat rules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(uiState.rules!!, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                // Clips Content
                when {
                    uiState.isLoadingClips -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    uiState.clipsError != null -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = uiState.clipsError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(onClick = { viewModel.refreshClips(username) }) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }
                    uiState.clips.isEmpty() -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.channel_no_clips),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                    else -> {
                        items(uiState.clips) { clip ->
                            val url = clip.videoUrl ?: clip.clipUrl
                            ClipItem(
                                clip = clip,
                                modifier = Modifier
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                onClick = {
                                    if (!url.isNullOrBlank()) {
                                        onClipClick(
                                            clip.title,
                                            url,
                                            clip.views ?: clip.viewCount,
                                            clip.duration,
                                            clip.createdAt ?: clip.startedAt
                                        )
                                    }
                                }
                            )
                        }
                        // Load more button
                        if (uiState.clipsNextCursor != null) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(onClick = { viewModel.loadMoreClips() }, enabled = !uiState.isLoadingClips) {
                                        Text(stringResource(R.string.load_more))
                                    }
                                    if (uiState.isLoadingClips) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipsFilterBar(
    selectedSort: String,
    selectedTime: String,
    onSortChange: (String) -> Unit,
    onTimeChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Sort chips
        Text(
            text = stringResource(R.string.sort_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val sortOptions = listOf(
                "view" to R.string.clips_sort_most_viewed,
                "date" to R.string.clips_sort_newest
            )
            sortOptions.forEach { (key, labelRes) ->
                SimpleChoiceChip(
                    selected = selectedSort == key,
                    onClick = { if (selectedSort != key) onSortChange(key) },
                    label = stringResource(labelRes)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Time chips
        Text(
            text = stringResource(R.string.time_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val timeOptions = listOf(
                "day" to R.string.clips_time_day,
                "week" to R.string.clips_time_week,
                "month" to R.string.clips_time_month,
                "all" to R.string.clips_time_all
            )
            timeOptions.forEach { (key, labelRes) ->
                SimpleChoiceChip(
                    selected = selectedTime == key,
                    onClick = { if (selectedTime != key) onTimeChange(key) },
                    label = stringResource(labelRes)
                )
            }
        }
    }
}

@Composable
private fun SimpleChoiceChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String
) {
    // Use Kick brand green when selected
    val containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val contentColor = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = if (selected) 2.dp else 0.dp,
        border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ClipItem(
    clip: ChannelClip,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable { onClick() } else it },
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Thumbnail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                if (!clip.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(clip.thumbnailUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.clip_thumbnail_content_description),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.clip_default_title),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Duration badge
                clip.duration?.let { dur ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = formatClipDuration(dur),
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Info
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = clip.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.views_count, formatCount(clip.views ?: clip.viewCount ?: 0)),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatClipDate(clip.createdAt),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                clip.category?.let { cat ->
                    Text(
                        text = cat.name,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelProfileHeader(
    channelDetails: ChannelDetails?,
    isLoading: Boolean,
    error: String?,
    isFollowed: Boolean = false,
    isFollowLoading: Boolean = false,
    onBack: () -> Unit = {},
    onFollowClick: () -> Unit = {},
    onLiveStreamClick: (ChannelDetails) -> Unit = {}
) {
    when {
        isLoading -> {
            Box(
                modifier = Modifier.fillMaxWidth().height(250.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        error != null -> {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        channelDetails != null -> {
            val isLive = channelDetails.livestream?.isLive == true
            val context = LocalContext.current
            val scheme = MaterialTheme.colorScheme
            val bannerUrl = channelDetails.bannerImage?.src?.takeIf { it.isNotBlank() }
                ?: channelDetails.offlineBannerImage?.src?.takeIf { it.isNotBlank() }
            Column(Modifier.fillMaxWidth().animateContentSize()) {
                Box(Modifier.fillMaxWidth()) {
                    // Banner (or a themed gradient when the channel has none)
                    Box(
                        Modifier.fillMaxWidth().height(210.dp)
                            .background(Brush.linearGradient(listOf(scheme.primaryContainer, scheme.surfaceContainerHigh)))
                    ) {
                        if (!bannerUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(bannerUrl).crossfade(true).build(),
                                contentDescription = stringResource(R.string.channel_banner_content_description),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.45f),
                                    0.4f to Color.Transparent,
                                    1f to scheme.background
                                )
                            )
                        )
                    }
                    // Floating glass controls over the banner
                    Row(
                        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.38f)).clickable(onClick = onBack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.ArrowBack, stringResource(R.string.back), tint = Color.White)
                        }
                        Spacer(Modifier.weight(1f))
                        com.kicklite.presentation.components.FollowButton(
                            isFollowed = isFollowed, isLoading = isFollowLoading, onClick = onFollowClick, compact = true
                        )
                    }
                    // Avatar overlapping the banner, left aligned
                    Box(
                        Modifier.align(Alignment.BottomStart).padding(start = 20.dp).offset(y = 44.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        com.kicklite.designsystem.components.KdsShapedAvatar(isLive = isLive, size = 100.dp) {
                            if (!channelDetails.user.profilePic.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(channelDetails.user.profilePic).crossfade(true).build(),
                                    contentDescription = stringResource(R.string.profile_picture_content_description),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = stringResource(R.string.default_profile_icon_description),
                                    modifier = Modifier.align(Alignment.Center).size(42.dp),
                                    tint = scheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isLive) {
                            Text(
                                stringResource(R.string.live),
                                modifier = Modifier.offset(y = 9.dp).clip(RoundedCornerShape(50))
                                    .background(Color(0xFFE5383B)).padding(horizontal = 12.dp, vertical = 3.dp),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Column(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 56.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = channelDetails.user.username,
                            color = scheme.onBackground,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (channelDetails.verified) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Default.Check,
                                contentDescription = stringResource(R.string.verified_label),
                                modifier = Modifier.size(22.dp).clip(CircleShape).background(scheme.primary).padding(3.dp),
                                tint = scheme.onPrimary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatChip(Icons.Default.Favorite, formatCount(channelDetails.followersCount), "followers")
                        if (isLive) StatChip(Icons.Default.Person, formatCount(channelDetails.livestream?.viewerCount ?: 0), "watching", highlight = true)
                    }
                    if (channelDetails.user.bio?.isNotBlank() == true) {
                        Text(
                            text = channelDetails.user.bio,
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("https://kick.com/${channelDetails.slug}")
                                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = scheme.tertiary, contentColor = scheme.onTertiary)
                        ) {
                            Icon(Icons.Default.Star, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Subscribe", fontWeight = FontWeight.Bold)
                        }
                        com.kicklite.presentation.components.FollowButton(
                            isFollowed = isFollowed, isLoading = isFollowLoading, onClick = onFollowClick,
                            modifier = Modifier.weight(1f).height(52.dp)
                        )
                    }
                }

                if (isLive) {
                    val thumb = channelDetails.livestream?.thumbnail?.src
                    Box(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(scheme.surfaceContainerHigh)
                            .clickable { onLiveStreamClick(channelDetails) }
                    ) {
                        Column {
                            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                                if (!thumb.isNullOrBlank()) {
                                    AsyncImage(model = thumb, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                }
                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f))))
                                Text(
                                    stringResource(R.string.live),
                                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                                        .clip(RoundedCornerShape(8.dp)).background(Color(0xFFE5383B))
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                    color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    stringResource(R.string.viewers, formatCount(channelDetails.livestream?.viewerCount ?: 0)),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                                        .clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.55f))
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                    color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    channelDetails.livestream?.sessionTitle?.takeIf { it.isNotBlank() } ?: stringResource(R.string.channel_live_now),
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(10.dp))
                                Button(onClick = { onLiveStreamClick(channelDetails) }, shape = CircleShape) {
                                    Text(stringResource(R.string.watch_live_stream), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, label: String, highlight: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.clip(CircleShape).background(if (highlight) scheme.primaryContainer else scheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null, Modifier.size(16.dp), tint = if (highlight) scheme.onPrimaryContainer else scheme.primary)
        Text(value, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge, color = if (highlight) scheme.onPrimaryContainer else scheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (highlight) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant)
    }
}

@Composable
private fun VideoItem(
    video: ChannelVideo,
    username: String,
    viewModel: ChannelProfileViewModel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    // Cache the watch progress to avoid recalculating
    val watchProgress = remember(video.id, username) {
        viewModel.getVideoWatchProgress(video.id.toString(), username)
    }
    
    val isCompleted = remember(video.id, username) {
        viewModel.isVideoCompleted(video.id.toString(), username)
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            // Video Thumbnail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                if (video.thumbnail?.src != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(video.thumbnail.src)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.video_thumbnail_content_description),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.video_placeholder),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Duration Badge
                if (video.duration > 0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = formatDuration(video.duration),
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Live Badge
                if (video.isLive) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Red
                    ) {
                        Text(
                            text = stringResource(R.string.live),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                
                // Watch Progress Bar (at bottom of thumbnail)
                if (!video.isLive) {
                    if (watchProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(4.dp)
                                .padding(horizontal = 0.dp)
                        ) {
                            // Background bar (slightly transparent black)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Color.Black.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                                    )
                            )
                            
                            // Progress bar  
                            val progressColor = if (isCompleted) {
                                Color(0xFF79A69A) // Green for completed videos
                            } else {
                                Color(0xFFFF0000) // Red for in-progress videos
                            }
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(watchProgress)
                                    .background(
                                        progressColor,
                                        shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = if (watchProgress >= 0.99f) 12.dp else 0.dp)
                                    )
                            )
                        }
                    }
                }
                
                // Watched/Completed Badge
                if (!video.isLive) {
                    if (isCompleted) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            shape = CircleShape,
                            color = Color(0xFF79A69A),
                            shadowElevation = 2.dp
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.watched_badge),
                                tint = Color.White,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(2.dp)
                            )
                        }
                    }
                }
            }

            // Video Info
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Text(
                    text = video.sessionTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.views_count, formatCount(video.views)),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Text(
                        text = formatDateTime(video.createdAt),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (video.categories.isNotEmpty()) {
                    Text(
                        text = video.categories.first().name,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

private fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "00:00"

    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format("%d:%02d", minutes, secs)
    }
}

private fun formatDateTime(dateTime: String): String {
    // Simple date formatting - in a real app you'd use proper date parsing
    return try {
        dateTime.substring(0, 10) // Just return the date part
    } catch (e: Exception) {
        dateTime
    }
}

private fun formatClipDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%d:%02d", mins, secs)
}

private fun formatClipDate(dateTime: String?): String {
    if (dateTime.isNullOrBlank()) return ""
    return try {
        dateTime.substring(0, 10)
    } catch (e: Exception) {
        dateTime
    }
}
