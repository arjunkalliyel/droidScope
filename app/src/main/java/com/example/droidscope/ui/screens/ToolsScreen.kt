package com.example.droidscope.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.navigation.Routes
import com.example.droidscope.ui.theme.*

private data class Tool(val title: String, val subtitle: String, val icon: ImageVector, val tint: Color, val route: String)

private val testTools = listOf(
    Tool("Display Test", "Colors, grid, gradients & refresh rate", Icons.Filled.Monitor, DsPink, Routes.DISPLAY_TEST),
    Tool("Touch Test", "Multi-touch & dead-zone check", Icons.Filled.TouchApp, DsBlue, Routes.TOUCH_TEST),
    Tool("Hardware Test", "Camera, speaker, mic, vibration, flash", Icons.Filled.Build, DsOrange, Routes.HARDWARE_TEST),
    Tool("Network Tools", "Wi-Fi details, ping & speed test", Icons.Filled.Wifi, DsCyan, Routes.NETWORK),
    Tool("Sensors Hub", "Live sensor readings", Icons.Filled.Sensors, DsGreen, Routes.SENSORS),
)

private val infoTools = listOf(
    Tool("System Info", "Device & OS details", Icons.Filled.PhoneAndroid, DsCyan, Routes.SYSTEM_INFO),
    Tool("Performance", "CPU, RAM & thermals", Icons.AutoMirrored.Filled.ShowChart, DsPurple, Routes.PERFORMANCE),
    Tool("Installed Apps", "Packages, versions & permissions", Icons.Filled.Apps, DsBlue, Routes.APPS),
    Tool("Storage", "Space usage", Icons.Filled.SdStorage, DsYellow, Routes.STORAGE),
    Tool("Battery", "Health & charging", Icons.Filled.BatteryChargingFull, DsGreen, Routes.BATTERY),
)

@Composable
fun ToolsScreen(onNavigate: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        DsTopBar("Quick Tools", null)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            ToolGroup("Tests", testTools, onNavigate)
            ToolGroup("Inspect", infoTools, onNavigate)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ToolGroup(title: String, tools: List<Tool>, onNavigate: (String) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = DsTextPrimary, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 10.dp))
    DsCard(Modifier.fillMaxWidth(), padding = 0.dp) {
        tools.forEachIndexed { i, t ->
            ListItemRow(t.icon, t.tint, t.title, t.subtitle) { onNavigate(t.route) }
            if (i != tools.lastIndex) HorizontalDivider(color = DsStroke.copy(alpha = .5f), modifier = Modifier.padding(horizontal = 14.dp))
        }
    }
    Spacer(Modifier.height(12.dp))
}
