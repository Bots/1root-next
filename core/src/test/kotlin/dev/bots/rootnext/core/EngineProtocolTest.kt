package dev.bots.rootnext.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class EngineProtocolTest {

    @Test
    fun doneLines() {
        assertIs<EngineEvent.Done>(EngineProtocol.parse("DONE"))
        assertIs<EngineEvent.Done>(EngineProtocol.parse("ROOT DONE"))
    }

    @Test
    fun parkedLine() {
        assertIs<EngineEvent.Parked>(EngineProtocol.parse("PARKED=1"))
    }

    @Test
    fun failedLinesCarryReason() {
        val fail = assertIs<EngineEvent.Failed>(EngineProtocol.parse("FAIL=ksu_chain"))
        assertEquals("ksu_chain", fail.reason)
        val rootFail = assertIs<EngineEvent.Failed>(EngineProtocol.parse("ROOT FAIL"))
        assertEquals("run reported FAIL", rootFail.reason)
    }

    @Test
    fun ksuChainLines() {
        val ok = assertIs<EngineEvent.Progress>(EngineProtocol.parse("KSU_CHAIN_OK"))
        assertEquals("KernelSU chain ok", ok.message)
        val held = assertIs<EngineEvent.Progress>(EngineProtocol.parse("KSU_CHAIN_HELD"))
        assertEquals("launcher parked (held zombie)", held.message)
        val fail = assertIs<EngineEvent.Failed>(EngineProtocol.parse("KSU_CHAIN_FAIL"))
        assertEquals("ksu_chain", fail.reason)
    }

    @Test
    fun unknownLineStaysLine() {
        val line = assertIs<EngineEvent.Line>(EngineProtocol.parse("[*] hello"))
        assertEquals("[*] hello", line.message)
    }

    @Test
    fun classification() {
        assertEquals(LogLevel.DANGER, EngineProtocol.classify("FAIL=missing_binary"))
        assertEquals(LogLevel.WARN, EngineProtocol.classify("PARKED=1"))
        assertEquals(LogLevel.SUCCESS, EngineProtocol.classify("ROOT_STAGE_OK"))
        assertEquals(LogLevel.INFO, EngineProtocol.classify("[*] loading"))
    }
}
