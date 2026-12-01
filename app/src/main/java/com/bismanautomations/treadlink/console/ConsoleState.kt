package com.bismanautomations.treadlink.console

/** The latest value of each reading, as sent to Home Assistant. */
class ConsoleState {
    private val values = LinkedHashMap<ReadingKind, Double>()

    /** Records a reading; true if it changed anything. */
    @Synchronized
    fun apply(reading: Reading): Boolean = values.put(reading.kind, reading.value) != reading.value

    @Synchronized
    fun snapshot(): Map<ReadingKind, Double> = LinkedHashMap(values)

    /** The JSON object posted to the webhook, for example {"speed_kph":8.0}. */
    @Synchronized
    fun toJson(): String = values.entries.joinToString(",", "{", "}") { (kind, value) ->
        "\"${kind.jsonKey}\":$value"
    }
}
