package com.kaftan.game

/**
 * Isku-xirka C++ (JNI). Haddii maktabadda C++ la waayo, Kotlin ayaa isla xisaabta sameynaya
 * (algorithm isku mid ah, natiijo isku mid ah).
 */
object Native {
    private val ready: Boolean = try {
        System.loadLibrary("kaftan")
        true
    } catch (t: Throwable) {
        false
    }

    private external fun nOrderFor(seed: Long, number: Int): IntArray
    private external fun nPointsFor(correct: Boolean): Int
    private external fun nSquareCard(w: Float, h: Float, gap: Float): Float
    private external fun nCardMetrics(size: Float): FloatArray

    val isNative: Boolean
        get() = ready

    /** Isku-xigxiga doorashooyinka su'aasha (labada telefoon isku mid). */
    fun orderFor(seed: Long, number: Int): List<Int> {
        if (ready) {
            try {
                val a = nOrderFor(seed, number)
                if (a.size == 4) return a.toList()
            } catch (t: Throwable) {
            }
        }
        return orderForKotlin(seed, number)
    }

    /** Dhibcaha jawaab: sax = 10, khalad = 0. */
    fun pointsFor(correct: Boolean): Int {
        if (ready) {
            try {
                return nPointsFor(correct)
            } catch (t: Throwable) {
            }
        }
        return ScoreCalculator.pointsFor(correct)
    }

    /** Cabbirka (dp) ee kaarka afar-geesoodka isle'eg. */
    fun squareCard(w: Float, h: Float, gap: Float): Float {
        if (ready) {
            try {
                return nSquareCard(w, h, gap)
            } catch (t: Throwable) {
            }
        }
        val s = minOf((w - gap) / 2f, (h - gap) / 2f)
        return if (s > 0f) s else 0f
    }

    /** [emoji, cinwaan, hoosaad, geesaha, gudaha] */
    fun cardMetrics(size: Float): FloatArray {
        if (ready) {
            try {
                val m = nCardMetrics(size)
                if (m.size == 5) return m
            } catch (t: Throwable) {
            }
        }
        return floatArrayOf(
            size * 0.36f,
            maxOf(14f, size * 0.135f),
            maxOf(11f, size * 0.08f),
            size * 0.16f,
            size * 0.07f
        )
    }

    private fun orderForKotlin(seed: Long, number: Int): List<Int> {
        var x: ULong = seed.toULong() * 31UL + number.toULong()
        fun next(): ULong {
            x += 0x9E3779B97F4A7C15UL
            var z = x
            z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9UL
            z = (z xor (z shr 27)) * 0x94D049BB133111EBUL
            return z xor (z shr 31)
        }
        val a = intArrayOf(0, 1, 2, 3)
        for (i in 3 downTo 1) {
            val j = (next() % (i + 1).toULong()).toInt()
            val t = a[i]
            a[i] = a[j]
            a[j] = t
        }
        return a.toList()
    }
}
