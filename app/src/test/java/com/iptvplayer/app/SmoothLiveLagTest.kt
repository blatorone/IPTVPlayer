package com.iptvplayer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SmoothLiveLagTest {
    /** Loudness-like programme: one value per 100 ms, indexed by programme time. */
    private val programme: List<Double> = run {
        val random = Random(11)
        var level = -3.0
        List(3_000) {
            level = (level + random.nextDouble(-0.4, 0.4)).coerceIn(-6.0, -1.0)
            level + random.nextDouble(-0.8, 0.8)
        }
    }

    /** What a portal delivers at [now] when it runs [delayMs] behind the programme: the last [seconds]. */
    private fun heard(now: Long, delayMs: Long, seconds: Int): List<Pair<Long, Double>> =
        (0 until seconds * 10).map { step ->
            val time = now - (seconds * 10 - step) * 100L
            time to programme[((time - delayMs) / 100).toInt()]
        }

    @Test
    fun aStandInRunningAheadIsFound() {
        // The running stream is 20 s behind, the stand-in only 5 s: the stand-in is 15 s ahead.
        val result = liveLag(heard(200_000, 20_000, 75), heard(200_000, 5_000, 60))!!
        assertEquals(15_000L, result.first)
        assertTrue(result.second > 0.95)
    }

    @Test
    fun aStandInRunningBehindIsFound() {
        val result = liveLag(heard(200_000, 4_000, 75), heard(200_000, 12_000, 60))!!
        assertEquals(-8_000L, result.first)
        assertTrue(result.second > 0.95)
    }

    @Test
    fun theSwitchTargetContinuesWhereTheViewerWas() {
        // Stand-in 15 s ahead (lag -15 s); the picture froze 4 s ago: start 19 s back in its recording.
        assertEquals(1_000_000L - 19_000L, standbyStart(1_000_000L, 4_000L, -15_000L))
    }

    @Test
    fun theStartOfARepeatIsFound() {
        val random = Random(3)
        val stretch = List(400) { random.nextDouble(-5.0, -1.0) }
        // 60 s of programme, then 12 s of it again (a loop of 40 s): the repeat began 12 s ago.
        val values = List(200) { random.nextDouble(-5.0, -1.0) } + stretch + stretch.take(120)
        val ago = repeatStart(values, 400, 20)
        assertTrue("began $ago steps ago", ago in 110..135)
    }
}

class SmoothPauseTest {
    @Test
    fun threeMissesSoonAfterEachOtherPauseForSixHours() {
        SmoothSwitch.resume()
        val start = 10_000_000L
        assertEquals(false, SmoothSwitch.noteSwitch(true, start))
        assertEquals(false, SmoothSwitch.noteSwitch(true, start + 60_000))
        assertEquals(true, SmoothSwitch.noteSwitch(true, start + 120_000))
        assertEquals(start + 120_000 + PAUSE_MS, SmoothSwitch.pausedUntil)
        SmoothSwitch.resume()
    }

    @Test
    fun aGoodSwitchOrALongGapStartsCountingAgain() {
        SmoothSwitch.resume()
        val start = 20_000_000L
        SmoothSwitch.noteSwitch(true, start)
        SmoothSwitch.noteSwitch(true, start + 1_000)
        assertEquals(false, SmoothSwitch.noteSwitch(false, start + 2_000))
        assertEquals(false, SmoothSwitch.noteSwitch(true, start + 3_000))
        // Misses more than 15 minutes apart do not add up.
        assertEquals(false, SmoothSwitch.noteSwitch(true, start + 3_000 + MISS_WINDOW_MS + 1))
        assertEquals(false, SmoothSwitch.noteSwitch(true, start + 3_000 + 2 * MISS_WINDOW_MS + 2))
        SmoothSwitch.resume()
    }
}
