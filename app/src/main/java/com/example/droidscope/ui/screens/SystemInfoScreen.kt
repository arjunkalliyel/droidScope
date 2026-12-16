package com.example.droidscope.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.os.Build
import com.example.droidscope.data.*
import com.example.droidscope.ui.LiveMetrics
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.navigation.Routes
import com.example.droidscope.ui.theme.*

@Composable
fun SystemInfoScreen(repo: DeviceInfoRepository, metrics: LiveMetrics, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val display = remember { repo.display() }
    Column(Modifier.fillMaxSize()) {
        DsTopBar("System Information", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            SegmentedTabs(listOf("Device", "Android", "Hardware"), tab, { tab = it })
            Spacer(Modifier.height(16.dp))
            DsCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(width = 64.dp, height = 96.dp).clip(RoundedCornerShape(12.dp))
                            .background(Brush.verticalGradient(listOf(DsBlue, DsPurple, DsCyan))),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Smartphone, null, tint = DsTextPrimary, modifier = Modifier.size(34.dp)) }
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text(Build.MANUFACTURER.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleLarge, color = DsTextPrimary)
                        Text(Build.MODEL, style = MaterialTheme.typography.titleLarge, color = DsTextPrimary)
                        Text(Build.DEVICE, style = MaterialTheme.typography.bodyMedium, color = DsTextSecondary)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            val rows = when (tab) {
                0 -> repo.deviceRows()
                1 -> repo.androidRows()
                else -> {
                    val cpu = metrics.cpu; val mem = metrics.memory; val st = metrics.storage
                    if (cpu != null && mem != null && st != null) repo.hardwareRows(cpu, mem, st, LocalSettings.current.sizeUnit) else emptyList()
                }
            }
            DsCard(Modifier.fillMaxWidth()) { rows.forEach { (k, v) -> InfoRow(k, v) } }
            Spacer(Modifier.height(14.dp))
            DsCard(Modifier.fillMaxWidth()) {
                SectionTitle("Display")
                InfoRow("Resolution", "${display.widthPx} × ${display.heightPx}")
                InfoRow("Refresh Rate", "${display.refreshRateHz.fmt(0)} Hz")
                InfoRow("Supported Rates", display.supportedRefreshRates.joinToString(" / ") { it.fmt(0) }.ifBlank { UNAVAILABLE }
                    .let { if (it == UNAVAILABLE) it else "$it Hz" })
                InfoRow("Screen Size", display.diagonalInches?.let { "${it.fmt(1)}\"" } ?: UNAVAILABLE)
                InfoRow("Pixel Density", "${display.densityDpi} dpi")
                InfoRow("HDR", display.hdr?.let { if (it) "Supported" else "Not supported" } ?: UNAVAILABLE)
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GradientButton("CPU Details", Modifier.weight(1f)) { onNavigate(Routes.CPU) }
                GradientButton("RAM Details", Modifier.weight(1f)) { onNavigate(Routes.RAM) }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
