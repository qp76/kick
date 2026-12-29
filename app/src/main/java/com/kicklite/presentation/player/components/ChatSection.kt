@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.player.components

import androidx.compose.animation.animateContentSize
import com.kicklite.presentation.shared.formatCount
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
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.drawWithContent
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
        if (user.isEmpty()) null else user to text
    }.getOrNull()
}

/** "Replying to NAME: text" with real emote images instead of their names. */
private fun buildReplyText(
    user: String,
    raw: String,
    emoteSize: TextUnit,
    animate: Boolean
): Pair<AnnotatedString, Map<String, InlineTextContent>> {
    val inline = HashMap<String, InlineTextContent>()
    val text = buildAnnotatedString {
        append("Replying to $user: ")
        var last = 0
        for (m in EMOTE_REGEX.findAll(raw)) {
            if (m.range.first > last) append(raw.substring(last, m.range.first))
            val id = m.groupValues[1]
            val name = m.groupValues[2]
            val key = "re$id"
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
                    AsyncImage(model = request, contentDescription = name, modifier = Modifier.fillMaxSize())
                }
            }
            last = m.range.last + 1
        }
        if (last < raw.length) append(raw.substring(last))
    }
    return text to inline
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
    showHeader: Boolean = false,
    islandHidden: Boolean = false,
    viewerCount: Int? = null,
    giftBoards: com.kicklite.presentation.player.GiftBoards = com.kicklite.presentation.player.GiftBoards(),
    kickLeaders: Map<String, Int> = emptyMap(),
    chatModes: com.kicklite.presentation.player.ChatModes = com.kicklite.presentation.player.ChatModes(),
    rules: String? = null,
    links: List<Pair<String, String>> = emptyList(),
    subBadges: List<com.kicklite.domain.model.SubscriberBadge> = emptyList(),
    settingsViewModel: ChatSettingsViewModel = hiltViewModel(),
    composerViewModel: ChatComposerViewModel = hiltViewModel()
) {
    val myName by composerViewModel.myName.collectAsStateWithLifecycle()
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val canReply by composerViewModel.signedIn.collectAsStateWithLifecycle()
    val chatSlugForSub = channelName.lowercase().replace('_', '-')
    LaunchedEffect(chatMessages.size, myName, chatSlugForSub) {
        val me = myName ?: return@LaunchedEffect
        val mine = chatMessages.takeLast(150).any { m ->
            m.sender.username.equals(me, ignoreCase = true) &&
                m.sender.identity.badges.any { b ->
                    badgeAssetType(b.type) in setOf("subscriber", "founder", "broadcaster", "sub")
                }
        }
        if (mine) composerViewModel.markSubscribed(chatSlugForSub, me)
    }
    val imeVisible = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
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
    var showChatters by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var profileFor by remember { mutableStateOf<ChatMessage?>(null) }
    var mentionRequest by remember { mutableStateOf<String?>(null) }
    var showLinks by remember { mutableStateOf(false) }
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
            onAppearance = { showSettings = false; showAppearance = true },
            onRules = if (!rules.isNullOrBlank()) ({ showSettings = false; showRules = true }) else null,
            onLinks = if (links.isNotEmpty()) ({ showSettings = false; showLinks = true }) else null,
            muted = mutedSet.toList().sorted(),
            onUnmute = { u -> prefs.setMutedUsers(mutedSet.filter { it != u }.joinToString(",")) }
        )
    }
    if (showRules && !rules.isNullOrBlank()) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRules = false },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { showRules = false }) { Text("Close") } },
            title = { Text("Chat rules") },
            text = { Text(rules, modifier = Modifier.verticalScroll(rememberScrollState())) }
        )
    }
    if (showLinks && links.isNotEmpty()) {
        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showLinks = false },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { showLinks = false }) { Text("Close") } },
            title = { Text("Channel links") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    links.forEach { (label, url) ->
                        Text(
                            label,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .clickable { runCatching { uriHandler.openUri(url) } }.padding(vertical = 10.dp, horizontal = 4.dp)
                        )
                    }
                }
            }
        )
    }
    profileFor?.let { m ->
        UserProfileDialog(
            message = m,
            channelSlug = channelName.lowercase().replace('_', '-'),
            subBadges = subBadges,
            onMention = { mentionRequest = "@${m.sender.username} "; profileFor = null },
            onDismiss = { profileFor = null }
        )
    }
    if (showChatters) {
        ChattersSheet(messages = chatMessages, onDismiss = { showChatters = false })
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
            if (showHeader) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 2.dp)
                        .clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onClose?.invoke() }) {
                        Icon(Icons.AutoMirrored.Filled.MenuOpen, "Hide chat", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text("Chat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { showChatters = true }) {
                        Icon(Icons.Filled.Groups, "Chatters", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (activityIsland) {
                val islandAlpha by androidx.compose.animation.core.animateFloatAsState(
                    if (islandHidden || imeVisible) 0f else 1f, androidx.compose.animation.core.tween(260), label = "island-alpha"
                )
                Box(Modifier.graphicsLayer { alpha = islandAlpha; translationY = -24f * (1f - islandAlpha) }) {
                ActivityIsland(
                    giftBoards = giftBoards,
                    kickLeaders = kickLeaders,
                    pinned = pinnedMessage?.takeIf { it.id != dismissedPinId },
                    onDismissPinned = { dismissedPinId = pinnedMessage?.id },
                    textSize = textSize,
                    showBadges = showBadges,
                    emoteScale = emoteScale,
                    animate = animate
                )
                }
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
                        items(visible, key = { it.id }, contentType = { if (it.type == "system") "system" else if (it.type == "kicks") "kicks" else "chat_message" }) { message ->
                            if (message.type == "system") {
                                SystemRow(message.content)
                                return@items
                            }
                            if (message.type == "kicks") {
                                KicksCard(message)
                                return@items
                            }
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
                                    subBadges = subBadges,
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
                                        text = { Text("Open profile") },
                                        leadingIcon = { Icon(Icons.Filled.Person, null) },
                                        onClick = { profileFor = message; menuFor = null }
                                    )
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("Mention") },
                                        leadingIcon = { Icon(Icons.Filled.Info, null) },
                                        onClick = { mentionRequest = "@${message.sender.username} "; menuFor = null }
                                    )
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("Mute user") },
                                        leadingIcon = { Icon(Icons.Filled.Close, null) },
                                        onClick = {
                                            val cur = prefs.mutedUsers.value
                                            prefs.setMutedUsers((cur.trimEnd(',', ' ') + "," + message.sender.username).trimStart(','))
                                            menuFor = null
                                        }
                                    )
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
            ChatModesRow(chatModes)
            ChatComposer(
                channelSlug = channelName.lowercase().replace('_', '-'),
                viewModel = composerViewModel,
                replyTo = replyTarget,
                onClearReply = { replyTarget = null },
                mentionRequest = mentionRequest,
                onMentionConsumed = { mentionRequest = null }
            )
            if (!imeVisible) ChatStatsRow(
                viewerCount = viewerCount,
                onCommunity = { showChatters = true },
                onSettings = { showSettings = true }
            )
        }
    }
}

