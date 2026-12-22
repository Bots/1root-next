package dev.bots.rootnext.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RunPolicyTest {

    private val boot = "boot-1"

    private fun entry(state: RunState, bootId: String = boot, method: String = "98260") =
        RunJournalEntry(
            bootId = bootId,
            profileId = "S948BXXU7ZZLF",
            method = method,
            state = state,
            startedAt = 1L,
        )

    @Test
    fun noJournalAllowsStart() {
        assertIs<StartDecision.Allowed>(RunPolicy.canStart(null, boot))
    }

    @Test
    fun parkedSameBootRefusesStart() {
        val decision = RunPolicy.canStart(entry(RunState.PARKED), boot)
        assertIs<StartDecision.RefusedParked>(decision)
    }

    @Test
    fun failedSameBootRefusesStart() {
        val decision = RunPolicy.canStart(entry(RunState.FAILED), boot)
        assertIs<StartDecision.RefusedSameBoot>(decision)
    }

    @Test
    fun rootedSameBootRefusesStart() {
        assertIs<StartDecision.RefusedSameBoot>(RunPolicy.canStart(entry(RunState.ROOTED), boot))
    }

    @Test
    fun newBootAllowsStart() {
        assertIs<StartDecision.Allowed>(RunPolicy.canStart(entry(RunState.PARKED, "boot-0"), boot))
    }

    @Test
    fun cleanRefusedWhileParkedOrRunning() {
        assertFalse(RunPolicy.canClean(entry(RunState.PARKED), boot))
        assertFalse(RunPolicy.canClean(entry(RunState.RUNNING), boot))
        assertTrue(RunPolicy.canClean(entry(RunState.ROOTED), boot))
        assertTrue(RunPolicy.canClean(entry(RunState.PARKED, "boot-0"), boot))
    }

    @Test
    fun fallbackRefusedAfterParkedSameBoot() {
        assertFalse(RunPolicy.canFallback(entry(RunState.PARKED), boot, "99491"))
        assertTrue(RunPolicy.canFallback(entry(RunState.FAILED), boot, "99491"))
        assertFalse(RunPolicy.canFallback(entry(RunState.FAILED), boot, "98260"))
        assertFalse(RunPolicy.canFallback(null, boot, "99491"))
    }

    @Test
    fun transitions() {
        assertTrue(RunPolicy.transition(RunState.IDLE, RunState.PRECHECK))
        assertTrue(RunPolicy.transition(RunState.RUNNING, RunState.PARKED))
        assertFalse(RunPolicy.transition(RunState.IDLE, RunState.RUNNING))
        assertFalse(RunPolicy.transition(RunState.PARKED, RunState.RUNNING))
    }
}
