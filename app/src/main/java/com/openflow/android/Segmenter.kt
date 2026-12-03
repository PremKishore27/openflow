package com.openflow.android

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Cuts live microphone audio into pieces that can be transcribed while the user keeps talking.
 * A piece ends at a pause (at least [pauseMs] of quiet after at least [minSec] of audio before it),
 * or at [maxSec] at the quietest moment of its last 4 seconds. Every sample ends up in exactly one piece:
 * what [feed] returns, followed by what [flush] returns, is exactly the input.
 * Plain Kotlin, not thread-safe: use it from one thread at a time.
 */
class Segmenter(
    private val rate: Int = 16_000,
    minSec: Double = 4.0,
    pauseMs: Int = 700,
    maxSec: Int = 28
) {
    private val frame = rate / 50                         // 20 ms
    private val minSamples = (minSec * rate).toInt()
    private val pauseSamples = pauseMs * rate / 1000
    private val maxSamples = maxSec * rate

    private var buf = FloatArray(rate * 30)
    private var size = 0
    private var analysed = 0      // samples already looked at, in whole frames
    private var quietRun = 0      // quiet samples at the end of what was looked at
    private var loudest = 0f      // loudest frame so far (RMS): "quiet" is relative to the speaker

    fun feed(samples: FloatArray): List<FloatArray> {
        if (size + samples.size > buf.size) buf = buf.copyOf(maxOf(buf.size * 2, size + samples.size))
        samples.copyInto(buf, size)
        size += samples.size
        val out = ArrayList<FloatArray>()
        while (analysed + frame <= size) {
            val rms = rms(buf, analysed, analysed + frame)
            if (rms > loudest) loudest = rms
            if (rms < maxOf(QUIET_FLOOR, loudest * QUIET_RATIO)) quietRun += frame else quietRun = 0
            analysed += frame
            if (quietRun >= pauseSamples && analysed - quietRun >= minSamples) {
                out.add(cut(analysed - quietRun / 2))
                quietRun = analysed
            } else if (analysed >= maxSamples) {
                out.add(cut(quietestCut(buf, maxSamples - 4 * rate, maxSamples, rate)))
                quietRun = 0
            }
        }
        return out
    }

    /** Everything not yet returned (the tail when the user stops). */
    fun flush(): FloatArray {
        val tail = buf.copyOf(size)
        size = 0
        analysed = 0
        quietRun = 0
        return tail
    }

    private fun cut(at: Int): FloatArray {
        val seg = buf.copyOf(at)
        buf.copyInto(buf, 0, at, size)
        size -= at
        analysed -= at
        return seg
    }

    companion object {
        private const val QUIET_FLOOR = 0.003f
        private const val QUIET_RATIO = 0.1f

        fun rms(a: FloatArray, from: Int, to: Int): Float {
            var sum = 0f
            for (i in from until to) sum += a[i] * a[i]
            return sqrt(sum / (to - from))
        }

        /** The middle of the quietest 100 ms window in [from, to). */
        fun quietestCut(a: FloatArray, from: Int, to: Int, rate: Int = 16_000): Int {
            val win = rate / 10
            var bestPos = to
            var bestRms = Float.MAX_VALUE
            var pos = maxOf(from, 0)
            while (pos + win <= to) {
                val r = rms(a, pos, pos + win)
                if (r < bestRms) { bestRms = r; bestPos = pos + win / 2 }
                pos += win
            }
            return bestPos
        }
    }
}

/** Makes quiet speech louder before recognition, by at most [MAX_GAIN] times. Never makes audio quieter. */
object Gain {
    const val MAX_GAIN = 8f
    const val TARGET_PEAK = 0.5f

    fun normalise(a: FloatArray): FloatArray {
        var peak = 0f
        for (v in a) { val x = abs(v); if (x > peak) peak = x }
        if (peak <= 0f || peak >= TARGET_PEAK) return a
        val g = minOf(TARGET_PEAK / peak, MAX_GAIN)
        return FloatArray(a.size) { a[it] * g }
    }
}
