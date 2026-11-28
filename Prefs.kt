package com.roohu.ludonight

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateOf
import org.json.JSONArray
import org.json.JSONObject
import com.roohu.ludonight.engine.PlayerColor
import com.roohu.ludonight.engine.RuleConfig
import com.roohu.ludonight.engine.ThreeSixesRule

/** A SharedPreferences-backed value that Compose observes. */
class Pref<T : Any>(private val sp: SharedPreferences, private val key: String, default: T) {
    private val state = mutableStateOf(load(default))
    var value: T
        get() = state.value
        set(v) { state.value = v; save(v) }

    @Suppress("UNCHECKED_CAST")
    private fun load(d: T): T = when (d) {
        is Boolean -> sp.getBoolean(key, d)
        is Int -> sp.getInt(key, d)
        is Float -> sp.getFloat(key, d)
        is String -> sp.getString(key, d) ?: d
        else -> d
    } as T

    private fun save(v: T) {
        val e = sp.edit()
        when (v) {
            is Boolean -> e.putBoolean(key, v)
            is Int -> e.putInt(key, v)
            is Float -> e.putFloat(key, v)
            is String -> e.putString(key, v)
        }
        e.apply()
    }
}

data class HistoryEntry(
    val time: Long, val mode: Mode, val difficulty: String, val players: Int,
    val winner: String, val color: PlayerColor, val won: Boolean
)

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("ludo_night", Context.MODE_PRIVATE)

    // settings
    val name = Pref(sp, "name", "Player")
    val sfx = Pref(sp, "sfx", true)
    val volume = Pref(sp, "volume", 0.8f)
    val haptics = Pref(sp, "haptics", true)
    val autoMove = Pref(sp, "autoMove", true)
    val fastAnim = Pref(sp, "fastAnim", false)
    val theme = Pref(sp, "theme", 0)
    val extraOnCapture = Pref(sp, "extraCapture", true)
    val extraOnFinish = Pref(sp, "extraFinish", true)
    val threeSixes = Pref(sp, "threeSixes", true)
    val diceSkin = Pref(sp, "diceSkin", 0)
    val tokenStyle = Pref(sp, "tokenStyle", 0)
    val handoff = Pref(sp, "handoff", true)
    val history = Pref(sp, "history", "")
    val savedGame = Pref(sp, "saved_game", "")

    // statistics (Player 1 of each match)
    val matches = Pref(sp, "st_matches", 0)
    val wins = Pref(sp, "st_wins", 0)
    val streak = Pref(sp, "st_streak", 0)
    val bestStreak = Pref(sp, "st_best", 0)
    val captures = Pref(sp, "st_captures", 0)
    val winsHard = Pref(sp, "st_winsHard", 0)
    val passPlayCount = Pref(sp, "st_pass", 0)
    val cpuCount = Pref(sp, "st_cpu", 0)

    fun ruleConfig() = RuleConfig(
        extraTurnOnCapture = extraOnCapture.value,
        extraTurnOnFinish = extraOnFinish.value,
        threeSixes = if (threeSixes.value) ThreeSixesRule.FORFEIT_TURN else ThreeSixesRule.NO_PENALTY
    )

    fun recordMatch(mode: Mode, won: Boolean, vsHard: Boolean, captureCount: Int) {
        matches.value += 1
        captures.value += captureCount
        if (mode == Mode.PASS_PLAY) passPlayCount.value += 1 else cpuCount.value += 1
        if (won) {
            wins.value += 1
            streak.value += 1
            if (streak.value > bestStreak.value) bestStreak.value = streak.value
            if (vsHard) winsHard.value += 1
        } else streak.value = 0
    }

    fun addHistory(e: HistoryEntry) {
        val old = try { JSONArray(history.value.ifBlank { "[]" }) } catch (ex: Exception) { JSONArray() }
        val out = JSONArray()
        out.put(
            JSONObject().put("t", e.time).put("m", e.mode.name).put("d", e.difficulty).put("p", e.players)
                .put("w", e.winner).put("c", e.color.name).put("won", e.won)
        )
        for (i in 0 until minOf(old.length(), 19)) out.put(old.get(i))
        history.value = out.toString()
    }

    fun readHistory(): List<HistoryEntry> = try {
        val a = JSONArray(history.value.ifBlank { "[]" })
        (0 until a.length()).map {
            val j = a.getJSONObject(it)
            HistoryEntry(
                j.getLong("t"), Mode.valueOf(j.getString("m")), j.getString("d"), j.getInt("p"),
                j.getString("w"), PlayerColor.valueOf(j.getString("c")), j.getBoolean("won")
            )
        }
    } catch (ex: Exception) { emptyList() }

    fun resetStats() {
        history.value = ""
        listOf(matches, wins, streak, bestStreak, captures, winsHard, passPlayCount, cpuCount).forEach { it.value = 0 }
    }
}
