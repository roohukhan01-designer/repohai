package com.roohu.ludonight

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.roohu.ludonight.engine.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class TokenKey(val color: PlayerColor, val index: Int)
data class Burst(val id: Int, val pos: Offset, val color: PlayerColor)

data class GameUi(
    val seats: List<Seat> = emptyList(),
    val shown: Map<PlayerColor, List<Int>> = emptyMap(),
    val current: PlayerColor = PlayerColor.RED,
    val dice: Int = 1,
    val rolling: Boolean = false,
    val diceReady: Boolean = false,
    val legal: Set<Int> = emptySet(),
    val banner: String? = null,
    val returning: Set<TokenKey> = emptySet(),
    val burst: Burst? = null,
    val winner: PlayerColor? = null,
    val handoff: PlayerColor? = null
) {
    fun finished(c: PlayerColor) = shown[c]?.count { it == Board.FINISH } ?: 0
}

/**
 * Drives a match: the engine decides everything, this class only sequences animations/sound
 * around the engine's events and schedules CPU turns.
 */
class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val services = app as LudoApp
    private val prefs get() = services.prefs
    private val fx get() = services.fx

    var ui by mutableStateOf(GameUi())
        private set

    val stepMs: Int get() = if (prefs.fastAnim.value) 80 else 130
    val rollMs: Int get() = if (prefs.fastAnim.value) 550 else 850

    private var engine: LudoEngine? = null
    private var controller: DiceController? = null
    private var ai: Ai? = null
    private var config: MatchConfig? = null
    private var job: Job? = null
    private var acting = false
    private var captures = 0
    private var burstId = 0
    private var bannerSeq = 0
    private var lastHuman: PlayerColor? = null

    fun start(cfg: MatchConfig) = begin(cfg, null, 0)

    private fun begin(cfg: MatchConfig, initial: GameState?, caps: Int) {
        job?.cancel()
        config = cfg; captures = caps; acting = false; burstId = 0; lastHuman = null
        val rc = prefs.ruleConfig()
        val colors = cfg.seats.map { it.color }
        val eng = if (initial == null) LudoEngine(rc, colors) else LudoEngine(rc, colors, initial = initial)
        engine = eng
        controller = DiceController(eng)
        ai = Ai(Rules(rc), cfg.difficulty)
        ui = GameUi(seats = cfg.seats, shown = eng.state.tokens, current = eng.state.current)
        kickTurn()
    }

    /** Restores the match saved at the start of the last turn. Returns false if nothing valid is saved. */
    fun resume(): Boolean {
        val raw = prefs.savedGame.value
        if (raw.isBlank()) return false
        return try {
            val o = JSONObject(raw)
            val sa = o.getJSONArray("seats")
            val seats = (0 until sa.length()).map {
                val j = sa.getJSONObject(it)
                Seat(PlayerColor.valueOf(j.getString("c")), j.getString("n"), j.getBoolean("cpu"))
            }
            val cfg = MatchConfig(Mode.valueOf(o.getString("mode")), seats, Difficulty.valueOf(o.getString("diff")))
            val colors = seats.map { it.color }
            val tj = o.getJSONObject("tokens")
            val tokens = colors.associateWith { c ->
                val a = tj.getJSONArray(c.name)
                List(a.length()) { a.getInt(it) }
            }
            val state = GameState(colors, tokens, currentIndex = o.getInt("cur"), consecutiveSixes = o.getInt("sixes"))
            require(state.currentIndex in colors.indices && tokens.values.all { it.size == Board.TOKENS_PER_PLAYER })
            begin(cfg, state, o.getInt("caps"))
            true
        } catch (e: Exception) {
            prefs.savedGame.value = ""
            false
        }
    }

    private fun save() {
        val eng = engine
        val cfg = config
        if (eng == null || cfg == null || eng.state.phase == Phase.GAME_OVER) { prefs.savedGame.value = ""; return }
        val s = eng.state
        val o = JSONObject()
        o.put("mode", cfg.mode.name); o.put("diff", cfg.difficulty.name)
        o.put("cur", s.currentIndex); o.put("sixes", s.consecutiveSixes); o.put("caps", captures)
        val seats = JSONArray()
        for (seat in cfg.seats) seats.put(JSONObject().put("c", seat.color.name).put("n", seat.name).put("cpu", seat.cpu))
        o.put("seats", seats)
        val toks = JSONObject()
        for ((c, l) in s.tokens) toks.put(c.name, JSONArray(l))
        o.put("tokens", toks)
        prefs.savedGame.value = o.toString()
    }

    fun rematch() { config?.let { start(it) } }

    fun exit() {
        job?.cancel()
        engine = null; controller = null; acting = false
        ui = GameUi()
    }

    // ---- input ----
    fun onDiceTap() {
        val s = ui
        if (!s.diceReady || s.rolling || acting || s.winner != null) return
        if (seatOf(s.current).cpu) return
        job = viewModelScope.launch { rollFor(s.current) }
    }

    fun onTokenTap(color: PlayerColor, idx: Int) {
        val s = ui
        if (acting || s.rolling || s.winner != null) return
        if (color != s.current || idx !in s.legal || seatOf(color).cpu) return
        fx.select()
        job = viewModelScope.launch { doMove(color, idx) }
    }

    // ---- turn flow ----
    private fun seatOf(c: PlayerColor) = config!!.seats.first { it.color == c }

    private fun kickTurn() {
        val eng = engine ?: return
        save()
        val cur = eng.state.current
        ui = ui.copy(current = cur, diceReady = false, legal = emptySet())
        if (eng.state.phase == Phase.GAME_OVER) return
        if (seatOf(cur).cpu) {
            job = viewModelScope.launch { delay(750); rollFor(cur) }
        } else {
            val cfg = config
            val needsHandoff = cfg != null && cfg.seats.count { !it.cpu } > 1 &&
                prefs.handoff.value && lastHuman != null && lastHuman != cur
            ui = if (needsHandoff) ui.copy(handoff = cur) else ui.copy(diceReady = true)
            lastHuman = cur
        }
    }

    fun dismissHandoff() {
        if (ui.handoff == null || ui.winner != null) return
        ui = ui.copy(handoff = null, diceReady = true)
    }

    private suspend fun rollFor(color: PlayerColor) {
        val ctl = controller ?: return
        if (acting) return
        acting = true
        ui = ui.copy(diceReady = false)
        try {
            when (val tap = ctl.onTap(color)) {
                is DiceController.Tap.Rolled -> {
                    val value = tap.result.events.filterIsInstance<GameEvent.Rolled>().first().value
                    ui = ui.copy(rolling = true, dice = value)
                    fx.diceRoll()
                    try { delay(rollMs.toLong()) } finally { ctl.onAnimationFinished() }
                    ui = ui.copy(rolling = false)
                    fx.diceLand()
                    afterRoll(color, tap.result)
                }
                else -> { // ignored / rejected / failed: resync and hand control back
                    resync(); acting = false; kickTurn()
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            ui = ui.copy(rolling = false)
            resync(); acting = false; kickTurn()
        }
    }

    private suspend fun afterRoll(color: PlayerColor, result: EngineResult.Accepted) {
        val eng = engine ?: return
        val legal = result.legalTokens
        when {
            result.events.any { it is GameEvent.ThreeSixesForfeit } -> {
                banner("Three sixes - turn lost"); fx.turn(); delay(950); acting = false; kickTurn()
            }
            legal.isEmpty() -> {
                banner("No moves"); delay(650); acting = false; kickTurn()
            }
            seatOf(color).cpu -> {
                delay(450)
                val pick = ai!!.choose(eng.state, color, legal, ui.dice)
                acting = false
                doMove(color, pick)
            }
            prefs.autoMove.value && legal.size == 1 -> {
                ui = ui.copy(legal = legal.toSet())
                delay(380)
                acting = false
                doMove(color, legal[0])
            }
            else -> {
                ui = ui.copy(legal = legal.toSet())
                acting = false
            }
        }
    }

    private suspend fun doMove(color: PlayerColor, idx: Int) {
        val eng = engine ?: return
        acting = true
        ui = ui.copy(legal = emptySet())
        try {
            val r = eng.move(color, idx)
            if (r !is EngineResult.Accepted) { resync(); acting = false; kickTurn(); return }
            for (e in r.events) {
                when (e) {
                    is GameEvent.TokenEntered -> { setShown(e.color, e.token, 0); fx.enter(); delay(stepMs.toLong() * 2) }
                    is GameEvent.TokenMoved -> {
                        for (p in e.from + 1..e.to) {
                            setShown(e.color, e.token, p); fx.step(); delay(stepMs.toLong())
                        }
                    }
                    is GameEvent.Captured -> {
                        val key = TokenKey(e.victim, e.victimToken)
                        ui = ui.copy(burst = Burst(++burstId, BoardLayout.ringCenter(e.cell), e.by), returning = ui.returning + key)
                        fx.capture()
                        banner("${seatOf(e.by).name} captured ${seatOf(e.victim).name}!")
                        if (seatOf(e.by) == config!!.seats[0]) captures++
                        delay(200)
                        setShown(e.victim, e.victimToken, Board.YARD)
                        delay(520)
                        ui = ui.copy(returning = ui.returning - key)
                    }
                    is GameEvent.TokenFinished -> { fx.home(); delay(250) }
                    is GameEvent.ExtraTurn -> banner("Roll again")
                    is GameEvent.TurnChanged -> fx.turn()
                    is GameEvent.GameWon -> {
                        delay(450)
                        ui = ui.copy(winner = e.color, diceReady = false)
                        fx.win()
                        prefs.savedGame.value = ""
                        val cfg = config
                        if (cfg != null) {
                            val won = e.color == cfg.seats[0].color
                            prefs.recordMatch(
                                cfg.mode, won = won,
                                vsHard = cfg.mode == Mode.VS_CPU && cfg.difficulty == Difficulty.HARD,
                                captureCount = captures
                            )
                            prefs.addHistory(
                                HistoryEntry(
                                    System.currentTimeMillis(), cfg.mode,
                                    cfg.difficulty.name.lowercase().replaceFirstChar { it.uppercase() },
                                    cfg.seats.size, seatOf(e.color).name, e.color, won
                                )
                            )
                        }
                    }
                    else -> {}
                }
            }
            acting = false
            if (eng.state.phase != Phase.GAME_OVER) kickTurn()
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            resync(); acting = false; kickTurn()
        }
    }

    private fun setShown(c: PlayerColor, i: Int, p: Int) {
        val list = ui.shown.getValue(c).toMutableList().also { it[i] = p }
        ui = ui.copy(shown = ui.shown + (c to list))
    }

    private fun resync() {
        val eng = engine ?: return
        ui = ui.copy(shown = eng.state.tokens, rolling = false, legal = emptySet(), returning = emptySet())
    }

    private fun banner(text: String) {
        val id = ++bannerSeq
        ui = ui.copy(banner = text)
        viewModelScope.launch { delay(1400); if (bannerSeq == id) ui = ui.copy(banner = null) }
    }
}
