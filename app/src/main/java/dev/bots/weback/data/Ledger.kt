package dev.bots.weback.data

import android.content.Context
import dev.bots.weback.core.LedgerCodec
import dev.bots.weback.core.LedgerEntry
import dev.bots.weback.core.LedgerStore
import java.io.File

class Ledger(private val context: Context) {

    private val store = LedgerStore(File(context.filesDir, "ledger.json"))

    fun seed(): List<LedgerEntry> = runCatching {
        context.assets.open("ledger.json").bufferedReader().use { it.readText() }
            .let(LedgerCodec::decode)?.entries ?: emptyList()
    }.getOrDefault(emptyList())

    fun load(): List<LedgerEntry> = seed() + store.load()

    /** Local records only (this device's own runs), newest last. */
    fun localEntries(): List<LedgerEntry> = store.load()

    fun latestLocal(): LedgerEntry? = localEntries().lastOrNull()

    fun record(entry: LedgerEntry) = store.append(entry)
}
