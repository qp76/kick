@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.presentation.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.kicklite.data.remote.EnhancerEmotes
import com.kicklite.data.remote.PickerEmote
import com.kicklite.domain.model.ChatMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import com.kicklite.data.repository.KickAccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatComposerViewModel @Inject constructor(
    private val account: KickAccountRepository,
    private val emotes: EnhancerEmotes,
    @dagger.hilt.android.qualifiers.ApplicationContext appContext: android.content.Context
) : ViewModel() {
    private val subPrefs = appContext.getSharedPreferences("sub_status", android.content.Context.MODE_PRIVATE)
    private val _subKeys = MutableStateFlow<Set<String>>(subPrefs.getStringSet("keys", emptySet()) ?: emptySet())
    val subKeys: StateFlow<Set<String>> = _subKeys.asStateFlow()

    /** Kick's public API has no subscription-status endpoint, so we learn it from our own chat badge. */
    fun markSubscribed(slug: String, name: String) {
        val key = "${slug.lowercase()}|${name.lowercase()}"
        if (key in _subKeys.value) return
        val next = _subKeys.value + key
        _subKeys.value = next
        subPrefs.edit().putStringSet("keys", next).apply()
    }

    val signedIn: StateFlow<Boolean> = account.signedIn
    val myName: StateFlow<String?> = account.profile
        .map { it?.name }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _global = MutableStateFlow<List<PickerEmote>>(emptyList())
    val global: StateFlow<List<PickerEmote>> = _global.asStateFlow()
    private val _channel = MutableStateFlow<List<PickerEmote>>(emptyList())
    val channel: StateFlow<List<PickerEmote>> = _channel.asStateFlow()
    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()
    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    private var loadedFor: String? = null
    private var channelJob: Job? = null
    private var byCode: Map<String, PickerEmote> = emptyMap()

    /** Starts loading in the background; never blocks the player. Switching channels swaps the channel set. */
    fun load(slug: String) {
        if (loadedFor == slug) return
        loadedFor = slug
        channelJob?.cancel()
        _channel.value = emptyList()
        _loading.value = true
        launchGlobalOnce()
        channelJob = viewModelScope.launch {
            val list = emotes.channel(slug)
            if (loadedFor == slug) {
                _channel.value = list
                rebuildIndex()
                _loading.value = false
            }
        }
    }

    private var globalJob: Job? = null
    private fun launchGlobalOnce() {
        if (_global.value.isNotEmpty() || globalJob?.isActive == true) return
        globalJob = viewModelScope.launch {
            _global.value = emotes.global()
            rebuildIndex()
        }
    }

    private fun rebuildIndex() {
        byCode = (_global.value + _channel.value).filter { it.isKickNative }.associateBy { it.code }
    }

    /** Kick's own emotes become [emote:id:code]; everything else (7TV, text, emoji) stays as typed. */
    private fun encode(text: String): String =
        text.split(" ").joinToString(" ") { word -> byCode[word]?.let { "[emote:${it.id}:${it.code}]" } ?: word }

    fun send(slug: String, text: String, replyToId: String?, onSent: () -> Unit) {
        val content = encode(text.trim())
        if (content.isEmpty() || _sending.value) return
        _sending.value = true
        _error.value = null
        viewModelScope.launch {
            when (val r = account.sendChat(slug, content, replyToId)) {
                is KickAccountRepository.SendResult.Sent -> onSent()
                is KickAccountRepository.SendResult.Failed -> _error.value = r.message
            }
            _sending.value = false
        }
    }

    fun clearError() { _error.value = null }
}

