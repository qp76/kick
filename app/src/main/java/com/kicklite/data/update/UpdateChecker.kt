package com.kicklite.data.update

import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.Request

data class UpdateInfo(
    val versionLabel: String,   // e.g. "1.0.4 NOVA"
    val tag: String,
    val notes: List<String>,
    val apkUrl: String,
    val sizeBytes: Long
)

/** Reads the newest GitHub Release of the app and tells whether it is newer than the installed build. */
object UpdateChecker {
    const val REPO = "qp76/kick"

    fun numbers(version: String): List<Int> =
        Regex("\\d+").findAll(version.substringBefore(' ')).map { it.value.toInt() }.toList()

    fun isNewer(remote: String, local: String): Boolean {
        val r = numbers(remote.removePrefix("v")); val l = numbers(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }; val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    /** Returns the latest release, or null when it cannot be read. */
    fun fetchLatest(client: OkHttpClient): UpdateInfo? = try {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$REPO/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val json = JsonParser.parseString(resp.body?.string() ?: return null).asJsonObject
            val tag = json.get("tag_name")?.asString ?: return null
            val asset = json.getAsJsonArray("assets")?.map { it.asJsonObject }
                ?.firstOrNull { it.get("name")?.asString?.endsWith(".apk") == true } ?: return null
            val name = json.get("name")?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() } ?: tag
            val notes = (json.get("body")?.takeIf { !it.isJsonNull }?.asString ?: "")
                .lines().map { it.trim().removePrefix("-").removePrefix("*").trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
            UpdateInfo(
                versionLabel = name,
                tag = tag,
                notes = notes,
                apkUrl = asset.get("browser_download_url").asString,
                sizeBytes = asset.get("size")?.asLong ?: 0L
            )
        }
    } catch (_: Exception) {
        null
    }
}
