package com.roohu.ludonight.engine

/**
 * Sits between the dice button and the engine. The engine decides the result immediately;
 * the controller keeps the button locked until the UI reports the roll animation is done,
 * so one touch can never produce two rolls. Any failure releases the lock.
 */
class DiceController(private val engine: LudoEngine) {

    sealed interface Tap {
        object Ignored : Tap
        data class Rejected(val reason: RejectReason) : Tap
        data class Rolled(val result: EngineResult.Accepted) : Tap
        data class Failed(val error: Exception) : Tap
    }

    private var rolling = false
    val isRolling: Boolean
        @Synchronized get() = rolling

    @Synchronized
    fun onTap(player: PlayerColor): Tap {
        if (rolling) return Tap.Ignored
        rolling = true
        val result = try {
            engine.roll(player)
        } catch (e: Exception) {
            rolling = false
            return Tap.Failed(e)
        }
        return when (result) {
            is EngineResult.Rejected -> { rolling = false; Tap.Rejected(result.reason) }
            is EngineResult.Accepted -> Tap.Rolled(result)
        }
    }

    /** Call when the roll animation completes, is cancelled, or errors. Idempotent. */
    @Synchronized
    fun onAnimationFinished() { rolling = false }
}
