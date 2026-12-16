package com.example.droidscope.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.droidscope.data.HardwareTester
import com.example.droidscope.data.ReportSection
import com.example.droidscope.data.db.ReportType
import com.example.droidscope.ui.ReportsViewModel
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.theme.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class HwTest(val title: String, val icon: ImageVector, val tint: Color) {
    Camera("Camera", Icons.Filled.PhotoCamera, DsBlue),
    Flashlight("Flashlight", Icons.Filled.FlashlightOn, DsYellow),
    Speaker("Speaker", Icons.AutoMirrored.Filled.VolumeUp, DsOrange),
    Microphone("Microphone", Icons.Filled.Mic, DsGreen),
    Vibration("Vibration", Icons.Filled.Vibration, DsPurple),
}


sealed interface HwStatus {
    data object NotTested : HwStatus
    data object Running : HwStatus
    data class Passed(val detail: String) : HwStatus
    data class Failed(val detail: String) : HwStatus
    data class Unavailable(val detail: String) : HwStatus
}

private class Question(val text: String, val answer: CompletableDeferred<Boolean>)

@Composable
fun HardwareTestScreen(reportsVm: ReportsViewModel, onBack: () -> Unit, onOpenReport: (Long) -> Unit) {
    val ctx = LocalContext.current
    val tester = remember { HardwareTester(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val results = remember { mutableStateMapOf<HwTest, HwStatus>() }
    var question by remember { mutableStateOf<Question?>(null) }
    var micLevel by remember { mutableFloatStateOf(0f) }
    var job by remember { mutableStateOf<Job?>(null) }
    var permissionResult by remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permissionResult?.complete(it) }

    DisposableEffect(Unit) { onDispose { tester.setTorch(false); tester.vibrator?.cancel() } }

    suspend fun ensurePermission(p: String): Boolean {
        if (ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED) return true
        val d = CompletableDeferred<Boolean>(); permissionResult = d
        permLauncher.launch(p)
        return d.await()
    }

    suspend fun ask(text: String): Boolean {
        val d = CompletableDeferred<Boolean>(); question = Question(text, d)
        return d.await().also { question = null }
    }

    suspend fun run(t: HwTest) {
        results[t] = HwStatus.Running
        results[t] = when (t) {
            HwTest.Camera -> when {
                !tester.hasCamera -> HwStatus.Unavailable("No camera")
                !ensurePermission(Manifest.permission.CAMERA) -> HwStatus.Failed("Permission denied")
                else -> {
                    val cams = tester.testCameras()
                    val ok = cams.count { it.opened }
                    val detail = cams.joinToString(", ") { "${it.facing}${if (it.opened) "" else " ✗"}" }
                    if (cams.isNotEmpty() && ok == cams.size) HwStatus.Passed("$ok camera${if (ok > 1) "s" else ""}: $detail")
                    else HwStatus.Failed("$ok/${cams.size} opened: $detail")
                }
            }
            HwTest.Flashlight -> if (!tester.hasFlash) HwStatus.Unavailable("No flash") else {
                if (!tester.setTorch(true)) HwStatus.Failed("Could not turn on")
                else {
                    val seen = ask("Is the flashlight on?")
                    tester.setTorch(false)
                    if (seen) HwStatus.Passed("Confirmed by you") else HwStatus.Failed("Not seen")
                }
            }
            HwTest.Speaker -> {
                tester.playTone()
                if (ask("Did you hear a rising tone? (Check media volume is up.)")) HwStatus.Passed("Confirmed by you")
                else HwStatus.Failed("Tone not heard")
            }
            HwTest.Microphone -> when {
                !tester.hasMicrophone -> HwStatus.Unavailable("No microphone")
                !ensurePermission(Manifest.permission.RECORD_AUDIO) -> HwStatus.Failed("Permission denied")
                else -> {
                    val peak = tester.recordLevels { micLevel = it }
                    micLevel = 0f
                    when {
                        peak == null -> HwStatus.Failed("Could not start recording")
                        peak > 0.05f -> HwStatus.Passed("Peak level ${(peak * 100).toInt()}%")
                        else -> HwStatus.Failed("No sound detected (peak ${(peak * 100).toInt()}%)")
                    }
                }
            }
            HwTest.Vibration -> if (!tester.hasVibrator) HwStatus.Unavailable("No vibrator") else {
                tester.vibrate()
                if (ask("Did the phone vibrate?")) HwStatus.Passed("Confirmed by you") else HwStatus.Failed("Not felt")
            }
        }
    }

    fun start(block: suspend () -> Unit) {
        if (job?.isActive == true) return
        job = scope.launch { block() }
    }
    val busy = job?.isActive == true

    Column(Modifier.fillMaxSize()) {
        DsTopBar("Hardware Test", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            HwTest.entries.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { t ->
                        HwTile(t, results[t] ?: HwStatus.NotTested, if (t == HwTest.Microphone) micLevel else null, Modifier.weight(1f)) {
                            start { run(t) }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            GradientButton(if (busy) "Testing…" else "Run Full Test", icon = Icons.Filled.PlayArrow) {
                start { HwTest.entries.forEach { run(it) } }
            }
            Spacer(Modifier.height(14.dp))
            SummaryCard(results)
            if (results.values.any { it !is HwStatus.NotTested && it !is HwStatus.Running } && !busy) {
                Spacer(Modifier.height(12.dp))
                OutlinedAccentButton("Save as Report", Icons.Filled.Save) {
                    val sections = listOf(ReportSection("Hardware Test", HwTest.entries.map { t -> t.title to label(results[t] ?: HwStatus.NotTested) }))
                    val passed = results.values.count { it is HwStatus.Passed }
                    val tested = results.values.count { it is HwStatus.Passed || it is HwStatus.Failed }
                    reportsVm.saveCustom(ReportType.HARDWARE, "$passed of $tested tests passed", sections, onOpenReport)
                }
            }
            UnavailableNote(
                "Camera and microphone are checked automatically. Speaker, vibration and flashlight need you to confirm, since the phone can't sense its own output.",
                Modifier.padding(top = 12.dp, start = 4.dp, bottom = 24.dp),
            )
        }
    }

    question?.let { q ->
        AlertDialog(
            onDismissRequest = {},
            containerColor = DsCardElevated,
            title = { Text("Confirm", color = DsTextPrimary, style = MaterialTheme.typography.titleLarge) },
            text = { Text(q.text, color = DsTextSecondary, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = { TextButton(onClick = { q.answer.complete(true) }) { Text("Yes", color = DsGreen, fontWeight = FontWeight.SemiBold) } },
            dismissButton = { TextButton(onClick = { q.answer.complete(false) }) { Text("No", color = DsRed, fontWeight = FontWeight.SemiBold) } },
        )
    }
}

private fun label(s: HwStatus) = when (s) {
    HwStatus.NotTested -> "Not tested"
    HwStatus.Running -> "Testing"
    is HwStatus.Passed -> "OK — ${s.detail}"
    is HwStatus.Failed -> "Failed — ${s.detail}"
    is HwStatus.Unavailable -> "Unavailable — ${s.detail}"
}

@Composable
private fun HwTile(t: HwTest, status: HwStatus, level: Float?, modifier: Modifier, onClick: () -> Unit) {
    DsCard(modifier, onClick = onClick) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(t.icon, null, tint = t.tint, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(8.dp))
            Text(t.title, style = MaterialTheme.typography.titleMedium, color = DsTextPrimary)
            Spacer(Modifier.height(4.dp))
            val (icon, text, color) = when (status) {
                HwStatus.NotTested -> Triple(null, "Tap to test", DsTextSecondary)
                HwStatus.Running -> Triple(null, "Testing…", DsCyan)
                is HwStatus.Passed -> Triple(Icons.Filled.CheckCircle, "OK", DsGreen)
                is HwStatus.Failed -> Triple(Icons.Filled.Cancel, "Failed", DsRed)
                is HwStatus.Unavailable -> Triple(Icons.Filled.RemoveCircle, "N/A", DsTextMuted)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) { Icon(icon, null, tint = color, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
                Text(text, style = MaterialTheme.typography.labelMedium, color = color)
            }
            if (status == HwStatus.Running && level != null) {
                val anim by animateFloatAsState(level.coerceIn(0f, 1f), label = "mic")
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { anim }, Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = DsGreen, trackColor = DsStroke, strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
                )
                Text("Speak or clap", style = MaterialTheme.typography.labelSmall, color = DsTextSecondary)
            }
            val detail = when (status) { is HwStatus.Passed -> status.detail; is HwStatus.Failed -> status.detail; is HwStatus.Unavailable -> status.detail; else -> null }
            if (detail != null) Text(detail, style = MaterialTheme.typography.labelSmall, color = DsTextMuted, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

@Composable
private fun SummaryCard(results: Map<HwTest, HwStatus>) {
    val done = results.values.filter { it is HwStatus.Passed || it is HwStatus.Failed }
    val failed = results.filterValues { it is HwStatus.Failed }.keys
    val allTested = HwTest.entries.all { results[it].let { s -> s is HwStatus.Passed || s is HwStatus.Failed || s is HwStatus.Unavailable } }
    val (icon, title, msg, color) = when {
        done.isEmpty() -> Quad(Icons.Filled.Info, "Ready to test", "Tap a tile, or run the full test.", DsCyan)
        failed.isNotEmpty() -> Quad(Icons.Filled.Warning, "${failed.size} test${if (failed.size > 1) "s" else ""} failed",
            failed.joinToString(", ") { it.title } + " — check settings or retry.", DsOrange)
        allTested -> Quad(Icons.Filled.CheckCircle, "All Hardware Passed!", "Your device hardware is working properly.", DsGreen)
        else -> Quad(Icons.Filled.CheckCircle, "${done.size} passed so far", "Keep going to finish the test.", DsGreen)
    }
    DsCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = color)
                Text(msg, style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
            }
        }
    }
}

private data class Quad(val a: ImageVector, val b: String, val c: String, val d: Color)
