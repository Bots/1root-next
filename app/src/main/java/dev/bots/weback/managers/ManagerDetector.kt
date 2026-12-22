package dev.bots.weback.managers

import android.content.Context

data class InstalledManager(
    val packageName: String,
    val label: String,
    val version: String,
)

object ManagerDetector {

    private val known = listOf(
        "me.weishu.kernelsu" to "KernelSU",
        "com.derq31.kernelsu" to "KernelSU (derq31)",
        "com.rifsxd.ksunext" to "KernelSU Next",
        "com.kowx712.kernelsu" to "KernelSU (kowx712)",
        "com.sukisu.ultra" to "SukiSU Ultra",
        "com.resukisu.resukisu" to "ReSukiSU",
        "com.king.kernelsu" to "KernelSU (king)",
        "com.dark.ksu.manager" to "KernelSU (dark)",
    )

    fun installed(context: Context): List<InstalledManager> = known.mapNotNull { (pkg, label) ->
        runCatching { context.packageManager.getPackageInfo(pkg, 0) }.getOrNull()?.let { info ->
            InstalledManager(pkg, label, info.versionName ?: "?")
        }
    }
}
