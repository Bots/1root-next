package dev.bots.weback.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.bots.weback.core.MatchResult
import dev.bots.weback.core.ProfileCatalogCodec
import dev.bots.weback.core.ProfileMatcher
import dev.bots.weback.device.DeviceSnapshotReader
import dev.bots.weback.engine.RootRunner
import dev.bots.weback.managers.ManagerDetector
import dev.bots.weback.transport.ShizukuGate
import dev.bots.weback.transport.ShizukuState
import dev.bots.weback.transport.ShizukuTransport
import rikka.shizuku.Shizuku

private val DarkScheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF7CFFB2),
    background = androidx.compose.ui.graphics.Color(0xFF121212),
    surface = androidx.compose.ui.graphics.Color(0xFF1B1B1B),
)

private val LightScheme = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF1F6F4A),
)

@Composable
fun WeBackTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkScheme else LightScheme,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeBackApp() {
    val context = LocalContext.current
    val device = remember { DeviceSnapshotReader.read() }
    val catalog = remember {
        runCatching {
            context.assets.open("profiles.json").bufferedReader().use { it.readText() }
                .let(ProfileCatalogCodec::decode)
        }.getOrNull()
    }
    val match = remember(catalog, device) {
        catalog?.let {
            ProfileMatcher(it).match(
                device.kernelRelease,
                device.model,
                device.device,
                device.kernelVersion,
            )
        }
    }
    val rootMethod = when (match) {
        is MatchResult.Match -> match.profile.verifiedMethods.firstOrNull()
            ?: if ("99491" in match.profile.methods) "99491"
            else match.profile.methods.firstOrNull() ?: "99491"
        else -> "99491"
    }
    val managers = remember { ManagerDetector.installed(context) }
    var shizukuState by remember { mutableStateOf(ShizukuGate.state()) }
    var rootRunning by remember { mutableStateOf(false) }
    var rootLog by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val listener = Shizuku.OnRequestPermissionResultListener { _, _ ->
            shizukuState = ShizukuGate.state()
        }
        Shizuku.addRequestPermissionResultListener(listener)
        onDispose { Shizuku.removeRequestPermissionResultListener(listener) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("WeBack") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InfoCard("Device") {
                KeyValue("Model", device.model)
                KeyValue("Device", device.device)
                KeyValue("Android", "${device.android} (SDK ${device.sdk})")
                KeyValue("Kernel release", device.kernelRelease)
                KeyValue("Kernel version", device.kernelVersion ?: "unknown")
                KeyValue("Fingerprint", device.fingerprint)
            }
            InfoCard("Profile match") {
                when (match) {
                    null -> KeyValue("Catalog", "[!!] asset missing")
                    is MatchResult.Match -> {
                        KeyValue("Profile", match.profile.id)
                        KeyValue("Family", match.profile.family ?: "?")
                        KeyValue("Methods", match.profile.methods.joinToString(","))
                        KeyValue(
                            "Verified",
                            match.profile.verifiedMethods.joinToString(",").ifEmpty { "none" },
                        )
                        KeyValue("Reason", match.reason)
                        match.profile.note?.let { KeyValue("Note", it) }
                    }
                    is MatchResult.Ambiguous -> KeyValue(
                        "Profile",
                        "[!] ambiguous (${match.candidates.size} candidates)",
                    )
                    is MatchResult.NoMatch -> KeyValue("Profile", "[!!] ${match.reason}")
                }
            }
            InfoCard("Environment") {
                KeyValue(
                    "Shizuku",
                    when (shizukuState) {
                        ShizukuState.NOT_RUNNING -> "[!!] not running"
                        ShizukuState.NOT_GRANTED -> "[!] permission not granted"
                        ShizukuState.GRANTED -> "[OK] granted"
                    },
                )
                KeyValue(
                    "KernelSU manager",
                    managers.joinToString(", ") { "${it.label} ${it.version}" }.ifEmpty { "not installed" },
                )
                if (shizukuState == ShizukuState.NOT_GRANTED) {
                    Spacer(Modifier.height(4.dp))
                    Button(onClick = {
                        ShizukuGate.requestPermission()
                        shizukuState = ShizukuGate.state()
                    }) {
                        Text("Request Shizuku permission")
                    }
                }
            }
            InfoCard("Root") {
                KeyValue("Method", rootMethod)
                Button(
                    enabled = !rootRunning,
                    onClick = {
                        val state = ShizukuGate.state()
                        shizukuState = state
                        when (state) {
                            ShizukuState.NOT_RUNNING -> {
                                rootLog = "Shizuku is not running. Start Shizuku first, then tap ROOT again."
                            }
                            ShizukuState.NOT_GRANTED -> {
                                ShizukuGate.requestPermission()
                                shizukuState = ShizukuGate.state()
                                rootLog = "Shizuku permission requested. Grant it, then tap ROOT again."
                            }
                            ShizukuState.GRANTED -> {
                                rootRunning = true
                                rootLog = "deploying and running $rootMethod..."
                                Thread {
                                    rootLog = runCatching {
                                        RootRunner.deployAndRun(context, ShizukuTransport(), rootMethod)
                                    }.getOrElse { "error: $it" }
                                    rootRunning = false
                                }.start()
                            }
                        }
                    },
                ) {
                    Text(if (rootRunning) "Running..." else "ROOT ($rootMethod)")
                }
                if (rootLog.isNotEmpty()) {
                    Text(rootLog, style = MaterialTheme.typography.bodySmall)
                }
            }
            InfoCard("Safety") {
                Text(
                    "Dual-use research tool. Run only on devices you own or have permission " +
                        "to test. One victim per boot; PARKED=1 means reboot before another " +
                        "attempt. Root is not persistent across reboot.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun KeyValue(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}
