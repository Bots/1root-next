package dev.bots.weback.core

import kotlinx.serialization.Serializable

enum class RunState {
    IDLE, PRECHECK, DEPLOY, RUNNING, ROOTED, PARKED, FAILED, CLEANED
}

@Serializable
data class RunJournalEntry(
    val bootId: String,
    val profileId: String,
    val method: String,
    val state: RunState,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val reason: String? = null,
)

sealed interface StartDecision {
    data object Allowed : StartDecision
    data class RefusedParked(val reason: String) : StartDecision
    data class RefusedSameBoot(val reason: String) : StartDecision
}

object RunPolicy {

    /** One victim per boot: a same-boot attempt after PARKED or any terminal state is refused. */
    fun canStart(journal: RunJournalEntry?, currentBootId: String): StartDecision {
        if (journal == null) return StartDecision.Allowed
        if (journal.bootId != currentBootId) return StartDecision.Allowed
        return when (journal.state) {
            RunState.PARKED -> StartDecision.RefusedParked(
                "same boot holds a parked zombie; reboot before another attempt"
            )
            RunState.RUNNING -> StartDecision.RefusedSameBoot("an attempt is already running in this boot")
            RunState.ROOTED -> StartDecision.RefusedSameBoot("root is already active in this boot")
            RunState.FAILED -> StartDecision.RefusedSameBoot("one victim per boot; reboot before retrying")
            RunState.CLEANED -> StartDecision.Allowed
            RunState.IDLE, RunState.PRECHECK, RunState.DEPLOY -> StartDecision.Allowed
        }
    }

    /** Clean must never touch a parked launcher holding a stale zombie. */
    fun canClean(journal: RunJournalEntry?, currentBootId: String): Boolean {
        if (journal == null) return true
        if (journal.bootId != currentBootId) return true
        return journal.state != RunState.PARKED && journal.state != RunState.RUNNING
    }

    /** Safe fallback only when the previous attempt is not PARKED. */
    fun canFallback(previous: RunJournalEntry?, currentBootId: String, nextMethod: String): Boolean {
        if (previous == null) return false
        if (previous.method == nextMethod) return false
        if (previous.bootId == currentBootId && previous.state == RunState.PARKED) return false
        return true
    }

    fun transition(from: RunState, to: RunState): Boolean = when (from) {
        RunState.IDLE -> to == RunState.PRECHECK
        RunState.PRECHECK -> to == RunState.DEPLOY || to == RunState.FAILED
        RunState.DEPLOY -> to == RunState.RUNNING || to == RunState.FAILED
        RunState.RUNNING -> to == RunState.ROOTED || to == RunState.PARKED || to == RunState.FAILED
        RunState.ROOTED -> to == RunState.CLEANED
        RunState.PARKED -> to == RunState.CLEANED
        RunState.FAILED -> to == RunState.CLEANED
        RunState.CLEANED -> to == RunState.IDLE || to == RunState.PRECHECK
    }
}
