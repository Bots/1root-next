package dev.bots.weback.core

data class PrecheckFacts(
    val kernelRelease: String,
    val model: String,
    val sdk: Int?,
    val vendorOs: String?,
    val tracefs: Boolean,
    val tracingOn: Boolean,
    val slabinfoReadable: Boolean,
    val selinuxEnforcing: Boolean,
    val bootId: String?,
    val managerInstalled: Boolean,
    val shizukuGranted: Boolean,
)

data class PrecheckReport(
    val ok: Boolean,
    val issues: List<String>,
)

object PrecheckEvaluator {

    fun evaluate(facts: PrecheckFacts): PrecheckReport {
        val issues = mutableListOf<String>()
        if (facts.kernelRelease.isBlank()) issues += "kernel release unknown"
        if (facts.sdk == null || facts.sdk < 30) issues += "Android SDK < 30"
        if (!facts.tracefs) issues += "tracefs not mounted"
        if (!facts.tracingOn) issues += "tracing_on is not 1"
        if (!facts.slabinfoReadable) issues += "/proc/slabinfo not readable"
        if (!facts.selinuxEnforcing) issues += "SELinux is not enforcing"
        if (facts.bootId.isNullOrBlank()) issues += "boot_id missing"
        if (!facts.managerInstalled) issues += "KernelSU-family manager not installed"
        if (!facts.shizukuGranted) issues += "Shizuku shell permission not granted"
        return PrecheckReport(issues.isEmpty(), issues)
    }
}
