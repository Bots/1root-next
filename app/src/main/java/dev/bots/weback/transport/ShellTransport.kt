package dev.bots.weback.transport

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val timedOut: Boolean = false,
)

interface ShellTransport {
    fun available(): Boolean
    fun exec(command: String, timeoutMs: Long = 30_000L): ShellResult
}
