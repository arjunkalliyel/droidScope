package com.example.droidscope.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.droidscope.BuildConfig
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.navigation.Routes
import com.example.droidscope.ui.theme.*
import androidx.compose.ui.draw.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AboutScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        DsTopBar("About DroidScope", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                val accent = DsAccent.current.main
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .5f), Color.Transparent)), size.minDimension / 2)
                }
                // Same artwork as the launcher icon (the 108dp foreground layer, artwork fills ~45% of it).
                androidx.compose.foundation.Image(
                    androidx.compose.ui.res.painterResource(com.example.droidscope.R.drawable.ic_launcher_foreground),
                    contentDescription = null, modifier = Modifier.fillMaxSize().scale(1.5f),
                )
            }
            BrandWordmark(fontSize = 36)
            Spacer(Modifier.height(8.dp))
            Text("Explore • Monitor • Diagnose\nyour Android Device", style = MaterialTheme.typography.bodyMedium,
                color = DsTextSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            DsCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                // Same icon size and padding as the rows below so the column lines up.
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Info, null, tint = DsTextSecondary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("Version", style = MaterialTheme.typography.titleSmall, color = DsTextPrimary, modifier = Modifier.weight(1f))
                    Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.titleMedium, color = DsTextSecondary)
                }
                HorizontalDivider(color = DsStroke.copy(alpha = .5f))
                AboutRow(Icons.Filled.Description, "Open Source Licenses") { onNavigate(Routes.LICENSES) }
                AboutRow(Icons.Filled.PrivacyTip, "Privacy Policy") { onNavigate(Routes.PRIVACY) }
            }
            Spacer(Modifier.height(24.dp))
            Text("Made with ♥ for Android users", style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
            Text("© 2026 DroidScope", style = MaterialTheme.typography.bodySmall, color = DsTextMuted)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AboutRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    ListItemRowPlain(icon, title, onClick)
}

@Composable
private fun ListItemRowPlain(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = DsTextSecondary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = DsTextSecondary)
    }
}

private data class License(val name: String, val license: String, val note: String)

private val libraries = listOf(
    License("Jetpack Compose (UI, Material 3, Icons)", "Apache License 2.0", "The Android Open Source Project"),
    License("AndroidX Core, Activity, Lifecycle", "Apache License 2.0", "The Android Open Source Project"),
    License("AndroidX Navigation Compose", "Apache License 2.0", "The Android Open Source Project"),
    License("AndroidX Room", "Apache License 2.0", "The Android Open Source Project"),
    License("AndroidX DataStore", "Apache License 2.0", "The Android Open Source Project"),
    License("Kotlin & kotlinx.coroutines", "Apache License 2.0", "JetBrains s.r.o."),
    License("Inter typeface", "SIL Open Font License 1.1", "The Inter Project Authors"),
)

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var expanded by remember { mutableStateOf<String?>(null) }
    val interText by produceState("") {
        value = withContext(Dispatchers.IO) { runCatching { ctx.assets.open("inter_license.txt").bufferedReader().readText() }.getOrDefault("") }
    }
    Column(Modifier.fillMaxSize()) {
        DsTopBar("Open Source Licenses", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            DsCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                libraries.forEachIndexed { i, lib ->
                    Column(Modifier.fillMaxWidth().clickable { expanded = if (expanded == lib.name) null else lib.name }.padding(16.dp)) {
                        Text(lib.name, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary)
                        Text("${lib.license} · ${lib.note}", style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
                        if (expanded == lib.name) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (lib.license.startsWith("SIL")) interText.ifBlank { "SIL Open Font License 1.1 — https://openfontlicense.org" }
                                else APACHE_SUMMARY,
                                style = MaterialTheme.typography.bodySmall, color = DsTextMuted,
                            )
                        }
                    }
                    if (i != libraries.lastIndex) HorizontalDivider(color = DsStroke.copy(alpha = .5f), modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            UnavailableNote("Tap a library to view its license.", Modifier.padding(12.dp))
        }
    }
}

private const val APACHE_SUMMARY = """Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with the License. You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License."""

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val points = listOf(
        Icons.Filled.PhoneAndroid to ("Everything stays on your device" to "Readings, reports, history and settings are stored only in DroidScope's private storage. DroidScope has no account and no analytics, and never uploads your data."),
        Icons.Filled.Wifi to ("Network Tools" to "Ping and speed tests contact only the server you test against. Speed tests use Cloudflare's public speed-test service (speed.cloudflare.com), which sees your IP address like any website does; the test data is random and contains nothing from your device."),
        Icons.Filled.LocationOn to ("Location permission" to "Optional. Android requires it to reveal your Wi-Fi network name. DroidScope never reads or stores your location."),
        Icons.Filled.Share to ("You choose what to share" to "Reports leave the device only when you tap Share and pick an app to send them with."),
        Icons.Filled.PhotoCamera to ("Camera & microphone" to "Used only while you run a Hardware Test. Nothing is photographed or saved; the microphone level is measured and discarded."),
        Icons.Filled.Apps to ("Installed apps" to "App details are read on demand to display them. The list is never stored or transmitted."),
        Icons.Filled.Delete to ("You're in control" to "Clear history or delete reports any time in Settings → Data & Privacy. Uninstalling DroidScope removes all its data."),
    )
    Column(Modifier.fillMaxSize()) {
        DsTopBar("Privacy Policy", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            points.forEach { (icon, tx) ->
                DsCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Row {
                        GlowIcon(icon, DsAccent.current.main, 36.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(tx.first, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(tx.second, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
