package dev.bots.weback.transport

import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import moe.shizuku.server.IRemoteProcess
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

enum class ShizukuState {
    NOT_RUNNING,
    NOT_GRANTED,
    GRANTED,
}

object ShizukuGate {
    const val REQUEST_CODE = 1001

    fun state(): ShizukuState = runCatching {
        if (!Shizuku.pingBinder()) {
            ShizukuState.NOT_RUNNING
        } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            ShizukuState.GRANTED
        } else {
            ShizukuState.NOT_GRANTED
        }
    }.getOrDefault(ShizukuState.NOT_RUNNING)

    fun requestPermission(): Boolean = runCatching {
        if (state() == ShizukuState.NOT_GRANTED) {
            Shizuku.requestPermission(REQUEST_CODE)
            true
        } else {
            false
        }
    }.getOrDefault(false)
}

class ShizukuTransport : ShellTransport {

    override fun available(): Boolean = ShizukuGate.state() == ShizukuState.GRANTED

    override fun exec(command: String, timeoutMs: Long): ShellResult {
        val binder = runCatching { Shizuku.getBinder() }.getOrNull()
            ?: return ShellResult(-1, "", "Shizuku binder unavailable")
        if (!binder.pingBinder()) return ShellResult(-1, "", "Shizuku binder dead")
        val service = IShizukuService.Stub.asInterface(ShizukuBinderWrapper(binder))
        val remote = runCatching {
            service.newProcess(
                arrayOf("sh", "-c", command),
                arrayOf(
                    "PATH=/system/bin:/system/xbin:/data/adb/ksu/bin",
                    "HOME=/data/local/tmp",
                    "TMPDIR=/data/local/tmp",
                ),
                "/data/local/tmp",
            )
        }.getOrNull() ?: return ShellResult(-1, "", "Shizuku refused to start a shell")
        val process = RemoteProcess(remote)
        val out = StringBuilder()
        val err = StringBuilder()
        val outThread = thread(name = "weback-stdout", isDaemon = true) {
            runCatching { process.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                reader.forEachLine { out.append(it).append('\n') }
            } }
        }
        val errThread = thread(name = "weback-stderr", isDaemon = true) {
            runCatching { process.errorStream.bufferedReader(Charsets.UTF_8).use { reader ->
                reader.forEachLine { err.append(it).append('\n') }
            } }
        }
        val exited = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        if (!exited) process.destroy()
        outThread.join(1_000)
        errThread.join(1_000)
        val code = if (exited) runCatching { process.exitValue() }.getOrDefault(0) else -1
        return ShellResult(code, out.toString(), err.toString(), !exited)
    }
}

private class RemoteProcess(private val remote: IRemoteProcess) : Process() {

    private val exitLatch = CountDownLatch(1)
    private val waiterStarted = AtomicBoolean(false)

    @Volatile
    private var exitCode: Int = 0

    @Volatile
    private var hasExit: Boolean = false

    @Volatile
    private var waitError: Throwable? = null

    private val stdin by lazy { ParcelFileDescriptor.AutoCloseOutputStream(remote.getOutputStream()) }
    private val stdout by lazy { ParcelFileDescriptor.AutoCloseInputStream(remote.getInputStream()) }
    private val stderr by lazy { ParcelFileDescriptor.AutoCloseInputStream(remote.getErrorStream()) }

    private fun ensureWaiter() {
        if (!waiterStarted.compareAndSet(false, true)) return
        thread(name = "weback-wait", isDaemon = true) {
            try {
                exitCode = remote.waitFor()
                hasExit = true
            } catch (t: Throwable) {
                waitError = t
            } finally {
                exitLatch.countDown()
            }
        }
    }

    override fun getOutputStream(): OutputStream = stdin

    override fun getInputStream(): InputStream = stdout

    override fun getErrorStream(): InputStream = stderr

    override fun waitFor(): Int {
        ensureWaiter()
        exitLatch.await()
        waitError?.let { throw RuntimeException("waitFor", it) }
        return exitCode
    }

    override fun waitFor(timeout: Long, unit: TimeUnit): Boolean {
        ensureWaiter()
        return exitLatch.await(timeout, unit)
    }

    override fun exitValue(): Int {
        if (hasExit) return exitCode
        return try {
            remote.exitValue().also {
                exitCode = it
                hasExit = true
            }
        } catch (_: Throwable) {
            throw IllegalThreadStateException("process has not exited")
        }
    }

    override fun destroy() {
        runCatching { remote.destroy() }
    }
}
