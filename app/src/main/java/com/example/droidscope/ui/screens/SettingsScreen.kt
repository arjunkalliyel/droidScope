package com.example.droidscope.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.droidscope.BuildConfig
import com.example.droidscope.data.*
import com.example.droidscope.ui.LiveMetricsViewModel
import com.example.droidscope.ui.ReportsViewModel
import com.example.droidscope.ui.SLOW_REFRESH_SECONDS
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.theme.*
import kotlinx.coroutines.launch
import android.widget.Toast

@Composable
fun SettingsScreen(live: LiveMetricsViewModel, reportsVm: ReportsViewModel, onAbout: () -> Unit) {
    val s by live.settings.collectAsStateWithLifecycle()
    val repo = live.settingsRepo
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf<String?>(null) }
    fun set(block: suspend SettingsRepository.() -> Unit) { scope.launch { repo.block() } }

    Column(Modifier.fillMaxSize()) {
        DsTopBar("Settings", null)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            Group("Appearance") {
                Text("Theme Accent", style = MaterialTheme.typography.bodyMedium, color = DsTextSecondary)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Accent.entries.forEach { a ->
                        val c = a.colors()
                        val selected = s.accent == a
                        Box(
                            Modifier.size(44.dp).clip(CircleShape)
                                .then(if (selected) Modifier.border(2.dp, DsTextPrimary, CircleShape) else Modifier)
                                .padding(if (selected) 5.dp else 0.dp).clip(CircleShape)
                                .background(c.gradient).clickable { set { setAccent(a) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Icon(Icons.Filled.Check, a.name, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                UnavailableNote("DroidScope is dark mode only.")
            }

            Group("Units") {
                Label("Temperature")
                SegmentedTabs(listOf("Celsius (°C)", "Fahrenheit (°F)"), s.tempUnit.ordinal, { set { setTempUnit(TempUnit.entries[it]) } })
                Spacer(Modifier.height(14.dp))
                Label("Storage & Memory")
                SegmentedTabs(listOf("GB (1000)", "GiB (1024)"), s.sizeUnit.ordinal, { set { setSizeUnit(SizeUnit.entries[it]) } })
            }

            Group("Monitoring") {
                ToggleRow(Icons.Filled.Autorenew, "Auto Refresh",
                    if (s.autoRefresh) "Live readings every ${s.refreshSeconds} s" else "Paused — updates every $SLOW_REFRESH_SECONDS s to save battery",
                    s.autoRefresh) { v -> set { setAutoRefresh(v) } }
                if (s.autoRefresh) {
                    Label("Refresh interval")
                    ChipRow(listOf(1, 2, 5), s.refreshSeconds, { "$it s" }) { v -> set { setRefreshSeconds(v) } }
                }
            }

            Group("History") {
                ToggleRow(Icons.Filled.History, "Record History", "Save metric snapshots for the History tab", s.recordHistory) { v ->
                    set { setRecordHistory(v) }
                }
                if (s.recordHistory) {
                    Label("Snapshot interval")
                    ChipRow(HISTORY_INTERVALS, s.historyIntervalMinutes, { if (it == 60) "1 h" else "$it min" }) { v -> set { setHistoryInterval(v) } }
                    ToggleRow(Icons.Filled.Schedule, "Record in Background",
                        if (s.backgroundHistory) "Keeps recording while DroidScope is closed" else "Only while DroidScope is open",
                        s.backgroundHistory) { v -> set { setBackgroundHistory(v) } }
                    if (s.backgroundHistory) UnavailableNote("Android may delay background snapshots to save battery (for example in Doze).")
                }
            }

            Group("Data & Privacy") {
                NavRow(Icons.Filled.DeleteSweep, "Clear History", DsOrange) { confirm = "history" }
                NavRow(Icons.Filled.DeleteForever, "Delete All Reports", DsRed) { confirm = "reports" }
                UnavailableNote("Your data stays on this device. DroidScope has no account or analytics; only ping and speed tests use the internet.",
                    Modifier.padding(top = 6.dp))
            }

            Group("About") {
                NavRow(Icons.Filled.Info, "About DroidScope", DsCyan, trailing = "v${BuildConfig.VERSION_NAME}", onClick = onAbout)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    when (confirm) {
        "history" -> ConfirmDialog("Clear history?", "All recorded snapshots will be deleted.", "Clear",
            onConfirm = { confirm = null; reportsVm.clearHistory(); Toast.makeText(ctx, "History cleared", Toast.LENGTH_SHORT).show() },
            onDismiss = { confirm = null })
        "reports" -> ConfirmDialog("Delete all reports?", "Every saved report will be permanently removed.", "Delete",
            onConfirm = { confirm = null; reportsVm.clearReports(); Toast.makeText(ctx, "Reports deleted", Toast.LENGTH_SHORT).show() },
            onDismiss = { confirm = null })
    }
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = DsTextPrimary, modifier = Modifier.padding(top = 8.dp, bottom = 10.dp, start = 4.dp))
    DsCard(Modifier.fillMaxWidth(), content = content)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = DsTextSecondary, modifier = Modifier.padding(bottom = 8.dp, top = 4.dp))
}

@Composable
private fun ToggleRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val accent = DsAccent.current
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        GlowIcon(icon, accent.main, 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
        }
        Switch(
            checked, onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = accent.main, checkedThumbColor = Color.White,
                uncheckedTrackColor = DsStroke, uncheckedThumbColor = DsTextSecondary, uncheckedBorderColor = DsStroke,
            ),
        )
    }
}

@Composable
private fun <T> ChipRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val accent = DsAccent.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
        options.forEach { o ->
            FilterChip(
                selected = o == selected, onClick = { onSelect(o) },
                label = { Text(label(o)) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = DsCardElevated, labelColor = DsTextSecondary,
                    selectedContainerColor = accent.main.copy(alpha = .3f), selectedLabelColor = DsTextPrimary,
                ),
                border = FilterChipDefaults.filterChipBorder(true, o == selected, borderColor = DsStroke, selectedBorderColor = accent.main),
            )
        }
    }
}

@Composable
private fun NavRow(icon: ImageVector, title: String, tint: Color, trailing: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        GlowIcon(icon, tint, 36.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = DsTextSecondary)
    }
}
