package com.bismanautomations.treadlink.console

import com.bismanautomations.treadlink.console.HaProtocol.PairResult
import com.bismanautomations.treadlink.console.HaProtocol.SendResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HaProtocolTest {
    @Test
    fun pairBodyIsEscapedJson() {
        assertEquals(
            "{\"code\":\"ABC123\",\"console_id\":\"id\",\"name\":\"My \\\"tread\\\"\\n\"}",
            HaProtocol.pairBody("ABC123", "id", "My \"tread\"\n"),
        )
    }

    @Test
    fun readingsCarryTheAppVersion() {
        assertEquals("{\"app_version\":\"0.2.0\"}", HaProtocol.readingsBody("{}", "0.2.0"))
        assertEquals(
            "{\"speed_kph\":8.0,\"app_version\":\"0.2.0\"}",
            HaProtocol.readingsBody("{\"speed_kph\":8.0}", "0.2.0"),
        )
    }

    @Test
    fun pairResults() {
        assertEquals(
            PairResult.Paired("0a1b2c"),
            HaProtocol.pairResult(200, """{"webhook_id": "0a1b2c"}"""),
        )
        assertEquals(PairResult.NotWaiting, HaProtocol.pairResult(200, ""))
        assertEquals(PairResult.WrongCode, HaProtocol.pairResult(404, """{"error":"unknown_code"}"""))
        assertEquals(PairResult.TooManyAttempts, HaProtocol.pairResult(429, ""))
        assertEquals(PairResult.Failed("Home Assistant answered 400"), HaProtocol.pairResult(400, ""))
    }

    @Test
    fun sendResults() {
        assertEquals(SendResult.OK, HaProtocol.sendResult(200, """{"ok": true}"""))
        assertEquals(SendResult.NOT_PAIRED, HaProtocol.sendResult(200, ""))
        assertEquals(SendResult.FAILED, HaProtocol.sendResult(400, """{"error":"bad_request"}"""))
    }

    @Test
    fun normalizesAddresses() {
        assertEquals("http://192.0.2.5:8123", HaProtocol.normalizeUrl(" 192.0.2.5 "))
        assertEquals("http://homeassistant.local:8123", HaProtocol.normalizeUrl("homeassistant.local:8123/"))
        assertEquals("https://ha.example.com", HaProtocol.normalizeUrl("https://ha.example.com/lovelace"))
        assertEquals("http://[fd00::5]:8123", HaProtocol.normalizeUrl("[fd00::5]"))
        assertEquals("HTTP".lowercase() + "://h:1", HaProtocol.normalizeUrl("HTTP://h:1"))
        assertNull(HaProtocol.normalizeUrl(""))
        assertNull(HaProtocol.normalizeUrl("ftp://h"))
        assertNull(HaProtocol.normalizeUrl("my server"))
    }

    @Test
    fun normalizesCodes() {
        assertEquals("ABC123", HaProtocol.normalizeCode(" abc-12 3"))
    }
}
