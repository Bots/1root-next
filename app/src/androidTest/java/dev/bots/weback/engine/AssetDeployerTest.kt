package dev.bots.weback.engine

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.bots.weback.core.AssetEntry
import dev.bots.weback.transport.LocalShellTransport
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AssetDeployerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val transport = LocalShellTransport()
    private val manifest = AssetDeployer.load(context)
    private val work = File(context.cacheDir, "weback-deploy-test")

    @Before
    fun setUp() {
        work.deleteRecursively()
        work.mkdirs()
    }

    private fun entries(vararg paths: String): List<AssetEntry> =
        paths.map { path -> manifest.byPath()[path] ?: error("missing asset $path") }

    @Test
    fun stagesAndSkipsUnchanged() {
        val plan = entries("run.sh", "clean.sh", "module-hashes.txt")
        val first = AssetDeployer.deploy(context, transport, manifest, plan, work.absolutePath)
        assertTrue(first.error, first.ok)
        assertEquals(3, first.staged)
        assertFalse(first.skipped)
        val dir = File(work, "assets")
        assertTrue(File(dir, "run.sh").exists())
        assertTrue(File(dir, "clean.sh").exists())
        assertTrue(File(dir, "module-hashes.txt").exists())
        val second = AssetDeployer.deploy(context, transport, manifest, plan, work.absolutePath)
        assertTrue(second.ok)
        assertEquals(0, second.staged)
        assertTrue(second.skipped)
    }

    @Test
    fun restagesWhenFileCorrupted() {
        val plan = entries("run.sh", "clean.sh")
        val first = AssetDeployer.deploy(context, transport, manifest, plan, work.absolutePath)
        assertTrue(first.error, first.ok)
        File(File(work, "assets"), "run.sh").writeText("corrupt")
        val again = AssetDeployer.deploy(context, transport, manifest, plan, work.absolutePath)
        assertTrue(again.ok)
        assertEquals(2, again.staged)
        assertFalse(again.skipped)
    }

    @Test
    fun failsClosedOnHashMismatch() {
        val plan = entries("run.sh").map { it.copy(sha256 = "0".repeat(64)) }
        val result = AssetDeployer.deploy(context, transport, manifest, plan, work.absolutePath)
        assertFalse(result.ok)
        assertEquals("hash mismatch after stage", result.error)
    }

    @Test
    fun emptyPlanFails() {
        val result = AssetDeployer.deploy(context, transport, manifest, emptyList(), work.absolutePath)
        assertFalse(result.ok)
        assertEquals("empty asset plan", result.error)
    }
}