private fun compactCount(n: Int): String = formatCount(n)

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
private fun ChatSettingsHub(onDismiss: () -> Unit, onAppearance: () -> Unit, onRules: (() -> Unit)?, onLinks: (() -> Unit)?, muted: List<String> = emptyList(), onUnmute: (String) -> Unit = {}) {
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
            if (onRules != null) HubRow(Icons.Filled.Info, "Chat rules", onRules)
            if (onLinks != null) HubRow(Icons.Filled.Link, "Channel links", onLinks)
            var mutedOpen by remember { mutableStateOf(false) }
            HubRow(Icons.Filled.Close, "Muted users" + if (muted.isNotEmpty()) "  \u00B7  ${muted.size}" else "") { mutedOpen = !mutedOpen }
            if (mutedOpen) {
                if (muted.isEmpty()) {
                    Text("Nobody is muted. Long-press a message and choose Mute user.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
                muted.forEach { u ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(u, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                        androidx.compose.material3.FilledTonalButton(onClick = { onUnmute(u) }) { Text("Unmute") }
                    }
                }
            }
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

private val Gold = Color(0xFFFFC53D)
private val Silver = Color(0xFFB8C0CC)
private val Bronze = Color(0xFFD08A4E)

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RankDot(rank: Int) {
    val c = when (rank) { 1 -> Gold; 2 -> Silver; else -> Bronze }
    val spin by androidx.compose.animation.core.rememberInfiniteTransition(label = "rank").animateFloat(
        0f, 360f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(14000, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "rank-spin"
    )
    val shape = when (rank) {
        1 -> androidx.compose.material3.MaterialShapes.Cookie9Sided
        2 -> androidx.compose.material3.MaterialShapes.Flower
        else -> androidx.compose.material3.MaterialShapes.Clover4Leaf
    }.toShape()
    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = if (rank % 2 == 0) -spin else spin }.clip(shape).background(c))
        Text("$rank", color = Color(0xFF1A1A1A), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/**
 * Activity island: shows the pinned message when there is one, otherwise the gifted-subs / Kicks
 * leaderboards. Expand it for both, with the top 10 of each (gifted subs: all time, week, month).
 */
@Composable
private fun ActivityIsland(
    giftBoards: com.kicklite.presentation.player.GiftBoards,
    kickLeaders: Map<String, Int>,
    pinned: ChatMessage?,
    onDismissPinned: () -> Unit,
    textSize: Float,
    showBadges: Boolean,
    emoteScale: Float,
    animate: Boolean
) {
    var boardOpen by remember { mutableStateOf(false) }   // leaderboard: strip -> top 10
    var pinnedOpen by remember { mutableStateOf(true) }   // pinned message: full -> one line
    var tab by remember { mutableStateOf(0) }    // 0 = Gifted subs, 1 = Kicks
    var period by remember { mutableStateOf(0) } // 0 = All time, 1 = Week, 2 = Month
    val kicks = remember(kickLeaders) { kickLeaders.entries.map { it.key to it.value }.sortedByDescending { it.second } }
    val subsFor = when (period) { 1 -> giftBoards.week; 2 -> giftBoards.month; else -> giftBoards.all }
    val shown = if (tab == 0) subsFor else kicks
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(22.dp)
    val collapsedRow = when {
        giftBoards.all.isNotEmpty() -> giftBoards.all
        kicks.isNotEmpty() -> kicks
        giftBoards.week.isNotEmpty() -> giftBoards.week
        else -> giftBoards.month
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).animateContentSize(KdsMotion.spatial()),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = androidx.compose.foundation.BorderStroke(1.dp, primary.copy(alpha = 0.25f))
    ) {
        Column {
            // ── Pinned message (always shown together with the leaderboard) ──
            if (pinned != null) {
                Row(
                    Modifier.fillMaxWidth().clickable { pinnedOpen = !pinnedOpen }
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.PushPin, "Pinned", tint = primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f).heightIn(max = if (pinnedOpen) 150.dp else 26.dp).clip(RoundedCornerShape(8.dp))) {
                        ChatMessageItem(pinned, textSize = textSize, showBadges = showBadges, emoteScale = emoteScale, animate = animate)
                    }
                    if (pinnedOpen) {
                        IconButton(onClick = onDismissPinned, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Close, "Dismiss pinned message", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(
                        if (pinnedOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        if (pinnedOpen) "Collapse pinned message" else "Expand pinned message",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
                if (collapsedRow.isNotEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
                }
            }
            // ── Leaderboard strip: names slide left and right when they do not fit ──
            if (collapsedRow.isNotEmpty() || pinned == null) {
                Row(
                    Modifier.fillMaxWidth().clickable { boardOpen = !boardOpen }
                        .padding(start = 12.dp, end = 4.dp, top = if (pinned == null) 8.dp else 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (collapsedRow.isEmpty()) {
                        Text(
                            "Activity  \u00B7  gifted subs and Kicks will show here",
                            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    } else {
                        PingPongRow(Modifier.weight(1f), key = collapsedRow.take(3).toString()) {
                            collapsedRow.take(3).forEachIndexed { i, e ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 14.dp)) {
                                    RankDot(i + 1)
                                    Spacer(Modifier.width(5.dp))
                                    Text(e.first, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                                    Spacer(Modifier.width(4.dp))
                                    Text("${e.second}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    Icon(
                        if (boardOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        if (boardOpen) "Collapse leaderboard" else "Expand leaderboard",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
            if (boardOpen) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf("Gifted subs", "Kicks").forEachIndexed { i, label ->
                            val on = tab == i
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(50))
                                    .background(if (on) primary else Color.Transparent)
                                    .clickable { tab = i }.padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    if (tab == 0) {
                        PingPongRow(Modifier.fillMaxWidth(), key = "periods") {
                            listOf("All time", "This week", "This month").forEachIndexed { i, label ->
                                val on = period == i
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, softWrap = false,
                                    color = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp).clip(RoundedCornerShape(50))
                                        .background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                        .clickable { period = i }.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    if (shown.isEmpty()) {
                        Text(
                            if (tab == 0) "No gifted subs yet" else "No Kicks yet in this stream",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                    shown.take(10).forEachIndexed { i, e ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (i < 3) RankDot(i + 1) else Text("${i + 1}", Modifier.width(24.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(10.dp))
                            PingPongRow(Modifier.weight(1f), key = e.first) {
                                Text(e.first, style = MaterialTheme.typography.bodyMedium, maxLines = 1, softWrap = false)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("${e.second}", style = MaterialTheme.typography.labelLarge, color = primary, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(bottom = 6.dp, top = 2.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(34.dp).height(4.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.outlineVariant))
            }
        }
    }
}

/** Content that slides left, pauses, then slides back right whenever it is wider than the space it has. */
@Composable
private fun PingPongRow(modifier: Modifier = Modifier, key: Any? = null, content: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue, key) {
        if (scroll.maxValue <= 0) { scroll.scrollTo(0); return@LaunchedEffect }
        while (true) {
            kotlinx.coroutines.delay(1400)
            scroll.animateScrollTo(
                scroll.maxValue,
                androidx.compose.animation.core.tween((scroll.maxValue * 18).coerceIn(600, 9000), easing = androidx.compose.animation.core.LinearEasing)
            )
            kotlinx.coroutines.delay(1100)
            scroll.animateScrollTo(
                0,
                androidx.compose.animation.core.tween((scroll.maxValue * 18).coerceIn(600, 9000), easing = androidx.compose.animation.core.LinearEasing)
            )
        }
    }
    Row(modifier.horizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) { content() }
}

/** Level badge first, then roles, then everything else - always in the same order. */
private fun isLevelBadge(b: com.kicklite.domain.model.ChatBadge): Boolean {
    val t = b.type.lowercase()
    return b.level != null || t.startsWith("level") || t.toIntOrNull() != null
}

private fun badgeOrder(b: com.kicklite.domain.model.ChatBadge): Int {
    if (isLevelBadge(b)) return 0
    return when (badgeAssetType(b.type, b.count)) {
        "broadcaster" -> 1
        "moderator" -> 2
        "verified" -> 3
        "staff" -> 4
        "og" -> 5
        "founder" -> 6
        "vip" -> 7
        "subscriber" -> 8
        else -> if (badgeAssetType(b.type, b.count).startsWith("subgifter")) 9 else 10
    }
}

private fun sortedBadges(list: List<com.kicklite.domain.model.ChatBadge>) = list.sortedBy { badgeOrder(it) }

/** Floating profile card opened from the long-press menu. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UserProfileDialog(
    message: ChatMessage,
    channelSlug: String,
    subBadges: List<com.kicklite.domain.model.SubscriberBadge>,
    onMention: () -> Unit,
    onDismiss: () -> Unit,
    vm: UserProfileViewModel = hiltViewModel()
) {
    val name = message.sender.username
    LaunchedEffect(name, channelSlug) { vm.load(channelSlug, name) }
    val profile by vm.profile.collectAsStateWithLifecycle()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val color = runCatching { Color(android.graphics.Color.parseColor(message.sender.identity.color)) }
        .getOrDefault(MaterialTheme.colorScheme.primary)
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "profile-bg")
    val spin by inf.animateFloat(
        0f, 360f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(40000, easing = androidx.compose.animation.core.LinearEasing)),
        label = "spin"
    )
    val drift by inf.animateFloat(
        -1f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(9000, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "drift"
    )
    val shapeA = androidx.compose.material3.MaterialShapes.Cookie9Sided.toShape()
    val shapeB = androidx.compose.material3.MaterialShapes.Flower.toShape()
    val shapeC = androidx.compose.material3.MaterialShapes.Clover4Leaf.toShape()
    val ordered = remember(message.sender.identity.badges) { sortedBadges(message.sender.identity.badges) }
    val sub = profile?.subscribedMonths?.takeIf { it > 0 } ?: ordered
        .firstOrNull { badgeAssetType(it.type, it.count) == "subscriber" }?.count?.takeIf { it > 0 }
    val since = profile?.followingSince?.let { formatDate(it) }
    val roles = buildList {
        if (profile?.isOwner == true) add("Broadcaster")
        if (profile?.isModerator == true) add("Moderator")
        if (profile?.isStaff == true) add("Kick staff")
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = { vm.clear(); onDismiss() }) {
        Surface(shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 6.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                // Header: user colour gradient with slow drifting Material shapes behind the avatar
                Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))) {
                    Box(
                        Modifier.fillMaxSize().background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.55f), MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                            )
                        )
                    )
                    Box(Modifier.size(150.dp).align(Alignment.TopStart).graphicsLayer { translationX = drift * 24f; translationY = 14f; rotationZ = spin }
                        .clip(shapeA).background(Color.White.copy(alpha = 0.16f)))
                    Box(Modifier.size(110.dp).align(Alignment.TopEnd).graphicsLayer { translationX = -drift * 20f; translationY = 30f; rotationZ = -spin * 1.3f }
                        .clip(shapeB).background(Color.White.copy(alpha = 0.14f)))
                    Box(Modifier.size(70.dp).align(Alignment.BottomCenter).graphicsLayer { translationX = drift * 60f; rotationZ = spin * 2f }
                        .clip(shapeC).background(Color.Black.copy(alpha = 0.10f)))
                    IconButton(onClick = { vm.clear(); onDismiss() }, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                        Icon(Icons.Filled.Close, "Close", tint = Color.White)
                    }
                }
                Box(
                    Modifier.offset(y = (-48).dp).size(96.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(4.dp).clip(CircleShape)
                        .background(color.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    val url = profile?.avatarUrl
                    if (!url.isNullOrBlank()) {
                        coil.compose.AsyncImage(model = url, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    } else {
                        Text(name.take(1).uppercase(), fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = color)
                    }
                }
                Column(
                    Modifier.offset(y = (-38).dp).padding(horizontal = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1)
                    if (roles.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            roles.forEach { r ->
                                Text(
                                    r, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    if (ordered.isNotEmpty()) {
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .padding(horizontal = 12.dp, vertical = 8.dp).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ordered.forEach { b ->
                                val img = b.imageUrl ?: channelSubBadge(b, subBadges)
                                if (isRenderableBadge(b.type, img, b.level ?: b.type.toIntOrNull())) {
                                    KickBadgeIcon(badgeAssetType(b.type, b.count), Modifier.size(28.dp), img, b.level ?: b.type.toIntOrNull())
                                }
                            }
                        }
                    }
                    if (sub != null || since != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (sub != null) StatTile("Subscribed", "$sub month${if (sub > 1) "s" else ""}", Modifier.weight(1f))
                            if (since != null) StatTile("Following since", since, Modifier.weight(1f))
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.OutlinedButton(onClick = onMention, modifier = Modifier.weight(1f)) { Text("Mention") }
                        androidx.compose.material3.Button(
                            onClick = {
                                runCatching {
                                    ctx.startActivity(
                                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://kick.com/${name.lowercase().replace('_', '-')}"))
                                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Kick page") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(value, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatDate(iso: String): String = try {
    val d = java.time.OffsetDateTime.parse(iso)
    d.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.getDefault()))
} catch (e: Exception) {
    iso.take(10)
}

private enum class Role { BROADCASTER, MODERATOR, VIEWER }

private fun roleOf(m: ChatMessage): Role {
    val types = m.sender.identity.badges.map { badgeAssetType(it.type) }
    return when {
        "broadcaster" in types -> Role.BROADCASTER
        "moderator" in types -> Role.MODERATOR
        else -> Role.VIEWER
    }
}

/** Everyone who has chatted since you joined: broadcaster, moderators, then viewers. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ChattersSheet(messages: List<ChatMessage>, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val people = remember(messages.size) {
        val byName = LinkedHashMap<String, ChatMessage>()
        for (m in messages.asReversed()) {
            val key = m.sender.username
            val prev = byName[key]
            if (prev == null || (roleOf(prev) == Role.VIEWER && roleOf(m) != Role.VIEWER)) byName[key] = m
        }
        byName.values.toList()
    }
    val filtered = remember(people, query) { people.filter { it.sender.username.contains(query.trim(), ignoreCase = true) } }
    val grouped = remember(filtered) { filtered.groupBy { roleOf(it) } }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Chatters", style = MaterialTheme.typography.titleLargeEmphasized)
                Spacer(Modifier.width(8.dp))
                Text(
                    "${people.size}",
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(horizontal = 10.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close") }
            }
            TextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                placeholder = { Text("Search chatters") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            )
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                listOf(Role.BROADCASTER to "BROADCASTER", Role.MODERATOR to "MODERATORS", Role.VIEWER to "VIEWERS").forEach { (role, title) ->
                    val list = grouped[role].orEmpty()
                    if (list.isEmpty()) return@forEach
                    item(key = "h_$title") {
                        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp)) {
                            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${list.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(list, key = { "u_" + it.sender.username }) { m ->
                        val c = runCatching { Color(android.graphics.Color.parseColor(m.sender.identity.color)) }.getOrDefault(MaterialTheme.colorScheme.onSurface)
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (role != Role.VIEWER) {
                                KickBadgeIcon(if (role == Role.BROADCASTER) "broadcaster" else "moderator", Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(m.sender.username, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = c, maxLines = 1)
                        }
                    }
                }
                if (filtered.isEmpty()) item {
                    Text("Nobody has chatted yet", Modifier.padding(vertical = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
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
    subBadges: List<com.kicklite.domain.model.SubscriberBadge> = emptyList(),
    highlight: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val nameColor = remember(message.sender.identity.color, primary) {
        runCatching { Color(android.graphics.Color.parseColor(message.sender.identity.color)) }
            .getOrDefault(primary)
    }

    val timestampColor = MaterialTheme.colorScheme.onSurfaceVariant
    val (text, inline) = remember(message.id, textSize, showBadges, emoteScale, animate, showTimestamps, nameColor, primary, timestampColor, subBadges) {
        buildChatText(
            message, nameColor, primary, showBadges,
            (textSize * emoteScale).sp, (textSize * 1.3f).sp, animate, showTimestamps,
            timestampColor, subBadges
        )
    }
    val reply = remember(message.id) { parseReply(message.metadata) }
    val itemModifier = if (highlight) {
        modifier.background(primary.copy(alpha = 0.18f), RoundedCornerShape(6.dp)).padding(horizontal = 4.dp)
    } else modifier

    if (reply != null) {
        val replySize = (textSize * 0.8f)
        val (replyText, replyInline) = remember(message.id, replySize, animate) {
            buildReplyText(reply.first, reply.second, (replySize * 1.25f).sp, animate)
        }
        Column(modifier = itemModifier) {
            Text(
                text = replyText,
                inlineContent = replyInline,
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

/** The channel's own subscriber badge for this many months subscribed (highest tier reached). */
private fun channelSubBadge(b: com.kicklite.domain.model.ChatBadge, subBadges: List<com.kicklite.domain.model.SubscriberBadge>): String? {
    if (subBadges.isEmpty() || badgeAssetType(b.type, b.count) != "subscriber") return null
    val months = b.count ?: 0
    return (subBadges.lastOrNull { it.months <= months } ?: subBadges.first()).imageUrl
}

/** Kicks donation card, tinted by amount (higher tiers get a brighter, shimmering card). */
@Composable
private fun KicksCard(message: ChatMessage) {
    val amount = runCatching { org.json.JSONObject(message.metadata ?: "{}").optInt("amount", 0) }.getOrDefault(0)
    val gift = runCatching { org.json.JSONObject(message.metadata ?: "{}").optString("name") }.getOrDefault("")
    val (c1, c2) = when {
        amount >= 5000 -> Color(0xFFFFB000) to Color(0xFFFF5E00)
        amount >= 1000 -> Color(0xFFFF3D9A) to Color(0xFF8E2DE2)
        amount >= 500 -> Color(0xFF8E2DE2) to Color(0xFF4A00E0)
        amount >= 100 -> Color(0xFF1FA2FF) to Color(0xFF12D8FA)
        else -> Color(0xFF53FC18) to Color(0xFF1F9D00)
    }
    val shape = RoundedCornerShape(14.dp)
    val sweep by androidx.compose.animation.core.rememberInfiniteTransition(label = "kicks").animateFloat(
        -0.3f, 1.3f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(3600, easing = androidx.compose.animation.core.LinearEasing)),
        label = "kicks-sweep"
    )
    val nameColor = runCatching { Color(android.graphics.Color.parseColor(message.sender.identity.color)) }.getOrDefault(Color.White)
    Column(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(shape)
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c1.copy(alpha = 0.92f), c2.copy(alpha = 0.92f))))
            .drawWithContent {
                drawContent()
                if (amount >= 100) {
                    val x = size.width * sweep
                    drawRect(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            0f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.22f), 1f to Color.Transparent,
                            startX = x - size.width * 0.2f, endX = x + size.width * 0.2f
                        )
                    )
                }
            }
            .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0B0E0F)),
                contentAlignment = Alignment.Center
            ) { Text("K", color = Color(0xFF53FC18), fontWeight = FontWeight.Black, fontSize = 15.sp) }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(message.sender.username, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                Text(
                    "sent Kicks" + if (gift.isNotBlank()) "  \u00B7  $gift" else "",
                    color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, maxLines = 1
                )
            }
            Text(
                com.kicklite.presentation.shared.formatCount(amount),
                color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp
            )
        }
        if (message.content.isNotBlank()) {
            Text(message.content, color = Color.White, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SystemRow(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 3.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                .padding(horizontal = 14.dp, vertical = 5.dp)
        )
    }
}

/** "Slow mode 5s", "Followers only", ... shown just above the message box. */
@Composable
private fun ChatModesRow(modes: com.kicklite.presentation.player.ChatModes) {
    val labels = buildList {
        if (modes.slowSeconds > 0) add("Slow mode activated  \u00B7  ${modes.slowSeconds}s")
        if (modes.followersOnly) add("Followers only" + if (modes.followersMinutes > 0) "  \u00B7  ${modes.followersMinutes} min" else "")
        if (modes.subsOnly) add("Subscribers only")
        if (modes.emotesOnly) add("Emotes only")
    }
    if (labels.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        labels.forEach {
            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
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
    timestampColor: Color,
    subBadges: List<com.kicklite.domain.model.SubscriberBadge> = emptyList()
): Pair<AnnotatedString, Map<String, InlineTextContent>> {
    val inline = HashMap<String, InlineTextContent>()
    val content = message.content
    val text = buildAnnotatedString {
        if (showTimestamps) {
            withStyle(SpanStyle(color = timestampColor)) { append(formatTime(message.createdAt)); append(" ") }
        }
        if (showBadges) {
            for ((badgeIndex, b) in sortedBadges(message.sender.identity.badges).withIndex()) {
                val img = b.imageUrl ?: channelSubBadge(b, subBadges)
                if (!isRenderableBadge(b.type, img, b.level ?: b.type.toIntOrNull())) continue
                val key = "b_${b.type.lowercase().replace('-', '_')}_${b.level ?: b.count ?: 0}_$badgeIndex"
                appendInlineContent(key, "[badge]")
                append(" ")
                if (!inline.containsKey(key)) {
                    inline[key] = InlineTextContent(
                        Placeholder(badgeSize, badgeSize, PlaceholderVerticalAlign.Center)
                    ) {
                        KickBadgeIcon(badgeAssetType(b.type, b.count), Modifier.fillMaxSize(), img, b.level ?: b.type.toIntOrNull())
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
