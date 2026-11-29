package com.iptvplayer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class LoopWatchTest {
    /** Loudness-like values: a slowly wandering level with speech-like ups and downs. */
    private fun sound(size: Int, seed: Int): List<Double> {
        val random = Random(seed)
        var level = -3.0
        return List(size) {
            level = (level + random.nextDouble(-0.4, 0.4)).coerceIn(-6.0, -1.0)
            level + random.nextDouble(-0.8, 0.8)
        }
    }

    @Test
    fun aStretchPlayedAgainIsFoundWithItsLength() {
        val stretch = sound(550, 1) // 55 s at 10 values per second
        val values = sound(300, 2) + stretch + stretch.take(120)
        assertEquals(55_000L, findRepeat(values, 100, 10_000, 8_000, 0.85, 0.25))
    }

    @Test
    fun ordinaryProgrammeIsNoLoop() {
        assertNull(findRepeat(sound(1_500, 3), 100, 10_000, 8_000, 0.85, 0.25))
    }

    @Test
    fun silenceIsNeverALoop() {
        assertNull(findRepeat(List(1_500) { -9.0 }, 100, 10_000, 8_000, 0.85, 0.25))
    }

    @Test
    fun aShortRepeatLikeAJingleIsIgnored() {
        val jingle = sound(50, 4) // 5 s
        val values = sound(400, 5) + jingle + sound(30, 6) + jingle
        assertNull(findRepeat(values, 100, 10_000, 8_000, 0.85, 0.25))
    }

    @Test
    fun theSameStretchWithSlightlyDifferentLevelsStillMatches() {
        val stretch = sound(300, 7)
        val random = Random(8)
        val again = stretch.take(150).map { it + 0.5 + random.nextDouble(-0.15, 0.15) }
        val values = sound(200, 9) + stretch + again
        assertEquals(30_000L, findRepeat(values, 100, 10_000, 8_000, 0.85, 0.25))
    }
}
