package dev.bots.weback.engine

import dev.bots.weback.core.EngineEvent
import dev.bots.weback.transport.ShellResult
import dev.bots.weback.transport.ShellTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class EngineRunnerTest {

    private class FakeTransport(private val result: ShellResult) : ShellTransport {
        var lastCommand: String? = null
        var lastTimeoutMs: Long? = null

        override fun available(): Boolean = true

        override fun exec(command: String, timeoutMs: Long): ShellResult {
            lastCommand = command
            lastTimeoutMs = timeoutMs
            return result
        }
    }

    @Test
    fun parsesEngineLinesAndBuildsEnvPrefix() {
        val transport = FakeTransport(
            ShellResult(
                exitCode = 0,
                stdout = "[*] loading\nKSU_CHAIN_OK\nDONE\n",
                stderr = "",
            )
        )
        val result = EngineRunner.run(
            transport = transport,
            command = "sh /data/local/tmp/weback/run.sh",
            env = mapOf("CVE_EXPLOIT_MODE" to "98260", "CVE_KSU_MANAGER" to "me.weishu.kernelsu"),
            timeoutMs = 42_000L,
        )
        assertEquals(0, result.exitCode)
        assertEquals(3, result.events.size)
        assertIs<EngineEvent.Progress>(result.events[1])
        assertIs<EngineEvent.Done>(result.events[2])
        assertEquals(42_000L, transport.lastTimeoutMs)
        val command = transport.lastCommand.orEmpty()
        assertTrue(command.startsWith("env CVE_EXPLOIT_MODE='98260' CVE_KSU_MANAGER='me.weishu.kernelsu' sh "))
    }

    @Test
    fun quotesEnvValuesWithSingleQuotes() {
        val transport = FakeTransport(ShellResult(0, "", ""))
        EngineRunner.run(
            transport = transport,
            command = "run.sh",
            env = mapOf("CVE98260_RELEASE" to "6.12.69-android16-6-p84ec37b-abogkiS948USQS7BZL5-4k"),
        )
        assertTrue(transport.lastCommand.orEmpty().contains("'6.12.69-android16-6-p84ec37b-abogkiS948USQS7BZL5-4k'"))
    }

    @Test
    fun emptyEnvLeavesCommandUnchanged() {
        val transport = FakeTransport(ShellResult(0, "", ""))
        EngineRunner.run(transport = transport, command = "run.sh", env = emptyMap())
        assertEquals("run.sh", transport.lastCommand)
    }
}
