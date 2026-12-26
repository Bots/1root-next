package dev.bots.weback.core

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LedgerTest {

    private val entry = LedgerEntry(
        model = "SM-S948U",
        device = "m3q",
        kernelRelease = "6.12.69-android16-6-p84ec37b-abogkiS948USQS7BZL5-4k",
        profileId = "S948USQS7BZL5",
        method = "99491",
        outcome = "rooted",
        verified = true,
        timestamp = 123L,
        note = "WeBack verified on device",
    )

    @Test
    fun codecRoundTrip() {
        val encoded = LedgerCodec.encode(Ledger(listOf(entry)))
        val decoded = LedgerCodec.decode(encoded)
        assertEquals(listOf(entry), decoded?.entries)
        assertNull(LedgerCodec.decode("not json"))
    }

    @Test
    fun storeAppendAndReload() {
        val file = File.createTempFile("weback-ledger-", ".json")
        file.delete()
        val store = LedgerStore(file)
        assertEquals(emptyList(), store.load())
        store.append(entry)
        assertEquals(listOf(entry), store.load())
        file.delete()
    }

    @Test
    fun mergeKeepsDistinctEntries() {
        val other = entry.copy(model = "SM-A556E", method = "98260")
        val merged = LedgerMerger.merge(listOf(entry), listOf(other))
        assertEquals(setOf(entry, other), merged.toSet())
    }

    @Test
    fun mergeLaterListWinsOnIdentity() {
        val promoted = entry.copy(verified = true, note = "promoted")
        val merged = LedgerMerger.merge(listOf(entry), listOf(promoted))
        assertEquals(listOf(promoted), merged)
    }

    @Test
    fun mergeIgnoresDifferentOutcome() {
        val parked = entry.copy(outcome = "parked")
        val merged = LedgerMerger.merge(listOf(parked), listOf(entry))
        assertEquals(setOf(parked, entry), merged.toSet())
    }
}
