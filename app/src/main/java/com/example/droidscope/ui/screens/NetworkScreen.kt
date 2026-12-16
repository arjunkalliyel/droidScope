package com.example.droidscope.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.droidscope.data.*
import com.example.droidscope.ui.*
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.theme.*
import java.util.Locale

@Composable
fun NetworkScreen(vm: NetworkViewModel, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        DsTopBar("Network Tools", onBack)
        SegmentedTabs(listOf("Wi-Fi", "Ping", "Speed"), tab, { tab = it }, Modifier.padding(horizontal = 18.dp))
        Spacer(Modifier.height(14.dp))
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            when (tab) {
                0 -> ConnectionTab(vm)
                1 -> PingTab(vm)
                else -> SpeedTab(vm)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------- Wi-Fi / connection ----------

private fun signalLabel(level: Int?) = when (level) { 4 -> "Excellent"; 3 -> "Good"; 2 -> "Fair"; 1 -> "Weak"; 0 -> "Very weak"; else -> null }
private fun signalColor(level: Int?) = when (level) { 4, 3 -> DsGreen; 2 -> DsYellow; 1, 0 -> DsOrange; else -> DsTextSecondary }

fun formatRate(bytesPerSec: Long): String = when {
    bytesPerSec >= 1_000_000 -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / 1e6)
    bytesPerSec >= 1_000 -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1e3)
    else -> "$bytesPerSec B/s"
}

