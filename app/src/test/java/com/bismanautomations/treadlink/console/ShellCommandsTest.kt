package com.bismanautomations.treadlink.console

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShellCommandsTest {
    private val pkg = Settings.DEFAULT_TREADMILL_PACKAGE

    @Test fun tapUsesInput() {
        assertEquals("input tap 640 400", ShellCommands.tap(640, 400))
    }

    @Test fun screencapQuotesPath() {
        assertEquals("screencap -p '/sdcard/cal.png'", ShellCommands.screencap("/sdcard/cal.png"))
    }

    @Test fun screenAndVolumeUseKeyevents() {
        assertEquals("input keyevent 224", ShellCommands.tabletCommand(ControlAction.SCREEN_ON, null, pkg))
        assertEquals("input keyevent 223", ShellCommands.tabletCommand(ControlAction.SCREEN_OFF, null, pkg))
        assertEquals("input keyevent 24", ShellCommands.tabletCommand(ControlAction.VOLUME_UP, null, pkg))
        assertEquals("input keyevent 25", ShellCommands.tabletCommand(ControlAction.VOLUME_DOWN, null, pkg))
        assertEquals("input keyevent 164", ShellCommands.tabletCommand(ControlAction.VOLUME_MUTE, null, pkg))
        assertEquals("input keyevent 3", ShellCommands.tabletCommand(ControlAction.HOME, null, pkg))
    }

    @Test fun brightnessDisablesAutoAndClamps() {
        val line = ShellCommands.tabletCommand(ControlAction.BRIGHTNESS, 500, pkg)!!
        assertTrue(line.contains("screen_brightness_mode 0"))
        assertTrue(line.endsWith("screen_brightness ${ShellCommands.MAX_BRIGHTNESS}"))
        val low = ShellCommands.tabletCommand(ControlAction.BRIGHTNESS, -5, pkg)!!
        assertTrue(low.endsWith("screen_brightness ${ShellCommands.MIN_BRIGHTNESS}"))
    }

    @Test fun brightnessDefaultsToMaxWhenNoValue() {
        val line = ShellCommands.tabletCommand(ControlAction.BRIGHTNESS, null, pkg)!!
        assertTrue(line.endsWith("screen_brightness ${ShellCommands.MAX_BRIGHTNESS}"))
    }

    @Test fun launchQuotesPackage() {
        val line = ShellCommands.tabletCommand(ControlAction.LAUNCH_TREADMILL, null, "com.ifit.rivendell")!!
        assertEquals("monkey -p 'com.ifit.rivendell' -c android.intent.category.LAUNCHER 1", line)
    }

    @Test fun treadmillActionsAreNotTabletCommands() {
        assertNull(ShellCommands.tabletCommand(ControlAction.STOP, null, pkg))
        assertNull(ShellCommands.tabletCommand(ControlAction.SPEED_UP, null, pkg))
    }

    @Test fun actionsRoundTripThroughWire() {
        for (action in ControlAction.entries) {
            assertEquals(action, ControlAction.fromWire(action.wire))
        }
        assertNull(ControlAction.fromWire("nope"))
    }
}
