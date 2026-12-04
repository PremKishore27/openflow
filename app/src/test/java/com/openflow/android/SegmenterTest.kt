package com.openflow.android

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SegmenterTest {
    private val rate = 16_000

    /** Speech-like signal: alternating +/-0.3 (RMS 0.3); a pause is zeros. */
    private fun audio(vararg parts: Pair<Double, Boolean>): FloatArray {
        val out = ArrayList<Float>()
        for ((sec, loud) in parts) {
            val n = (sec * rate).toInt()
            for (i in 0 until n) out.add(if (loud) (if (i % 2 == 0) 0.3f else -0.3f) else 0f)
        }
        return out.toFloatArray()
    }

    private fun feedAll(s: Segmenter, a: FloatArray, chunk: Int = 1600): List<FloatArray> {
        val out = ArrayList<FloatArray>()
        var i = 0
        while (i < a.size) {
            val n = minOf(chunk, a.size - i)
            out += s.feed(a.copyOfRange(i, i + n))
            i += n
        }
        return out
    }

    @Test fun cutsAtAPauseAfterFourSeconds() {
        val a = audio(5.0 to true, 1.0 to false, 3.0 to true)
        val segs = feedAll(Segmenter(), a)
        assertEquals(1, segs.size)
        val cut = segs[0].size
        assertTrue("cut at $cut", cut in (5 * rate)..(6 * rate))
    }

    @Test fun noCutBeforeFourSecondsOfAudio() {
        val a = audio(2.0 to true, 1.0 to false, 2.0 to true)
        assertEquals(0, feedAll(Segmenter(), a).size)
    }

    @Test fun shortPausesDoNotCut() {
        val a = audio(5.0 to true, 0.5 to false, 2.0 to true)
        assertEquals(0, feedAll(Segmenter(), a).size)
    }

    @Test fun longSpeechIsCutAt28SecondsAtTheQuietestPoint() {
        val a = audio(26.0 to true, 0.3 to false, 13.7 to true)   // a dip shorter than a pause
        val segs = feedAll(Segmenter(), a)
        assertTrue(segs.isNotEmpty())
        assertTrue(segs.all { it.size <= 28 * rate })
        assertTrue("cut at ${segs[0].size}", segs[0].size in (26 * rate)..((26.3 * rate).toInt()))
    }

    @Test fun neverLosesOrDuplicatesASample() {
        val rnd = Random(7)
        val a = audio(5.0 to true, 0.8 to false, 6.0 to true, 2.0 to false, 31.0 to true, 0.9 to false, 4.5 to true)
        for (i in a.indices) a[i] = a[i] * (0.5f + rnd.nextFloat())   // vary the level a little
        val s = Segmenter()
        val out = ArrayList<FloatArray>()
        var i = 0
        while (i < a.size) {
            val n = minOf(1 + rnd.nextInt(5000), a.size - i)
            out += s.feed(a.copyOfRange(i, i + n))
            i += n
        }
        out += s.flush()
        assertTrue(out.size >= 3)
        val joined = FloatArray(out.sumOf { it.size })
        var p = 0
        for (seg in out) { seg.copyInto(joined, p); p += seg.size }
        assertArrayEquals(a, joined, 0f)
    }

    private fun level(sec: Double, amp: Float) = FloatArray((sec * rate).toInt()) { if (it % 2 == 0) amp else -amp }

    private fun concat(vararg parts: FloatArray): FloatArray {
        val out = FloatArray(parts.sumOf { it.size })
        var p = 0
        for (a in parts) { a.copyInto(out, p); p += a.size }
        return out
    }

    @Test fun aLoudStartDoesNotHidePausesInQuieterSpeechLater() {
        val a = concat(level(5.0, 0.9f), level(1.0, 0f), level(5.0, 0.03f), level(1.0, 0f), level(2.0, 0.03f))
        val segs = feedAll(Segmenter(), a)
        assertEquals(2, segs.size)
        val secondEnd = segs[0].size + segs[1].size
        assertTrue("second cut at $secondEnd", secondEnd in (11 * rate)..(12 * rate))
    }

    @Test fun silenceWithAClickIsNotSpeech() {
        val tail = level(2.0, 0.002f)
        tail[rate] = 0.5f
        assertTrue(!Gain.hasSpeech(tail))
        assertTrue(Gain.hasSpeech(concat(level(0.5, 0.05f), level(1.0, 0f))))
        assertTrue(!Gain.hasSpeech(level(0.1, 0.3f)))   // a short bump, not real speech
    }

    @Test fun aShortWordCountsAsSpeech() =
        assertTrue(Gain.hasSpeech(concat(level(0.5, 0f), level(0.18, 0.05f), level(0.5, 0f))))   // "yes"

    @Test fun recordingBufferNeverGrowsPastTenMinutes() {
        val cap = 16_000 * 600
        assertEquals(cap, Capacity.grow(current = 16_000 * 480, needed = 16_000 * 480 + 1600, cap = cap))
        assertEquals(16_000 * 60, Capacity.grow(current = 16_000 * 30, needed = 16_000 * 30 + 1600, cap = cap))
        assertEquals(16_000 * 30, Capacity.grow(current = 0, needed = 1600, cap = cap))
    }

    @Test fun flushReturnsTheTailAndEmpties() {
        val s = Segmenter()
        s.feed(audio(1.0 to true))
        assertEquals(rate, s.flush().size)
        assertEquals(0, s.flush().size)
    }

    @Test fun quietSpeechIsBoostedWithinBounds() {
        val quiet = FloatArray(100) { if (it % 2 == 0) 0.05f else -0.05f }
        val boosted = Gain.normalise(quiet)
        assertEquals(0.05f * Gain.MAX_GAIN, boosted.maxOf { it }, 1e-4f)
        val nearTarget = FloatArray(100) { if (it % 2 == 0) 0.2f else -0.2f }
        assertEquals(Gain.TARGET_PEAK, Gain.normalise(nearTarget).maxOf { it }, 1e-4f)
    }

    @Test fun loudOrSilentAudioIsLeftAlone() {
        val loud = FloatArray(10) { 0.9f }
        assertArrayEquals(loud, Gain.normalise(loud), 0f)
        val silent = FloatArray(10)
        assertArrayEquals(silent, Gain.normalise(silent), 0f)
    }
}
