package dev.bots.weback.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.bots.weback.framework.TestOutcome
import dev.bots.weback.managers.InstalledManager
import dev.bots.weback.transport.ShizukuState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeBackComponentsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val manager = InstalledManager("me.weishu.kernelsu", "KernelSU", "1.0")

    private fun actionCard(
        canRun: Boolean = true,
        running: Boolean = false,
        verified: Boolean = true,
        shizukuState: ShizukuState = ShizukuState.GRANTED,
        managers: List<InstalledManager> = listOf(manager),
        profileId: String? = "S948USQS7BZL5",
        rootOutcome: TestOutcome = TestOutcome.UNKNOWN,
        rootLive: Boolean = false,
        onReboot: () -> Unit = {},
        onRequestPermission: () -> Unit = {},
        onRoot: () -> Unit = {},
    ) {
        rule.setContent {
            WeBackTheme {
                PrimaryActionCard(
                    nextStep = "Tap ROOT NOW and wait for the log.",
                    canRun = canRun,
                    running = running,
                    verified = verified,
                    rootLive = rootLive,
                    shizukuState = shizukuState,
                    managers = managers,
                    profileId = profileId,
                    rootOutcome = rootOutcome,
                    rootStage = "",
                    rebootMessage = "",
                    onReboot = onReboot,
                    onRequestPermission = onRequestPermission,
                    onRoot = onRoot,
                )
            }
        }
    }

    @Test
    fun parkedShowsRebootButton() {
        var rebooted = false
        actionCard(rootOutcome = TestOutcome.PARKED, onReboot = { rebooted = true })
        rule.onNodeWithText("Reboot phone").performClick()
        assertTrue(rebooted)
    }

    @Test
    fun notGrantedShowsPermissionButton() {
        var requested = false
        actionCard(shizukuState = ShizukuState.NOT_GRANTED, onRequestPermission = { requested = true })
        rule.onNodeWithText("Request Shizuku permission").performClick()
        assertTrue(requested)
    }

    @Test
    fun notRunningShowsStartHint() {
        actionCard(shizukuState = ShizukuState.NOT_RUNNING)
        rule.onNodeWithText("Start Shizuku first, then come back.").assertExists()
    }

    @Test
    fun noManagerShowsInstallHint() {
        actionCard(managers = emptyList())
        rule.onNodeWithText("Install KernelSU or OneSU manager first.").assertExists()
    }

    @Test
    fun noProfileShowsNoMatchHint() {
        actionCard(profileId = null)
        rule.onNodeWithText("No exact profile match. Do not run yet.").assertExists()
    }

    @Test
    fun verifiedReadyShowsRootNowEnabled() {
        var ran = false
        actionCard(verified = true, onRoot = { ran = true })
        rule.onNodeWithText("ROOT NOW").assertIsEnabled().performClick()
        assertTrue(ran)
    }

    @Test
    fun unverifiedReadyShowsTestRootNow() {
        actionCard(verified = false)
        rule.onNodeWithText("TEST ROOT NOW").assertIsEnabled()
    }

    @Test
    fun notReadyDisablesTestRootNow() {
        actionCard(canRun = false, verified = false)
        rule.onNodeWithText("TEST ROOT NOW").assertIsNotEnabled()
    }

    @Test
    fun runningDisablesButton() {
        actionCard(running = true)
        rule.onNodeWithText("Running...").assertIsNotEnabled()
    }

    @Test
    fun resultCardRootedShowsRootDone() {
        rule.setContent {
            WeBackTheme {
                ResultCard(
                    outcome = TestOutcome.ROOTED,
                    log = "ROOT DONE\nuid=0(root)\nmodule live\nselinux enforcing restored",
                    method = "99491",
                    model = "SM-S948U",
                    rootCheck = "",
                    rootChecking = false,
                    onVerifyRoot = {},
                    onShareLog = {},
                    onOpenLog = {},
                    onOpenDetails = {},
                )
            }
        }
        rule.onNodeWithText("Rooted. The exploit finished and root is active.").assertExists()
        rule.onNodeWithText("ROOTED").assertExists()
    }

    @Test
    fun resultCardParkedShowsRebootHint() {
        rule.setContent {
            WeBackTheme {
                ResultCard(
                    outcome = TestOutcome.PARKED,
                    log = "PARKED=1",
                    method = "99491",
                    model = "SM-S948U",
                    rootCheck = "",
                    rootChecking = false,
                    onVerifyRoot = {},
                    onShareLog = {},
                    onOpenLog = {},
                    onOpenDetails = {},
                )
            }
        }
        rule.onNodeWithText("PARKED=1. Reboot before another run.").assertExists()
    }

    @Test
    fun resultCardFailedShowsReason() {
        rule.setContent {
            WeBackTheme {
                ResultCard(
                    outcome = TestOutcome.FAILED,
                    log = "FAIL=ksu_chain",
                    method = "99491",
                    model = "SM-S948U",
                    rootCheck = "",
                    rootChecking = false,
                    onVerifyRoot = {},
                    onShareLog = {},
                    onOpenLog = {},
                    onOpenDetails = {},
                )
            }
        }
        rule.onNodeWithText("Failed. ksu_chain").assertExists()
    }

    @Test
    fun resultCardButtonsInvokeCallbacks() {
        var verify = false
        var share = false
        var copy = false
        var details = false
        rule.setContent {
            WeBackTheme {
                ResultCard(
                    outcome = TestOutcome.ROOTED,
                    log = "ROOT DONE",
                    method = "99491",
                    model = "SM-S948U",
                    rootCheck = "",
                    rootChecking = false,
                    onVerifyRoot = { verify = true },
                    onShareLog = { share = true },
                    onOpenLog = { copy = true },
                    onOpenDetails = { details = true },
                )
            }
        }
        rule.onNodeWithText("Verify root").performClick()
        rule.onNodeWithText("Share log").performClick()
        rule.onNodeWithText("Open log").performClick()
        rule.onNodeWithText("Open Details").performClick()
        assertTrue(verify)
        assertTrue(share)
        assertTrue(copy)
        assertTrue(details)
    }

    @Test
    fun resultCardCheckingDisablesVerify() {
        rule.setContent {
            WeBackTheme {
                ResultCard(
                    outcome = TestOutcome.ROOTED,
                    log = "ROOT DONE",
                    method = "99491",
                    model = "SM-S948U",
                    rootCheck = "",
                    rootChecking = true,
                    onVerifyRoot = {},
                    onShareLog = {},
                    onOpenLog = {},
                    onOpenDetails = {},
                )
            }
        }
        rule.onNodeWithText("Checking...").assertIsNotEnabled()
    }

    @Test
    fun resultCardCheckingShowsRunningStatus() {
        rule.setContent {
            WeBackTheme {
                ResultCard(
                    outcome = TestOutcome.ROOTED,
                    log = "ROOT DONE",
                    method = "99491",
                    model = "SM-S948U",
                    rootCheck = "",
                    rootChecking = true,
                    onVerifyRoot = {},
                    onShareLog = {},
                    onOpenLog = {},
                    onOpenDetails = {},
                )
            }
        }
        rule.onNodeWithText("running su -c id ...").assertExists()
    }

    @Test
    fun resultCardRootCheckOkShowsResult() {
        rule.setContent {
            WeBackTheme {
                ResultCard(
                    outcome = TestOutcome.ROOTED,
                    log = "ROOT DONE",
                    method = "99491",
                    model = "SM-S948U",
                    rootCheck = "uid=0(root) gid=0(root) context=u:r:ksu:s0",
                    rootChecking = false,
                    onVerifyRoot = {},
                    onShareLog = {},
                    onOpenLog = {},
                    onOpenDetails = {},
                )
            }
        }
        rule.onAllNodesWithText("uid=0(root) gid=0(root) context=u:r:ksu:s0")[0].assertExists()
    }

    @Test
    fun resultCardRootCheckFailShowsResult() {
        rule.setContent {
            WeBackTheme {
                ResultCard(
                    outcome = TestOutcome.ROOTED,
                    log = "ROOT DONE",
                    method = "99491",
                    model = "SM-S948U",
                    rootCheck = "exit 1: su not found",
                    rootChecking = false,
                    onVerifyRoot = {},
                    onShareLog = {},
                    onOpenLog = {},
                    onOpenDetails = {},
                )
            }
        }
        rule.onNodeWithText("exit 1: su not found").assertExists()
    }

    @Test
    fun runConfirmDialogCancelAndAccept() {
        var confirmed = false
        var dismissed = false
        rule.setContent {
            WeBackTheme {
                RunConfirmDialog(
                    deviceModel = "SM-S948U",
                    method = "99491",
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }
        rule.onNodeWithText("Before you root").assertExists()
        rule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
        rule.onNodeWithText("I accept and run now").performClick()
        assertTrue(confirmed)
    }

    @Test
    fun logDialogShowsLogAndCloses() {
        var dismissed = false
        rule.setContent {
            WeBackTheme {
                LogDialog(log = "ROOT DONE\nuid=0(root)", onDismiss = { dismissed = true })
            }
        }
        rule.onNodeWithText("Log").assertExists()
        rule.onNodeWithText("ROOT DONE\nuid=0(root)").assertExists()
        rule.onNodeWithText("Close").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun copyLogWritesClipboard() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        copyLog(context, "ROOT DONE\nuid=0(root)")
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("ROOT DONE\nuid=0(root)", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
    }
}
