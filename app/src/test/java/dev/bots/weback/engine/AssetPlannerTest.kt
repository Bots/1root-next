package dev.bots.weback.engine

import dev.bots.weback.core.AssetManifestCodec
import dev.bots.weback.core.ProfileCatalogCodec
import dev.bots.weback.framework.MethodRegistry
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AssetPlannerTest {

    private val assetRoot = File("../assets")
    private val manifest = AssetManifestCodec.decode(File(assetRoot, "manifest.json").readText())
    private val catalog = ProfileCatalogCodec.decode(File(assetRoot, "profiles.json").readText())
    private val s948 = catalog.profiles.first { it.id == "S948USQS7BZL5" }

    @Test
    fun plan98260StagesOnlyItsAssets() {
        val entries = AssetPlanner.plan(MethodRegistry.byId("98260"), s948, manifest)
        val paths = entries.map { it.path }
        assertTrue(paths.containsAll(listOf("magicroot", "libmagicroot.so", "run.sh", "root_stage.sh")))
        assertTrue(paths.contains("ksu-ko/android16-6.12_kernelsu.ko"))
        assertTrue(paths.contains("ko-syms-${s948.release}.txt"))
        assertTrue(paths.none { it == "99491_engine" || it == "99491-profiles/${s948.id}.profile" })
        assertTrue(entries.size < manifest.files.size)
    }

    @Test
    fun plan99491StagesOnlyItsAssets() {
        val entries = AssetPlanner.plan(MethodRegistry.byId("99491"), s948, manifest)
        val paths = entries.map { it.path }
        assertTrue(paths.containsAll(listOf("99491_engine", "99491_ko-syms.txt", "run.sh", "run_99491.sh")))
        assertTrue(paths.contains("99491-profiles/${s948.id}.profile"))
        assertTrue(paths.contains("99491-profiles/${s948.id}.ko-syms.txt"))
        assertTrue(paths.contains("99491_ksu_module.bin"))
        assertTrue(paths.none { it == "magicroot" || it == "libmagicroot.so" })
    }

    @Test
    fun planUsesSixOneModuleForSixOneProfiles() {
        val a556 = catalog.profiles.first { it.id == "SM-A556E" }
        val paths = AssetPlanner.plan(MethodRegistry.byId("99491"), a556, manifest).map { it.path }
        assertTrue(paths.contains("99491_ksu_module_6.1.bin"))
        assertTrue(paths.none { it == "99491_ksu_module.bin" })
    }

    @Test
    fun planFallsBackToFullManifestWithoutProfile() {
        assertEquals(manifest.files, AssetPlanner.plan(MethodRegistry.byId("98260"), null, manifest))
    }
}
