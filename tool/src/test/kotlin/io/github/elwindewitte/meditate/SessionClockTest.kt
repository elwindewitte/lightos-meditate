package io.github.elwindewitte.meditate

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SessionClockTest {
    private var now = 5_000L
    private val clock = SessionClock { now }

    @Test
    fun startsPausedAtZero() {
        now += 1_000
        assertTrue(clock.isPaused)
        assertEquals(0L, clock.elapsedMs())
    }

    @Test
    fun leavesOutEveryPause() {
        clock.resume()
        now += 1_000
        clock.pause()
        now += 60_000
        assertEquals(1_000L, clock.elapsedMs())
        clock.resume()
        now += 500
        clock.pause()
        now += 60_000
        clock.resume()
        now += 250
        assertEquals(1_750L, clock.elapsedMs())
    }

    @Test
    fun repeatedCallsChangeNothing() {
        clock.resume()
        now += 1_000
        clock.resume()
        now += 1_000
        clock.pause()
        now += 1_000
        clock.pause()
        assertEquals(2_000L, clock.elapsedMs())
    }
}
