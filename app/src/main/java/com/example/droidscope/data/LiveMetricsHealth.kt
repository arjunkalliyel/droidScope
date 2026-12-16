package com.example.droidscope.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.droidscope.ui.LiveMetrics
import com.example.droidscope.ui.theme.DsGreen
import com.example.droidscope.ui.theme.DsOrange
import com.example.droidscope.ui.theme.DsRed
import com.example.droidscope.ui.theme.DsTextSecondary

data class HealthSummary(val label: String, val message: String, val color: Color, val icon: ImageVector)

/** Derives a health summary only from signals Android actually reports (battery health, thermal status, memory, storage). */
object LiveMetricsHealth {
    fun evaluate(m: LiveMetrics): HealthSummary {
        if (m.memory == null) return HealthSummary("Scanning…", "Collecting live readings", DsTextSecondary, Icons.Filled.HourglassTop)
        val issues = buildList {
            if (m.battery?.healthGood == false) add("battery ${m.battery.health.lowercase()}")
            when (m.thermal.status) { "Severe", "Critical", "Emergency", "Shutdown" -> add("device is hot"); "Moderate" -> add("device warm") }
            if (m.memory.lowMemory) add("low memory")
            if ((m.storage?.usedPercent ?: 0f) > 92f) add("storage almost full")
        }
        return when {
            issues.isEmpty() -> HealthSummary("Excellent", "All monitored systems look normal", DsGreen, Icons.Filled.Check)
            issues.size == 1 -> HealthSummary("Fair", "Attention: ${issues[0]}", DsOrange, Icons.Filled.PriorityHigh)
            else -> HealthSummary("Needs Care", issues.joinToString(" · "), DsRed, Icons.Filled.PriorityHigh)
        }
    }
}
