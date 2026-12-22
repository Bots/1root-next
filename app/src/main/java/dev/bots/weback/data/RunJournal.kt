package dev.bots.weback.data

import android.content.Context
import dev.bots.weback.core.BootId
import dev.bots.weback.core.RunJournalEntry
import dev.bots.weback.core.RunJournalStore
import java.io.File

class RunJournal(context: Context) {

    private val store = RunJournalStore(File(context.filesDir, "run-journal.json"))

    fun load(): RunJournalEntry? = store.load()

    fun save(entry: RunJournalEntry) = store.save(entry)

    fun clear() = store.clear()

    fun currentBootId(): String? = BootId.read()
}
