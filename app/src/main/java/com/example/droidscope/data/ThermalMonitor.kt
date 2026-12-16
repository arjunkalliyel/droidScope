package com.example.droidscope.data

import android.content.Context
import android.os.Build
import android.os.PowerManager

data class ThermalState(val status: String?, val headroom: Float?)

class ThermalMonitor(context: Context) {
    private val pm = context.getSystemService(PowerManager::class.java)

    fun read(): ThermalState {
        val status = if (Build.VERSION.SDK_INT >= 29) when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> "Normal"
            PowerManager.THERMAL_STATUS_LIGHT -> "Light"
            PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
            PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
            PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
            PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
            PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
            else -> null
        } else null
        val headroom = if (Build.VERSION.SDK_INT >= 30) pm.getThermalHeadroom(0).takeUnless { it.isNaN() } else null
        return ThermalState(status, headroom)
    }
}
