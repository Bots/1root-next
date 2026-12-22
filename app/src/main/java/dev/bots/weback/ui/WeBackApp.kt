package dev.bots.weback.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.bots.weback.core.LedgerEntry
import dev.bots.weback.core.MatchResult
import dev.bots.weback.core.ProfileCatalogCodec
import dev.bots.weback.core.ProfileMatcher
import dev.bots.weback.data.Ledger
import dev.bots.weback.device.DeviceSnapshotReader
import dev.bots.weback.engine.RootRunner
import dev.bots.weback.managers.ManagerDetector
import dev.bots.weback.transport.ShizukuGate
import dev.bots.weback.transport.ShizukuState
import dev.bots.weback.transport.ShizukuTransport
import rikka.shizuku.Shizuku

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF7CFFB2),
    onPrimary = Color(0xFF04130A),
    background = Color(0xFF0A0E12),
    surface = Color(0xFF111821),
    surfaceVariant = Color(0xFF1A2430),
    onSurface = Color(0xFFE8F1F8),
    onSurfaceVariant = Color(0xFF9FB3C8),
    error = Color(0xFFFF6B6B),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF1F6F4A),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F7F5),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE7EEE9),
    onSurface = Color(0xFF0B1B12),
    onSurfaceVariant = Color(0xFF4B5F55),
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
    val profileId = (match as? MatchResult.Match)?.profile?.id
    val ledger = remember { Ledger(context) }
    var ledgerEntries by remember { mutableStateOf(ledger.load()) }
    val verifiedHere = ledgerEntries.any {
        it.verified && it.model == device.model && it.kernelRelease == device.kernelRelease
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
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("WeBack", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (verifiedHere) "verified on this device" else "test ledger for other devices",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A0E12), Color(0xFF0D1620))
                    )
                )
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                HeroCard(
                    verified = verifiedHere,
                    model = device.model,
                    profileId = profileId,
                    method = rootMethod,
                )
                SectionCard("Device") {
                    KeyValue("Model", device.model)
                    KeyValue("Android", "${device.android} (SDK ${device.sdk})")
                    KeyValue("Kernel", device.kernelRelease, mono = true)
                }
                SectionCard("Profile") {
                    when (match) {
                        null -> KeyValue("Catalog", "asset missing")
                        is MatchResult.Match -> {
                            KeyValue("Profile", match.profile.id, mono = true)
                            KeyValue("Family", match.profile.family ?: "?")
                            KeyValue("Methods", match.profile.methods.joinToString(", "))
                            KeyValue(
                                "Reference verified",
                                match.profile.verifiedMethods.joinToString(", ").ifEmpty { "none" },
                            )
                            KeyValue(
                                "Status",
                                if (verifiedHere) "Verified on this device" else "Untested on this device",
                            )
                            match.profile.note?.let { KeyValue("Note", it) }
                        }
                        is MatchResult.Ambiguous -> KeyValue(
                            "Profile",
                            "ambiguous (${match.candidates.size} candidates)",
                        )
                        is MatchResult.NoMatch -> KeyValue("Profile", match.reason)
                    }
                }
                SectionCard("Environment") {
                    KeyValue(
                        "Shizuku",
                        when (shizukuState) {
                            ShizukuState.NOT_RUNNING -> "not running"
                            ShizukuState.NOT_GRANTED -> "permission not granted"
                            ShizukuState.GRANTED -> "granted"
                        },
                    )
                    KeyValue(
                        "KernelSU manager",
                        managers.joinToString(", ") { "${it.label} ${it.version}" }.ifEmpty { "not installed" },
                    )
                    if (shizukuState == ShizukuState.NOT_GRANTED) {
                        Spacer(Modifier.height(2.dp))
                        Button(
                            onClick = {
                                ShizukuGate.requestPermission()
                                shizukuState = ShizukuGate.state()
                            },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Request Shizuku permission")
                        }
                    }
                }
                SectionCard("Root") {
                    KeyValue("Method", rootMethod, mono = true)
                    Text(
                        if (verifiedHere) "Verified method on this device."
                        else "Experimental on this device. Run and record the outcome in the ledger.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        enabled = !rootRunning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (verifiedHere) MaterialTheme.colorScheme.primary
                            else Color(0xFFF5B74A),
                            contentColor = Color(0xFF04130A),
                        ),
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
                                        val log = runCatching {
                                            RootRunner.deployAndRun(context, ShizukuTransport(), rootMethod)
                                        }.getOrElse { "error: $it" }
                                        rootLog = log
                                        val outcome = outcomeOf(log)
                                        if (outcome != "unknown") {
                                            ledger.record(
                                                LedgerEntry(
                                                    model = device.model,
                                                    device = device.device,
                                                    kernelRelease = device.kernelRelease,
                                                    profileId = profileId,
                                                    method = rootMethod,
                                                    outcome = outcome,
                                                    verified = false,
                                                    timestamp = System.currentTimeMillis(),
                                                    note = log.lineSequence()
                                                        .firstOrNull { it.startsWith("FAIL=") }
                                                        ?.removePrefix("FAIL="),
                                                )
                                            )
                                            ledgerEntries = ledger.load()
                                        }
                                        rootRunning = false
                                    }.start()
                                }
                            }
                        },
                    ) {
                        Text(
                            if (rootRunning) "Running..."
                            else if (verifiedHere) "ROOT ($rootMethod)"
                            else "TEST ROOT ($rootMethod)",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (rootLog.isNotEmpty()) {
                        Text(
                            rootLog,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0B1118), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                        )
                    }
                }
                SectionCard("Ledger") {
                    Text(
                        if (verifiedHere) "This device is verified in the ledger."
                        else "This device is not verified yet. Run ROOT and record the result.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ledgerEntries.forEach { entry ->
                        LedgerRow(entry)
                    }
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = { shareLedger(context, ledgerEntries) },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Share ledger")
                    }
                }
                Text(
                    "Dual-use research tool. Run only on devices you own or have permission " +
                        "to test. One victim per boot; PARKED=1 means reboot before another " +
                        "attempt. Root is not persistent across reboot.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun HeroCard(
    verified: Boolean,
    model: String,
    profileId: String?,
    method: String,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111821)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("WeBack", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "temporary root for Samsung Galaxy",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(
                    if (verified) "VERIFIED" else "UNTESTED",
                    if (verified) Color(0xFF7CFFB2) else Color(0xFFF5B74A),
                )
            }
            Text(
                "$model  ${profileId ?: "no profile"}  method $method",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun KeyValue(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (mono) FontFamily.Monospace else null,
        )
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Text(
        text,
        color = Color(0xFF04130A),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(color, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

@Composable
private fun LedgerRow(entry: LedgerEntry) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            "${entry.model}  ${entry.profileId ?: "unknown"}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "${entry.method}  ${entry.outcome}${if (entry.verified) "  verified" else ""}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun outcomeOf(log: String): String = when {
    log.contains("ROOT DONE") -> "rooted"
    log.contains("PARKED=1") -> "parked"
    log.contains("FAIL=") -> "failed"
    else -> "unknown"
}

private fun shareLedger(context: Context, entries: List<LedgerEntry>) {
    val text = entries.joinToString("\n") { entry ->
        "${entry.model} ${entry.profileId.orEmpty()} ${entry.method} ${entry.outcome}" +
            (if (entry.verified) " verified" else "") +
            " ${entry.kernelRelease}"
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share ledger"))
}
