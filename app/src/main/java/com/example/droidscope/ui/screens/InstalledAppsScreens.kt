package com.example.droidscope.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.droidscope.data.*
import com.example.droidscope.ui.AppFilter
import com.example.droidscope.ui.AppSort
import com.example.droidscope.ui.AppsViewModel
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.shareText
import com.example.droidscope.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun InstalledAppsScreen(vm: AppsViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val all by vm.all.collectAsStateWithLifecycle()
    val visible by vm.visible.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    var sortMenu by remember { mutableStateOf(false) }

    // Reload when returning (an app may have been uninstalled from its settings page).
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        var first = true
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) { if (!first) vm.refresh(); first = false } }
        owner.lifecycle.addObserver(obs); onDispose { owner.lifecycle.removeObserver(obs) }
    }

    Column(Modifier.fillMaxSize()) {
        DsTopBar("Installed Apps", onBack) {
            Box {
                IconButton(onClick = { sortMenu = true }) { Icon(Icons.AutoMirrored.Filled.Sort, "Sort", tint = DsTextPrimary) }
                DropdownMenu(sortMenu, { sortMenu = false }, containerColor = DsCardElevated) {
                    AppSort.entries.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(s.label, color = if (s == sort) DsAccent.current.main else DsTextPrimary) },
                            onClick = { vm.sort.value = s; sortMenu = false },
                        )
                    }
                }
            }
        }
        Column(Modifier.padding(horizontal = 18.dp)) {
            SegmentedTabs(AppFilter.entries.map { it.name }, filter.ordinal, { vm.filter.value = AppFilter.entries[it] })
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatBox(all?.size?.toString() ?: "—", "Total Apps", Modifier.weight(1f))
                StatBox(all?.count { !it.isSystem }?.toString() ?: "—", "User Apps", Modifier.weight(1f))
                StatBox(all?.count { it.isSystem }?.toString() ?: "—", "System Apps", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            SearchField(query) { vm.query.value = it }
            Spacer(Modifier.height(12.dp))
        }
        when {
            all == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = DsAccent.current.main) }
            visible.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("No apps match", color = DsTextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
            ) {
                items(visible, key = { it.packageName }) { app -> AppRow(vm, app) { onOpen(app.packageName) } }
                item {
                    UnavailableNote("On Android 11 and later, Android may hide some packages from other apps, so this list can be incomplete.",
                        Modifier.padding(top = 12.dp, start = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(DsCard).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, null, tint = DsTextSecondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("Search apps or packages", color = DsTextMuted, style = MaterialTheme.typography.bodyMedium)
            BasicTextField(
                value, onChange, singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = DsTextPrimary),
                cursorBrush = SolidColor(DsAccent.current.main), modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) Icon(Icons.Filled.Close, "Clear", tint = DsTextSecondary,
            modifier = Modifier.size(20.dp).clickable { onChange("") })
    }
}

@Composable
private fun AppIcon(vm: AppsViewModel, pkg: String, size: Dp) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bmp by produceState<android.graphics.Bitmap?>(null, pkg) {
        value = withContext(Dispatchers.IO) { vm.repo.icon(pkg, px) }
    }
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.25f)).background(DsCardElevated), contentAlignment = Alignment.Center) {
        bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize()) }
    }
}

@Composable
private fun AppRow(vm: AppsViewModel, app: AppSummary, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(vm, app.packageName, 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(app.versionName, style = MaterialTheme.typography.labelSmall, color = DsTextSecondary, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 90.dp))
            if (app.isSystem) Text("System", style = MaterialTheme.typography.labelSmall, color = DsOrange)
        }
    }
}

