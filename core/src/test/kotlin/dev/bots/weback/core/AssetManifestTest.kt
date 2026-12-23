package dev.bots.weback.core

import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AssetManifestTest {

    private val assetRoot = File("../assets")

    @Test
    fun manifestCoversEveryAssetWithMatchingHashAndSize() {
        val manifest = AssetManifestCodec.decode(File(assetRoot, "manifest.json").readText())
        assertEquals(1, manifest.schema)
        assertTrue(manifest.files.isNotEmpty())
        val byPath = manifest.byPath()
        val onDisk = assetRoot.walkTopDown()
            .filter { it.isFile }
            .map { it.relativeTo(assetRoot).path.replace(File.separatorChar, '/') }
            .filter { it != "manifest.json" }
            .toSet()
        assertEquals(onDisk, byPath.keys)
        for (entry in manifest.files) {
            val file = File(assetRoot, entry.path)
            assertEquals(entry.size, file.length(), entry.path)
            assertEquals(entry.sha256, sha256(file), entry.path)
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
