package dev.bots.weback.core

data class EngineEnvRequest(
    val profile: Profile,
    val method: ExploitMethod,
    val managerPackage: String,
    val appId: String,
    val libPath: String,
)

object EngineEnv {

    fun build(request: EngineEnvRequest): Map<String, String> = mapOf(
        "CVE_EXPLOIT_MODE" to request.method.id,
        "CVE98260_RELEASE" to request.profile.release,
        "CVE_KSU_MANAGER" to request.managerPackage,
        "CVE_KSU_APPID" to request.appId,
        "CVE_KSU_LIB" to request.libPath,
    )
}
