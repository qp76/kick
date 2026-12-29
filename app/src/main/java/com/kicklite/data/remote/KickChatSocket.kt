package com.kicklite.data.remote

import com.kicklite.domain.model.ChatBadge
import com.kicklite.domain.model.ChatIdentity
import com.kicklite.domain.model.ChatMessage
import com.kicklite.domain.model.ChatSender
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Kick live chat transport.
 *
 * Kick now prefers Centrifugo and may still return Pusher for compatibility.
 * Resolve the provider at connection time instead of pinning the app to the
 * legacy Pusher endpoint. The channel is public and requires no user login.
 */
@Singleton
class KickChatSocket @Inject constructor(client: OkHttpClient) {

    sealed interface Event {
        object Connected : Event
        object Disconnected : Event
        data class Message(val message: ChatMessage) : Event
        data class Pinned(val message: ChatMessage?) : Event
        /** A gift seen in chat: subs gifted and/or Kicks sent by [username]. */
        data class Gift(val username: String, val subs: Int, val kicks: Int) : Event
        /** A Kicks donation with its message, shown as a highlighted card in chat. */
        data class KicksGift(val username: String, val color: String, val amount: Int, val giftName: String, val text: String) : Event
        data class Deleted(val messageId: String) : Event
        data class Banned(val username: String, val permanent: Boolean, val minutes: Int) : Event
        /** Stream announcement shown in chat: subscriptions, gifts, Kicks, hosts. */
        data class Notice(val text: String) : Event
        data class Leaderboard(
            val all: List<Pair<String, Int>>,
            val week: List<Pair<String, Int>>,
            val month: List<Pair<String, Int>>
        ) : Event
        data class Followers(val count: Int) : Event
        data class Live(val isLive: Boolean) : Event
    }

    private data class RealtimeConnection(val provider: String, val url: String, val clientId: String, val appKey: String = "")

