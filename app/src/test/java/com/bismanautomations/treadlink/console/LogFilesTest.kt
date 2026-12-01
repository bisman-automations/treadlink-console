package com.bismanautomations.treadlink.console

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LogFilesTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun findsGlassOsLogFirst() {
        val glass = tmp.newFile("log.latest.txt")
        val dir = tmp.newFolder("wolf")
        File(dir, "a_logs.txt").writeText("x")
        assertEquals(glass, LogFinder.find(glass, listOf(dir)))
    }

    @Test
    fun findsNewestWolfLog() {
        val missing = File(tmp.root, "nope.txt")
        val one = tmp.newFolder("one")
        val two = tmp.newFolder("two")
        File(one, "old_logs.txt").apply { writeText("x"); setLastModified(1_000_000) }
        File(one, "notes.txt").apply { writeText("x"); setLastModified(9_000_000) }
        val newest = File(two, "FitPro_2.txt").apply { writeText("x"); setLastModified(5_000_000) }
        assertEquals(newest, LogFinder.find(missing, listOf(one, two, File(tmp.root, "absent"))))
        assertNull(LogFinder.find(missing, listOf(File(tmp.root, "absent"))))
    }

    @Test
    fun tailsCompleteLines() {
        val log = tmp.newFile("a_logs.txt")
        val tailer = LogTailer()
        log.writeText("Changed KPH 1.0\nChanged Grade 2")
        assertEquals(listOf("Changed KPH 1.0"), tailer.poll(log))
        assertEquals(emptyList<String>(), tailer.poll(log))
        log.appendText(".5\r\nChanged KPH 3.0\n")
        assertEquals(listOf("Changed Grade 2.5", "Changed KPH 3.0"), tailer.poll(log))

        // Replaced by a shorter file: read again from the top.
        log.writeText("Changed KPH 0\n")
        assertEquals(listOf("Changed KPH 0"), tailer.poll(log))
    }

    @Test
    fun seedsFromTheEndOfALongFile() {
        val log = tmp.newFile("big_logs.txt")
        log.writeText("x".repeat(100) + "\nChanged KPH 9.0\nChanged Grade 1\n")
        val lines = LogTailer(seedBytes = 30).poll(log)
        // The first, partial line is dropped.
        assertEquals(listOf("Changed Grade 1"), lines)
    }

    @Test
    fun switchesToANewFile() {
        val first = tmp.newFile("1_logs.txt").apply { writeText("Changed KPH 1.0\n") }
        val second = tmp.newFile("2_logs.txt").apply { writeText("Changed KPH 2.0\n") }
        val tailer = LogTailer()
        assertEquals(listOf("Changed KPH 1.0"), tailer.poll(first))
        assertEquals(listOf("Changed KPH 2.0"), tailer.poll(second))
        assertEquals(second, tailer.file)
    }

    @Test
    fun readsBigAppendsInChunks() {
        val log = tmp.newFile("c_logs.txt")
        val tailer = LogTailer(maxChunk = 10)
        assertEquals(emptyList<String>(), tailer.poll(log))
        log.writeText("Changed KPH 4.0\nChanged KPH 5.0\n")
        val lines = ArrayList<String>()
        repeat(5) { lines += tailer.poll(log) }
        assertEquals(listOf("Changed KPH 4.0", "Changed KPH 5.0"), lines)
    }
}
