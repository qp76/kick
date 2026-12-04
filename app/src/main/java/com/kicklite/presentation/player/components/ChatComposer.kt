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
import com.google.gson.JsonArray
import com.kicklite.data.remote.KickChannelApi
import com.kicklite.data.repository.KickAccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class KickEmote(val id: String, val name: String)
data class EmoteGroup(val title: String, val emotes: List<KickEmote>)

@HiltViewModel
class ChatComposerViewModel @Inject constructor(
    private val account: KickAccountRepository,
    private val channelApi: KickChannelApi
) : ViewModel() {
    val signedIn: StateFlow<Boolean> = account.signedIn

    private val _groups = MutableStateFlow<List<EmoteGroup>>(emptyList())
    val groups: StateFlow<List<EmoteGroup>> = _groups.asStateFlow()
    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    private var loadedFor: String? = null
    private var byName: Map<String, KickEmote> = emptyMap()

    fun load(slug: String) {
        if (loadedFor == slug) return
        loadedFor = slug
        viewModelScope.launch {
            val parsed = runCatching {
                val body = channelApi.getEmotes(slug).body() ?: JsonArray()
                body.mapNotNull { el ->
                    val o = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
                    val title = (o.get("slug") ?: o.get("id"))?.takeIf { it.isJsonPrimitive }?.asString ?: "Emotes"
                    val list = o.getAsJsonArray("emotes")?.mapNotNull { e ->
                        val eo = e.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
                        val id = eo.get("id")?.asString ?: return@mapNotNull null
                        val name = eo.get("name")?.asString ?: return@mapNotNull null
                        KickEmote(id, name)
                    }.orEmpty()
                    if (list.isEmpty()) null else EmoteGroup(
                        title = if (title.equals(slug, true)) "Channel" else title.replaceFirstChar { it.uppercase() },
                        emotes = list
                    )
                }
            }.getOrDefault(emptyList())
            _groups.value = parsed
            byName = parsed.flatMap { it.emotes }.associateBy { it.name }
        }
    }

    /** Turns known emote names typed or tapped into Kick's [emote:id:name] syntax. */
    private fun encode(text: String): String =
        text.split(" ").joinToString(" ") { word -> byName[word]?.let { "[emote:${it.id}:${it.name}]" } ?: word }

    fun send(slug: String, text: String, onSent: () -> Unit) {
        val content = encode(text.trim())
        if (content.isEmpty() || _sending.value) return
        _sending.value = true
        _error.value = null
        viewModelScope.launch {
            when (val r = account.sendChat(slug, content)) {
                is KickAccountRepository.SendResult.Sent -> onSent()
                is KickAccountRepository.SendResult.Failed -> _error.value = r.message
            }
            _sending.value = false
        }
    }

    fun clearError() { _error.value = null }
}

@Composable
fun ChatComposer(channelSlug: String, modifier: Modifier = Modifier) {
    val vm: ChatComposerViewModel = hiltViewModel()
    val signedIn by vm.signedIn.collectAsStateWithLifecycle()
    val groups by vm.groups.collectAsStateWithLifecycle()
    val sending by vm.sending.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var field by remember { mutableStateOf(TextFieldValue("")) }
    var pickerOpen by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) }
    LaunchedEffect(channelSlug) { vm.load(channelSlug) }

    Column(modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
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
        if (pickerOpen && groups.isNotEmpty()) {
            val current = groups[tab.coerceIn(0, groups.lastIndex)]
            Column(Modifier.fillMaxWidth().heightIn(max = 230.dp).background(MaterialTheme.colorScheme.surfaceContainer)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    groups.take(5).forEachIndexed { i, g ->
                        Text(
                            g.title,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (i == tab) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable { tab = i }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (i == tab) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(44.dp),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(current.emotes, key = { it.id }) { e ->
                        AsyncImage(
                            model = "https://files.kick.com/emotes/${e.id}/fullsize",
                            contentDescription = e.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).clickable {
                                val t = field.text
                                val sep = if (t.isEmpty() || t.endsWith(" ")) "" else " "
                                val next = t + sep + e.name + " "
                                field = TextFieldValue(next, TextRange(next.length))
                            }
                        )
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .clickable { pickerOpen = !pickerOpen },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (pickerOpen) Icons.Rounded.Keyboard else Icons.Rounded.EmojiEmotions,
                    contentDescription = "Emotes",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextField(
                value = field,
                onValueChange = { if (it.text.length <= 500) field = it },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                placeholder = { Text("Send a message") },
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    disabledIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    vm.send(channelSlug, field.text) { field = TextFieldValue("") }
                })
            )
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                    .clickable(enabled = !sending && field.text.isNotBlank()) {
                        vm.send(channelSlug, field.text) { field = TextFieldValue("") }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (sending) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
            }
        }
    }
}
