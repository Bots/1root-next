package dev.bots.rootnext.ui

import android.os.Build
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.bots.rootnext.core.ProfileCatalogCodec

private val DarkScheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF7CFFB2),
    background = androidx.compose.ui.graphics.Color(0xFF121212),
    surface = androidx.compose.ui.graphics.Color(0xFF1B1B1B),
)

private val LightScheme = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF1F6F4A),
)

@Composable
fun RootNextTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkScheme else LightScheme,
        content = content,
    )
}

private data class DeviceSnapshot(
    val model: String,
    val device: String,
    val android: String,
    val sdk: Int,
    val kernel: String,
    val fingerprint: String,
)

private fun deviceSnapshot(): DeviceSnapshot = DeviceSnapshot(
    model = Build.MODEL,
    device = Build.DEVICE,
    android = Build.VERSION.RELEASE,
    sdk = Build.VERSION.SDK_INT,
    kernel = System.getProperty("os.version") ?: "unknown",
    fingerprint = Build.FINGERPRINT,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RootNextApp() {
    val context = LocalContext.current
    val device = remember { deviceSnapshot() }
    val catalogSummary = remember {
        runCatching {
            val text = context.assets.open("profiles.json").bufferedReader().use { it.readText() }
            val catalog = ProfileCatalogCodec.decode(text)
            "[OK] ${catalog.profiles.size} profiles"
        }.getOrElse { "[!!] catalog asset missing (phase 1)" }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("1Root Next") },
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
                KeyValue("Kernel", device.kernel)
                KeyValue("Fingerprint", device.fingerprint)
            }
            InfoCard("Status") {
                KeyValue("Profile catalog", catalogSummary)
                KeyValue("Shizuku", "pending (phase 2)")
                KeyValue("KernelSU manager", "pending (phase 2)")
                KeyValue("Run journal", "pending (phase 3)")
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
