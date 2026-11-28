package com.roohu.ludonight.engine

/**
 * Authoritative game engine. Used identically for pass&play, AI and online (host/server side).
 * Every command is validated here; the UI is never trusted. Thread-safe.
 */
class LudoEngine(
    val config: RuleConfig = RuleConfig(),
    colors: List<PlayerColor>,
    private val dice: DiceSource = SecureRandomDice(),
    initial: GameState = GameState.initial(colors)
) {
    private val rules = Rules(config)

    @Volatile
    var state: GameState = initial
        private set

    @Synchronized
    fun legalTokens(): List<Int> {
        val s = state
        val roll = s.lastRoll ?: return emptyList()
        return if (s.phase == Phase.AWAITING_MOVE) rules.legalTokens(s, s.current, roll) else emptyList()
    }

    @Synchronized
    fun roll(player: PlayerColor, expectedVersion: Int? = null): EngineResult {
        guard(player, expectedVersion, Phase.AWAITING_ROLL)?.let { return it }
        val s = state
        val value = dice.roll()
        check(value in 1..6) { "Dice source returned invalid value $value" } // nothing mutated yet
        val events = mutableListOf<GameEvent>(GameEvent.Rolled(player, value))
        val sixes = if (value == 6) s.consecutiveSixes + 1 else 0

        if (value == 6 && config.threeSixes == ThreeSixesRule.FORFEIT_TURN && sixes >= 3) {
            events += GameEvent.ThreeSixesForfeit(player)
            state = advance(s, events)
            return EngineResult.Accepted(events)
        }

        val legal = rules.legalTokens(s, player, value)
        if (legal.isEmpty()) {
            events += GameEvent.NoLegalMoves(player)
            state = if (value == 6 && config.extraTurnOnSix) {
                events += GameEvent.ExtraTurn(player)
                s.copy(phase = Phase.AWAITING_ROLL, lastRoll = null, consecutiveSixes = sixes, version = s.version + 1)
            } else advance(s, events)
            return EngineResult.Accepted(events)
        }

        state = s.copy(phase = Phase.AWAITING_MOVE, lastRoll = value, consecutiveSixes = sixes, version = s.version + 1)
        return EngineResult.Accepted(events, legal)
    }

    @Synchronized
    fun move(player: PlayerColor, tokenIndex: Int, expectedVersion: Int? = null): EngineResult {
        guard(player, expectedVersion, Phase.AWAITING_MOVE)?.let { return it }
        if (tokenIndex !in 0 until Board.TOKENS_PER_PLAYER) return reject(RejectReason.INVALID_TOKEN)
        val s = state
        val roll = checkNotNull(s.lastRoll)
        if (tokenIndex !in rules.legalTokens(s, player, roll)) return reject(RejectReason.ILLEGAL_MOVE)

        val events = mutableListOf<GameEvent>()
        val tokens = s.tokens.toMutableMap()
        val mine = tokens.getValue(player).toMutableList()
        val from = mine[tokenIndex]
        val to = rules.destination(from, roll)
        mine[tokenIndex] = to
        tokens[player] = mine
        events += if (from == Board.YARD) GameEvent.TokenEntered(player, tokenIndex)
        else GameEvent.TokenMoved(player, tokenIndex, from, to)

        var captured = false
        val cell = Board.globalIndex(player, to)
        if (cell != null && !rules.isSafe(cell)) {
            for (other in s.colors) {
                if (other == player) continue
                val list = tokens.getValue(other).toMutableList()
                var changed = false
                for (i in list.indices) {
                    if (Board.globalIndex(other, list[i]) == cell) {
                        list[i] = Board.YARD
                        events += GameEvent.Captured(player, other, i, cell)
                        captured = true
                        changed = true
                    }
                }
                if (changed) tokens[other] = list
            }
        }

        val finished = to == Board.FINISH
        if (finished) events += GameEvent.TokenFinished(player, tokenIndex)

        if (mine.all { it == Board.FINISH }) {
            events += GameEvent.GameWon(player)
            state = s.copy(tokens = tokens, phase = Phase.GAME_OVER, lastRoll = null, winner = player, version = s.version + 1)
            return EngineResult.Accepted(events)
        }

        val extra = (roll == 6 && config.extraTurnOnSix) ||
            (captured && config.extraTurnOnCapture) ||
            (finished && config.extraTurnOnFinish)
        state = if (extra) {
            events += GameEvent.ExtraTurn(player)
            s.copy(tokens = tokens, phase = Phase.AWAITING_ROLL, lastRoll = null, version = s.version + 1)
        } else advance(s, events, tokens)
        return EngineResult.Accepted(events)
    }

    private fun advance(s: GameState, events: MutableList<GameEvent>, tokens: Map<PlayerColor, List<Int>> = s.tokens): GameState {
        val next = (s.currentIndex + 1) % s.colors.size
        events += GameEvent.TurnChanged(s.colors[next])
        return s.copy(
            tokens = tokens, currentIndex = next, phase = Phase.AWAITING_ROLL,
            lastRoll = null, consecutiveSixes = 0, version = s.version + 1
        )
    }

    private fun reject(r: RejectReason) = EngineResult.Rejected(r)

    private fun guard(player: PlayerColor, expectedVersion: Int?, needed: Phase): EngineResult.Rejected? {
        val s = state
        return when {
            s.phase == Phase.GAME_OVER -> EngineResult.Rejected(RejectReason.GAME_OVER)
            player !in s.colors -> EngineResult.Rejected(RejectReason.UNKNOWN_PLAYER)
            expectedVersion != null && expectedVersion != s.version -> EngineResult.Rejected(RejectReason.STALE_VERSION)
            player != s.current -> EngineResult.Rejected(RejectReason.NOT_YOUR_TURN)
            s.phase != needed -> EngineResult.Rejected(
                if (needed == Phase.AWAITING_ROLL) RejectReason.ALREADY_ROLLED else RejectReason.MUST_ROLL_FIRST
            )
            else -> null
        }
    }
}
