package dev.bots.weback.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AssetEntry(
    val path: String,
    val sha256: String,
    val size: Long,
)

@Serializable
data class AssetManifest(
    val schema: Int = 1,
    val files: List<AssetEntry> = emptyList(),
) {
    fun byPath(): Map<String, AssetEntry> = files.associateBy { it.path }
}

object AssetManifestCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun decode(text: String): AssetManifest = json.decodeFromString(AssetManifest.serializer(), text)
    fun encode(manifest: AssetManifest): String = json.encodeToString(AssetManifest.serializer(), manifest)
}
