package dev.bots.weback.framework

object RootFramework {
    fun plan(
        profileMethods: List<String>,
        verifiedMethods: List<String>,
        preferred: String? = null,
        catalog: MethodCatalog = MethodRegistry.catalog,
    ): List<PlannedRun> = TestPlanner.plan(profileMethods, verifiedMethods, preferred, catalog)

    fun preflight(target: DeviceTarget, method: MethodSpec): List<String> =
        Preflight.check(target, method)

    fun classify(log: String): TestOutcome = OutcomeClassifier.classify(log)

    fun canPromote(records: List<TestRecord>): Boolean =
        VerificationPolicy.canPromote(records)

    fun methods(): List<MethodSpec> = MethodRegistry.methods
}
