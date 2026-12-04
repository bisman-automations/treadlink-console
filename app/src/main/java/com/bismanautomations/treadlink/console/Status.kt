package com.bismanautomations.treadlink.console

/** What the service is doing, for the screen. Written by the service thread. */
object Status {
    @Volatile var running = false
    @Volatile var logFile: String? = null
    @Volatile var readError: String? = null
    @Volatile var readings: Map<ReadingKind, Double> = emptyMap()
    @Volatile var lastResult: HaProtocol.SendResult? = null
    @Volatile var lastSentAt: Long = 0
    @Volatile var overlayShown = false
}