@Composable
private fun ConnectionTab(vm: NetworkViewModel) {
    val n by vm.net.collectAsStateWithLifecycle()
    val rate by vm.rate.collectAsStateWithLifecycle()
    val history by vm.rateHistory.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refresh() }
    val net = n ?: return Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = DsAccent.current.main)
    }
    val wifi = net.wifi

    // Hero
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val (icon, tint) = when (net.transport) {
            Transport.WiFi -> Icons.Filled.Wifi to DsCyan
            Transport.Cellular -> Icons.Filled.SignalCellularAlt to DsGreen
            Transport.Ethernet -> Icons.Filled.SettingsEthernet to DsBlue
            Transport.Vpn -> Icons.Filled.VpnLock to DsPurple
            Transport.None -> Icons.Filled.WifiOff to DsTextMuted
            Transport.Other -> Icons.Filled.Public to DsCyan
        }
        Icon(icon, null, tint = tint, modifier = Modifier.size(84.dp))
        Spacer(Modifier.height(8.dp))
        val title = when (net.transport) {
            Transport.None -> "Not connected"
            Transport.WiFi -> wifi?.ssid?.let { "Connected  $it" } ?: "Connected to Wi-Fi"
            Transport.Cellular -> "Mobile data${net.carrier?.let { " · $it" } ?: ""}"
            Transport.Ethernet -> "Ethernet"
            Transport.Vpn -> "VPN active"
            Transport.Other -> "Connected"
        }
        Text(title, style = MaterialTheme.typography.titleLarge, color = DsTextPrimary)
        if (net.connected) {
            val q = signalLabel(wifi?.signalLevel)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Chip(if (net.validated) "Internet OK" else "No internet access", if (net.validated) DsGreen else DsOrange)
                if (q != null) { Spacer(Modifier.width(8.dp)); Chip("Signal $q", signalColor(wifi?.signalLevel)) }
                if (net.metered) { Spacer(Modifier.width(8.dp)); Chip("Metered", DsYellow) }
            }
        }
        if (net.transport == Transport.WiFi && wifi?.ssid == null) {
            val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            Spacer(Modifier.height(10.dp))
            if (!granted) TextButton(onClick = { locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }) {
                Icon(Icons.Filled.LocationOn, null, tint = DsAccent.current.main, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Show network name", color = DsAccent.current.main)
            } else UnavailableNote("Turn on Location to see the network name.")
            UnavailableNote("Android only reveals Wi-Fi names to apps with location access. DroidScope never reads your location.")
        }
    }
    Spacer(Modifier.height(12.dp))
    if (!net.connected) return

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MetricTile(Icons.Filled.Language, DsGreen, "IP Address", net.ipv4 ?: net.ipv6 ?: UNAVAILABLE, Modifier.weight(1f))
        MetricTile(Icons.Filled.Router, DsBlue, "Gateway", net.gateway ?: UNAVAILABLE, Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    if (wifi != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(Icons.Filled.NetworkWifi, DsGreen, "Signal Strength", wifi.rssiDbm?.let { "$it dBm" } ?: UNAVAILABLE, Modifier.weight(1f))
            MetricTile(Icons.Filled.Speed, DsPurple, "Link Speed", wifi.linkSpeedMbps?.let { "$it Mbps" } ?: UNAVAILABLE, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
    }

    DsCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Live Traffic", style = MaterialTheme.typography.titleMedium, color = DsTextPrimary, modifier = Modifier.weight(1f))
            LegendDot(DsCyan, "Down"); Spacer(Modifier.width(12.dp)); LegendDot(DsPurple, "Up")
        }
        Spacer(Modifier.height(6.dp))
        Row {
            Text("↓ ${rate?.let { formatRate(it.downBytesPerSec) } ?: "—"}", style = MaterialTheme.typography.titleMedium, color = DsCyan, modifier = Modifier.weight(1f))
            Text("↑ ${rate?.let { formatRate(it.upBytesPerSec) } ?: "—"}", style = MaterialTheme.typography.titleMedium, color = DsPurple)
        }
        Spacer(Modifier.height(10.dp))
        if (history.size < 2) UnavailableNote("Collecting…")
        else {
            val peak = history.maxOf { maxOf(it.first, it.second) }.coerceAtLeast(1f)
            LineChart(listOf(history.map { it.first / peak * 100 } to DsCyan, history.map { it.second / peak * 100 } to DsPurple),
                Modifier.fillMaxWidth().height(120.dp), showAxis = false)
            UnavailableNote("Whole-device traffic · peak ${formatRate(peak.toLong())}", Modifier.padding(top = 6.dp))
        }
    }
    Spacer(Modifier.height(12.dp))
    DsCard(Modifier.fillMaxWidth()) {
        SectionTitle("Connection Details")
        InfoRow("Type", net.transport.name.replace("WiFi", "Wi-Fi"))
        if (wifi != null) {
            InfoRow("Frequency", wifi.frequencyMhz?.let { "$it MHz (${if (it >= 5900) "6" else if (it >= 4900) "5" else "2.4"} GHz)" } ?: UNAVAILABLE)
            InfoRow("Standard", wifi.standard ?: UNAVAILABLE)
        }
        if (net.transport == Transport.Cellular) InfoRow("Carrier", net.carrier ?: UNAVAILABLE)
        InfoRow("IPv4", net.ipv4 ?: UNAVAILABLE)
        InfoRow("IPv6", net.ipv6 ?: UNAVAILABLE)
        InfoRow("DNS Servers", net.dns.joinToString("\n").ifBlank { UNAVAILABLE })
        InfoRow("Interface", net.interfaceName ?: UNAVAILABLE)
        InfoRow("Est. Bandwidth", if (net.downstreamKbps != null) "↓ ${net.downstreamKbps / 1000} / ↑ ${(net.upstreamKbps ?: 0) / 1000} Mbps" else UNAVAILABLE)
        InfoRow("Metered", if (net.metered) "Yes" else "No")
    }
    UnavailableNote("Scanning for other devices on your network isn't possible: Android 10+ blocks apps from reading the network's device table.",
        Modifier.padding(top = 10.dp, start = 4.dp))
}

@Composable
private fun Chip(text: String, color: Color) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = color,
        modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(50)).background(color.copy(alpha = .15f)).padding(horizontal = 10.dp, vertical = 4.dp))
}

// ---------- Ping ----------

private data class PingPreset(val label: String, val host: String, val port: Int)
private val presets = listOf(
    PingPreset("Cloudflare", "1.1.1.1", 443),
    PingPreset("Google DNS", "8.8.8.8", 53),
    PingPreset("google.com", "google.com", 443),
)

