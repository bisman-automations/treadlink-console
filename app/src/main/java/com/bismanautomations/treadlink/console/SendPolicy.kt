package com.bismanautomations.treadlink.console

/**
 * When to post to Home Assistant: soon after a change (at most once per
 * [minIntervalMs]), and every [heartbeatMs] regardless so it knows the
 * treadmill is on. Backs off while Home Assistant can't be reached.
 */
class SendPolicy(
    private val minIntervalMs: Long = 1_000,
    private val heartbeatMs: Long = 10_000,
    private val maxBackoffMs: Long = 30_000,
) {
    private var lastAttempt: Long? = null
    private var dirty = true
    private var failures = 0

    fun changed() {
        dirty = true
    }

    private fun waitMs(): Long {
        if (failures > 0) return minOf(maxBackoffMs, minIntervalMs shl minOf(failures, 16))
        return if (dirty) minIntervalMs else heartbeatMs
    }

    fun shouldSend(now: Long): Boolean {
        val last = lastAttempt ?: return true
        return now - last >= waitMs()
    }

    fun sent(now: Long) {
        lastAttempt = now
        dirty = false
        failures = 0
    }

    fun failed(now: Long) {
        lastAttempt = now
        failures++
    }
}
