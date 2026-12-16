package com.example.droidscope.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.droidscope.ui.theme.*

/** Circular gauge (0..100). Pass null to render an empty, "unavailable" ring. */
@Composable
fun RingGauge(
    percent: Float?,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    stroke: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val anim by animateFloatAsState((percent ?: 0f).coerceIn(0f, 100f), tween(700), label = "gauge")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            val tl = Offset(sw / 2, sw / 2)
            drawArc(DsStroke, 0f, 360f, false, tl, arcSize, style = Stroke(sw))
            if (percent != null) {
                val sweep = anim / 100f * 360f
                drawArc(
                    Brush.sweepGradient(colors + colors.first()), -90f, sweep, false, tl, arcSize,
                    style = Stroke(sw, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/** Smooth multi-series line chart with gradient fill. Values are 0..100. */
@Composable
fun LineChart(
    series: List<Pair<List<Float>, Color>>,
    modifier: Modifier = Modifier,
    maxPoints: Int = 60,
    showAxis: Boolean = true,
) {
    Row(modifier) {
        if (showAxis) {
            Column(Modifier.fillMaxHeight().padding(end = 6.dp), verticalArrangement = Arrangement.SpaceBetween) {
                listOf("100%", "50%", "0").forEach {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = DsTextSecondary)
                }
            }
        }
        Canvas(Modifier.weight(1f).fillMaxHeight()) {
            val w = size.width; val h = size.height
            listOf(0f, .25f, .5f, .75f, 1f).forEach { f ->
                drawLine(DsStroke.copy(alpha = .5f), Offset(0f, h * f), Offset(w, h * f), 1f)
            }
            series.forEach { (values, color) ->
                if (values.size < 2) return@forEach
                val step = w / (maxPoints - 1)
                val startX = w - step * (values.size - 1)
                val pts = values.mapIndexed { i, v -> Offset(startX + i * step, h - (v.coerceIn(0f, 100f) / 100f) * h) }
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) {
                        val p = pts[i - 1]; val c = pts[i]; val mx = (p.x + c.x) / 2
                        cubicTo(mx, p.y, mx, c.y, c.x, c.y)
                    }
                }
                val fill = Path().apply {
                    addPath(path); lineTo(pts.last().x, h); lineTo(pts.first().x, h); close()
                }
                drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = .35f), Color.Transparent)))
                drawPath(path, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

/** Decorative heartbeat-style sparkline that animates from live values. */
@Composable
fun Sparkline(values: List<Float>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val min = values.min(); val max = values.max(); val range = (max - min).takeIf { it > 0f } ?: 1f
        val step = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * step; val y = size.height - (v - min) / range * size.height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color.copy(alpha = .25f), style = Stroke(6.dp.toPx()))
        drawPath(path, color, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(9.dp)) { drawCircle(color) }
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = DsTextPrimary)
    }
}