@Composable
private fun PingTab(vm: NetworkViewModel) {
    val p by vm.ping.collectAsStateWithLifecycle()
    val net by vm.net.collectAsStateWithLifecycle()
    var host by rememberSaveable { mutableStateOf(p.host) }
    var port by rememberSaveable { mutableStateOf(p.port.toString()) }
    val accent = DsAccent.current

    DsCard(Modifier.fillMaxWidth()) {
        SectionTitle("Target")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(host, { host = it }, "Host or IP", Modifier.weight(1f), KeyboardType.Uri)
            Field(port, { port = it.filter(Char::isDigit).take(5) }, "Port", Modifier.width(90.dp), KeyboardType.Number)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            (presets + listOfNotNull(net?.gateway?.let { PingPreset("Router", it, 80) })).forEach { pr ->
                FilterChip(
                    selected = host == pr.host && port == pr.port.toString(), onClick = { host = pr.host; port = pr.port.toString() },
                    label = { Text(pr.label) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = DsCardElevated, labelColor = DsTextSecondary,
                        selectedContainerColor = accent.main.copy(alpha = .3f), selectedLabelColor = DsTextPrimary),
                    border = FilterChipDefaults.filterChipBorder(true, false, borderColor = DsStroke),
                )
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    if (p.running) OutlinedAccentButton("Stop", Icons.Filled.Stop) { vm.stopPing() }
    else GradientButton("Start Ping", icon = Icons.Filled.PlayArrow) {
        vm.setPingTarget(host, port.toIntOrNull()?.coerceIn(1, 65535) ?: 443); vm.startPing()
    }
    Spacer(Modifier.height(12.dp))
    p.error?.let { DsCard(Modifier.fillMaxWidth()) { Text(it, color = DsRed, style = MaterialTheme.typography.bodyMedium) }; Spacer(Modifier.height(12.dp)) }
    if (p.results.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatBox(p.min?.let { "${it.fmt(0)}" } ?: "—", "Min ms", Modifier.weight(1f))
            StatBox(p.avg?.let { "${it.fmt(0)}" } ?: "—", "Avg ms", Modifier.weight(1f))
            StatBox(p.max?.let { "${it.fmt(0)}" } ?: "—", "Max ms", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatBox(p.jitter?.let { "${it.fmt(1)} ms" } ?: "—", "Jitter", Modifier.weight(1f))
            StatBox(p.lossPercent?.let { "${it.fmt(0)}%" } ?: "—", "Loss", Modifier.weight(1f))
            StatBox("${p.results.size}/$PING_COUNT", "Sent", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        DsCard(Modifier.fillMaxWidth()) {
            Text("${p.host}${p.resolvedIp?.takeIf { it != p.host }?.let { " ($it)" } ?: ""} : ${p.port}",
                style = MaterialTheme.typography.titleSmall, color = DsTextPrimary)
            Spacer(Modifier.height(10.dp))
            PingBars(p.results, Modifier.fillMaxWidth().height(110.dp))
            Spacer(Modifier.height(8.dp))
            p.results.takeLast(5).reversed().forEach { r ->
                InfoRow("#${r.seq}", r.ms?.let { "${it.fmt(1)} ms" } ?: "Timed out", if (r.ms == null) DsRed else DsTextPrimary)
            }
        }
    }
    UnavailableNote("This measures how long it takes to open a TCP connection to the host and port. Android doesn't allow apps to send ICMP pings, so results can be a little higher than the ping command shows.",
        Modifier.padding(top = 10.dp, start = 4.dp))
}

@Composable
private fun PingBars(results: List<PingResult>, modifier: Modifier) {
    val accent = DsAccent.current
    Canvas(modifier) {
        val maxMs = results.mapNotNull { it.ms }.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val slot = size.width / PING_COUNT
        results.forEachIndexed { i, r ->
            val h = r.ms?.let { (it / maxMs) * size.height } ?: size.height
            drawRoundRect(
                if (r.ms == null) DsRed.copy(alpha = .5f) else accent.main,
                Offset(i * slot + slot * .2f, size.height - h), Size(slot * .6f, h), CornerRadius(6f, 6f),
            )
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier, type: KeyboardType) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(DsCardElevated).padding(horizontal = 12.dp, vertical = 12.dp)) {
        if (value.isEmpty()) Text(hint, color = DsTextMuted, style = MaterialTheme.typography.bodyMedium)
        BasicTextField(value, onChange, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = type),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = DsTextPrimary),
            cursorBrush = SolidColor(DsAccent.current.main), modifier = Modifier.fillMaxWidth())
    }
}

// ---------- Speed ----------

@Composable
private fun SpeedTab(vm: NetworkViewModel) {
    val s by vm.speed.collectAsStateWithLifecycle()
    val net by vm.net.collectAsStateWithLifecycle()
    val running = s.phase in listOf(SpeedPhase.Ping, SpeedPhase.Download, SpeedPhase.Upload)
    val shown = if (running) s.liveMbps else (s.downloadMbps ?: 0f)
    val scale = listOf(50f, 100f, 300f, 1000f).firstOrNull { maxOf(shown, s.downloadMbps ?: 0f) <= it } ?: 2000f

    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        RingGauge(
            if (s.phase == SpeedPhase.Idle) null else (shown / scale * 100f),
            if (s.phase == SpeedPhase.Upload) listOf(DsPurple, DsPink) else listOf(DsCyan, DsBlue, DsPurple),
            size = 210.dp, stroke = 16.dp,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (s.phase == SpeedPhase.Idle) "—" else shown.fmt(if (shown < 10) 1 else 0),
                    style = MaterialTheme.typography.displayMedium, color = DsTextPrimary)
                Text("Mbps", style = MaterialTheme.typography.bodyMedium, color = DsTextSecondary)
                Text(when (s.phase) {
                    SpeedPhase.Idle -> "Ready"; SpeedPhase.Ping -> "Measuring latency…"; SpeedPhase.Download -> "Downloading…"
                    SpeedPhase.Upload -> "Uploading…"; SpeedPhase.Done -> "Complete"; SpeedPhase.Failed -> "Failed"
                }, style = MaterialTheme.typography.labelMedium, color = if (s.phase == SpeedPhase.Failed) DsRed else DsAccent.current.main)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SpeedStat(Icons.Filled.Timer, DsYellow, "Ping", s.pingMs?.let { "${it.fmt(0)} ms" }, Modifier.weight(1f))
        SpeedStat(Icons.Filled.Download, DsCyan, "Download", s.downloadMbps?.let { "${it.fmt(1)} Mbps" }, Modifier.weight(1f))
        SpeedStat(Icons.Filled.Upload, DsPurple, "Upload", s.uploadMbps?.let { "${it.fmt(1)} Mbps" }, Modifier.weight(1f))
    }
    s.error?.let { Spacer(Modifier.height(10.dp)); Text(it, color = DsRed, style = MaterialTheme.typography.bodyMedium) }
    Spacer(Modifier.height(16.dp))
    if (running) OutlinedAccentButton("Cancel", Icons.Filled.Close) { vm.cancelSpeedTest() }
    else GradientButton(if (s.phase == SpeedPhase.Idle) "Start Speed Test" else "Run Again", icon = Icons.Filled.PlayArrow) { vm.startSpeedTest() }
    if (net?.metered == true) {
        Spacer(Modifier.height(10.dp))
        DsCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, null, tint = DsYellow)
                Spacer(Modifier.width(10.dp))
                Text("You're on a metered connection. A test can use up to about 125 MB of data.",
                    style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
            }
        }
    }
    UnavailableNote("Uses Cloudflare's public speed-test servers (speed.cloudflare.com). Results depend on the server route and other apps using the network.",
        Modifier.padding(top = 10.dp, start = 4.dp))
}

@Composable
private fun SpeedStat(icon: ImageVector, tint: Color, label: String, value: String?, modifier: Modifier) {
    DsCard(modifier, padding = 12.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(value ?: "—", style = MaterialTheme.typography.titleSmall, color = DsTextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
        }
    }
}
