package com.example.droidscope.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.droidscope.ui.components.GradientButton
import com.example.droidscope.ui.theme.*

@Composable
fun SplashScreen(onGetStarted: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        0.85f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p",
    )
    Box(Modifier.fillMaxSize().background(DsBackground)) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height * 0.30f)
            drawCircle(Brush.radialGradient(listOf(DsPurple.copy(alpha = .45f * pulse), Color.Transparent), c, size.width * 0.75f), size.width * 0.75f, c)
            drawCircle(DsPurple.copy(alpha = .7f), size.width * 0.30f, c, style = Stroke(2.dp.toPx()))
            drawCircle(DsCyan.copy(alpha = .25f), size.width * 0.36f * pulse, c, style = Stroke(1.dp.toPx()))
            // Planet horizon glow
            val hc = Offset(size.width / 2, size.height * 0.86f)
            drawCircle(Brush.radialGradient(listOf(DsBlue.copy(alpha = .35f), Color.Transparent), hc, size.width), size.width, hc)
        }
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.fillMaxHeight(0.17f))
            Icon(
                Icons.Filled.Android, null,
                tint = DsCyan, modifier = Modifier.size(150.dp).alpha(0.7f + 0.3f * pulse),
            )
            Spacer(Modifier.weight(1f))
            BrandWordmark(fontSize = 44)
            Spacer(Modifier.height(16.dp))
            Text(
                "Explore • Monitor • Diagnose\nyour Android Device",
                style = MaterialTheme.typography.bodyLarge, color = DsTextPrimary.copy(alpha = .85f), textAlign = TextAlign.Center,
            )
            Spacer(Modifier.weight(1f))
            GradientButton("Get Started", icon = Icons.AutoMirrored.Filled.ArrowForward, onClick = onGetStarted)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun BrandWordmark(fontSize: Int) {
    Row {
        Text("Droid", style = MaterialTheme.typography.displayLarge.copy(fontSize = fontSize.sp), color = DsTextPrimary)
        Text(
            "Scope",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = fontSize.sp, brush = Brush.horizontalGradient(listOf(DsAccent.current.main, DsCyan))),
            fontWeight = FontWeight.Bold,
        )
    }
}
