package dev.bots.weback.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class LedgerEntry(
    val model: String,
    val device: String = "",
    val kernelRelease: String = "",
    val profileId: String? = null,
    val method: String = "",
    val outcome: String = "",
    val verified: Boolean = false,
    val timestamp: Long = 0L,
    val note: String? = null,
)

@Serializable
data class Ledger(
    val entries: List<LedgerEntry> = emptyList(),
)

object LedgerCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(text: String): Ledger? =
        runCatching { json.decodeFromString(Ledger.serializer(), text) }.getOrNull()

    fun encode(ledger: Ledger): String =
        json.encodeToString(Ledger.serializer(), ledger)
}

/**
 * Merges ledger views (bundled seed, local records, remote catalog) into one display
 * list. Later lists win on identity conflicts, so a promoted remote entry replaces the
 * local unverified record of the same run.
 */
object LedgerMerger {

    fun merge(vararg lists: List<LedgerEntry>): List<LedgerEntry> {
        val seen = LinkedHashMap<String, LedgerEntry>()
        for (list in lists) {
            for (entry in list) {
                seen[identityKey(entry)] = entry
            }
        }
        return seen.values.toList()
    }

    fun identityKey(entry: LedgerEntry): String =
        "${entry.model}|${entry.kernelRelease}|${entry.profileId.orEmpty()}|" +
            "${entry.method}|${entry.outcome}"
}

class LedgerStore(private val file: File) {

    fun load(): List<LedgerEntry> =
        if (!file.isFile) emptyList()
        else LedgerCodec.decode(file.readText())?.entries ?: emptyList()

    fun save(entries: List<LedgerEntry>) {
        file.parentFile?.mkdirs()
        file.writeText(LedgerCodec.encode(Ledger(entries)))
    }

    fun append(entry: LedgerEntry): List<LedgerEntry> {
        val all = load() + entry
        save(all)
        return all
    }
}
