package com.example.droidscope.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.droidscope.data.LiveMetricsHealth
import com.example.droidscope.ui.LiveMetrics
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.navigation.Routes
import com.example.droidscope.ui.theme.*

private data class HomeTile(val title: String, val subtitle: String, val icon: ImageVector, val tint: Color, val route: String)

private val tiles = listOf(
    HomeTile("System Info", "Detailed specs", Icons.Filled.Memory, DsCyan, Routes.SYSTEM_INFO),
    HomeTile("Performance", "Live monitor", Icons.Filled.ShowChart, DsGreen, Routes.PERFORMANCE),
    HomeTile("Sensors", "Test & check", Icons.Filled.Sensors, DsOrange, Routes.SENSORS),
    HomeTile("Storage", "Manage space", Icons.Filled.SdStorage, DsBlue, Routes.STORAGE),
    HomeTile("Battery", "Health & usage", Icons.Filled.BatteryChargingFull, DsGreen, Routes.BATTERY),
    HomeTile("Network", "Connectivity", Icons.Filled.Wifi, DsCyan, Routes.NETWORK),
)

@Composable
fun HomeScreen(metrics: LiveMetrics, onNavigate: (String) -> Unit) {
    val health = LiveMetricsHealth.evaluate(metrics)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 18.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { BrandWordmark(fontSize = 26) }
            IconButton(onClick = { onNavigate(Routes.SETTINGS) }) {
                Icon(Icons.Outlined.Settings, "Settings", tint = DsTextSecondary)
            }
        }

        DsCard(
            Modifier.fillMaxWidth(),
            brush = Brush.linearGradient(listOf(health.color.copy(alpha = .22f), DsCard, DsCard)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(Brush.radialGradient(listOf(health.color.copy(alpha = .32f), health.color.copy(alpha = .14f)))),
                    contentAlignment = Alignment.Center,
                ) { Icon(health.icon, null, tint = health.color, modifier = Modifier.size(36.dp)) }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Device Health", style = MaterialTheme.typography.titleMedium, color = DsTextPrimary)
                    Text(health.label, style = MaterialTheme.typography.headlineLarge, color = health.color)
                    Text(health.message, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
                }
            }
            Spacer(Modifier.height(12.dp))
            Sparkline(
                metrics.cpuHistory.ifEmpty { metrics.ramHistory },
                health.color, Modifier.fillMaxWidth().height(42.dp),
            )
        }

        Spacer(Modifier.height(16.dp))
        tiles.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { t ->
                    DsCard(Modifier.weight(1f), onClick = { onNavigate(t.route) }) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            GlowIcon(t.icon, t.tint, 42.dp)
                            Spacer(Modifier.height(10.dp))
                            Text(t.title, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary)
                            Text(t.subtitle, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
