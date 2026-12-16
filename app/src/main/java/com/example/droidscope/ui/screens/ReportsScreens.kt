package com.example.droidscope.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.droidscope.data.*
import com.example.droidscope.data.db.ReportEntity
import com.example.droidscope.data.db.ReportType
import com.example.droidscope.data.db.SnapshotEntity
import com.example.droidscope.ui.*
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun ReportType.visual(): Pair<ImageVector, Color> = when (this) {
    ReportType.FULL -> Icons.Filled.HealthAndSafety to DsYellow
    ReportType.SYSTEM -> Icons.Filled.PhoneAndroid to DsBlue
    ReportType.PERFORMANCE -> Icons.AutoMirrored.Filled.ShowChart to DsPurple
    ReportType.BATTERY -> Icons.Filled.BatteryChargingFull to DsGreen
    ReportType.SENSORS -> Icons.Filled.Sensors to DsOrange
    ReportType.HARDWARE -> Icons.Filled.Build to DsCyan
}

@Composable
fun ReportsScreen(
    reportsVm: ReportsViewModel,
    live: LiveMetricsViewModel,
    onOpenReport: (Long) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        DsTopBar("Reports & History", null)
        SegmentedTabs(listOf("Reports", "History"), tab, { tab = it }, Modifier.padding(horizontal = 18.dp))
        Spacer(Modifier.height(14.dp))
        if (tab == 0) ReportsTab(reportsVm, live, onOpenReport)
        else HistoryTab(reportsVm, live.settings.collectAsStateWithLifecycle().value)
    }
}

@Composable
private fun ReportsTab(vm: ReportsViewModel, live: LiveMetricsViewModel, onOpen: (Long) -> Unit) {
    val reports by vm.reports.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var showPicker by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            GradientButton(if (busy) "Generating…" else "Generate New Report", icon = Icons.Filled.Add) { if (!busy) showPicker = true }
        }
        if (reports.isEmpty()) item {
            DsCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    GlowIcon(Icons.Filled.Description, DsAccent.current.main, 64.dp)
                    Spacer(Modifier.height(12.dp))
                    Text("No reports yet", style = MaterialTheme.typography.titleMedium, color = DsTextPrimary)
                    Text("Generate a report to capture a snapshot of this device's health.",
                        style = MaterialTheme.typography.bodySmall, color = DsTextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        } else item {
            DsCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                reports.forEachIndexed { i, r ->
                    ReportRow(r, onClick = { onOpen(r.id) }, onShare = {
                        ctx.shareText(r.type.title, ReportGenerator.toPlainText(r))
                    })
                    if (i != reports.lastIndex) HorizontalDivider(color = DsStroke.copy(alpha = .5f), modifier = Modifier.padding(horizontal = 14.dp))
                }
            }
        }
        if (reports.isNotEmpty()) item {
            OutlinedAccentButton("Share All Reports", Icons.Filled.Share) {
                scope.launch { ctx.shareText("DroidScope reports", vm.allReportsText()) }
            }
        }
    }

    if (showPicker) ReportTypePicker(onDismiss = { showPicker = false }) { type ->
        showPicker = false
        vm.generate(type, live, onOpen)
    }
}

@Composable
private fun ReportRow(r: ReportEntity, onClick: () -> Unit, onShare: () -> Unit) {
    val (icon, tint) = r.type.visual()
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, tint)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(r.type.title, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary)
            Text(ReportGenerator.formatDate(r.createdAt), style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
            Text(r.summary, style = MaterialTheme.typography.bodySmall, color = DsTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onShare) { Icon(Icons.Filled.Share, "Share", tint = DsTextSecondary) }
    }
}

@Composable
private fun ReportTypePicker(onDismiss: () -> Unit, onPick: (ReportType) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DsCardElevated,
        title = { Text("Generate Report", style = MaterialTheme.typography.titleLarge, color = DsTextPrimary) },
        text = {
            Column {
                ReportType.entries.filter { it != ReportType.HARDWARE }.forEach { t ->
                    val (icon, tint) = t.visual()
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPick(t) }.padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(icon, tint, 38.dp, 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(t.title, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = DsTextSecondary) } },
    )
}

