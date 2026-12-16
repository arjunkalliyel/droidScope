package com.example.droidscope.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.droidscope.data.*
import com.example.droidscope.ui.LiveMetrics
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.theme.*

@Composable
fun CpuDetailsScreen(m: LiveMetrics, onBack: () -> Unit) {
    val cpu = m.cpu
    Column(Modifier.fillMaxSize()) {
        DsTopBar("CPU Details", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            ChipArt()
            Text(cpu?.socName ?: "…", style = MaterialTheme.typography.titleLarge, color = DsTextPrimary,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(cpu?.abis?.firstOrNull() ?: "", style = MaterialTheme.typography.bodySmall, color = DsTextSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("${cpu?.coreCount ?: "—"}", "Cores", Modifier.weight(1f))
                StatBox(formatGhz(cpu?.maxKhz).replace(UNAVAILABLE, "—"), "Max Speed", Modifier.weight(1f))
                StatBox(if (cpu?.is64Bit == true) "64-bit" else if (cpu != null) "32-bit" else "—", "Architecture", Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            if (cpu != null) {
                DsCard(Modifier.fillMaxWidth()) {
                    SectionTitle("Core Clusters")
                    if (cpu.clusters.all { it.second == null }) UnavailableNote("Core frequencies are not exposed on this device.")
                    else cpu.clusters.forEachIndexed { i, (count, khz) ->
                        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            val c = listOf(DsCyan, DsBlue, DsPurple)[i % 3]
                            Canvas(Modifier.size(10.dp)) { drawCircle(c) }
                            Spacer(Modifier.width(10.dp))
                            Text("$count × cores", style = MaterialTheme.typography.bodyMedium, color = DsTextPrimary, modifier = Modifier.weight(1f))
                            Text(formatGhz(khz), style = MaterialTheme.typography.bodyMedium, color = DsTextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                DsCard(Modifier.fillMaxWidth()) {
                    SectionTitle("Live Core Frequencies")
                    cpu.cores.forEach { core ->
                        val frac = if ((core.curKhz ?: 0) > 0 && (core.maxKhz ?: 0) > 0) core.curKhz!!.toFloat() / core.maxKhz!! else null
                        Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Core ${core.index}", style = MaterialTheme.typography.bodySmall, color = DsTextSecondary, modifier = Modifier.width(56.dp))
                            LinearProgressIndicator(
                                progress = { frac ?: 0f }, modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = DsCyan, trackColor = DsStroke, strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
                            )
                            Text(if (core.curKhz == null) "Offline" else formatGhz(core.curKhz), style = MaterialTheme.typography.bodySmall,
                                color = DsTextPrimary, modifier = Modifier.width(78.dp).padding(start = 8.dp))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                DsCard(Modifier.fillMaxWidth()) {
                    InfoRow("Hardware", cpu.hardware)
                    InfoRow("Supported ABIs", cpu.abis.joinToString(", "))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ChipArt() {
    Box(Modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            drawCircle(Brush.radialGradient(listOf(DsBlue.copy(alpha = .45f), DsBackground.copy(alpha = 0f)), c, size.height * .8f), size.height * .8f, c)
            for (i in -5..5) {
                val x = c.x + i * 9.dp.toPx()
                drawLine(DsCyan.copy(alpha = .6f), Offset(x, c.y - 70.dp.toPx()), Offset(x, c.y + 70.dp.toPx()), 1.5f)
                val y = c.y + i * 9.dp.toPx()
                drawLine(DsCyan.copy(alpha = .6f), Offset(c.x - 70.dp.toPx(), y), Offset(c.x + 70.dp.toPx(), y), 1.5f)
            }
        }
        Box(
            Modifier.size(96.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(DsBlue, DsPurple)))
                .border(2.dp, DsCyan, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) { Text("CPU", style = MaterialTheme.typography.headlineMedium, color = DsTextPrimary) }
    }
}

@Composable
fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    DsCard(modifier, padding = 12.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = DsTextPrimary, maxLines = 1)
            Text(label, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
        }
    }
}

@Composable
fun RamDetailsScreen(m: LiveMetrics, onBack: () -> Unit) {
    val mem = m.memory
    Column(Modifier.fillMaxSize()) {
        DsTopBar("RAM Details", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            DsCard(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    RingGauge(mem?.usedPercent, listOf(DsPurple, DsCyan, DsGreen), size = 190.dp, stroke = 16.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(mem?.usedPercent?.let { "${it.fmt(0)}%" } ?: "—", style = MaterialTheme.typography.displayMedium, color = DsTextPrimary)
                            Text("Used", style = MaterialTheme.typography.bodyMedium, color = DsTextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(mem?.let { "${bytes(it.usedBytes)} / ${bytes(it.totalBytes)}" } ?: "",
                    style = MaterialTheme.typography.titleLarge, color = DsTextPrimary, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(12.dp))
                if (mem != null) {
                    InfoRow("Used", bytes(mem.usedBytes))
                    InfoRow("Available", bytes(mem.availableBytes))
                    InfoRow("Low Memory State", if (mem.lowMemory) "Yes" else "No", if (mem.lowMemory) DsOrange else DsGreen)
                }
            }
            Spacer(Modifier.height(14.dp))
            DsCard(Modifier.fillMaxWidth()) {
                SectionTitle("Memory Usage")
                LineChart(listOf(m.ramHistory to DsPurple), Modifier.fillMaxWidth().height(150.dp))
            }
            UnavailableNote(
                "Android manages RAM automatically; \"boosting\" by killing apps usually slows devices down, so DroidScope doesn't offer it.",
                Modifier.padding(top = 10.dp, start = 4.dp, bottom = 20.dp),
            )
        }
    }
}
