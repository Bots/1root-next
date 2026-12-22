package dev.bots.weback.framework

object VerificationPolicy {
    fun canPromote(records: List<TestRecord>): Boolean {
        if (records.isEmpty()) return false
        val rooted = records.any { it.outcome == TestOutcome.ROOTED }
        val latest = records.maxByOrNull { it.timestamp }?.outcome
        return rooted && latest == TestOutcome.ROOTED
    }

    fun reason(records: List<TestRecord>): String = when {
        records.isEmpty() -> "no records"
        records.none { it.outcome == TestOutcome.ROOTED } -> "no rooted run"
        records.maxByOrNull { it.timestamp }?.outcome != TestOutcome.ROOTED ->
            "latest run is not rooted"
        else -> "latest run rooted; needs manual confirmation"
    }
}
