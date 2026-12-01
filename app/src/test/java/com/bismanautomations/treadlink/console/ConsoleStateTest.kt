package com.bismanautomations.treadlink.console

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsoleStateTest {
    @Test
    fun jsonUsesIntegrationKeys() {
        val state = ConsoleState()
        assertEquals("{}", state.toJson())
        assertTrue(state.apply(Reading(ReadingKind.SPEED, 8.0)))
        assertFalse(state.apply(Reading(ReadingKind.SPEED, 8.0)))
        assertTrue(state.apply(Reading(ReadingKind.HEART_RATE, 140.0)))
        assertTrue(state.apply(Reading(ReadingKind.INCLINE, -1.5)))
        assertEquals(
            "{\"speed_kph\":8.0,\"heart_rate\":140.0,\"incline_percent\":-1.5}",
            state.toJson(),
        )
    }
}
