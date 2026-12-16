package com.example.droidscope.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.droidscope.data.*
import com.example.droidscope.ui.LiveMetrics
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.navigation.Routes
import com.example.droidscope.ui.theme.*

@Composable
fun PerformanceScreen(m: LiveMetrics, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        DsTopBar("Performance Monitor", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                val cpuLoad = m.cpu?.frequencyLoadPercent
                DsCard(Modifier.weight(1f), onClick = { onNavigate(Routes.CPU) }) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        RingGauge(cpuLoad, listOf(DsCyan, DsBlue)) {
                            GaugeLabel("CPU", cpuLoad, formatGhz(m.cpu?.avgCurKhz))
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                val mem = m.memory
                DsCard(Modifier.weight(1f), onClick = { onNavigate(Routes.RAM) }) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        RingGauge(mem?.usedPercent, listOf(DsPurple, DsBlue)) {
                            GaugeLabel("RAM", mem?.usedPercent, mem?.let { "${bytes(it.usedBytes)} / ${bytes(it.totalBytes)}" } ?: "")
                        }
                    }
                }
            }
            UnavailableNote(
                "CPU % = average core frequency vs. max. Android 8+ does not let apps read true CPU utilisation.",
                Modifier.padding(top = 8.dp, start = 4.dp),
            )
            Spacer(Modifier.height(14.dp))
            DsCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Performance Graph", style = MaterialTheme.typography.titleMedium, color = DsTextPrimary, modifier = Modifier.weight(1f))
                    LegendDot(DsCyan, "CPU"); Spacer(Modifier.width(12.dp)); LegendDot(DsPurple, "RAM")
                }
                Spacer(Modifier.height(12.dp))
                LineChart(listOf(m.cpuHistory to DsCyan, m.ramHistory to DsPurple), Modifier.fillMaxWidth().height(170.dp))
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text("1 min ago", style = MaterialTheme.typography.labelSmall, color = DsTextSecondary, modifier = Modifier.weight(1f).padding(start = 32.dp))
                    Text("Now", style = MaterialTheme.typography.labelSmall, color = DsTextSecondary)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(Icons.Filled.DeviceThermostat, DsOrange, "Battery Temp",
                    temp(m.battery?.temperatureC), Modifier.weight(1f))
                MetricTile(Icons.Filled.Bolt, DsGreen, "Battery Current",
                    m.battery?.currentNowMa?.let { "$it mA" } ?: UNAVAILABLE, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(Icons.Filled.Whatshot, DsRed, "Thermal Status", m.thermal.status ?: UNAVAILABLE, Modifier.weight(1f))
                MetricTile(Icons.Filled.Speed, DsCyan, "Thermal Headroom",
                    m.thermal.headroom?.let { "${(it * 100).fmt(0)}%" } ?: UNAVAILABLE, Modifier.weight(1f))
            }
            UnavailableNote(
                "Headroom: 100% means the device is at its throttling threshold.",
                Modifier.padding(top = 8.dp, start = 4.dp, bottom = 20.dp),
            )
        }
    }
}

@Composable
fun GaugeLabel(title: String, percent: Float?, sub: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = DsTextPrimary)
        Text(
            percent?.let { "${it.fmt(0)}%" } ?: "—",
            style = MaterialTheme.typography.headlineMedium, color = DsTextPrimary, fontWeight = FontWeight.SemiBold,
        )
        Text(sub, style = MaterialTheme.typography.labelSmall, color = DsTextSecondary, maxLines = 1)
    }
}
