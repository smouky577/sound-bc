package com.drbaysinger.audiobc

import com.drbaysinger.audiobc.audio.Spectrogram
import com.drbaysinger.audiobc.audio.computeSpectrogram
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class SpectrogramTest {
    private val rate = 48_000

    /** Room-like noise: white hiss plus strong low-frequency rumble, 1.5 s. */
    private fun room(level: Float, seed: Int = 1): FloatArray {
        val rnd = Random(seed)
        val n = (rate * 1.5).toInt()
        return FloatArray(n) { i ->
            level * (rnd.nextFloat() - 0.5f) + level * 4f * sin(2.0 * PI * 60.0 * i / rate).toFloat()
        }
    }

    private fun addTap(x: FloatArray, at: Double, amp: Float) {
        val a = (at * rate).toInt()
        for (i in 0 until rate / 100) x[a + i] += amp * sin(2.0 * PI * 3000.0 * i / rate).toFloat()
    }

    private fun mean(s: Spectrogram, colFrom: Int, colTo: Int): Double {
        var sum = 0.0
        var n = 0
        for (c in colFrom until colTo) for (r in 0 until s.rows) {
            sum += s.data[c * s.rows + r]
            n++
        }
        return sum / n
    }

    @Test
    fun roomNoiseStaysDark() {
        val s = computeSpectrogram(room(0.01f), rate, 0.0, 1.5, cols = 150, rows = 96)
        assertTrue("noise brightness ${mean(s, 0, 150)}", mean(s, 0, 150) < 0.05)
    }

    @Test
    fun aTapLightsUpButDoesNotChangeTheBackground() {
        val quiet = computeSpectrogram(room(0.01f), rate, 0.0, 1.5, cols = 150, rows = 96)
        val x = room(0.01f)
        addTap(x, 1.0, 0.8f)
        val tapped = computeSpectrogram(x, rate, 0.0, 1.5, cols = 150, rows = 96)
        // Column of the tap (1.0 s of 1.5 s) is bright somewhere.
        val col = 100
        val peak = (0 until tapped.rows).maxOf { tapped.data[col * tapped.rows + it] }
        assertTrue("tap peak $peak", peak > 0.8f)
        // Background far from the tap looks the same as without it.
        assertEquals(mean(quiet, 0, 60), mean(tapped, 0, 60), 0.01)
    }

    @Test
    fun emptyStartOfALiveWindowDoesNotLightUpTheNoise() {
        val x = room(0.01f)
        for (i in 0 until rate) x[i] = 0f // first second not recorded yet
        val s = computeSpectrogram(x, rate, 0.0, 1.5, cols = 150, rows = 96)
        assertTrue("noise brightness ${mean(s, 110, 150)}", mean(s, 110, 150) < 0.05)
    }
}
