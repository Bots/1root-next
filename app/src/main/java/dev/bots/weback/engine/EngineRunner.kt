package dev.bots.weback.engine

import dev.bots.weback.core.EngineEvent
import dev.bots.weback.core.EngineProtocol
import dev.bots.weback.transport.ShellTransport

data class EngineRunResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val events: List<EngineEvent>,
)

object EngineRunner {

    fun run(
        transport: ShellTransport,
        command: String,
        env: Map<String, String>,
        timeoutMs: Long = 120_000L,
    ): EngineRunResult {
        val envPrefix = env.entries.joinToString(" ") { (key, value) ->
            "$key=${shellQuote(value)}"
        }
        val fullCommand = if (envPrefix.isEmpty()) command else "env $envPrefix $command"
        val result = transport.exec(fullCommand, timeoutMs)
        val events = result.stdout
            .lineSequence()
            .filter { it.isNotBlank() }
            .map { EngineProtocol.parse(it) }
            .toList()
        return EngineRunResult(result.exitCode, result.stdout, result.stderr, events)
    }

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"
}
