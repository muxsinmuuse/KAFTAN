package com.kaftan.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/** Codadka ciyaarta (la abuuray code ahaan, fayl dibadda ah looma baahna). */
object Sfx {
    @Volatile
    var enabled: Boolean = true

    private const val RATE = 22050
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val cache = HashMap<String, ShortArray>()

    private class Note(val f0: Double, val f1: Double, val ms: Int, val vol: Double)

    private fun n(f0: Double, f1: Double, ms: Int, vol: Double = 0.4) = Note(f0, f1, ms, vol)

    private fun render(notes: List<Note>): ShortArray {
        var total = 0
        for (nt in notes) total += nt.ms * RATE / 1000
        val out = ShortArray(total)
        var pos = 0
        for (nt in notes) {
            val len = nt.ms * RATE / 1000
            var phase = 0.0
            for (i in 0 until len) {
                val p = i.toDouble() / len
                val f = nt.f0 + (nt.f1 - nt.f0) * p
                phase += 2.0 * PI * f / RATE
                val env = if (p < 0.08) p / 0.08 else (1.0 - p).pow(1.4)
                val v = sin(phase) * env * nt.vol * Short.MAX_VALUE
                out[pos + i] = v.toInt().toShort()
            }
            pos += len
        }
        return out
    }

    private fun play(name: String, notes: () -> List<Note>) {
        if (!enabled) return
        worker.execute {
            try {
                val data = cache.getOrPut(name) { render(notes()) }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(data, 0, data.size)
                track.play()
                val ms = data.size * 1000L / RATE
                main.postDelayed({
                    try {
                        track.release()
                    } catch (e: Exception) {
                    }
                }, ms + 300L)
            } catch (e: Exception) {
            }
        }
    }

    fun tap() = play("tap") { listOf(n(700.0, 950.0, 70, 0.35)) }
    fun tick() = play("tick") { listOf(n(1000.0, 1000.0, 45, 0.3)) }
    fun pop() = play("pop") { listOf(n(480.0, 900.0, 120, 0.4)) }
    fun letter() = play("letter") { listOf(n(260.0, 640.0, 170, 0.3)) }
    fun coin() = play("coin") { listOf(n(988.0, 988.0, 60, 0.35), n(1319.0, 1319.0, 150, 0.35)) }
    fun correct() = play("correct") {
        listOf(n(523.0, 523.0, 90), n(659.0, 659.0, 90), n(784.0, 784.0, 190))
    }
    fun wrong() = play("wrong") { listOf(n(320.0, 170.0, 300, 0.5)) }
    fun win() = play("win") {
        listOf(n(523.0, 523.0, 120), n(659.0, 659.0, 120), n(784.0, 784.0, 120), n(1047.0, 1047.0, 380, 0.45))
    }
    fun lose() = play("lose") {
        listOf(n(440.0, 440.0, 160), n(392.0, 392.0, 160), n(330.0, 330.0, 160), n(262.0, 240.0, 420, 0.45))
    }
    fun dice() = play("dice") { listOf(n(380.0, 520.0, 40, 0.3), n(0.0, 0.0, 10, 0.0), n(520.0, 380.0, 40, 0.3)) }
}
