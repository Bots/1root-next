package dev.bots.weback.engine

import android.content.Context
import dev.bots.weback.managers.ManagerDetector
import dev.bots.weback.managers.SuManagers
import dev.bots.weback.transport.ShellTransport

object RootRunner {
    const val WORK = "/data/local/tmp/weback"

    fun deployAndRun(
        context: Context,
        transport: ShellTransport,
        method: String = "99491",
        runner: String = "run.sh",
        mode: String = method,
        onStage: (String) -> Unit = {},
    ): String {
        onStage("Deploying assets...")
        val apk = context.applicationInfo.sourceDir
        val deploy = transport.exec(
            "mkdir -p $WORK && unzip -o '$apk' 'assets/*' -d $WORK >/dev/null 2>&1 && " +
                "chmod 755 $WORK/assets/*.sh $WORK/assets/99491_engine $WORK/assets/magicroot " +
                "$WORK/assets/uid0 $WORK/assets/libmagicroot.so && echo OK || echo FAIL",
            60_000,
        )
        if (deploy.stdout.trim() != "OK") return "deploy failed: ${deploy.stderr}"
        val manager = ManagerDetector.installed(context).firstOrNull()?.packageName
        val env = buildString {
            if (manager != null) {
                append("CVE_KSU_MANAGER='$manager' ")
                SuManagers.uid(context, manager)?.rem(100000)?.let {
                    append("CVE_KSU_MANAGER_APPID='$it' ")
                }
                SuManagers.ksudLib(context, manager)?.let {
                    append("CVE_KSU_MANAGER_LIB='$it' ")
                }
            }
        }
        onStage("Running exploit and KernelSU endgame...")
        val result = transport.exec(
            "${env}CVE_EXPLOIT_MODE='$mode' sh $WORK/assets/$runner",
            180_000,
        )
        onStage("Checking result...")
        return result.stdout + result.stderr
    }
}
