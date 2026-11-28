package com.roohu.ludonight.engine

sealed interface GameEvent {
    data class Rolled(val color: PlayerColor, val value: Int) : GameEvent
    data class TokenEntered(val color: PlayerColor, val token: Int) : GameEvent
    data class TokenMoved(val color: PlayerColor, val token: Int, val from: Int, val to: Int) : GameEvent
    data class Captured(val by: PlayerColor, val victim: PlayerColor, val victimToken: Int, val cell: Int) : GameEvent
    data class TokenFinished(val color: PlayerColor, val token: Int) : GameEvent
    data class ThreeSixesForfeit(val color: PlayerColor) : GameEvent
    data class NoLegalMoves(val color: PlayerColor) : GameEvent
    data class ExtraTurn(val color: PlayerColor) : GameEvent
    data class TurnChanged(val next: PlayerColor) : GameEvent
    data class GameWon(val color: PlayerColor) : GameEvent
}

enum class RejectReason {
    GAME_OVER, UNKNOWN_PLAYER, STALE_VERSION, NOT_YOUR_TURN,
    ALREADY_ROLLED, MUST_ROLL_FIRST, INVALID_TOKEN, ILLEGAL_MOVE
}

sealed interface EngineResult {
    data class Accepted(val events: List<GameEvent>, val legalTokens: List<Int> = emptyList()) : EngineResult
    data class Rejected(val reason: RejectReason) : EngineResult
}
