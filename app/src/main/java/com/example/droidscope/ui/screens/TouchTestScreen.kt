package com.example.droidscope.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.droidscope.ui.components.*
import com.example.droidscope.ui.theme.*

private val fingerColors = listOf(DsCyan, DsPurple, DsGreen, DsOrange, DsPink, DsYellow, DsBlue, DsRed, Color.White, Color(0xFF9CFF57))

@Composable
fun TouchTestScreen(onBack: () -> Unit) {
    val active = remember { mutableStateMapOf<PointerId, Pair<Offset, Int>>() }
    val trails = remember { mutableStateListOf<Pair<List<Offset>, Color>>() }
    val current = remember { mutableStateMapOf<PointerId, List<Offset>>() }
    var maxPoints by remember { mutableIntStateOf(0) }
    var touched by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        DsTopBar("Touch Test", onBack)
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp)
                .then(Modifier)
        ) {
            DsCard(Modifier.fillMaxSize(), padding = 0.dp) {
                Box(
                    Modifier.fillMaxSize().pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { c ->
                                    if (c.pressed) {
                                        val slot = active[c.id]?.second ?: (0..9).first { s -> active.values.none { it.second == s } }
                                        active[c.id] = c.position to slot
                                        current[c.id] = (current[c.id] ?: emptyList()) + c.position
                                    } else {
                                        val slot = active.remove(c.id)?.second ?: 0
                                        current.remove(c.id)?.let { if (it.size > 1) trails.add(it to fingerColors[slot % fingerColors.size]) }
                                        if (trails.size > 60) trails.removeAt(0)
                                    }
                                    c.consume()
                                }
                                touched = true
                                maxPoints = maxOf(maxPoints, active.size)
                            }
                        }
                    },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        fun drawTrail(pts: List<Offset>, color: Color, alpha: Float) {
                            if (pts.size < 2) return
                            val path = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                            drawPath(path, color.copy(alpha = alpha), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                        }
                        trails.forEach { (pts, color) -> drawTrail(pts, color, .45f) }
                        current.forEach { (id, pts) ->
                            val slot = active[id]?.second ?: 0
                            drawTrail(pts, fingerColors[slot % fingerColors.size], .9f)
                        }
                        active.values.forEach { (pos, slot) ->
                            val c = fingerColors[slot % fingerColors.size]
                            drawCircle(c.copy(alpha = .18f), 70.dp.toPx(), pos)
                            drawCircle(c, 44.dp.toPx(), pos, style = Stroke(3.dp.toPx()))
                            drawLine(c.copy(alpha = .35f), Offset(0f, pos.y), Offset(size.width, pos.y), 1.dp.toPx())
                            drawLine(c.copy(alpha = .35f), Offset(pos.x, 0f), Offset(pos.x, size.height), 1.dp.toPx())
                        }
                    }
                    if (!touched) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.TouchApp, null, tint = DsAccent.current.main, modifier = Modifier.size(96.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Touch the screen\nwith several fingers", style = MaterialTheme.typography.titleMedium,
                            color = DsTextPrimary, textAlign = TextAlign.Center)
                        Text("Draw across the edges to find dead zones", style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
                    }
                    active.values.forEach { (pos, slot) ->
                        Text("${slot + 1}", style = MaterialTheme.typography.titleMedium, color = fingerColors[slot % fingerColors.size],
                            modifier = Modifier.offset { androidx.compose.ui.unit.IntOffset(pos.x.toInt() - 12, pos.y.toInt() - 150) })
                    }
                }
            }
        }
        Column(Modifier.padding(18.dp).navigationBarsPadding()) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatBox("${active.size}", "Touch Points", Modifier.weight(1f))
                StatBox("$maxPoints", "Max Detected", Modifier.weight(1f))
                DsCard(Modifier.weight(1f), padding = 12.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (touched) "Working" else "Waiting", style = MaterialTheme.typography.titleMedium,
                                color = if (touched) DsGreen else DsTextSecondary)
                            if (touched) Icon(Icons.Filled.CheckCircle, null, tint = DsGreen, modifier = Modifier.padding(start = 4.dp).size(16.dp))
                        }
                        Text("Status", style = MaterialTheme.typography.bodySmall, color = DsTextSecondary)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GradientButton("Clear") { trails.clear(); current.clear(); maxPoints = active.size; touched = false }
        }
    }
}
