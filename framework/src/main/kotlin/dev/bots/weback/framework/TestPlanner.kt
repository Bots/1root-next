package dev.bots.weback.framework

data class PlannedRun(
    val method: MethodSpec,
    val reason: String,
    val requiresFreshBoot: Boolean = true,
)

object TestPlanner {
    fun plan(
        profileMethods: List<String>,
        verifiedMethods: List<String>,
        preferred: String? = null,
        catalog: MethodCatalog = MethodRegistry.catalog,
    ): List<PlannedRun> {
        val available = profileMethods.filter { catalog.byId(it) != null }
        val primary = verifiedMethods.firstOrNull { it in available }
            ?: preferred?.takeIf { it in available }
            ?: available.firstOrNull()
        val ordered = listOfNotNull(primary) + available.filter { it != primary }
        return ordered.mapIndexed { index, id ->
            val spec = catalog.byId(id)!!
            PlannedRun(
                method = spec,
                reason = if (index == 0) "primary" else "fallback after clean FAIL and reboot",
                requiresFreshBoot = index > 0,
            )
        }
    }
}
