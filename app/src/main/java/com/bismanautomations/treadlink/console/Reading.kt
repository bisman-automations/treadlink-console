package com.bismanautomations.treadlink.console

/** What a log line reports, and the key Home Assistant expects it under. */
enum class ReadingKind(val jsonKey: String) {
    SPEED("speed_kph"),
    INCLINE("incline_percent"),
    HEART_RATE("heart_rate"),
    WATTS("watts"),
    CADENCE("cadence_rpm"),
    RESISTANCE("resistance"),
}

/** One value read from the treadmill software's log. */
data class Reading(val kind: ReadingKind, val value: Double)
