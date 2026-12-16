package com.kicklite.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class LevelInfo(val level: Int, val xpInLevel: Int, val xpForNext: Int, val totalXp: Long) {
    val progress: Float get() = if (xpForNext <= 0) 0f else (xpInLevel.toFloat() / xpForNext).coerceIn(0f, 1f)
}

/**
 * Kick Lite's own level (not Kick's official one). Stored on this phone only, per signed-in account.
 * XP: 1 per minute watched, 2 per chat message sent, 10 for the first open each day.
 */
@Singleton
class LevelPreferences @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("level_prefs", Context.MODE_PRIVATE)
    private var account = "guest"

    // XP is kept in quarters so 15-second watch ticks add up exactly.
    private val _info = MutableStateFlow(compute(prefs.getLong(key(), 0L)))
    val info: StateFlow<LevelInfo> = _info.asStateFlow()

    private fun key() = "xp_q_$account"

    fun setAccount(name: String?) {
        val n = name?.lowercase()?.takeIf { it.isNotBlank() } ?: "guest"
        if (n == account) return
        account = n
        _info.value = compute(prefs.getLong(key(), 0L))
    }

    private fun add(quarters: Long) {
        val total = prefs.getLong(key(), 0L) + quarters
        prefs.edit().putLong(key(), total).apply()
        _info.value = compute(total)
    }

    fun addWatchTick() = add(1)          // called every 15 s of playback = 0.25 XP
    fun addChatMessage() = add(8)        // 2 XP

    fun claimDailyBonus() {
        val today = LocalDate.now().toString()
        val k = "daily_$account"
        if (prefs.getString(k, null) == today) return
        prefs.edit().putString(k, today).apply()
        add(40)                          // 10 XP
    }

    companion object {
        /** XP needed to go from level n to n+1. */
        fun stepFor(level: Int) = 100 + (level - 1) * 40

        fun compute(quarters: Long): LevelInfo {
            var xp = quarters / 4
            var level = 1
            while (xp >= stepFor(level)) { xp -= stepFor(level); level++ }
            return LevelInfo(level, xp.toInt(), stepFor(level), quarters / 4)
        }
    }
}
