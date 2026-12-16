package com.example.droidscope.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.droidscope.data.*
import com.example.droidscope.ui.ImmersiveMode
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.navigation.Routes
import com.example.droidscope.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private enum class Pattern { Colors, Grid, Gradient, Full }

private val testColors = listOf(
    Color.Red to "Red", Color.Green to "Green", Color.Blue to "Blue", Color.White to "White",
    Color.Black to "Black", Color(0xFF808080) to "Gray", Color.Cyan to "Cyan", Color.Magenta to "Magenta", Color.Yellow to "Yellow",
)

@Composable
fun DisplayTestScreen(repo: DeviceInfoRepository, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val info = remember { repo.display() }
    var pattern by remember { mutableStateOf<Pattern?>(null) }
    val fps = rememberMeasuredFps()

    Column(Modifier.fillMaxSize()) {
        DsTopBar("Display Test", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()) {
            Box(
                Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(DsPurple, DsPink, DsOrange, DsYellow, DsGreen, DsCyan, DsBlue))),
                contentAlignment = Alignment.BottomStart,
            ) {
                Text("${info.widthPx} × ${info.heightPx}", style = MaterialTheme.typography.headlineMedium, color = Color.White,
                    modifier = Modifier.padding(16.dp))
            }
            Spacer(Modifier.height(14.dp))
            DsCard(Modifier.fillMaxWidth()) {
                InfoRow("Resolution", "${info.widthPx} × ${info.heightPx}")
                InfoRow("Refresh Rate (reported)", "${info.refreshRateHz.fmt(0)} Hz")
                InfoRow("Measured Frame Rate", fps?.let { "${it.fmt(0)} fps" } ?: "Measuring…")
                InfoRow("Supported Rates", info.supportedRefreshRates.joinToString(" / ") { it.fmt(0) }.ifBlank { null }?.let { "$it Hz" } ?: UNAVAILABLE)
                InfoRow("Screen Size", info.diagonalInches?.let { "${it.fmt(1)}\"" } ?: UNAVAILABLE)
                InfoRow("Pixel Density", "${info.densityDpi} dpi")
                InfoRow("HDR", info.hdr?.let { if (it) "Supported" else "Not supported" } ?: UNAVAILABLE)
            }
            UnavailableNote("Measured frame rate counts frames drawn on this screen; it can be lower than the panel's rate if the system limits it.",
                Modifier.padding(top = 8.dp, start = 4.dp))
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TestTile(Icons.Filled.Palette, "Color Test", DsPink, Modifier.weight(1f)) { pattern = Pattern.Colors }
                TestTile(Icons.Filled.GridOn, "Grid Test", DsCyan, Modifier.weight(1f)) { pattern = Pattern.Grid }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TestTile(Icons.Filled.Gradient, "Gradient Test", DsOrange, Modifier.weight(1f)) { pattern = Pattern.Gradient }
                TestTile(Icons.Filled.TouchApp, "Touch Test", DsBlue, Modifier.weight(1f)) { onNavigate(Routes.TOUCH_TEST) }
            }
            Spacer(Modifier.height(16.dp))
            GradientButton("Start Full Test", icon = Icons.Filled.PlayArrow) { pattern = Pattern.Full }
            UnavailableNote("Full-screen tests: tap to go to the next pattern, press back to exit. Look for dead or stuck pixels, uneven backlight and banding.",
                Modifier.padding(top = 10.dp, start = 4.dp, bottom = 24.dp))
        }
    }

    pattern?.let { p -> FullscreenPattern(p) { pattern = null } }
}

/** Counts frames for 1-second windows using the Compose frame clock. */
@Composable
private fun rememberMeasuredFps(): Float? {
    var fps by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(Unit) {
        while (isActive) {
            var frames = 0
            val start = withFrameNanos { it }
            var now = start
            while (now - start < 1_000_000_000L) { now = withFrameNanos { it }; frames++ }
            fps = frames * 1e9f / (now - start)
        }
    }
    return fps
}

@Composable
private fun TestTile(icon: ImageVector, title: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    DsCard(modifier, onClick = onClick) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(30.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = DsTextPrimary)
        }
    }
}

private sealed interface Step {
    data class Solid(val color: Color, val name: String) : Step
    data object Grid : Step
    data object Gradient : Step
}

@Composable
private fun FullscreenPattern(pattern: Pattern, onExit: () -> Unit) {
    ImmersiveMode()
    BackHandler(onBack = onExit)
    val steps: List<Step> = remember(pattern) {
        val solids = testColors.map { Step.Solid(it.first, it.second) }
        when (pattern) {
            Pattern.Colors -> solids
            Pattern.Grid -> listOf(Step.Grid)
            Pattern.Gradient -> listOf(Step.Gradient)
            Pattern.Full -> solids + Step.Grid + Step.Gradient
        }
    }
    var index by remember { mutableIntStateOf(0) }
    var showHint by remember { mutableStateOf(true) }
    LaunchedEffect(index) { showHint = true; delay(1500); showHint = false }

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .clickable(remember { MutableInteractionSource() }, indication = null) {
                if (index < steps.lastIndex) index++ else onExit()
            },
    ) {
        when (val s = steps[index]) {
            is Step.Solid -> Box(Modifier.fillMaxSize().background(s.color))
            Step.Grid -> Canvas(Modifier.fillMaxSize()) {
                val step = 24.dp.toPx()
                var x = 0f; while (x <= size.width) { drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
                var y = 0f; while (y <= size.height) { drawLine(Color.White, Offset(0f, y), Offset(size.width, y), 1f); y += step }
                drawLine(Color.Red, Offset.Zero, Offset(size.width, size.height), 2f)
                drawLine(Color.Red, Offset(size.width, 0f), Offset(0f, size.height), 2f)
            }
            Step.Gradient -> Column(Modifier.fillMaxSize()) {
                listOf(Color.White, Color.Red, Color.Green, Color.Blue).forEach { c ->
                    Box(Modifier.weight(1f).fillMaxWidth().background(Brush.horizontalGradient(listOf(Color.Black, c))))
                }
            }
        }
        if (showHint) {
            val label = when (val s = steps[index]) { is Step.Solid -> s.name; Step.Grid -> "Grid"; Step.Gradient -> "Gradients" }
            Text(
                "$label · ${index + 1}/${steps.size} · tap for next",
                style = MaterialTheme.typography.labelLarge, color = Color.White,
                modifier = Modifier.align(Alignment.Center).clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = .6f)).padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}
