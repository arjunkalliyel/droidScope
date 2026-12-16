package com.example.droidscope.ui.screens

import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.droidscope.data.*
import com.example.droidscope.ui.LiveMetrics
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.theme.*

@Composable
fun StorageScreen(m: LiveMetrics, onBack: () -> Unit) {
    val s = m.storage
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        DsTopBar("Storage Manager", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            DsCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RingGauge(s?.usedPercent, listOf(DsGreen, DsYellow, DsOrange), size = 140.dp) {
                        GaugeLabel("", s?.usedPercent, "Used")
                    }
                    Spacer(Modifier.width(20.dp))
                    Column {
                        StorageStat("Total Storage", s?.totalBytes)
                        StorageStat("Used Space", s?.usedBytes)
                        StorageStat("Free Space", s?.freeBytes)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            GradientButton("Free Up Space") {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }
            }
            UnavailableNote(
                "Opens Android's storage settings. Per-category breakdown (apps, images, videos) requires usage-access permission and is planned for a later release.",
                Modifier.padding(top = 10.dp, start = 4.dp, bottom = 20.dp),
            )
        }
    }
}

@Composable
private fun StorageStat(label: String, value: Long?) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
    Text(value?.let { bytes(it) } ?: "—", style = MaterialTheme.typography.titleLarge, color = DsTextPrimary,
        modifier = Modifier.padding(bottom = 8.dp))
}
