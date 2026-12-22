package dev.bots.weback.core

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RunJournalTest {

    private val entry = RunJournalEntry(
        bootId = "boot-1",
        profileId = "S948USQS7BZL5",
        method = "98260",
        state = RunState.FAILED,
        startedAt = 100L,
        finishedAt = 200L,
        reason = "ksu_chain",
    )

    @Test
    fun codecRoundTrip() {
        val encoded = RunJournalCodec.encode(entry)
        val decoded = RunJournalCodec.decode(encoded)
        assertEquals(entry, decoded)
        assertNull(RunJournalCodec.decode("not json"))
    }

    @Test
    fun storeSaveLoadClear() {
        val file = File.createTempFile("weback-journal-", ".json")
        file.delete()
        val store = RunJournalStore(file)
        assertNull(store.load())
        store.save(entry)
        assertTrue(file.isFile)
        assertEquals(entry, store.load())
        store.clear()
        assertNull(store.load())
        file.delete()
    }

    @Test
    fun bootIdReadsTrimmedFile() {
        val file = File.createTempFile("weback-boot-", ".txt")
        file.writeText("  boot-xyz  \n")
        assertEquals("boot-xyz", BootId.read(file.absolutePath))
        file.delete()
    }

    @Test
    fun bootIdMissingFileReturnsNull() {
        assertNull(BootId.read("/nonexistent/weback-boot-id"))
    }

    @Test
    fun journalEntrySerializesAllFields() {
        val encoded = RunJournalCodec.encode(entry)
        assertNotNull(RunJournalCodec.decode(encoded))
        assertTrue(encoded.contains("boot-1"))
        assertTrue(encoded.contains("ksu_chain"))
    }
}
