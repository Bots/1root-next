package dev.bots.weback.managers

import android.content.Context
import java.io.File
import java.util.zip.ZipFile

object SuManagers {

    fun installed(context: Context): List<InstalledManager> =
        ManagerDetector.installed(context).filter { hasLibKsud(context, it.packageName) }

    fun hasLibKsud(context: Context, packageName: String): Boolean {
        val info = runCatching { context.packageManager.getApplicationInfo(packageName, 0) }.getOrNull()
            ?: return false
        val native = info.nativeLibraryDir?.let { File(it, "libksud.so").isFile } ?: false
        val apk = info.sourceDir?.let { path ->
            runCatching {
                ZipFile(path).use { zip ->
                    zip.entries().asSequence().any { it.name.endsWith("libksud.so") }
                }
            }.getOrDefault(false)
        } ?: false
        return native || apk
    }
}
