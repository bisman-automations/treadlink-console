package com.bismanautomations.treadlink.console

import java.io.File

/** Finds the log the treadmill software is writing to right now. */
object LogFinder {
    /** Newer consoles keep one log here. */
    val SINGLE_LOG = File("/sdcard/Android/data/com.ifit.glassos_service/files/.valinorlogs/log.latest.txt")

    /** Older consoles write a new file per session in one of these. */
    val WOLF_DIRS = listOf(
        File("/sdcard/.wolflogs"),
        File("/.wolflogs"),
        File("/sdcard/eru"),
        File("/storage/emulated/0/.wolflogs"),
    )

    private fun isWolfLog(file: File) =
        file.isFile && ("_logs.txt" in file.name || "FitPro_" in file.name)

    /** The newest log, or null if none can be seen (or read). */
    fun find(singleLog: File = SINGLE_LOG, dirs: List<File> = WOLF_DIRS): File? {
        if (singleLog.isFile) return singleLog
        return dirs
            .flatMap { dir -> dir.listFiles()?.filter(::isWolfLog).orEmpty() }
            .maxByOrNull { it.lastModified() }
    }
}
