package dev.bots.weback.device

import android.os.Build
import dev.bots.weback.core.KernelInfoParser
import java.io.File

data class DeviceSnapshot(
    val model: String,
    val device: String,
    val android: String,
    val sdk: Int,
    val kernelRelease: String,
    val kernelVersion: String?,
    val fingerprint: String,
)

object DeviceSnapshotReader {

    fun read(): DeviceSnapshot {
        val procVersion = runCatching { File("/proc/version").readText() }.getOrDefault("")
        val parsed = KernelInfoParser.parseProcVersion(procVersion)
        val release = parsed?.release
            ?: System.getProperty("os.version")
            ?: exec("uname -r")
            ?: "unknown"
        val version = parsed?.version ?: exec("uname -v")
        return DeviceSnapshot(
            model = Build.MODEL,
            device = Build.DEVICE,
            android = Build.VERSION.RELEASE,
            sdk = Build.VERSION.SDK_INT,
            kernelRelease = release,
            kernelVersion = version,
            fingerprint = Build.FINGERPRINT,
        )
    }

    private fun exec(command: String): String? = runCatching {
        val process = Runtime.getRuntime().exec(command)
        val text = process.inputStream.bufferedReader().use { it.readText().trim() }
        process.waitFor()
        text.ifEmpty { null }
    }.getOrNull()
}
