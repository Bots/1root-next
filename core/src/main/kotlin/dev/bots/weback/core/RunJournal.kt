package dev.bots.weback.core

import kotlinx.serialization.json.Json
import java.io.File

object RunJournalCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(text: String): RunJournalEntry? =
        runCatching { json.decodeFromString(RunJournalEntry.serializer(), text) }.getOrNull()

    fun encode(entry: RunJournalEntry): String =
        json.encodeToString(RunJournalEntry.serializer(), entry)
}

class RunJournalStore(private val file: File) {

    fun load(): RunJournalEntry? =
        if (!file.isFile) null else RunJournalCodec.decode(file.readText())

    fun save(entry: RunJournalEntry) {
        file.parentFile?.mkdirs()
        file.writeText(RunJournalCodec.encode(entry))
    }

    fun clear() {
        file.delete()
    }
}

object BootId {
    private const val DEFAULT_PATH = "/proc/sys/kernel/random/boot_id"

    fun read(path: String = DEFAULT_PATH): String? =
        runCatching { File(path).readText().trim().ifEmpty { null } }.getOrNull()
}
