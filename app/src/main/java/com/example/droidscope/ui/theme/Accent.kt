package com.example.droidscope.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.droidscope.data.Accent
import com.example.droidscope.data.AppSettings
import com.example.droidscope.data.SizeUnit
import com.example.droidscope.data.TempUnit
import com.example.droidscope.data.formatBytes
import com.example.droidscope.data.formatTemp

/** Accent colour pair: main tint + gradient end. */
data class AccentColors(val main: Color, val end: Color) {
    val gradient get() = Brush.horizontalGradient(listOf(main, end))
}

fun Accent.colors(): AccentColors = when (this) {
    Accent.Purple -> AccentColors(DsPurple, DsBlue)
    Accent.Blue -> AccentColors(Color(0xFF7FA2E8), DsCyan)
    Accent.Green -> AccentColors(Color(0xFF6CC4A2), Color(0xFF7CC9C6))
    Accent.Orange -> AccentColors(Color(0xFFE59E74), Color(0xFFE8BE80))
    Accent.Pink -> AccentColors(DsPink, DsPurple)
}

val LocalSettings = staticCompositionLocalOf { AppSettings() }

object DsAccent {
    val current: AccentColors @Composable @ReadOnlyComposable get() = LocalSettings.current.accent.colors()
}

@Composable @ReadOnlyComposable
fun bytes(b: Long): String = formatBytes(b, LocalSettings.current.sizeUnit)

@Composable @ReadOnlyComposable
fun temp(c: Float?): String = formatTemp(c, LocalSettings.current.tempUnit)
