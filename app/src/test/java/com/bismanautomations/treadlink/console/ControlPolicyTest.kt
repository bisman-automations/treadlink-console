package com.bismanautomations.treadlink.console

import org.junit.Assert.assertEquals
import org.junit.Test

class ControlPolicyTest {
    private fun decide(action: ControlAction, speed: Double? = null) = ControlPolicy.decide(action, speed)

    @Test fun stopAndPauseAlwaysAllowed() {
        assertEquals(ControlPolicy.Decision.ALLOW, decide(ControlAction.STOP, null))
        assertEquals(ControlPolicy.Decision.ALLOW, decide(ControlAction.STOP, 0.0))
        assertEquals(ControlPolicy.Decision.ALLOW, decide(ControlAction.PAUSE, 0.0))
    }

    @Test fun startNeedsConfirm() {
        assertEquals(ControlPolicy.Decision.NEEDS_CONFIRM, decide(ControlAction.START, 0.0))
        assertEquals(ControlPolicy.Decision.NEEDS_CONFIRM, decide(ControlAction.START, 5.0))
    }

    @Test fun speedAndInclineNeedMovingBelt() {
        for (action in listOf(
            ControlAction.SPEED_UP, ControlAction.SPEED_DOWN,
            ControlAction.INCLINE_UP, ControlAction.INCLINE_DOWN,
        )) {
            assertEquals("$action stopped", ControlPolicy.Decision.REFUSE_BELT_STOPPED, decide(action, 0.0))
            assertEquals("$action null", ControlPolicy.Decision.REFUSE_BELT_STOPPED, decide(action, null))
            assertEquals("$action moving", ControlPolicy.Decision.ALLOW, decide(action, 5.0))
        }
    }

    @Test fun thresholdIsNotMoving() {
        assertEquals(ControlPolicy.Decision.REFUSE_BELT_STOPPED, decide(ControlAction.SPEED_UP, ControlPolicy.MOVING_THRESHOLD_KPH))
        assertEquals(ControlPolicy.Decision.ALLOW, decide(ControlAction.SPEED_UP, ControlPolicy.MOVING_THRESHOLD_KPH + 0.1))
    }

    @Test fun tabletControlsAlwaysAllowed() {
        for (action in listOf(
            ControlAction.SCREEN_ON, ControlAction.SCREEN_OFF, ControlAction.BRIGHTNESS,
            ControlAction.VOLUME_UP, ControlAction.VOLUME_DOWN, ControlAction.VOLUME_MUTE,
            ControlAction.LAUNCH_TREADMILL, ControlAction.HOME,
        )) {
            assertEquals("$action", ControlPolicy.Decision.ALLOW, decide(action, 0.0))
        }
    }
}
