package dev.bots.rootnext.core

enum class LogLevel {
    INFO, SUCCESS, WARN, DANGER, MUTED
}

data class LogEntry(
    val id: Long,
    val time: String,
    val message: String,
    val level: LogLevel,
)

sealed interface EngineEvent {
    data object Done : EngineEvent
    data object Parked : EngineEvent
    data class Failed(val reason: String) : EngineEvent
    data class Progress(val message: String) : EngineEvent
    data class Line(val message: String) : EngineEvent
}

object EngineProtocol {

    fun parse(line: String): EngineEvent {
        val trimmed = line.trim()
        return when {
            trimmed == "DONE" || trimmed == "ROOT DONE" -> EngineEvent.Done
            trimmed == "PARKED=1" -> EngineEvent.Parked
            trimmed.startsWith("FAIL=") -> EngineEvent.Failed(trimmed.removePrefix("FAIL="))
            trimmed == "ROOT FAIL" -> EngineEvent.Failed("run reported FAIL")
            trimmed == "KSU_CHAIN_OK" -> EngineEvent.Progress("KernelSU chain ok")
            trimmed == "KSU_CHAIN_HELD" -> EngineEvent.Progress("launcher parked (held zombie)")
            trimmed == "KSU_CHAIN_FAIL" -> EngineEvent.Failed("ksu_chain")
            trimmed.startsWith("ROOT_STAGE_OK") -> EngineEvent.Progress("root stage installed")
            else -> EngineEvent.Line(line)
        }
    }

    fun classify(line: String): LogLevel {
        val upper = line.uppercase()
        return when {
            upper.contains("FAIL") || upper.contains("ERROR") || upper.contains("DENIED") ||
                upper.contains("MISSING") -> LogLevel.DANGER
            upper.contains("PARKED") || upper.contains("WARN") || upper.contains("PANIC") ||
                upper.contains("ACTION REQUIRED") -> LogLevel.WARN
            upper.contains("DONE") || upper.contains("COMPLETE") || upper.contains("GRANTED") ||
                upper.contains("READY") || upper.contains("ROOT_STAGE_OK") -> LogLevel.SUCCESS
            else -> LogLevel.INFO
        }
    }
}
