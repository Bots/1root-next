package dev.bots.weback.framework

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class MethodCatalog(val methods: List<MethodSpec> = emptyList()) {
    fun byId(id: String): MethodSpec? = methods.firstOrNull { it.id == id }

    fun ids(): List<String> = methods.map { it.id }
}

object MethodCatalogCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(catalog: MethodCatalog): String = json.encodeToString(catalog)

    fun decode(text: String): MethodCatalog = json.decodeFromString(text)
}
