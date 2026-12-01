package com.bismanautomations.treadlink.console

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile

/**
 * Follows a log file like `tail -f`: each [poll] returns the complete lines
 * added since the last one. On a new file it starts [seedBytes] from the
 * end, so the current values are known straight away. Only reads.
 */
class LogTailer(
    private val seedBytes: Long = 64 * 1024,
    private val maxChunk: Long = 1024 * 1024,
    private val maxLine: Int = 16 * 1024,
) {
    var file: File? = null
        private set

    private var offset = 0L
    private val partial = ByteArrayOutputStream()
    private var dropFirstLine = false

    fun poll(current: File): List<String> {
        if (current != file) {
            file = current
            offset = maxOf(0L, current.length() - seedBytes)
            partial.reset()
            // Starting mid-file means starting mid-line.
            dropFirstLine = offset > 0
        }
        val length = current.length()
        if (length < offset) {
            // Truncated or replaced in place: start again from the top.
            offset = 0
            partial.reset()
            dropFirstLine = false
        }
        if (length == offset) return emptyList()

        val count = minOf(length - offset, maxChunk).toInt()
        val bytes = ByteArray(count)
        RandomAccessFile(current, "r").use { raf ->
            raf.seek(offset)
            raf.readFully(bytes)
        }
        offset += count

        val lines = ArrayList<String>()
        for (byte in bytes) {
            if (byte == '\n'.code.toByte()) {
                val line = partial.toString(Charsets.UTF_8.name()).trimEnd('\r')
                partial.reset()
                if (dropFirstLine) dropFirstLine = false else lines.add(line)
            } else if (partial.size() < maxLine) {
                partial.write(byte.toInt())
            }
        }
        return lines
    }
}
