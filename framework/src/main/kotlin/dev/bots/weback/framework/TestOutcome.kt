package dev.bots.weback.framework

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class TestOutcome(val id: String) {
    @SerialName("rooted") ROOTED("rooted"),
    @SerialName("parked") PARKED("parked"),
    @SerialName("failed") FAILED("failed"),
    @SerialName("unknown") UNKNOWN("unknown");

    companion object {
        fun fromId(id: String): TestOutcome? = values().firstOrNull { it.id == id }
    }
}

object OutcomeClassifier {
    fun classify(log: String): TestOutcome = when {
        log.contains("PARKED=1") -> TestOutcome.PARKED
        log.contains("FAIL=") -> TestOutcome.FAILED
        log.lineSequence().any { it.trim() == "ROOT DONE" || it.trim() == "DONE" } -> TestOutcome.ROOTED
        else -> TestOutcome.UNKNOWN
    }

    fun failureReason(log: String): String? =
        log.lineSequence().firstOrNull { it.startsWith("FAIL=") }?.removePrefix("FAIL=")
}
