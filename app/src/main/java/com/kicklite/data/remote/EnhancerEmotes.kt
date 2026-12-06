package com.kicklite.data.remote

import android.content.Context
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

/** One emote in the picker. [code] is exactly what gets typed into chat. */
data class PickerEmote(
    val id: String,
    val code: String,
    val provider: String,
    val url: String
) {
    /** Kick's own emotes must be sent as [emote:id:code]; other providers are sent as plain code. */
    val isKickNative: Boolean get() = provider == "kick"
}

/**
 * Emotes from the Enhancer Emotes API (https://docs.enhancer.at/emotes-api/).
 * Global emotes are cached in memory and on disk (24h); channel emotes are cached in memory per channel.
 */
@Singleton
class EnhancerEmotes @Inject constructor(
    private val client: OkHttpClient,
    @ApplicationContext private val context: Context
) {
    private var globalMemory: List<PickerEmote>? = null
    private val channelMemory = HashMap<String, List<PickerEmote>>()

    suspend fun global(): List<PickerEmote> {
        globalMemory?.let { return it }
        val file = File(context.cacheDir, "enhancer_global_kick.json")
        val fresh = file.exists() && System.currentTimeMillis() - file.lastModified() < DAY_MS
        if (fresh) {
            val cached = runCatching { parse(file.readText()) }.getOrNull()
            if (!cached.isNullOrEmpty()) { globalMemory = cached; return cached }
        }
        val body = fetch("$BASE/v1/global/emotes?platform=kick") ?: run {
            // Offline: fall back to a stale disk copy if there is one.
            return runCatching { parse(file.readText()) }.getOrDefault(emptyList()).also { if (it.isNotEmpty()) globalMemory = it }
        }
        val parsed = parse(body)
        if (parsed.isNotEmpty()) {
            runCatching { file.writeText(body) }
            globalMemory = parsed
        }
        return parsed
    }

    suspend fun channel(slug: String): List<PickerEmote> {
        channelMemory[slug]?.let { return it }
        val encoded = URLEncoder.encode(slug, "UTF-8")
        val body = fetch("$BASE/v1/channel/$encoded/emotes?platform=kick") ?: return emptyList()
        val parsed = parse(body)
        if (parsed.isNotEmpty()) channelMemory[slug] = parsed
        return parsed
    }

    private suspend fun fetch(url: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(Request.Builder().url(url).header("Accept", "application/json").build()).execute().use { r ->
                if (r.isSuccessful) r.body?.string() else null
            }
        }.getOrNull()
    }

    /** Response is {platform: {provider: [emote]}}; flatten, Kick's own emotes first, de-duplicated by code. */
    private fun parse(json: String): List<PickerEmote> {
        val root = JsonParser.parseString(json)
        if (!root.isJsonObject) return emptyList()
        val out = LinkedHashMap<String, PickerEmote>()
        val providers = ArrayList<Pair<String, JsonArray>>()
        for ((_, platformEl) in root.asJsonObject.entrySet()) {
            if (!platformEl.isJsonObject) continue
            for ((provider, listEl) in platformEl.asJsonObject.entrySet()) {
                if (listEl.isJsonArray) providers += provider to listEl.asJsonArray
            }
        }
        providers.sortedBy { if (it.first == "kick") 0 else 1 }.forEach { (provider, list) ->
            for (el in list) {
                val e = emote(el, provider) ?: continue
                out.putIfAbsent(e.code, e)
            }
        }
        return out.values.toList()
    }

    private fun emote(el: JsonElement, fallbackProvider: String): PickerEmote? {
        val o: JsonObject = el.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val id = o.get("id")?.takeIf { it.isJsonPrimitive }?.asString ?: return null
        val code = o.get("code")?.takeIf { it.isJsonPrimitive }?.asString ?: return null
        val provider = o.get("provider")?.takeIf { it.isJsonPrimitive }?.asString ?: fallbackProvider
        val urls = o.getAsJsonArray("urls")?.mapNotNull { u ->
            val uo = u.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            val url = uo.get("url")?.asString ?: return@mapNotNull null
            (uo.get("size")?.asString ?: "") to url
        }.orEmpty()
        val url = urls.firstOrNull { it.first == "2x" }?.second
            ?: urls.lastOrNull()?.second
            ?: if (provider == "kick") "https://files.kick.com/emotes/$id/fullsize" else return null
        return PickerEmote(id, code, provider, url)
    }

    companion object {
        private const val BASE = "https://emotes-api.enhancer.at"
        private const val DAY_MS = 24L * 60 * 60 * 1000
    }
}
