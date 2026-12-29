@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.home.components

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.kicklite.designsystem.components.KdsPressableSurface
import com.kicklite.designsystem.components.KdsShapedAvatar
import com.kicklite.domain.model.LiveStream

/** A browse category built from the live feed: art comes from its most-watched stream. */
data class HomeCategory(
    val name: String,
    val slug: String,
    val viewers: Int,
    val cover: String?,
    val tags: List<String>
)

fun buildHomeCategories(streams: List<LiveStream>, limit: Int = 12): List<HomeCategory> =
    streams
        .filter { it.category.name.isNotBlank() }
        .groupBy { it.category.name }
        .map { (name, items) ->
            val top = items.maxByOrNull { it.viewerCount }
            HomeCategory(
                name = name,
                slug = items.first().category.slug,
                viewers = items.sumOf { it.viewerCount },
                cover = items.firstNotNullOfOrNull { it.category.thumbnail } ?: top?.thumbnail?.src,
                tags = items.flatMap { it.tags }.map { it.trim() }.filter { it.isNotEmpty() }
                    .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
                    .map { it.key }.take(2)
            )
        }
        .sortedByDescending { it.viewers }
        .take(limit)

/** "Featured Creators" style heading: first word in the accent colour, the rest in text colour. */
@Composable
fun ShelfHeader(accent: String, rest: String, modifier: Modifier = Modifier) {
    Row(modifier) {
        Text(
            accent,
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.tertiary
        )
        Text(
            " $rest",
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun ViewerChip(count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.62f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
        Text(
            formatViewers(count),
            color = Color.White,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun ShelfTag(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

private fun languageLabel(code: String): String? {
    if (code.isBlank()) return null
    @Suppress("DEPRECATION")
    val name = java.util.Locale(code).getDisplayLanguage(java.util.Locale.ENGLISH)
    return name.takeIf { it.isNotBlank() } ?: code.uppercase()
}

/** Translucent tag that stays readable on top of a thumbnail. */
@Composable
private fun OverlayTag(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Official-app style stream card: the thumbnail fills the card, with the viewer count on top and
 * the channel avatar, name, tags and title laid over a soft gradient at the bottom.
 * Pass [width] for shelf cards; leave it unspecified to fill the available width in a feed.
 */
@Composable
fun StreamShelfCard(
    stream: LiveStream,
    onClick: () -> Unit,
    onChannelClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = Dp.Unspecified,
    aspect: Float = 16f / 9f,
    previewPlayer: ExoPlayer? = null
) {
    val sizeModifier = if (width != Dp.Unspecified) modifier.width(width) else modifier.fillMaxWidth()
    KdsPressableSurface(
        onClick = onClick,
        modifier = sizeModifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        pressedScale = 0.97f
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(aspect)) {
            AsyncImage(
                model = rememberLiveThumb(stream.thumbnail?.src),
                contentDescription = stream.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            if (previewPlayer != null) {
                AndroidView(
                    factory = { context ->
                        (android.view.LayoutInflater.from(context).inflate(com.kicklite.R.layout.preview_player_view, null) as PlayerView).apply {
                            player = previewPlayer
                        }
                    },
                    update = { it.player = previewPlayer },
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.22f),
                            0.30f to Color.Transparent,
                            0.55f to Color.Black.copy(alpha = 0.35f),
                            1f to Color.Black.copy(alpha = 0.90f)
                        )
                    )
            )
            ViewerChip(stream.viewerCount, Modifier.align(Alignment.TopStart).padding(12.dp))
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KdsShapedAvatar(isLive = true, size = 46.dp) {
                    AsyncImage(
                        model = stream.channel.profilePic,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            stream.channel.username,
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        languageLabel(stream.language)?.let { OverlayTag(it) }
                        if (stream.isMature) OverlayTag("18+")
                    }
                    Text(
                        stream.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Portrait category card: cover art, total viewers, name and top tags. */
@Composable
fun CategoryShelfCard(
    category: HomeCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 150.dp
) {
    KdsPressableSurface(
        onClick = onClick,
        modifier = modifier.width(width),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        pressedScale = 0.96f
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                AsyncImage(
                    model = category.cover,
                    contentDescription = category.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.25f),
                                0.45f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.55f)
                            )
                        )
                )
                ViewerChip(category.viewers, Modifier.align(Alignment.TopStart).padding(8.dp))
            }
            Text(
                category.name,
                modifier = Modifier.padding(horizontal = 2.dp),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                category.tags.take(1).forEach { ShelfTag(it, Modifier.weight(1f, fill = false)) }
            }
        }
    }
}


/** Row of shaped, live avatars with a LIVE pill, like the "stories" strip. */
@Composable
fun LiveAvatarsRow(
    streams: List<LiveStream>,
    onClick: (LiveStream) -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(end = 18.dp)
    ) {
        items(streams, key = { "live_av_" + it.channel.slug }) { stream ->
            KdsPressableSurface(
                onClick = { onClick(stream) },
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                pressedScale = 0.94f
            ) {
                Column(Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier.size(68.dp).clip(CircleShape)
                                .border(2.5.dp, MaterialTheme.colorScheme.tertiary, CircleShape)
                                .padding(3.dp).clip(CircleShape)
                        ) {
                            AsyncImage(
                                model = stream.channel.profilePic,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Text(
                            "LIVE",
                            modifier = Modifier
                                .offset(y = 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.tertiary)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiary
                        )
                    }
                    Text(
                        stream.channel.username.ifBlank { stream.channel.slug },
                        modifier = Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Big first card plus a full-width WATCH NOW button. */
@Composable
fun HeroLiveCard(
    stream: LiveStream,
    onWatch: () -> Unit,
    onChannelClick: () -> Unit,
    previewPlayer: ExoPlayer?,
    modifier: Modifier = Modifier
) {
    val width = Dp.Unspecified
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StreamShelfCard(
            stream = stream,
            width = width,
            onClick = onWatch,
            onChannelClick = onChannelClick,
            aspect = 16f / 10f,
            previewPlayer = previewPlayer
        )
        com.kicklite.designsystem.components.KdsPrimaryButton(
            text = "WATCH NOW",
            onClick = onWatch,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Official-Kick style featured carousel: swipeable big cards, the active one plays a muted live
 * preview, and the dots underneath fill up as a countdown to the next automatic slide.
 */
@Composable
fun HeroCarousel(
    streams: List<LiveStream>,
    onWatch: (LiveStream) -> Unit,
    onChannelClick: (String) -> Unit,
    onActiveChanged: (LiveStream) -> Unit,
    previewPlayer: ExoPlayer?,
    modifier: Modifier = Modifier,
    intervalMs: Int = 7000
) {
    if (streams.isEmpty()) return
    val pager = androidx.compose.foundation.pager.rememberPagerState { streams.size }
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }
    var muted by remember { androidx.compose.runtime.mutableStateOf(true) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(pager.currentPage, streams.size) {
        streams.getOrNull(pager.currentPage)?.let(onActiveChanged)
    }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    androidx.compose.runtime.LaunchedEffect(pager.currentPage, dragged, streams.size) {
        if (dragged) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, androidx.compose.animation.core.tween(intervalMs, easing = androidx.compose.animation.core.LinearEasing))
        // Launched in the outer scope: this effect restarts as soon as the page changes and must
        // not cancel the slide it just started.
        val next = (pager.currentPage + 1) % streams.size
        scope.launch { pager.animateScrollToPage(next) }
    }
    androidx.compose.runtime.LaunchedEffect(previewPlayer, muted) {
        previewPlayer?.volume = if (muted) 0f else 1f
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        androidx.compose.foundation.pager.HorizontalPager(
            state = pager,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val stream = streams[page]
            val active = page == pager.currentPage
            KdsPressableSurface(
                onClick = { onWatch(stream) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                pressedScale = 0.98f
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                    AsyncImage(
                        model = rememberLiveThumb(stream.thumbnail?.src),
                        contentDescription = stream.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    if (active && previewPlayer != null) {
                        AndroidView(
                            factory = { context ->
                                (android.view.LayoutInflater.from(context).inflate(com.kicklite.R.layout.preview_player_view, null) as PlayerView).apply {
                                    player = previewPlayer
                                }
                            },
                            update = { it.player = previewPlayer },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.25f),
                                0.35f to Color.Transparent,
                                0.62f to Color.Black.copy(alpha = 0.3f),
                                1f to Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
                    ViewerChip(stream.viewerCount, Modifier.align(Alignment.TopStart).padding(12.dp))
                    if (active) {
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(12.dp).size(38.dp).clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .clickable { muted = !muted },
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.Icon(
                                if (muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                if (muted) "Unmute preview" else "Mute preview",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Row(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(Modifier.clickable { onChannelClick(stream.channel.slug) }) {
                            KdsShapedAvatar(isLive = true, size = 52.dp) {
                                AsyncImage(
                                    model = stream.channel.profilePic,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    stream.channel.username,
                                    modifier = Modifier.weight(1f, fill = false),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                                    color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                if (stream.category.name.isNotBlank()) {
                                    Text(
                                        stream.category.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                stream.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        // Countdown dots
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            streams.forEachIndexed { i, _ ->
                val on = i == pager.currentPage
                val w by androidx.compose.animation.core.animateDpAsState(
                    if (on) 34.dp else 8.dp, androidx.compose.animation.core.spring(0.7f, 500f), label = "dot-w"
                )
                Box(
                    Modifier.padding(horizontal = 4.dp).width(w).height(8.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f))
                        .clickable { scope.launch { pager.animateScrollToPage(i) } }
                ) {
                    if (on) Box(
                        Modifier.fillMaxHeight().fillMaxWidth(progress.value).background(MaterialTheme.colorScheme.onSurface)
                    )
                }
            }
        }
    }
}


/** Appends a minute-based cache-buster so live preview frames refresh while the card is on screen. */
@androidx.compose.runtime.Composable
internal fun rememberLiveThumb(url: String?): String? {
    if (url.isNullOrBlank()) return url
    val minute by androidx.compose.runtime.produceState(System.currentTimeMillis() / 60_000L) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            value = System.currentTimeMillis() / 60_000L
        }
    }
    return if (url.contains("?")) "$url&t=$minute" else "$url?t=$minute"
}
