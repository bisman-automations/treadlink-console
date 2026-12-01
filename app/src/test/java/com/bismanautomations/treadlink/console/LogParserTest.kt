package com.bismanautomations.treadlink.console

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogParserTest {
    private val kinds = mapOf(
        "speed" to ReadingKind.SPEED,
        "incline" to ReadingKind.INCLINE,
        "heart_rate" to ReadingKind.HEART_RATE,
        "watts" to ReadingKind.WATTS,
        "cadence" to ReadingKind.CADENCE,
        "resistance" to ReadingKind.RESISTANCE,
    )

    /** The same vectors the Python library and the Swift port are tested with. */
    @Test
    fun matchesLibraryVectors() {
        val text = javaClass.getResource("/vectors.json")!!.readText()
        val vectors = Json.parseToJsonElement(text).jsonArray
        assertTrue(vectors.size >= 20)
        for (vector in vectors) {
            val line = vector.jsonObject["line"]!!.jsonPrimitive.content
            val expected = vector.jsonObject["expected"]!!
            val want = if (expected is JsonNull) {
                null
            } else {
                Reading(
                    kinds.getValue(expected.jsonObject["kind"]!!.jsonPrimitive.content),
                    expected.jsonObject["value"]!!.jsonPrimitive.content.toDouble(),
                )
            }
            assertEquals(line, want, LogParser.parseLine(line))
        }
    }

    @Test
    fun ignoresGearAndTrailingCarriageReturn() {
        assertEquals(null, LogParser.parseLine("Changed CurrentGear 3"))
        assertEquals(Reading(ReadingKind.SPEED, 5.0), LogParser.parseLine("Changed KPH 5.0\r"))
    }
}
