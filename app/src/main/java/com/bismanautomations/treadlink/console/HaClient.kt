package com.bismanautomations.treadlink.console

import com.bismanautomations.treadlink.console.HaProtocol.PairResult
import com.bismanautomations.treadlink.console.HaProtocol.SendResult
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Talks to Home Assistant's webhooks. Blocking: call off the main thread. */
class HaClient(private val timeoutMs: Int = 5_000) {
    fun pair(baseUrl: String, code: String, consoleId: String, name: String): PairResult = try {
        val (status, body) = post(
            "$baseUrl/api/webhook/${HaProtocol.PAIR_WEBHOOK}",
            HaProtocol.pairBody(code, consoleId, name),
        )
        HaProtocol.pairResult(status, body)
    } catch (e: IOException) {
        PairResult.Failed(e.message ?: e.javaClass.simpleName)
    }

    fun send(baseUrl: String, webhookId: String, json: String): SendResult = try {
        val (status, body) = post("$baseUrl/api/webhook/$webhookId", json)
        HaProtocol.sendResult(status, body)
    } catch (e: IOException) {
        SendResult.FAILED
    }

    private fun post(url: String, json: String): Pair<Int, String> {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.doOutput = true
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status >= 400) connection.errorStream else connection.inputStream
            val body = stream?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
            return status to body
        } finally {
            connection.disconnect()
        }
    }
}
