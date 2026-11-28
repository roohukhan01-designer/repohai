package com.roohu.ludonight.engine

import java.security.SecureRandom

fun interface DiceSource { fun roll(): Int }

/** Gameplay dice backed by SecureRandom. On online play only the host/server instantiates this. */
class SecureRandomDice(private val rng: SecureRandom = SecureRandom()) : DiceSource {
    override fun roll(): Int = rng.nextInt(6) + 1
}
