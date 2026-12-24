package com.kicklite.presentation.search

import androidx.compose.animation.animateContentSize
import com.kicklite.presentation.shared.formatCount
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kicklite.R
import com.kicklite.domain.model.ChannelSearchResult
import com.kicklite.domain.model.CategorySearchResult
import com.kicklite.domain.model.TagSearchResult
import com.kicklite.presentation.components.ErrorMessage
import com.kicklite.presentation.components.LoadingIndicator

private val SearchAccent: Color
    @Composable get() = MaterialTheme.colorScheme.primary
private val SearchCard: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceContainer
private val SearchMuted: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
fun SearchScreen(
    onChannelClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                "Discover",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Find creators, categories and live communities",
                color = SearchMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::updateQuery,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
            placeholder = { Text(stringResource(R.string.search_placeholder), color = SearchMuted) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.nav_search), tint = SearchMuted)
            },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.updateQuery("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.clear), tint = SearchMuted)
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                unfocusedBorderColor = Color.Transparent,
                cursorColor = SearchAccent,
                focusedContainerColor = SearchCard,
                unfocusedContainerColor = SearchCard
            )
        )

        Spacer(Modifier.height(12.dp))

        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LoadingIndicator()
            }
            state.error != null -> ErrorMessage(
                message = state.error ?: stringResource(R.string.error_unknown),
                onRetryClick = viewModel::retry
            )
            !state.hasSearched && state.query.isBlank() && state.recent.isNotEmpty() -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent searches", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::clearRecent) { Text("Clear", color = SearchAccent) }
                }
                state.recent.forEach { term ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.updateQuery(term) }
                            .padding(horizontal = 12.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Search, null, tint = SearchMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(term, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            !state.hasSearched -> {
                Column(
                    Modifier.fillMaxWidth().padding(top = 68.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(66.dp).clip(CircleShape).background(SearchAccent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Search, null, tint = SearchAccent, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Find your creators", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(stringResource(R.string.search_min_chars_hint), color = SearchMuted, style = MaterialTheme.typography.bodyMedium)
                }
            }
            state.channels.isEmpty() && state.categories.isEmpty() && state.tags.isEmpty() -> {
                Column(
                    Modifier.fillMaxWidth().padding(top = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.Search, null, tint = SearchMuted, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.search_no_results, state.query), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    Text("Try another creator or category", color = SearchMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    if (state.channels.isNotEmpty()) {
                        item {
                            SearchSectionHeading("Channels", state.channels.size)
                        }
                        items(items = state.channels, key = { channel: ChannelSearchResult -> "channel_${channel.id}" }) { channel ->
                            ChannelSearchItem(channel) { onChannelClick(channel.username) }
                        }
                    }
                    if (state.categories.isNotEmpty()) {
                        item { SearchSectionHeading("Categories", state.categories.size) }
                        items(items = state.categories, key = { category: CategorySearchResult -> "category_${category.id}" }) { category ->
                            CategorySearchItem(category) { onCategoryClick(category.slug) }
                        }
                    }
                    if (state.tags.isNotEmpty()) {
                        item { SearchSectionHeading("Tags", state.tags.size) }
                        items(items = state.tags, key = { tag: TagSearchResult -> "tag_${tag.id}" }) { tag -> TagSearchItem(tag) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeading(title: String, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.width(9.dp))
        Text(
            count.toString(),
            color = SearchAccent,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(CircleShape).background(SearchAccent.copy(alpha = 0.12f)).padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ChannelSearchItem(channel: ChannelSearchResult, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainer))
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .animateContentSize()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            if (!channel.profileImageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = channel.profileImageUrl,
                    contentDescription = stringResource(R.string.channel_avatar_content_description, channel.username),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(channel.username.firstOrNull()?.uppercase() ?: "K", color = SearchAccent, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    channel.username,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (channel.verified) {
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.verified_badge),
                        tint = SearchAccent,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                stringResource(R.string.followers_count, formatCount(channel.followersCount ?: 0L)),
                color = SearchMuted,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1
            )
        }
        if (channel.isLive) {
            Spacer(Modifier.width(8.dp))
            Row(
                Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.error).padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(6.dp).background(MaterialTheme.colorScheme.onError, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.live), color = MaterialTheme.colorScheme.onError, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun CategorySearchItem(category: CategorySearchResult, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(SearchCard).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            if (!category.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(category.thumbnailUrl, category.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Icon(Icons.Filled.Tag, null, tint = SearchAccent, modifier = Modifier.size(25.dp))
            }
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(category.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (category.description.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(category.description, color = SearchMuted, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (category.isLive) {
            Text("LIVE", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.clip(CircleShape).background(SearchAccent).padding(horizontal = 9.dp, vertical = 6.dp))
        }
    }
}

@Composable
fun TagSearchItem(tag: TagSearchResult) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SearchCard).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Tag, null, tint = SearchAccent)
        Spacer(Modifier.width(11.dp))
        Text(tag.label, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
    }
}
