package dev.bots.weback.engine

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.bots.weback.core.EngineEvent
import dev.bots.weback.framework.OutcomeClassifier
import dev.bots.weback.framework.TestOutcome
import dev.bots.weback.transport.LocalShellTransport
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FakeEngineTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val transport = LocalShellTransport()
    private val dir = File(context.cacheDir, "weback-fake-engine")

    @Before
    fun setUp() {
        dir.deleteRecursively()
        dir.mkdirs()
    }

    private fun script(name: String, body: String): String {
        val file = File(dir, name)
        file.writeText(body)
        return file.absolutePath
    }

    @Test
    fun doneScriptParsesDoneAndClassifiesRooted() {
        val path = script("done.sh", "echo '[*] loading'\necho KSU_CHAIN_OK\necho DONE\n")
        val result = EngineRunner.run(transport, "sh $path", mapOf("CVE_EXPLOIT_MODE" to "99491"))
        assertEquals(0, result.exitCode)
        assertTrue(result.events.any { it is EngineEvent.Done })
        assertTrue(result.events.any { it is EngineEvent.Progress })
        assertEquals(TestOutcome.ROOTED, OutcomeClassifier.classify(result.stdout))
    }

    @Test
    fun parkedScriptParsesParkedAndClassifiesParked() {
        val path = script("parked.sh", "echo PARKED=1\n")
        val result = EngineRunner.run(transport, "sh $path", emptyMap())
        assertTrue(result.events.any { it is EngineEvent.Parked })
        assertEquals(TestOutcome.PARKED, OutcomeClassifier.classify(result.stdout))
    }

    @Test
    fun failScriptParsesFailureReasonAndClassifiesFailed() {
        val path = script("fail.sh", "echo FAIL=ksu_chain\n")
        val result = EngineRunner.run(transport, "sh $path", emptyMap())
        val failed = result.events.filterIsInstance<EngineEvent.Failed>().firstOrNull()
        assertEquals("ksu_chain", failed?.reason)
        assertEquals(TestOutcome.FAILED, OutcomeClassifier.classify(result.stdout))
    }

    @Test
    fun envIsPassedToScript() {
        val path = script("env.sh", "echo \"MODE=\$CVE_EXPLOIT_MODE\"\n")
        val result = EngineRunner.run(transport, "sh $path", mapOf("CVE_EXPLOIT_MODE" to "98260"))
        assertTrue(result.stdout.contains("MODE=98260"))
    }
}
