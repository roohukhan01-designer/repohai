package com.roohu.ludonight

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/** Original synthesized sound effects (no copyrighted audio) + haptics. */
class Fx(ctx: Context, private val prefs: Prefs) {
    private val rate = 22050
    private val pool = Executors.newCachedThreadPool()

    private val vibrator: Vibrator? = createVibrator(ctx)

    @Suppress("DEPRECATION")
    private fun createVibrator(ctx: Context): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= 31) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    } catch (e: Exception) {
        null
    }

    private class Note(val freq: Float, val ms: Int, val vol: Float = 0.55f, val noise: Boolean = false)

    private fun synth(vararg notes: Note): ShortArray {
        val total = notes.sumOf { it.ms * rate / 1000 }
        val out = ShortArray(total)
        val rnd = java.util.Random(7)
        var pos = 0
        for (n in notes) {
            val len = n.ms * rate / 1000
            for (i in 0 until len) {
                val t = i.toFloat() / len
                val env = minOf(1f, i / (rate * 0.004f)) * (1f - t).pow(1.5f)
                val s = if (n.noise) rnd.nextFloat() * 2f - 1f else sin(2.0 * PI * n.freq * i / rate).toFloat()
                out[pos++] = (s * env * n.vol * 32767f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private val sClick by lazy { synth(Note(900f, 28, 0.4f)) }
    private val sRoll by lazy {
        val l = ArrayList<Note>()
        repeat(9) { l += Note(0f, 24, 0.5f, noise = true); l += Note(0f, 36 + it * 6, 0f) }
        synth(*l.toTypedArray())
    }
    private val sLand by lazy { synth(Note(150f, 90, 0.7f), Note(280f, 40, 0.35f)) }
    private val sStep by lazy { synth(Note(540f, 34, 0.35f)) }
    private val sEnter by lazy { synth(Note(660f, 60), Note(990f, 90)) }
    private val sCapture by lazy { synth(Note(720f, 80, 0.6f), Note(520f, 80, 0.6f), Note(320f, 160, 0.7f)) }
    private val sHome by lazy { synth(Note(660f, 80), Note(880f, 80), Note(1175f, 160)) }
    private val sTurn by lazy { synth(Note(480f, 40, 0.25f)) }
    private val sWin by lazy {
        synth(Note(523f, 130), Note(659f, 130), Note(784f, 130), Note(1047f, 380))
    }

    private fun play(samples: ShortArray) {
        if (!prefs.sfx.value) return
        val vol = prefs.volume.value
        pool.execute {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC).build()
                track.write(samples, 0, samples.size)
                track.setVolume(vol)
                track.play()
                Thread.sleep(samples.size * 1000L / rate + 80)
                track.release()
            } catch (e: Exception) { /* audio is non-critical */ }
        }
    }

    private fun buzz(ms: Long, amp: Int = VibrationEffect.DEFAULT_AMPLITUDE) {
        if (!prefs.haptics.value) return
        try { vibrator?.vibrate(VibrationEffect.createOneShot(ms, amp)) } catch (e: Exception) { }
    }

    fun click() { play(sClick); buzz(8, 60) }
    fun diceRoll() { play(sRoll); buzz(35, 120) }
    fun diceLand() { play(sLand) }
    fun step() = play(sStep)
    fun enter() { play(sEnter); buzz(15, 100) }
    fun capture() { play(sCapture); buzz(70, 255) }
    fun home() { play(sHome); buzz(25, 140) }
    fun turn() = play(sTurn)
    fun win() { play(sWin); buzz(180, 255) }
    fun select() = buzz(10, 80)
}
