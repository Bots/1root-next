package dev.bots.weback.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PrecheckTest {

    private val good = PrecheckFacts(
        kernelRelease = "6.12.69-android16-6-p84ec37b-abogkiS948USQS7BZL5-4k",
        model = "SM-S948U",
        sdk = 37,
        vendorOs = "8.0",
        tracefs = true,
        tracingOn = true,
        slabinfoReadable = true,
        selinuxEnforcing = true,
        bootId = "boot-1",
        managerInstalled = true,
        shizukuGranted = true,
    )

    @Test
    fun allGoodPasses() {
        val report = PrecheckEvaluator.evaluate(good)
        assertTrue(report.ok)
        assertEquals(emptyList(), report.issues)
    }

    @Test
    fun missingEnvironmentIsReported() {
        val report = PrecheckEvaluator.evaluate(
            good.copy(
                sdk = 29,
                tracefs = false,
                tracingOn = false,
                slabinfoReadable = false,
                selinuxEnforcing = false,
                bootId = null,
                managerInstalled = false,
                shizukuGranted = false,
            )
        )
        assertFalse(report.ok)
        assertEquals(
            listOf(
                "Android SDK < 30",
                "tracefs not mounted",
                "tracing_on is not 1",
                "/proc/slabinfo not readable",
                "SELinux is not enforcing",
                "boot_id missing",
                "KernelSU-family manager not installed",
                "Shizuku shell permission not granted",
            ),
            report.issues,
        )
    }

    @Test
    fun blankKernelReleaseIsReported() {
        val report = PrecheckEvaluator.evaluate(good.copy(kernelRelease = " "))
        assertFalse(report.ok)
        assertTrue(report.issues.contains("kernel release unknown"))
    }
}
