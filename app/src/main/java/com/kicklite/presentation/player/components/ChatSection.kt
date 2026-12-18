@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.player.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.platform.LocalContext
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.kicklite.data.local.ChatPreferences
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.kicklite.designsystem.components.KdsActionPill
import com.kicklite.designsystem.components.KdsPillIconButton
import com.kicklite.designsystem.tokens.KdsMotion
import com.kicklite.designsystem.tokens.KdsShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.kicklite.R
import com.kicklite.domain.model.ChatMessage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val EMOTE_REGEX = Regex("""\[emote:(\d+):([^\]]*)]""")
private val KNOWN_BOTS = setOf(
    "botrix", "kickbot", "kicklet", "nightbot", "moobot", "streamelements", "streamlabs", "wizebot"
)
private val MENTION_REGEX = Regex("@[A-Za-z0-9_]+")
private val EMOTE_TOKEN = Regex("""\[emote:\d+:([^\]]*)]""")

/** Quoted message for replies: Pair(username, text) or null. */
private fun parseReply(metadata: String?): Pair<String, String>? {
    if (metadata.isNullOrBlank() || !metadata.contains("original_message")) return null
    return runCatching {
        val o = org.json.JSONObject(metadata)
        val user = o.optJSONObject("original_sender")?.optString("username").orEmpty()
        val text = o.optJSONObject("original_message")?.optString("content").orEmpty()
        if (user.isEmpty()) null else user to text.replace(EMOTE_TOKEN, "$1")
    }.getOrNull()
}

