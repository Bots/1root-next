package dev.bots.weback.engine

import android.content.Context
import dev.bots.weback.core.PrecheckFacts
import dev.bots.weback.managers.ManagerDetector
import dev.bots.weback.transport.ShizukuGate
import dev.bots.weback.transport.ShizukuState
import dev.bots.weback.transport.ShellTransport

object PrecheckReader {

    fun read(transport: ShellTransport, context: Context): PrecheckFacts {
        val release = transport.exec("uname -r").stdout.trim()
        val model = transport.exec("getprop ro.product.model").stdout.trim()
        val sdk = transport.exec("getprop ro.build.version.sdk").stdout.trim().toIntOrNull()
        // Optional vendor OS version (for example OneUI on Samsung builds); empty elsewhere.
        val vendorOs = transport.exec("getprop ro.build.version.oneui").stdout.trim().ifEmpty { null }
        val tracefs = transport.exec(
            "test -d /sys/kernel/tracing -o -d /sys/kernel/debug/tracing && echo 1 || echo 0"
        ).stdout.trim() == "1"
        val tracingOn = transport.exec(
            "for d in /sys/kernel/tracing /sys/kernel/debug/tracing; do " +
                "[ -r \"\$d/tracing_on\" ] && cat \"\$d/tracing_on\" && exit 0; done; echo 0"
        ).stdout.trim() == "1"
        val slabinfo = transport.exec("test -r /proc/slabinfo && echo 1 || echo 0").stdout.trim() == "1"
        val enforcing = transport.exec("getenforce").stdout.trim().equals("Enforcing", ignoreCase = true)
        val bootId = transport.exec("cat /proc/sys/kernel/random/boot_id").stdout.trim().ifEmpty { null }
        val manager = ManagerDetector.installed(context).isNotEmpty()
        val shizuku = ShizukuGate.state() == ShizukuState.GRANTED
        return PrecheckFacts(
            kernelRelease = release,
            model = model,
            sdk = sdk,
            vendorOs = vendorOs,
            tracefs = tracefs,
            tracingOn = tracingOn,
            slabinfoReadable = slabinfo,
            selinuxEnforcing = enforcing,
            bootId = bootId,
            managerInstalled = manager,
            shizukuGranted = shizuku,
        )
    }
}
