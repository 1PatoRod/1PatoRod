package ar.patorod.casacontrol.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ar.patorod.casacontrol.InstalledApp
import ar.patorod.casacontrol.discovery.DiscoveredDevice

@Composable
fun HomeScreen(
    devices: List<DiscoveredDevice>,
    pcMac: String,
    apps: List<InstalledApp>,
    message: String?,
    onSavePcMac: (String) -> Unit,
    onWakePc: () -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenApp: (InstalledApp) -> Unit,
    onShowApps: () -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            onMessageShown()
        }
    }
    var showApps by rememberSaveable { mutableStateOf(false) }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Casa", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            }

            item { SectionTitle("Música") }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Abrí Spotify y elegí en qué tele o parlante suena con el botón de dispositivos.")
                        Spacer(Modifier.padding(4.dp))
                        Button(onClick = onOpenSpotify) { Text("Abrir Spotify") }
                    }
                }
            }

            item { SectionTitle("Computadora") }
            item { PcCard(pcMac, onSavePcMac, onWakePc) }

            item { SectionTitle("Encontrado en tu Wi-Fi") }
            if (devices.isEmpty()) {
                item { Text("Buscando aparatos… (teles, parlantes, lámparas Matter)") }
            } else {
                items(devices, key = { it.key }) { DeviceRow(it) }
            }

            item {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    SectionTitle("Apps")
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = {
                        showApps = !showApps
                        if (showApps) onShowApps()
                    }) { Text(if (showApps) "Ocultar" else "Mostrar") }
                }
            }
            if (showApps) {
                items(apps, key = { it.packageName }) { app ->
                    Text(
                        app.label,
                        modifier = Modifier.fillMaxWidth().clickable { onOpenApp(app) }.padding(vertical = 10.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun PcCard(pcMac: String, onSave: (String) -> Unit, onWake: () -> Unit) {
    var draft by rememberSaveable(pcMac) { mutableStateOf(pcMac) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("MAC de la compu") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onSave(draft) }) { Text("Guardar") }
                Button(onClick = { onSave(draft); onWake() }) { Text("Prender compu") }
            }
        }
    }
}

@Composable
private fun DeviceRow(device: DiscoveredDevice) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(device.name, style = MaterialTheme.typography.titleSmall)
            Text(device.kind.label, style = MaterialTheme.typography.bodySmall)
            val details = listOfNotNull(device.model, device.host?.let { "$it:${device.port}" })
            if (details.isNotEmpty()) Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
    }
}
