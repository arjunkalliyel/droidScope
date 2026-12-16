package com.example.droidscope.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.droidscope.data.*
import com.example.droidscope.ui.HISTORY_POINTS
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.theme.*
import android.hardware.Sensor
import kotlin.math.abs

private fun iconFor(type: Int): Pair<ImageVector, Color> = when (type) {
    Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_LINEAR_ACCELERATION -> Icons.Filled.Speed to DsCyan
    Sensor.TYPE_GYROSCOPE -> Icons.Filled.Cached to DsPurple
    Sensor.TYPE_GRAVITY -> Icons.Filled.South to DsBlue
    Sensor.TYPE_ROTATION_VECTOR -> Icons.Filled.ScreenRotation to DsPink
    Sensor.TYPE_MAGNETIC_FIELD -> Icons.Filled.Explore to DsOrange
    Sensor.TYPE_LIGHT -> Icons.Filled.LightMode to DsYellow
    Sensor.TYPE_PRESSURE -> Icons.Filled.Compress to DsBlue
    Sensor.TYPE_AMBIENT_TEMPERATURE -> Icons.Filled.DeviceThermostat to DsOrange
    Sensor.TYPE_RELATIVE_HUMIDITY -> Icons.Filled.WaterDrop to DsCyan
    Sensor.TYPE_PROXIMITY -> Icons.Filled.Sensors to DsGreen
    else -> Icons.Filled.Sensors to DsCyan
}

private fun FloatArray.summary(spec: SensorSpec): String = when {
    spec.axes.size == 1 -> "${this[0].fmt(if (abs(this[0]) >= 100) 0 else 1)} ${spec.unit}"
    else -> {
        val mag = kotlin.math.sqrt(take(3).sumOf { (it * it).toDouble() })
        "${mag.fmt(2)} ${spec.unit}".trim()
    }
}

