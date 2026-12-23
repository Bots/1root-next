package dev.bots.weback.core

import kotlin.test.Test
import kotlin.test.assertEquals

class EngineEnvTest {

    private val profile = Profile(
        id = "S948USQS7BZL5",
        release = "6.12.69-android16-6-p84ec37b-abogkiS948USQS7BZL5-4k",
        methods = listOf("98260", "99491"),
    )

    @Test
    fun builds98260Environment() {
        val env = EngineEnv.build(
            EngineEnvRequest(
                profile = profile,
                method = ExploitMethod.U98260,
                managerPackage = "me.weishu.kernelsu",
                appId = "dev.bots.weback",
                libPath = "/data/local/tmp/weback/libmagicroot.so",
            )
        )
        assertEquals("98260", env["CVE_EXPLOIT_MODE"])
        assertEquals(profile.release, env["CVE98260_RELEASE"])
        assertEquals("me.weishu.kernelsu", env["CVE_KSU_MANAGER"])
        assertEquals("dev.bots.weback", env["CVE_KSU_APPID"])
        assertEquals("/data/local/tmp/weback/libmagicroot.so", env["CVE_KSU_LIB"])
    }

    @Test
    fun builds99491Environment() {
        val env = EngineEnv.build(
            EngineEnvRequest(
                profile = profile,
                method = ExploitMethod.U99491,
                managerPackage = "com.rifsxd.ksunext",
                appId = "dev.bots.weback",
                libPath = "/data/local/tmp/weback/99491_engine",
            )
        )
        assertEquals("99491", env["CVE_EXPLOIT_MODE"])
        assertEquals("com.rifsxd.ksunext", env["CVE_KSU_MANAGER"])
    }
}
