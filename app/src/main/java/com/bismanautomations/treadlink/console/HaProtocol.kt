package com.bismanautomations.treadlink.console

/**
 * What the Treadmill Mgmt integration (ha-treadmill-mgmt 3.0 and newer) expects:
 *
 * - Pairing: POST `{"code", "console_id", "name"}` to
 *   `/api/webhook/treadmill_mgmt_pair` while setup is showing the code. 200 with
 *   `{"webhook_id"}` on success, 404 for a wrong code, 429 after too many.
 * - Readings: POST the JSON from [ConsoleState.toJson], plus
 *   `app_version` (see [readingsBody]), to `/api/webhook/<webhook_id>`;
 *   the integration answers `{"ok": true}`. The integration shows the
 *   version in a TreadLink Console update entity.
 *
 * Home Assistant answers 200 with an empty body for a webhook it doesn't
 * know, so an empty answer means "not paired" (or "not waiting for a code").
 */
object HaProtocol {
    const val PAIR_WEBHOOK = "treadmill_mgmt_pair"
    const val DEFAULT_PORT = 8123

    sealed class PairResult {
        data class Paired(val webhookId: String) : PairResult()
        data object WrongCode : PairResult()
        data object TooManyAttempts : PairResult()
        data object NotWaiting : PairResult()
        data class Failed(val message: String) : PairResult()
    }

    enum class SendResult { OK, NOT_PAIRED, FAILED }

    private val webhookId = Regex(""""webhook_id"\s*:\s*"([A-Za-z0-9_\-]+)"""")
    private val ok = Regex(""""ok"\s*:\s*true""")

    fun quote(value: String): String = buildString {
        append('"')
        for (c in value) {
            when {
                c == '"' -> append("\\\"")
                c == '\\' -> append("\\\\")
                c == '\n' -> append("\\n")
                c == '\r' -> append("\\r")
                c == '\t' -> append("\\t")
                c < ' ' -> append("\\u%04x".format(c.code))
                else -> append(c)
            }
        }
        append('"')
    }

    fun pairBody(code: String, consoleId: String, name: String): String =
        "{\"code\":${quote(code)},\"console_id\":${quote(consoleId)},\"name\":${quote(name)}}"

    /** The readings with this app's version added. */
    fun readingsBody(stateJson: String, appVersion: String): String {
        val version = "\"app_version\":${quote(appVersion)}"
        return if (stateJson == "{}") "{$version}" else "${stateJson.dropLast(1)},$version}"
    }

    fun pairResult(status: Int, body: String): PairResult = when {
        status == 200 -> webhookId.find(body)?.let { PairResult.Paired(it.groupValues[1]) }
            ?: PairResult.NotWaiting
        status == 404 -> PairResult.WrongCode
        status == 429 -> PairResult.TooManyAttempts
        else -> PairResult.Failed("Home Assistant answered $status")
    }

    fun sendResult(status: Int, body: String): SendResult = when {
        status == 200 && ok.containsMatchIn(body) -> SendResult.OK
        status == 200 -> SendResult.NOT_PAIRED
        else -> SendResult.FAILED
    }

    /**
     * Tidies a typed address: adds http:// when there is no scheme, the
     * default port when there is neither scheme nor port, and drops any
     * path or trailing slash. Null if it can't be an address.
     */
    fun normalizeUrl(input: String): String? {
        var text = input.trim()
        if (text.isEmpty() || text.any { it.isWhitespace() }) return null
        val hadScheme = "://" in text
        if (!hadScheme) text = "http://$text"
        val scheme = text.substringBefore("://").lowercase()
        if (scheme != "http" && scheme != "https") return null
        val hostPort = text.substringAfter("://").substringBefore('/').substringBefore('?')
        if (hostPort.isEmpty()) return null
        val hasPort = if (hostPort.startsWith("[")) "]:" in hostPort else ':' in hostPort
        val port = if (!hadScheme && !hasPort) ":$DEFAULT_PORT" else ""
        return "$scheme://$hostPort$port"
    }

    /** Codes are shown as "ABC 123"; accept them with or without spaces or dashes. */
    fun normalizeCode(input: String): String =
        input.uppercase().filter { it.isLetterOrDigit() }
}
