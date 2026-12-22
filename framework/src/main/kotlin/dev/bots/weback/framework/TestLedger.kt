package dev.bots.weback.framework

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class TestLedger(val entries: List<TestRecord> = emptyList())

object TestLedgerCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(ledger: TestLedger): String = json.encodeToString(ledger)

    fun decode(text: String): TestLedger = json.decodeFromString(text)
}
