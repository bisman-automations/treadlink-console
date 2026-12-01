package com.bismanautomations.treadlink.console

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SendPolicyTest {
    @Test
    fun sendsOnChangeAndHeartbeat() {
        val policy = SendPolicy(minIntervalMs = 1_000, heartbeatMs = 10_000)
        assertTrue(policy.shouldSend(0))
        policy.sent(0)
        assertFalse(policy.shouldSend(5_000))
        policy.changed()
        assertTrue(policy.shouldSend(5_000))
        policy.sent(5_000)
        policy.changed()
        assertFalse(policy.shouldSend(5_500)) // at most once a second
        assertTrue(policy.shouldSend(6_000))
        policy.sent(6_000)
        assertFalse(policy.shouldSend(15_999))
        assertTrue(policy.shouldSend(16_000)) // heartbeat
    }

    @Test
    fun backsOffWhileFailing() {
        val policy = SendPolicy(minIntervalMs = 1_000, heartbeatMs = 10_000, maxBackoffMs = 30_000)
        policy.failed(0)
        assertFalse(policy.shouldSend(1_999))
        assertTrue(policy.shouldSend(2_000))
        repeat(10) { policy.failed(0) }
        assertFalse(policy.shouldSend(29_999))
        assertTrue(policy.shouldSend(30_000))
        policy.sent(30_000)
        policy.changed()
        assertTrue(policy.shouldSend(31_000))
    }
}