@Composable
fun OutlinedAccentButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    val accent = DsAccent.current
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, accent.main, RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = accent.main, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = DsTextPrimary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun HistoryTab(vm: ReportsViewModel, settings: AppSettings) {
    val snaps by vm.snapshots.collectAsStateWithLifecycle()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DsCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Trends", style = MaterialTheme.typography.titleMedium, color = DsTextPrimary, modifier = Modifier.weight(1f))
                    LegendDot(DsGreen, "Battery"); Spacer(Modifier.width(12.dp)); LegendDot(DsPurple, "RAM")
                }
                Spacer(Modifier.height(12.dp))
                if (snaps.size < 2) UnavailableNote("Trends appear once at least two snapshots are recorded.")
                else {
                    val chrono = snaps.take(HISTORY_POINTS).reversed()
                    LineChart(
                        listOf(
                            chrono.mapNotNull { it.batteryLevel?.toFloat() } to DsGreen,
                            chrono.mapNotNull { it.ramUsedPercent } to DsPurple,
                        ),
                        Modifier.fillMaxWidth().height(150.dp),
                        maxPoints = chrono.size.coerceAtLeast(2),
                    )
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Text(shortTime(chrono.first().timestamp), style = MaterialTheme.typography.labelSmall, color = DsTextSecondary,
                            modifier = Modifier.weight(1f).padding(start = 32.dp))
                        Text(shortTime(chrono.last().timestamp), style = MaterialTheme.typography.labelSmall, color = DsTextSecondary)
                    }
                }
            }
        }
        item {
            UnavailableNote(
                if (settings.recordHistory) "Snapshots are recorded every ${settings.historyIntervalMinutes} min${if (settings.backgroundHistory) ", even when DroidScope is closed," else " while DroidScope is open"} and whenever you generate a report. Kept for 30 days."
                else "History recording is off. Turn it on in Settings.",
                Modifier.padding(horizontal = 4.dp),
            )
        }
        if (snaps.isNotEmpty()) item {
            DsCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                snaps.forEachIndexed { i, s ->
                    SnapshotRow(s)
                    if (i != snaps.lastIndex) HorizontalDivider(color = DsStroke.copy(alpha = .5f), modifier = Modifier.padding(horizontal = 14.dp))
                }
            }
        }
    }
}

@Composable
private fun SnapshotRow(s: SnapshotEntity) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        GlowIcon(if (s.charging == true) Icons.Filled.BatteryChargingFull else Icons.Filled.History, if (s.charging == true) DsGreen else DsCyan, 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(ReportGenerator.formatDate(s.timestamp), style = MaterialTheme.typography.titleSmall, color = DsTextPrimary)
            Text(
                listOfNotNull(
                    s.batteryLevel?.let { "Battery $it%" },
                    s.batteryTempC?.let { temp(it) },
                    s.ramUsedPercent?.let { "RAM ${it.fmt(0)}%" },
                    s.thermalStatus?.let { "Thermal $it" },
                ).joinToString("  ·  ").ifBlank { UNAVAILABLE },
                style = MaterialTheme.typography.bodySmall, color = DsTextSecondary,
            )
        }
    }
}

private fun shortTime(ts: Long): String = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(ts))

@Composable
fun ReportDetailScreen(vm: ReportsViewModel, id: Long, onBack: () -> Unit) {
    val report by remember(id) { vm.report(id) }.collectAsStateWithLifecycle(initialValue = null)
    val ctx = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    val r = report
    Column(Modifier.fillMaxSize()) {
        DsTopBar(r?.type?.title ?: "Report", onBack) {
            if (r != null) {
                IconButton(onClick = {
                    runCatching { ctx.startActivity(PdfExporter.export(ctx, r)) }
                        .onFailure { android.widget.Toast.makeText(ctx, "Couldn't create PDF", android.widget.Toast.LENGTH_SHORT).show() }
                }) {
                    Icon(Icons.Filled.PictureAsPdf, "Export PDF", tint = DsTextPrimary)
                }
                IconButton(onClick = { ctx.shareText(r.type.title, ReportGenerator.toPlainText(r)) }) {
                    Icon(Icons.Filled.Share, "Share", tint = DsTextPrimary)
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Outlined.DeleteOutline, "Delete", tint = DsTextPrimary)
                }
            }
        }
        if (r == null) return@Column
        val sections = remember(r.contentJson) { ReportGenerator.decode(r.contentJson) }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            val (icon, tint) = r.type.visual()
            DsCard(Modifier.fillMaxWidth(), brush = Brush.linearGradient(listOf(tint.copy(alpha = .25f), DsCard))) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(icon, tint, 52.dp, 26.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(r.deviceName, style = MaterialTheme.typography.titleMedium, color = DsTextPrimary)
                        Text(ReportGenerator.formatDate(r.createdAt), style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
                        Text(r.summary, style = MaterialTheme.typography.bodySmall, color = tint, fontWeight = FontWeight.Medium)
                    }
                }
            }
            sections.forEach { sec ->
                Spacer(Modifier.height(14.dp))
                DsCard(Modifier.fillMaxWidth()) {
                    SectionTitle(sec.title)
                    sec.rows.forEach { (k, v) -> InfoRow(k, v) }
                }
            }
            UnavailableNote("Values were captured from Android APIs at the time shown. \"Unavailable\" means this device doesn't expose that reading.",
                Modifier.padding(top = 12.dp, start = 4.dp, bottom = 24.dp))
        }
    }
    if (confirmDelete && r != null) ConfirmDialog(
        "Delete report?", "This report will be permanently removed.", "Delete",
        onConfirm = { confirmDelete = false; vm.delete(r.id); onBack() },
        onDismiss = { confirmDelete = false },
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DsCardElevated,
        title = { Text(title, color = DsTextPrimary, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text, color = DsTextSecondary, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = DsRed, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = DsTextSecondary) } },
    )
}
