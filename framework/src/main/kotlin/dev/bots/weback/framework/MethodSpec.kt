package dev.bots.weback.framework

import kotlinx.serialization.Serializable

@Serializable
data class MethodSpec(
    val id: String,
    val label: String,
    val cve: String? = null,
    val poc: String? = null,
    val runner: String,
    val requiresProfile: Boolean = true,
    val requiresSyms: Boolean = true,
    val requiresModule: Boolean = false,
    val moduleName: String? = null,
    val notes: String = "",
)

object MethodRegistry {
    val methods: List<MethodSpec> = listOf(
        MethodSpec(
            id = "98260",
            label = "POSIX CPU timer UAF",
            cve = "CVE-2026-98260",
            poc = "poc_98260",
            runner = "run.sh",
            requiresProfile = true,
            requiresSyms = true,
            requiresModule = true,
            moduleName = "ksu-ko",
            notes = "Generic kernel path. More likely to park a zombie or panic.",
        ),
        MethodSpec(
            id = "99491",
            label = "Wacom HID UAF",
            cve = "CVE-2026-99491",
            poc = "poc_99491",
            runner = "run.sh",
            requiresProfile = true,
            requiresSyms = true,
            requiresModule = true,
            moduleName = "99491_ksu_module.bin",
            notes = "Wacom HID path. Preferred when a profile lists it.",
        ),
    )

    val catalog: MethodCatalog = MethodCatalog(methods)

    fun byId(id: String): MethodSpec? = catalog.byId(id)

    fun ids(): List<String> = catalog.ids()

    fun register(spec: MethodSpec): List<MethodSpec> = methods + spec
}
