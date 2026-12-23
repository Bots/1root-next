package dev.bots.weback.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Profile(
    val id: String,
    val release: String,
    val version: String? = null,
    val models: List<String> = emptyList(),
    val family: String? = null,
    val android: String? = null,
    @SerialName("oneui") val vendorOs: String? = null,
    val beta: String? = null,
    val verified: Boolean = false,
    val verifiedMethods: List<String> = emptyList(),
    val methods: List<String> = emptyList(),
    val syms: Map<String, String> = emptyMap(),
    val module: Map<String, String> = emptyMap(),
    val note: String? = null,
    val tablet: Boolean = false,
)

@Serializable
data class ProfileCatalog(
    val schema: Int = 1,
    val profiles: List<Profile> = emptyList(),
)

enum class ExploitMethod(val id: String) {
    U98260("98260"),
    U99491("99491");

    companion object {
        fun fromId(id: String): ExploitMethod? = entries.firstOrNull { it.id == id }
    }
}

sealed interface MatchResult {
    data class Match(val profile: Profile, val reason: String) : MatchResult
    data class Ambiguous(val candidates: List<Profile>, val reason: String) : MatchResult
    data class NoMatch(val reason: String) : MatchResult
}

class ProfileMatcher(private val catalog: ProfileCatalog) {

    fun match(release: String, model: String?, device: String?, version: String? = null): MatchResult {
        val wanted = release.trim()
        if (wanted.isEmpty()) return MatchResult.NoMatch("empty kernel release")
        val candidates = catalog.profiles.filter { it.release.trim() == wanted }
        if (candidates.isEmpty()) {
            return MatchResult.NoMatch("no profile for release $wanted")
        }
        if (candidates.size == 1) {
            return MatchResult.Match(candidates.single(), "exact release")
        }
        val byVersion = if (version != null) {
            candidates.filter { profile -> profile.version != null && version.contains(profile.version) }
        } else {
            emptyList()
        }
        if (byVersion.size == 1) {
            return MatchResult.Match(byVersion.single(), "release + version tie-break")
        }
        val pool = if (byVersion.isNotEmpty()) byVersion else candidates
        val byModel = pool.filter { profile ->
            profile.models.any { token ->
                matchesModel(token, model) || matchesModel(token, device)
            }
        }
        if (byModel.size == 1) {
            return MatchResult.Match(byModel.single(), "release + model tie-break")
        }
        if (byModel.size > 1) {
            val verified = byModel.filter { it.verified }
            if (verified.size == 1) {
                return MatchResult.Match(verified.single(), "release + model + verified tie-break")
            }
            return MatchResult.Ambiguous(byModel, "release shared by several models; model did not disambiguate")
        }
        return MatchResult.Ambiguous(candidates, "release shared by several profiles; model/device did not match")
    }

    private fun matchesModel(token: String, value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        val t = token.trim().uppercase()
        val v = value.trim().uppercase()
        if (t.isEmpty()) return false
        return v == t || v.endsWith(t) || v.contains(t)
    }
}

object ProfileCatalogCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun decode(text: String): ProfileCatalog = json.decodeFromString(ProfileCatalog.serializer(), text)
    fun encode(catalog: ProfileCatalog): String = json.encodeToString(ProfileCatalog.serializer(), catalog)
}
