package dev.bots.weback.transport

import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class LocalShellTransport : ShellTransport {

    override fun available(): Boolean = true

    override fun exec(command: String, timeoutMs: Long): ShellResult {
        val process = runCatching {
            ProcessBuilder("sh", "-c", command).start()
        }.getOrElse { return ShellResult(-1, "", "exec failed: $it") }
        val out = StringBuilder()
        val err = StringBuilder()
        val outThread = thread(isDaemon = true) {
            runCatching {
                process.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    reader.forEachLine { out.append(it).append('\n') }
                }
            }
        }
        val errThread = thread(isDaemon = true) {
            runCatching {
                process.errorStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    reader.forEachLine { err.append(it).append('\n') }
                }
            }
        }
        val exited = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        if (!exited) process.destroy()
        outThread.join(1_000)
        errThread.join(1_000)
        return ShellResult(
            exitCode = if (exited) process.exitValue() else -1,
            stdout = out.toString(),
            stderr = err.toString(),
            timedOut = !exited,
        )
    }
}
