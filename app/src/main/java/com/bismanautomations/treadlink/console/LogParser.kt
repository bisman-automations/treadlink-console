package com.bismanautomations.treadlink.console

/**
 * Reads values out of the treadmill software's own log lines, for example
 *
 *     Changed KPH 8.0
 *     2026-11-30 06:01:02.123 I/... Changed Actual Grade 2.5
 *     23:12:22.511 INFO SDS Changed KPH from 1.6 kph to 0.0 kph
 *
 * The value is the number after the marker, or after its last "to" when the
 * line gives the old and new values; it may carry a unit ("kph", "%") and a
 * decimal comma. Heart rate
 * lines have their own format: the bpm is the 15th whitespace-separated
 * field, or the 11th when that one is 0.
 *
 * Tested against app/src/test/resources/vectors.json, which started as the
 * vectors of a (now retired) Python library.
 */
object LogParser {
    private val number = Regex("""^-?\d+(?:[.,]\d+)?$""")
    private val numberWithUnit = Regex("""^(-?\d+(?:[.,]\d+)?)(?:%|kph|mph|rpm|w)?$""", RegexOption.IGNORE_CASE)
    private val whitespace = Regex("""\s+""")

    // Matched case-sensitively, as the software logs them; the "X changed" forms
    // are from older consoles. More specific markers come first.
    private val markers = listOf(
        "Changed Actual KPH" to ReadingKind.SPEED,
        "Changed KPH" to ReadingKind.SPEED,
        "Kph changed" to ReadingKind.SPEED,
        "Changed Actual Grade" to ReadingKind.INCLINE,
        "Changed Grade" to ReadingKind.INCLINE,
        "Grade changed" to ReadingKind.INCLINE,
        "Changed Watts" to ReadingKind.WATTS,
        "Watts changed" to ReadingKind.WATTS,
        "Changed RPM" to ReadingKind.CADENCE,
        "Changed Resistance" to ReadingKind.RESISTANCE,
    )

    private fun numberOf(token: String): Double? {
        val trimmed = token.trim()
        if (!number.matches(trimmed)) return null
        return trimmed.replace(',', '.').toDouble()
    }

    /**
     * The new value in the text after a marker: "8.0", "3,5", or
     * "from 1.6 kph to 0.0 kph" (the value after the last "to"). Only a
     * number, optionally followed by its unit, counts.
     */
    private fun valueAfter(rest: String): Double? {
        val tokens = rest.trim().split(whitespace).filter { it.isNotEmpty() }
        val lastTo = tokens.lastIndexOf("to")
        val value = if (lastTo >= 0) tokens.drop(lastTo + 1) else tokens.takeLast(1)
        // The number, then at most a separate unit word: "0.0 kph", "2.0 %", "2.0%".
        if (value.isEmpty() || value.size > 2) return null
        if (value.size == 2 && numberOf(value[1]) != null) return null
        val match = numberWithUnit.matchEntire(value[0]) ?: return null
        return match.groupValues[1].replace(',', '.').toDouble()
    }

    /** The reading in one log line, or null if it has none. */
    fun parseLine(raw: String): Reading? {
        val line = raw.trim()
        if (line.isEmpty()) return null

        if ("HeartRateDataUpdate" in line) {
            val fields = line.split(whitespace)
            if (fields.size <= 14) return null
            for (index in intArrayOf(14, 10)) {
                val bpm = numberOf(fields[index])
                if (bpm != null && bpm > 0) return Reading(ReadingKind.HEART_RATE, bpm)
            }
            return null
        }

        for ((marker, kind) in markers) {
            if (marker in line) {
                val value = valueAfter(line.substringAfter(marker)) ?: return null
                if (kind == ReadingKind.SPEED && value < 0) return null
                return Reading(kind, value)
            }
        }
        return null
    }
}