@Composable
fun SensorsHubScreen(repo: SensorRepository, onBack: () -> Unit, onOpen: (Int) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var testAll by rememberSaveable { mutableStateOf(false) }
    val all = remember { repo.all() }
    val cats = SensorCategory.entries
    Column(Modifier.fillMaxSize()) {
        DsTopBar("Sensors Hub", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            SegmentedTabs(cats.map { it.label }, tab, { tab = it })
            Spacer(Modifier.height(14.dp))
            val list = all.filter { it.spec.category == cats[tab] }
            DsCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                list.forEachIndexed { i, d ->
                    SensorRow(repo, d, live = testAll) { onOpen(d.spec.type) }
                    if (i != list.lastIndex) HorizontalDivider(color = DsStroke.copy(alpha = .5f), modifier = Modifier.padding(horizontal = 14.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            UnavailableNote("${all.count { it.available }} of ${all.size} common sensors present · ${repo.totalSensorCount()} sensors reported by the system")
            Spacer(Modifier.height(16.dp))
            GradientButton(
                if (testAll) "Stop Live Readings" else "Test All Sensors",
                icon = if (testAll) Icons.Filled.Stop else Icons.Filled.PlayArrow,
            ) { testAll = !testAll }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SensorRow(repo: SensorRepository, d: SensorDetails, live: Boolean, onClick: () -> Unit) {
    val (icon, tint) = iconFor(d.spec.type)
    val value by remember(live, d.spec.type) {
        if (live && d.available) repo.readings(d.spec.type) else kotlinx.coroutines.flow.emptyFlow()
    }.collectAsState(initial = null)
    val subtitle = when {
        !d.available -> "Not available"
        d.spec.type == Sensor.TYPE_PROXIMITY && value != null ->
            if (value!![0] < (repo.maxRange(d.spec.type) ?: 5f)) "Near" else "Far"
        else -> "Active"
    }
    ListItemRow(
        icon, if (d.available) tint else DsTextMuted, d.spec.name, subtitle,
        subtitleColor = if (d.available) DsGreen else DsTextMuted,
        trailing = value?.summary(d.spec),
        onClick = onClick,
    )
}

@Composable
fun SensorDetailScreen(repo: SensorRepository, type: Int, onBack: () -> Unit) {
    val spec = KnownSensors.firstOrNull { it.type == type }
    if (spec == null) { onBack(); return }
    val details = remember { repo.details(spec) }
    val history = remember { mutableStateListOf<FloatArray>() }
    var latest by remember { mutableStateOf<FloatArray?>(null) }
    LaunchedEffect(type) {
        repo.readings(type).collect { v ->
            latest = v
            history.add(v); if (history.size > HISTORY_POINTS) history.removeAt(0)
        }
    }
    val colors = listOf(DsCyan, DsPurple, DsGreen)
    Column(Modifier.fillMaxSize()) {
        DsTopBar(spec.name, onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            if (!details.available) {
                DsCard(Modifier.fillMaxWidth()) {
                    Text("Sensor not available", style = MaterialTheme.typography.titleMedium, color = DsTextPrimary)
                    UnavailableNote("This device does not include a ${spec.name.lowercase()} or does not expose it to apps.")
                }
                return@Column
            }
            DsCard(Modifier.fillMaxWidth()) {
                SectionTitle("Live Values")
                spec.axes.forEachIndexed { i, axis ->
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(10.dp)) { drawCircle(colors[i % 3]) }
                        Spacer(Modifier.width(10.dp))
                        Text(axis, style = MaterialTheme.typography.bodyMedium, color = DsTextSecondary, modifier = Modifier.weight(1f))
                        Text(
                            latest?.getOrNull(i)?.let { "${it.fmt(3)} ${spec.unit}" } ?: "Waiting…",
                            style = MaterialTheme.typography.titleMedium, color = DsTextPrimary, fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            DsCard(Modifier.fillMaxWidth()) {
                SectionTitle("Signal")
                val range = (details.maxRange ?: 1f).coerceAtLeast(0.001f)
                val series = spec.axes.indices.map { axis ->
                    history.map { v ->
                        val x = v.getOrElse(axis) { 0f }
                        if (spec.axes.size == 1) x / range * 100f else (x / range * 50f + 50f)
                    } to colors[axis % 3]
                }
                LineChart(series, Modifier.fillMaxWidth().height(160.dp), showAxis = false)
            }
            if (spec.type == Sensor.TYPE_ACCELEROMETER || spec.type == Sensor.TYPE_GRAVITY) {
                Spacer(Modifier.height(14.dp))
                DsCard(Modifier.fillMaxWidth()) {
                    SectionTitle("Bubble Level")
                    BubbleLevel(latest)
                }
            }
            Spacer(Modifier.height(14.dp))
            DsCard(Modifier.fillMaxWidth()) {
                SectionTitle("Sensor Info")
                InfoRow("Name", details.hwName ?: UNAVAILABLE)
                InfoRow("Vendor", details.vendor ?: UNAVAILABLE)
                InfoRow("Max Range", details.maxRange?.let { "${it.fmt(2)} ${spec.unit}" } ?: UNAVAILABLE)
                InfoRow("Resolution", details.resolution?.let { "${it.fmt(4)} ${spec.unit}" } ?: UNAVAILABLE)
                InfoRow("Power", details.powerMa?.let { "${it.fmt(2)} mA" } ?: UNAVAILABLE)
                InfoRow("Min Delay", details.minDelayUs?.takeIf { it > 0 }?.let { "$it µs" } ?: "On change")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun BubbleLevel(v: FloatArray?) {
    Canvas(Modifier.fillMaxWidth().height(180.dp)) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.height / 2 - 8.dp.toPx()
        drawCircle(DsStroke, r, c, style = Stroke(2.dp.toPx()))
        drawCircle(DsStroke, r / 2, c, style = Stroke(1.dp.toPx()))
        drawLine(DsStroke, Offset(c.x - r, c.y), Offset(c.x + r, c.y))
        drawLine(DsStroke, Offset(c.x, c.y - r), Offset(c.x, c.y + r))
        if (v != null) {
            val g = 9.81f
            val bx = (-v[0] / g).coerceIn(-1f, 1f) * r
            val by = (v[1] / g).coerceIn(-1f, 1f) * r
            val level = abs(v[0]) < 0.3f && abs(v[1]) < 0.3f
            drawCircle(if (level) DsGreen else DsCyan, 16.dp.toPx(), Offset(c.x + bx, c.y + by))
        }
    }
}
