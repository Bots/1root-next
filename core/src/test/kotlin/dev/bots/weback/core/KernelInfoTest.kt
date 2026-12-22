package dev.bots.weback.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class KernelInfoTest {

    @Test
    fun parsesReleaseAndVersionHint() {
        val text = "Linux version 6.1.162-android14-11 (build-user@build-host) " +
            "(gcc 12) #1 SMP PREEMPT Mon Dec  7 05:40:56 UTC 2026"
        val info = assertIs<KernelInfo>(KernelInfoParser.parseProcVersion(text))
        assertEquals("6.1.162-android14-11", info.release)
        assertEquals("#1 SMP PREEMPT Mon Dec  7 05:40:56 UTC 2026", info.version)
    }

    @Test
    fun parsesReleaseWithoutVersionHint() {
        val text = "Linux version 6.12.69-android16-6-p84ec37b-abogkiS948USQS7BZL5-4k"
        val info = assertIs<KernelInfo>(KernelInfoParser.parseProcVersion(text))
        assertEquals("6.12.69-android16-6-p84ec37b-abogkiS948USQS7BZL5-4k", info.release)
        assertNull(info.version)
    }

    @Test
    fun rejectsOtherText() {
        assertNull(KernelInfoParser.parseProcVersion(""))
        assertNull(KernelInfoParser.parseProcVersion("not a kernel"))
    }
}