@Composable
fun ChatComposer(
    channelSlug: String,
    viewModel: ChatComposerViewModel,
    replyTo: ChatMessage?,
    onClearReply: () -> Unit,
    modifier: Modifier = Modifier,
    mentionRequest: String? = null,
    onMentionConsumed: () -> Unit = {}
) {
    val vm = viewModel
    val signedIn by vm.signedIn.collectAsStateWithLifecycle()
    val global by vm.global.collectAsStateWithLifecycle()
    val channel by vm.channel.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val sending by vm.sending.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var field by remember { mutableStateOf(TextFieldValue("")) }
    var pickerOpen by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) } // 0 = Channel, 1 = Global
    var query by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }
    val subKeys by vm.subKeys.collectAsState()
    val me by vm.myName.collectAsState()
    val isSub = me?.let { "${channelSlug.lowercase()}|${it.lowercase()}" in subKeys } == true
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(channelSlug) { vm.load(channelSlug) }
    LaunchedEffect(mentionRequest) {
        if (mentionRequest != null) {
            val t = field.text + (if (field.text.isNotEmpty() && !field.text.endsWith(" ")) " " else "") + mentionRequest
            field = TextFieldValue(t, androidx.compose.ui.text.TextRange(t.length))
            onMentionConsumed()
        }
    }
    LaunchedEffect(notice) { if (notice != null) { kotlinx.coroutines.delay(3500); notice = null } }

    fun submit() = vm.send(channelSlug, field.text, replyTo?.id) {
        field = TextFieldValue("")
        onClearReply()
    }

    Column(modifier.fillMaxWidth()) {
        if (!signedIn) {
            Text(
                "Log in from the Home screen to chat.",
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }
        error?.let {
            Text(
                it,
                modifier = Modifier.fillMaxWidth().clickable { vm.clearError() }.padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        if (replyTo != null) {
            val quoted = replyTo.content.replace(Regex("""\[emote:\d+:([^\]]*)]"""), "$1")
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Rounded.Reply, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Replying to ${replyTo.sender.username}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1
                    )
                    Text(
                        quoted,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClearReply, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Close, "Cancel reply", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        if (pickerOpen) {
            val source = if (tab == 0) channel else global
            val shown = remember(source, query) {
                val q = query.trim()
                if (q.isEmpty()) source else source.filter { it.code.contains(q, ignoreCase = true) }
            }
            Column(Modifier.fillMaxWidth().height(260.dp).background(MaterialTheme.colorScheme.surfaceContainer)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Channel" to channel.size, "Global" to global.size).forEachIndexed { i, (title, count) ->
                        Text(
                            if (count > 0) "$title · $count" else title,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (i == tab) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable { tab = i }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (i == tab) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                    placeholder = { Text("Search emotes") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                )
                notice?.let {
                    Text(
                        it,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    when {
                        shown.isNotEmpty() -> LazyVerticalGrid(
                            columns = GridCells.Adaptive(46.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(shown, key = { "${it.provider}_${it.id}" }) { e ->
                                EmoteCell(e, locked = e.subscribersOnly && !isSub) {
                                    if (e.subscribersOnly && !isSub) notice = "\uD83D\uDD12 ${e.code} is a subscriber-only emote. It only works if you're subscribed to this channel."
                                    val t = field.text
                                    val sep = if (t.isEmpty() || t.endsWith(" ")) "" else " "
                                    val next = t + sep + e.code + " "
                                    field = TextFieldValue(next, TextRange(next.length))
                                }
                            }
                        }
                        (tab == 0 && loading) || (tab == 1 && global.isEmpty()) ->
                            CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), strokeWidth = 3.dp)
                        else -> Text(
                            if (query.isNotBlank()) "No emotes match \"$query\"" else if (tab == 0) "This channel has no emotes" else "No emotes available",
                            modifier = Modifier.align(Alignment.Center),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        val quick = remember(channel, global, isSub) {
            (channel + global).filter { !it.subscribersOnly || isSub }.take(14)
        }
        if (!pickerOpen && quick.isNotEmpty() && field.text.isEmpty()) {
            androidx.compose.foundation.lazy.LazyRow(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(quick, key = { "q_${it.provider}_${it.id}" }) { e ->
                    EmoteCell(e, locked = false) {
                        val next = e.code + " "
                        field = TextFieldValue(next, TextRange(next.length))
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            Row(
                Modifier.weight(1f).heightIn(min = 46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, outline, RoundedCornerShape(14.dp))
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    androidx.compose.foundation.text.BasicTextField(
                        value = field,
                        onValueChange = { if (it.text.length <= 500) field = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submit() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (field.text.isEmpty()) {
                        Text(
                            if (replyTo != null) "Reply to ${replyTo.sender.username}" else "Send a message",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { pickerOpen = !pickerOpen; if (pickerOpen) focusManager.clearFocus() },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        if (pickerOpen) Icons.Rounded.Keyboard else Icons.Rounded.EmojiEmotions,
                        contentDescription = "Emotes",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val canSend = field.text.isNotBlank() && !sending
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (canSend) KickSendGreen else MaterialTheme.colorScheme.surfaceContainerHighest)
                    .clickable(enabled = canSend) { submit() },
                contentAlignment = Alignment.Center
            ) {
                if (sending) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Icon(
                    Icons.AutoMirrored.Rounded.Send, "Send",
                    tint = if (canSend) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private val KickSendGreen = Color(0xFF53FC18)

@Composable
private fun EmoteCell(emote: PickerEmote, locked: Boolean, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val request = remember(emote.url) {
        ImageRequest.Builder(ctx)
            .data(emote.url)
            .decoderFactory(if (Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory() else GifDecoder.Factory())
            .crossfade(true)
            .build()
    }
    Box(
        Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = request,
            contentDescription = emote.code,
            contentScale = ContentScale.Fit,
            alpha = if (locked) 0.45f else 1f,
            modifier = Modifier.fillMaxSize()
        )
        if (locked) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(16.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lock, "Subscribers only", modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
