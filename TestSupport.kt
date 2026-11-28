package com.roohu.ludonight.engine

import com.roohu.ludonight.engine.PlayerColor.*

class ScriptedDice(vararg values: Int) : DiceSource {
    private val queue = ArrayDeque(values.toList())
    override fun roll(): Int = queue.removeFirst()
}

val FOUR = listOf(RED, GREEN, YELLOW, BLUE)

fun engineOf(
    vararg rolls: Int,
    colors: List<PlayerColor> = FOUR,
    config: RuleConfig = RuleConfig(),
    setup: (GameState) -> GameState = { it }
) = LudoEngine(config, colors, ScriptedDice(*rolls), setup(GameState.initial(colors)))

fun LudoEngine.accepted(r: EngineResult) = r as EngineResult.Accepted