    private val wsClient = client.newBuilder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    fun connect(chatroomId: Long, channelId: Long = chatroomId): Flow<Event> = callbackFlow {
        val job = launch {
            while (isActive) {
                val finished = CompletableDeferred<Unit>()
                val connected = AtomicBoolean(false)
                val lastFrameAt = AtomicLong(System.nanoTime())
                var provider = "centrifugo"
                var socket: WebSocket? = null
                var heartbeatWatchdog: Job? = null

                try {
                    val resolved = withContext(Dispatchers.IO) { resolveRealtime(channelId) }
                    provider = resolved.provider
                    val token = if (provider == "centrifugo") {
                        withContext(Dispatchers.IO) { fetchGuestToken(resolved.clientId) }
                    } else ""
                    val request = Request.Builder().url(resolved.url).header("Origin", "https://kick.com").build()

                    socket = wsClient.newWebSocket(request, object : WebSocketListener() {
                        override fun onOpen(webSocket: WebSocket, response: Response) {
                            if (provider == "centrifugo") {
                                webSocket.send(
                                    JSONObject()
                                        .put("id", 1)
                                        .put("connect", JSONObject().put("token", token).put("name", "android"))
                                        .toString()
                                )
                            }
                        }

                        override fun onMessage(webSocket: WebSocket, text: String) {
                            lastFrameAt.set(System.nanoTime())
                            try {
                                // Centrifugo may combine multiple JSON replies in one frame.
                                text.lineSequence().filter { it.isNotBlank() }.forEach { line ->
                                    val frame = JSONObject(line)
                                    if (provider == "pusher") {
                                        handlePusherFrame(frame, webSocket, chatroomId, channelId) { event ->
                                            if (event is Event.Connected) connected.set(true)
                                            trySend(event)
                                        }
                                    } else {
                                        when {
                                            frame.has("connect") -> {
                                                // A successful transport handshake is not enough: wait for
                                                // the chatroom subscription acknowledgement before marking
                                                // chat as live.
                                                webSocket.send(
                                                    JSONObject()
                                                        .put("id", 2)
                                                        .put("subscribe", JSONObject()
                                                            .put("channel", "chatrooms.$chatroomId.v2")
                                                            .put("flag", 1))
                                                        .toString()
                                                )
                                                // Channel-level events (gifts leaderboard, Kicks, followers, live state).
                                                // These are best-effort: a rejected subscription must not break chat.
                                                webSocket.send(
                                                    JSONObject().put("id", 3)
                                                        .put("subscribe", JSONObject().put("channel", "channel.$channelId"))
                                                        .toString()
                                                )
                                                webSocket.send(
                                                    JSONObject().put("id", 4)
                                                        .put("subscribe", JSONObject().put("channel", "channel_$channelId"))
                                                        .toString()
                                                )
                                            }
                                            frame.has("subscribe") && frame.optInt("id") == 2 -> {
                                                if (connected.compareAndSet(false, true)) {
                                                    trySend(Event.Connected)
                                                }
                                            }
                                            frame.has("push") -> {
                                                val push = frame.optJSONObject("push") ?: return@forEach
                                                if (push.has("disconnect") || push.has("unsubscribe")) {
                                                    webSocket.close(1011, "Centrifugo subscription ended")
                                                    return@forEach
                                                }
                                                val pub = push.optJSONObject("pub") ?: return@forEach
                                                val payload = asJsonObject(pub.opt("data")) ?: return@forEach
                                                dispatchKickEvent(
                                                    payload.optString("event"),
                                                    payload.opt("data"),
                                                    webSocket
                                                ) { trySend(it) }
                                            }
                                            line.trim() == "{}" -> webSocket.send("{}")
                                            frame.has("error") && frame.optInt("id") > 2 -> Unit // optional channel feed refused
                                            frame.has("error") -> {
                                                // Let the reconnect loop obtain fresh credentials.
                                                webSocket.close(1011, "Centrifugo command error")
                                            }
                                        }
                                    }
                                }
                            } catch (_: Exception) {
                                // Ignore malformed or non-chat protocol frames; keep the socket alive.
                            }
                        }

                        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                            finished.complete(Unit)
                        }

                        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                            finished.complete(Unit)
                        }
                    })

                    heartbeatWatchdog = launch {
                        // Centrifugo sends application-level "{}" pings. If frames stop
                        // arriving, force a reconnect instead of leaving chat half-open.
                        while (isActive) {
                            delay(10_000)
                            val silentFor = (System.nanoTime() - lastFrameAt.get()) / 1_000_000
                            if (provider == "centrifugo" && silentFor > 60_000) {
                                socket?.close(4000, "Realtime heartbeat timeout")
                                break
                            }
                        }
                    }
                    finished.await()
                } catch (_: Exception) {
                    // A temporary provider/API/network failure is retried below.
                } finally {
                    heartbeatWatchdog?.cancel()
                    socket?.cancel()
                    if (connected.get()) trySend(Event.Disconnected)
                }
                delay(1500)
            }
        }

        awaitClose { job.cancel() }
    }.buffer(Channel.UNLIMITED)

    private fun resolveRealtime(channelId: Long): RealtimeConnection {
        val clientId = UUID.randomUUID().toString()
        val accepted = org.json.JSONArray()
            .put(JSONObject().put("provider", "centrifugo"))
            .put(JSONObject().put("provider", "pusher"))
        val body = JSONObject()
            .put("client", JSONObject().put("id", clientId).put("type", "web"))
            .put("capabilities", JSONObject().put("accepted_providers", accepted))
        val response = runCatching {
            postJson("$CHANNEL_CONNECTION_URL_PREFIX$channelId/chat/connection", body)
        }.getOrElse {
            postJson(CONNECTION_URL, body)
        }
        val connections = response.optJSONObject("data")?.optJSONArray("connections")
        if (connections != null) {
            for (i in 0 until connections.length()) {
                val entry = connections.optJSONObject(i) ?: continue
                val provider = entry.optString("provider")
                val credentials = entry.optJSONObject("credentials") ?: continue
                if (provider == "centrifugo") {
                    val url = credentials.optString("url")
                    if (url.startsWith("wss://")) return RealtimeConnection(provider, url, clientId)
                }
                if (provider == "pusher") {
                    val key = credentials.optString("app_key")
                    val cluster = credentials.optString("cluster")
                    if (key.isNotBlank() && cluster.isNotBlank()) {
                        return RealtimeConnection(
                            provider,
                            "wss://ws-$cluster.pusher.com/app/$key?protocol=7&client=js&version=8.4.0&flash=false",
                            clientId,
                            key
                        )
                    }
                }
            }
        }
        // The previous hard-coded Pusher app key has been retired. Retry discovery.
        error("Kick did not return a supported realtime chat provider")
    }

    private fun fetchGuestToken(clientId: String): String {
        val response = postJson(TOKEN_URL, JSONObject().put("client_id", clientId))
        return response.optJSONObject("data")?.optString("token")
            ?.takeIf { it.isNotBlank() } ?: error("Kick realtime token missing")
    }

    private fun postJson(url: String, json: JSONObject): JSONObject {
        val body = json.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(url)
            .post(body)
            .header("Accept", "application/json")
            .header("User-Agent", "KickLite/1.0 (Android)")
            .header("Origin", "https://kick.com")
            .header("Referer", "https://kick.com/")
            .build()
        wsClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Kick realtime HTTP ${response.code}")
            return JSONObject(response.body?.string().orEmpty())
        }
    }

    private fun handlePusherFrame(
        frame: JSONObject,
        webSocket: WebSocket,
        chatroomId: Long,
        channelId: Long,
        emit: (Event) -> Unit
    ) {
        val name = frame.optString("event")
        when {
            name == "pusher:connection_established" -> {
                for (ch in listOf("chatrooms.$chatroomId.v2", "channel.$channelId", "channel_$channelId")) {
                    webSocket.send(
                        JSONObject().put("event", "pusher:subscribe")
                            .put("data", JSONObject().put("auth", "").put("channel", ch))
                            .toString()
                    )
                }
            }
            name == "pusher_internal:subscription_succeeded" -> emit(Event.Connected)
            name == "pusher:ping" -> webSocket.send("""{"event":"pusher:pong","data":{}}""")
            else -> dispatchKickEvent(name, frame.opt("data"), webSocket, emit)
        }
    }

    private val recentEvents = object : LinkedHashMap<String, Boolean>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?) = size > 64
    }

    /** The same channel event can arrive on more than one subscription; only act on it once. */
    private fun firstTime(name: String, raw: Any?): Boolean = synchronized(recentEvents) {
        recentEvents.put(name + "|" + raw.toString(), true) == null
    }

    private fun pairs(arr: org.json.JSONArray?): List<Pair<String, Int>> {
        if (arr == null) return emptyList()
        val out = ArrayList<Pair<String, Int>>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val n = o.optString("username")
            if (n.isNotBlank()) out.add(n to o.optInt("quantity"))
        }
        return out.sortedByDescending { it.second }
    }

    private fun dispatchKickEvent(
        name: String,
        rawData: Any?,
        webSocket: WebSocket,
        emit: (Event) -> Unit
    ) {
        when {
            name.endsWith("PinnedMessageCreatedEvent") -> {
                val payload = asJsonObject(rawData)
                emit(Event.Pinned(payload?.optJSONObject("message")?.let(::parseMessageObject)))
            }
            name.endsWith("PinnedMessageDeletedEvent") -> emit(Event.Pinned(null))
            name.endsWith("ChatMessageEvent") || name.endsWith("ChatMessageSentEvent") -> {
                parseEventMessage(rawData)?.let { emit(Event.Message(it)) }
            }
            name.endsWith("MessageDeletedEvent") -> {
                val o = asJsonObject(rawData) ?: return
                val id = o.optJSONObject("message")?.optString("id").orEmpty().ifBlank { o.optString("id") }
                if (id.isNotBlank()) emit(Event.Deleted(id))
            }
            name.endsWith("UserBannedEvent") -> {
                val o = asJsonObject(rawData) ?: return
                val who = o.optJSONObject("user")?.optString("username").orEmpty()
                if (who.isNotBlank()) emit(Event.Banned(who, o.optBoolean("permanent", false), o.optInt("duration", 0)))
            }
            !firstTime(name, rawData) -> Unit
            name.contains("GiftedSubscriptions") -> {
                val o = asJsonObject(rawData) ?: return
                val who = o.optString("gifter_username").ifBlank { return }
                val n = (o.optJSONArray("gifted_usernames")?.length() ?: 1).coerceAtLeast(1)
                emit(Event.Notice("$who gifted $n sub${if (n > 1) "s" else ""}"))
            }
            name.contains("KicksGifted") -> parseGift(name, rawData)?.let {
                emit(it)
                val o = asJsonObject(rawData)
                val gift = o?.optJSONObject("gift")
                val msg = gift?.optString("message").orEmpty().ifBlank {
                    (o?.opt("message") as? String).orEmpty()
                }
                emit(
                    Event.KicksGift(
                        it.username,
                        o?.optJSONObject("sender")?.optString("username_color").orEmpty(),
                        it.kicks,
                        gift?.optString("name").orEmpty(),
                        msg
                    )
                )
            }
            name.endsWith("SubscriptionEvent") && !name.contains("Channel") || name.endsWith("ChannelSubscriptionEvent") -> {
                val o = asJsonObject(rawData) ?: return
                val who = o.optString("username").ifBlank { return }
                val months = o.optInt("months", 1)
                emit(Event.Notice("$who subscribed" + if (months > 1) " for $months months" else ""))
            }
            name.endsWith("GiftsLeaderboardUpdated") -> {
                val o = asJsonObject(rawData) ?: return
                emit(
                    Event.Leaderboard(
                        pairs(o.optJSONArray("leaderboard")),
                        pairs(o.optJSONArray("weekly_leaderboard")),
                        pairs(o.optJSONArray("monthly_leaderboard"))
                    )
                )
            }
            name.endsWith("StreamHostEvent") -> {
                val o = asJsonObject(rawData) ?: return
                val msg = o.optString("optional_message").ifBlank { o.optString("message") }
                if (msg.isNotBlank() && !msg.startsWith("{")) emit(Event.Notice(msg))
            }
            name.endsWith("FollowersUpdated") -> {
                val o = asJsonObject(rawData) ?: return
                val c = o.optInt("followersCount", o.optInt("followers_count", -1))
                if (c >= 0) emit(Event.Followers(c))
            }
            name.endsWith("StreamerIsLive") -> emit(Event.Live(true))
            name.endsWith("StopStreamBroadcast") -> emit(Event.Live(false))
        }
    }

    private fun parseGift(name: String, raw: Any?): Event.Gift? {
        val o = asJsonObject(raw) ?: return null
        val who = o.optJSONObject("sender")?.optString("username").orEmpty().ifBlank { return null }
        val amount = o.optJSONObject("gift")?.optInt("amount", 0) ?: 0
        return Event.Gift(who, 0, amount)
    }

    /** Parses a chat message JSON object (used for the pinned message returned by the chatroom API). */
    fun parseMessageJson(json: String): ChatMessage? = try { parseMessageObject(JSONObject(json)) } catch (e: Exception) { null }

    private fun parseEventMessage(raw: Any?): ChatMessage? {
        val payload = asJsonObject(raw) ?: return null
        // Current Kick event is a direct ChatMessageEvent payload. Older clients
        // sometimes wrapped the message one level deeper.
        val message = payload.optJSONObject("message") ?: payload
        return parseMessageObject(message)
    }

    private fun asJsonObject(raw: Any?): JSONObject? = try {
        when (raw) {
            is JSONObject -> raw
            is String -> JSONObject(raw)
            else -> null
        }
    } catch (_: Exception) {
        null
    }

    /** Tolerant badge reader: any array whose key contains "badge", in identity, sender or message root. */
    private fun collectBadges(vararg holders: JSONObject?): List<ChatBadge> {
        val out = ArrayList<ChatBadge>()
        for (h in holders) {
            if (h == null) continue
            val keys = h.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (!key.contains("badge", ignoreCase = true)) continue
                val arr = h.optJSONArray(key) ?: continue
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    val badge = when (item) {
                        is JSONObject -> parseBadge(item)
                        is String -> item.takeIf { it.isNotBlank() }?.let { ChatBadge(type = it, text = it) }
                        else -> null
                    } ?: continue
                    if (out.none { it.type.equals(badge.type, true) && it.imageUrl == badge.imageUrl && it.count == badge.count }) {
                        out.add(badge)
                    }
                }
            }
        }
        return out
    }

    private fun firstString(o: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = o.opt(k)
            if (v is String && v.isNotBlank()) return v
        }
        return ""
    }

    private fun findImage(o: JSONObject): String? {
        for (k in listOf("image_url", "imageUrl", "image", "src", "url", "icon", "svg")) {
            when (val v = o.opt(k)) {
                is String -> if (v.startsWith("https://")) return v
                is JSONObject -> findImage(v)?.let { return it }
            }
        }
        return null
    }

    private fun parseBadge(b: JSONObject): ChatBadge? {
        if (b.has("selected") && !b.optBoolean("selected", true)) return null
        val meta = b.optJSONObject("metadata")
        val name = firstString(b, "type", "badge_type", "name", "slug", "key", "id").ifBlank { firstString(b, "text", "title") }
        if (name.isBlank()) return null
        var count: Int? = null
        for (k in listOf("count", "months", "tier", "level", "value")) {
            if (b.has(k)) { val n = b.optInt(k, -1); if (n >= 0) { count = n; break } }
        }
        val lvl = meta?.optInt("level", 0)?.takeIf { it > 0 }
        if (count == null) count = lvl
        val text = firstString(b, "text", "title", "name")
        val numericText = text.toIntOrNull()
        var level = lvl
        if (level == null && (name.equals("level", true) || name.contains("level", true))) level = numericText ?: count
        if (level == null && name.toIntOrNull() != null) level = name.toInt()
        return ChatBadge(type = name, text = text.ifBlank { name }, count = count, imageUrl = findImage(b), level = level)
    }

    private fun parseMessageObject(o: JSONObject): ChatMessage? {
        val id = o.optString("id")
        if (id.isBlank()) return null
        val type = o.optString("type", "message").ifBlank { "message" }
        if (type != "message" && type != "reply") return null
        val sender = o.optJSONObject("sender") ?: return null
        val identity = sender.optJSONObject("identity")
        val badges = collectBadges(identity, sender, o)
        val metadata = o.opt("metadata")?.takeIf { it != JSONObject.NULL }?.toString()
        return ChatMessage(
            id = id,
            chatId = o.optLong("chatroom_id"),
            userId = sender.optLong("id"),
            content = o.optString("content"),
            type = type,
            metadata = metadata,
            sender = ChatSender(
                id = sender.optLong("id"),
                slug = sender.optString("slug"),
                username = sender.optString("username"),
                identity = ChatIdentity(identity?.optString("color").orEmpty(), badges)
            ),
            createdAt = o.optString("created_at")
        )
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        const val CHANNEL_CONNECTION_URL_PREFIX = "https://web.kick.com/api/v1/realtime/channels/"
        const val CONNECTION_URL = "https://web.kick.com/api/v1/realtime/connection"
        const val TOKEN_URL = "https://web.kick.com/api/v1/realtime/auth/connection"
    }
}
