package com.example.droidscope.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.droidscope.data.*
import com.example.droidscope.ui.LiveMetrics
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.theme.*
import kotlin.math.abs

@Composable
fun BatteryScreen(m: LiveMetrics, onBack: () -> Unit) {
    val b = m.battery
    val levelColor = when (val l = b?.levelPercent) { null -> DsTextMuted; in 0..20 -> DsRed; in 21..40 -> DsOrange; else -> DsGreen }
    Column(Modifier.fillMaxSize()) {
        DsTopBar("Battery Health", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                RingGauge(b?.levelPercent?.toFloat(), listOf(DsCyan, DsGreen, levelColor), size = 190.dp, stroke = 14.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(if (b?.isCharging == true) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd, null, tint = levelColor)
                        Text(b?.levelPercent?.let { "$it%" } ?: "—", style = MaterialTheme.typography.displayMedium, color = DsTextPrimary)
                        Text(b?.status ?: "", style = MaterialTheme.typography.labelMedium, color = levelColor)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(Icons.Filled.DeviceThermostat, DsOrange, "Temperature", temp(b?.temperatureC), Modifier.weight(1f))
                MetricTile(Icons.Filled.Bolt, DsYellow, "Voltage", b?.voltageV?.let { "${it.fmt(2)} V" } ?: UNAVAILABLE, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    if (b?.healthGood == false) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                    if (b?.healthGood == false) DsRed else DsGreen, "Health", b?.health ?: UNAVAILABLE, Modifier.weight(1f),
                )
                MetricTile(Icons.Filled.Power, DsPurple, "Power Source", b?.plugged ?: UNAVAILABLE, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            DsCard(Modifier.fillMaxWidth()) {
                SectionTitle("Battery Details")
                InfoRow("Technology", b?.technology ?: UNAVAILABLE)
                InfoRow("Current Now", b?.currentNowMa?.let { "$it mA" } ?: UNAVAILABLE)
                InfoRow("Remaining Charge", b?.chargeCounterMah?.let { "$it mAh" } ?: UNAVAILABLE)
                InfoRow("Charge Cycles", b?.cycleCount?.toString() ?: UNAVAILABLE)
            }
            Spacer(Modifier.height(14.dp))
            DsCard(Modifier.fillMaxWidth()) {
                SectionTitle("Current Draw (last minute)")
                val hist = m.batteryCurrentHistory
                if (hist.size < 2) UnavailableNote("Waiting for current readings — some devices don't report this.")
                else {
                    val peak = hist.maxOf { abs(it) }.coerceAtLeast(1f)
                    LineChart(listOf(hist.map { abs(it) / peak * 100f } to DsGreen), Modifier.fillMaxWidth().height(140.dp), showAxis = false)
                    UnavailableNote("Relative to peak of ${peak.toInt()} mA", Modifier.padding(top = 6.dp))
                }
            }
            UnavailableNote(
                "Battery capacity-based health % is not exposed to apps by Android, so DroidScope shows the system's health status instead.",
                Modifier.padding(top = 10.dp, start = 4.dp, bottom = 20.dp),
            )
        }
    }
}