private fun emoteUrl(id: String) = "https://files.kick.com/emotes/$id/fullsize"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatSection(
    chatMessages: List<ChatMessage>,
    channelName: String,
    pinnedMessage: ChatMessage? = null,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    viewerCount: Int? = null,
    settingsViewModel: ChatSettingsViewModel = hiltViewModel(),
    composerViewModel: ChatComposerViewModel = hiltViewModel()
) {
    val myName by composerViewModel.myName.collectAsStateWithLifecycle()
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val canReply by composerViewModel.signedIn.collectAsStateWithLifecycle()
    val prefs = settingsViewModel.prefs
    val textSize by prefs.textSize.collectAsStateWithLifecycle()
    val spacing by prefs.spacing.collectAsStateWithLifecycle()
    val hideCommands by prefs.hideCommands.collectAsStateWithLifecycle()
    val showBadges by prefs.showBadges.collectAsStateWithLifecycle()
    val emoteScale by prefs.emoteScale.collectAsStateWithLifecycle()
    val animateEmotes by prefs.animateEmotes.collectAsStateWithLifecycle()
    val performanceMode by prefs.performanceMode.collectAsStateWithLifecycle()
    val showTimestamps by prefs.showTimestamps.collectAsStateWithLifecycle()
    val animate = animateEmotes && !performanceMode
    val hideBots by prefs.hideBots.collectAsStateWithLifecycle()
    val highlightWords by prefs.highlightWords.collectAsStateWithLifecycle()
    val mutedUsers by prefs.mutedUsers.collectAsStateWithLifecycle()
    val highlightList = remember(highlightWords) {
        highlightWords.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
    }
    val mutedSet = remember(mutedUsers) {
        mutedUsers.split(",").map { it.trim().lowercase().removePrefix("@") }.filter { it.isNotEmpty() }.toSet()
    }
    var dismissedPinId by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showAppearance by remember { mutableStateOf(false) }
    val activityIsland by prefs.activityIsland.collectAsStateWithLifecycle()

    // Newest message first (the list is drawn with reverseLayout, so index 0 is the bottom)
    val visible = remember(chatMessages, hideCommands, hideBots, mutedSet) {
        chatMessages.asReversed().filter {
            (!hideCommands || !it.content.startsWith("!")) &&
                (!hideBots || it.sender.username.lowercase() !in KNOWN_BOTS) &&
                it.sender.username.lowercase() !in mutedSet
        }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // true = stick to the newest message; false = the user scrolled up and we must NOT move the list
    var followLive by remember { mutableStateOf(true) }
    var pending by remember { mutableStateOf(0) }
    var lastSeenId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(listState) {
        snapshotFlow {
            Pair(
                listState.isScrollInProgress,
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 120
            )
        }.distinctUntilChanged().collect { (scrolling, atBottom) ->
            if (scrolling && !atBottom) followLive = false
            if (!scrolling && atBottom) {
                followLive = true
                pending = 0
            }
        }
    }

    val newestId = visible.firstOrNull()?.id
    LaunchedEffect(newestId) {
        if (newestId == null) return@LaunchedEffect
        if (followLive) {
            listState.scrollToItem(0)
            pending = 0
        } else {
            val idx = visible.indexOfFirst { it.id == lastSeenId }
            pending += if (idx > 0) idx else 1
        }
        lastSeenId = newestId
    }

    if (showSettings) {
        ChatSettingsHub(
            onDismiss = { showSettings = false },
            onAppearance = { showSettings = false; showAppearance = true }
        )
    }
    if (showAppearance) {
        ChatAppearanceSheet(prefs = prefs, onDismiss = { showAppearance = false })
    }

    Surface(
        modifier = modifier.animateContentSize(KdsMotion.spatial()),
        shape = androidx.compose.ui.graphics.RectangleShape,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (activityIsland) {
                ActivityIsland(
                    messages = chatMessages,
                    pinned = pinnedMessage?.takeIf { it.id != dismissedPinId },
                    onDismissPinned = { dismissedPinId = pinnedMessage?.id },
                    textSize = textSize,
                    showBadges = showBadges,
                    emoteScale = emoteScale,
                    animate = animate
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (visible.isEmpty()) {
                    Text(
                        text = stringResource(R.string.chat_empty_state),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        reverseLayout = true,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(when (spacing) { 0 -> 1.dp; 1 -> 5.dp; else -> 11.dp })
                    ) {
                        items(visible, key = { it.id }, contentType = { "chat_message" }) { message ->
                            val replyOwner = parseReply(message.metadata)?.first
                            val toMe = !myName.isNullOrBlank() && (
                                replyOwner.equals(myName, ignoreCase = true) ||
                                    message.content.contains("@$myName", ignoreCase = true)
                                ) && !message.sender.username.equals(myName, ignoreCase = true)
                            val shape = RoundedCornerShape(14.dp)
                            Box {
                                ChatMessageItem(
                                    message = message,
                                    textSize = textSize,
                                    showBadges = showBadges,
                                    emoteScale = emoteScale,
                                    animate = animate,
                                    showTimestamps = showTimestamps,
                                    highlight = highlightList.isNotEmpty() &&
                                        message.content.lowercase().let { c -> highlightList.any { c.contains(it) } },
                                    modifier = Modifier.fillMaxWidth()
                                        .animateContentSize()
                                        .clip(shape)
                                        .background(
                                            if (toMe) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            else Color.Transparent
                                        )
                                        .then(if (toMe) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
                                        .combinedClickable(onClick = {}, onLongClick = { menuFor = message.id })
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                                androidx.compose.material3.DropdownMenu(
                                    expanded = menuFor == message.id,
                                    onDismissRequest = { menuFor = null },
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    if (canReply) {
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("Reply") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Reply, null) },
                                            onClick = { replyTarget = message; menuFor = null }
                                        )
                                    }
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("Copy") },
                                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                        onClick = {
                                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(message.content.replace(EMOTE_TOKEN, "$1")))
                                            menuFor = null
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Jump back to the live bottom
                if (!followLive && visible.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clickable {
                                scope.launch {
                                    listState.scrollToItem(0)
                                    followLive = true
                                    pending = 0
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (pending > 0) "$pending new messages" else "Back to live chat",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            ChatComposer(
                channelSlug = channelName.lowercase().replace('_', '-'),
                viewModel = composerViewModel,
                replyTo = replyTarget,
                onClearReply = { replyTarget = null }
            )
            ChatStatsRow(
                viewerCount = viewerCount,
                onCommunity = { showAppearance = false },
                onSettings = { showSettings = true }
            )
        }
    }
}

private fun compactCount(n: Int): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale.US, "%.1fM", n / 1_000_000f)
    n >= 10_000 -> "${n / 1000}K"
    n >= 1_000 -> String.format(java.util.Locale.US, "%.1fK", n / 1000f)
    else -> n.toString()
}

private val KickGreen = Color(0xFF53FC18)

@Composable
private fun ChatStatsRow(viewerCount: Int?, onCommunity: () -> Unit, onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.People, null, tint = KickGreen, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            viewerCount?.let { compactCount(it) } ?: "-",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onCommunity) {
            Icon(Icons.Filled.Groups, "Community", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Filled.Settings, "Chat settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ChatSettingsHub(onDismiss: () -> Unit, onAppearance: () -> Unit) {
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 24.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Chat settings", style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close") }
            }
            Spacer(Modifier.height(6.dp))
            HubRow(Icons.Filled.Person, "Chat appearance", onAppearance)
        }
    }
}

@Composable
private fun HubRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ChatAppearanceSheet(prefs: ChatPreferences, onDismiss: () -> Unit) {
    val spacing by prefs.spacing.collectAsStateWithLifecycle()
    val textSize by prefs.textSize.collectAsStateWithLifecycle()
    val showBadges by prefs.showBadges.collectAsStateWithLifecycle()
    val animateEmotes by prefs.animateEmotes.collectAsStateWithLifecycle()
    val showTimestamps by prefs.showTimestamps.collectAsStateWithLifecycle()
    val hideCommands by prefs.hideCommands.collectAsStateWithLifecycle()
    val hideBots by prefs.hideBots.collectAsStateWithLifecycle()
    val island by prefs.activityIsland.collectAsStateWithLifecycle()
    val sizes = listOf(13f, 15f, 17f, 20f)
    val sizeIndex = sizes.indices.minByOrNull { kotlin.math.abs(sizes[it] - textSize) } ?: 1

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Chat appearance", style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close") }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Font size", style = MaterialTheme.typography.titleSmall)
                Segmented(
                    labels = listOf("Aa", "Aa", "Aa", "Aa"),
                    fontSizes = listOf(12f, 15f, 18f, 22f),
                    selected = sizeIndex
                ) { prefs.setTextSize(sizes[it]) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Message spacing", style = MaterialTheme.typography.titleSmall)
                Segmented(labels = listOf("Tight", "Medium", "Loose"), selected = spacing) { prefs.setSpacing(it) }
            }
            SettingSwitch("Timestamps", showTimestamps, prefs::setShowTimestamps)
            SettingSwitch("Activity island", island, prefs::setActivityIsland)
            SettingSwitch("Show badges", showBadges, prefs::setShowBadges)
            SettingSwitch("Animated emotes", animateEmotes, prefs::setAnimateEmotes)
            SettingSwitch("Hide !commands", hideCommands, prefs::setHideCommands)
            SettingSwitch("Hide bots", hideBots, prefs::setHideBots)
        }
    }
}

