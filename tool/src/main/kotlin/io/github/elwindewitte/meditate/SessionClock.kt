package io.github.elwindewitte.meditate

/**
 * How far into a session we are, not counting time spent paused. Starts out paused at 0.
 *
 * [now] should be time since boot: it only moves forward and keeps counting in deep sleep,
 * so changing the phone's clock can't move the session.
 */
class SessionClock(private val now: () -> Long) {
    private var beforeMs = 0L
    private var runningSince: Long? = null

    val isPaused: Boolean get() = runningSince == null

    fun elapsedMs(): Long = beforeMs + (runningSince?.let { now() - it } ?: 0L)

    fun resume() {
        if (runningSince == null) runningSince = now()
    }

    fun pause() {
        beforeMs = elapsedMs()
        runningSince = null
    }
}