@Composable
fun AppDetailsScreen(vm: AppsViewModel, packageName: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val d by produceState<AppDetails?>(null, packageName) { value = withContext(Dispatchers.IO) { vm.repo.details(packageName) } }
    var showAllPerms by remember { mutableStateOf(false) }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    val settings = LocalSettings.current

    Column(Modifier.fillMaxSize()) {
        DsTopBar("App Details", onBack) {
            d?.let { det ->
                IconButton(onClick = { ctx.shareText(det.summary.label, appText(det, fmt, settings.sizeUnit)) }) {
                    Icon(Icons.Filled.Share, "Share", tint = DsTextPrimary)
                }
            }
        }
        val det = d ?: run {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = DsAccent.current.main) }
            return@Column
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                AppIcon(vm, packageName, 80.dp)
                Spacer(Modifier.height(12.dp))
                Text(det.summary.label, style = MaterialTheme.typography.titleLarge, color = DsTextPrimary)
                Text(packageName, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val launch = remember(packageName) { vm.repo.launchIntent(packageName) }
                if (launch != null && packageName != ctx.packageName) {
                    GradientButton("Open", Modifier.weight(1f), Icons.AutoMirrored.Filled.OpenInNew) { runCatching { ctx.startActivity(launch) } }
                }
                Box(Modifier.weight(1f)) {
                    OutlinedAccentButton("App Settings", Icons.Filled.Settings) {
                        runCatching {
                            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            DsCard(Modifier.fillMaxWidth()) {
                SectionTitle("Package")
                InfoRow("Version", "${det.summary.versionName} (${det.versionCode})")
                InfoRow("Target SDK", det.targetSdk.toString())
                InfoRow("Minimum SDK", det.minSdk?.toString() ?: UNAVAILABLE)
                InfoRow("APK Size", bytes(det.apkBytes) + if (det.splitCount > 0) " (${det.splitCount + 1} APK files)" else "")
                InfoRow("Installed", fmt.format(Date(det.summary.installedAt)))
                InfoRow("Updated", fmt.format(Date(det.summary.updatedAt)))
                InfoRow("Installer", det.installer ?: if (det.summary.isSystem) "Pre-installed" else UNAVAILABLE)
                InfoRow("Type", if (det.summary.isSystem) "System app" else "User app")
                InfoRow("UID", det.uid.toString())
                InfoRow("Enabled", if (det.enabled) "Yes" else "No")
                if (det.debuggable) InfoRow("Debuggable", "Yes", DsOrange)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("${det.activities}", "Activities", Modifier.weight(1f))
                StatBox("${det.services}", "Services", Modifier.weight(1f))
                StatBox("${det.receivers}", "Receivers", Modifier.weight(1f))
                StatBox("${det.providers}", "Providers", Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            DsCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Permissions", style = MaterialTheme.typography.titleMedium, color = DsTextPrimary, modifier = Modifier.weight(1f))
                    Text("${det.permissions.size} requested · ${det.permissions.count { it.dangerous && it.granted }} sensitive granted",
                        style = MaterialTheme.typography.labelSmall, color = DsTextSecondary)
                }
                Spacer(Modifier.height(8.dp))
                if (det.permissions.isEmpty()) UnavailableNote("This app requests no permissions.")
                val shown = if (showAllPerms) det.permissions else det.permissions.take(8)
                shown.forEach { p -> PermissionRow(p) }
                if (det.permissions.size > 8) {
                    TextButton(onClick = { showAllPerms = !showAllPerms }) {
                        Text(if (showAllPerms) "Show less" else "View all ${det.permissions.size}", color = DsAccent.current.main)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PermissionRow(p: AppPermission) {
    val short = p.name.substringAfterLast('.').replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
    val (icon, tint) = when {
        p.dangerous && p.granted -> Icons.Filled.Shield to DsOrange
        p.granted -> Icons.Filled.CheckCircle to DsGreen
        else -> Icons.Filled.RemoveCircleOutline to DsTextMuted
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(short, style = MaterialTheme.typography.bodyMedium, color = DsTextPrimary, fontWeight = FontWeight.Medium)
            Text(p.name, style = MaterialTheme.typography.labelSmall, color = DsTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            when { p.dangerous && p.granted -> "Sensitive"; p.granted -> "Granted"; else -> "Not granted" },
            style = MaterialTheme.typography.labelSmall, color = tint,
        )
    }
}

private fun appText(d: AppDetails, fmt: DateFormat, unit: SizeUnit) = buildString {
    appendLine("${d.summary.label} (${d.summary.packageName})")
    appendLine("Version: ${d.summary.versionName} (${d.versionCode})")
    appendLine("Target SDK: ${d.targetSdk} · Min SDK: ${d.minSdk ?: "?"}")
    appendLine("APK size: ${formatBytes(d.apkBytes, unit)}")
    appendLine("Installed: ${fmt.format(Date(d.summary.installedAt))}")
    appendLine("Updated: ${fmt.format(Date(d.summary.updatedAt))}")
    appendLine("Installer: ${d.installer ?: "—"}")
    appendLine("Permissions (${d.permissions.size}):")
    d.permissions.forEach { appendLine("  ${it.name}${if (it.granted) " ✓" else ""}") }
    append("— via DroidScope")
}