@Composable
private fun Segmented(labels: List<String>, selected: Int, fontSizes: List<Float>? = null, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(50))
                    .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = (fontSizes?.get(i) ?: 14f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/** Collapsible card on top of the chat: most active chatters + the pinned message when expanded. */
@Composable
private fun ActivityIsland(
    messages: List<ChatMessage>,
    pinned: ChatMessage?,
    onDismissPinned: () -> Unit,
    textSize: Float,
    showBadges: Boolean,
    emoteScale: Float,
    animate: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    val top = remember(messages.size / 10) {
        messages.groupingBy { it.sender.username }.eachCount().entries.sortedByDescending { it.value }.take(3)
    }
    if (top.isEmpty() && pinned == null) return
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).animateContentSize(KdsMotion.spatial()),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(Modifier.clickable { expanded = !expanded }) {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    top.forEachIndexed { i, e ->
                        Text("${i + 1} ${e.key} ${e.value}", style = MaterialTheme.typography.labelMedium, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded && pinned != null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.Top) {
                    Box(Modifier.weight(1f)) {
                        ChatMessageItem(pinned, textSize = textSize, showBadges = showBadges, emoteScale = emoteScale, animate = animate)
                    }
                    IconButton(onClick = onDismissPinned, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Close, "Dismiss pinned message", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(34.dp).height(4.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.outlineVariant))
            }
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f).padding(end = 16.dp),
            style = MaterialTheme.typography.bodyMedium
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun formatTime(createdAt: String): String = try {
    val parser = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
    parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
    val date = parser.parse(createdAt.take(19))
    java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(date!!)
} catch (e: Exception) {
    ""
}

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    modifier: Modifier = Modifier,
    textSize: Float = 15f,
    showBadges: Boolean = true,
    emoteScale: Float = 1.7f,
    animate: Boolean = true,
    showTimestamps: Boolean = false,
    highlight: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val nameColor = remember(message.sender.identity.color, primary) {
        runCatching { Color(android.graphics.Color.parseColor(message.sender.identity.color)) }
            .getOrDefault(primary)
    }

    val timestampColor = MaterialTheme.colorScheme.onSurfaceVariant
    val (text, inline) = remember(message.id, textSize, showBadges, emoteScale, animate, showTimestamps, nameColor, primary, timestampColor) {
        buildChatText(
            message, nameColor, primary, showBadges,
            (textSize * emoteScale).sp, (textSize * 1.3f).sp, animate, showTimestamps,
            timestampColor
        )
    }
    val reply = remember(message.id) { parseReply(message.metadata) }
    val itemModifier = if (highlight) {
        modifier.background(primary.copy(alpha = 0.18f), RoundedCornerShape(6.dp)).padding(horizontal = 4.dp)
    } else modifier

    if (reply != null) {
        Column(modifier = itemModifier) {
            Text(
                text = "Replying to ${reply.first}: ${reply.second}",
                fontSize = (textSize * 0.8f).sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, top = 2.dp)
            )
            Text(
                text = text,
                inlineContent = inline,
                fontSize = textSize.sp,
                lineHeight = (textSize * 1.45f).sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        return
    }

    Text(
        text = text,
        inlineContent = inline,
        fontSize = textSize.sp,
        lineHeight = (textSize * 1.45f).sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = itemModifier.padding(vertical = 2.dp)
    )
}

/** Turns "[emote:123:Name]" tokens into inline images; everything else (unicode emoji included) stays text. */
private fun buildChatText(
    message: ChatMessage,
    nameColor: Color,
    mentionColor: Color,
    showBadges: Boolean,
    emoteSize: TextUnit,
    badgeSize: TextUnit,
    animate: Boolean,
    showTimestamps: Boolean,
    timestampColor: Color
): Pair<AnnotatedString, Map<String, InlineTextContent>> {
    val inline = HashMap<String, InlineTextContent>()
    val content = message.content
    val text = buildAnnotatedString {
        if (showTimestamps) {
            withStyle(SpanStyle(color = timestampColor)) { append(formatTime(message.createdAt)); append(" ") }
        }
        if (showBadges) {
            for ((badgeIndex, b) in message.sender.identity.badges.withIndex()) {
                if (!isRenderableBadge(b.type, b.imageUrl, b.level ?: b.type.toIntOrNull())) continue
                val key = "b_${b.type.lowercase().replace('-', '_')}_${b.level ?: b.count ?: 0}_$badgeIndex"
                appendInlineContent(key, "[badge]")
                append(" ")
                if (!inline.containsKey(key)) {
                    inline[key] = InlineTextContent(
                        Placeholder(badgeSize, badgeSize, PlaceholderVerticalAlign.Center)
                    ) {
                        KickBadgeIcon(badgeAssetType(b.type, b.count), Modifier.fillMaxSize(), b.imageUrl, b.level ?: b.type.toIntOrNull())
                    }
                }
            }
        }
        withStyle(SpanStyle(color = nameColor, fontWeight = FontWeight.Bold)) { append(message.sender.username) }
        append(": ")
        var last = 0
        for (m in EMOTE_REGEX.findAll(content)) {
            if (m.range.first > last) appendWithMentions(content.substring(last, m.range.first), mentionColor)
            val id = m.groupValues[1]
            val name = m.groupValues[2]
            val key = "e$id"
            appendInlineContent(key, name)
            if (!inline.containsKey(key)) {
                inline[key] = InlineTextContent(
                    Placeholder(emoteSize, emoteSize, PlaceholderVerticalAlign.Center)
                ) {
                    val ctx = LocalContext.current
                    val request = remember(id, animate) {
                        ImageRequest.Builder(ctx)
                            .data(emoteUrl(id))
                            .apply {
                                if (animate) {
                                    decoderFactory(
                                        if (Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory() else GifDecoder.Factory()
                                    )
                                }
                            }
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = name,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            last = m.range.last + 1
        }
        if (last < content.length) appendWithMentions(content.substring(last), mentionColor)
    }
    return text to inline
}

private fun AnnotatedString.Builder.appendWithMentions(s: String, color: Color) {
    var i = 0
    for (m in MENTION_REGEX.findAll(s)) {
        if (m.range.first > i) append(s.substring(i, m.range.first))
        withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(m.value) }
        i = m.range.last + 1
    }
    if (i < s.length) append(s.substring(i))
}


private fun badgeAssetType(raw: String, count: Int? = null): String {
    val normalized = raw.lowercase().replace('-', '_').replace(' ', '_')
    val tier = count?.takeIf { it in setOf(25, 50, 100, 200) }
    return when (normalized) {
        "mod", "moderator" -> "moderator"
        "sub_gifter", "subgifter", "top_gifter", "gifter" ->
            tier?.let { "subgifter$it" } ?: "subgifter"
        "sub_gifter_25", "subgifter_25" -> "subgifter25"
        "sub_gifter_50", "subgifter_50" -> "subgifter50"
        "sub_gifter_100", "subgifter_100" -> "subgifter100"
        "sub_gifter_200", "subgifter_200" -> "subgifter200"
        else -> normalized
    }
}
