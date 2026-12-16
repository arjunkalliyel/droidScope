package com.example.droidscope.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class BatteryState(
    val levelPercent: Int?,
    val status: String,
    val isCharging: Boolean,
    val plugged: String,
    val health: String,
    val healthGood: Boolean?,
    val temperatureC: Float?,
    val voltageV: Float?,
    val technology: String,
    val currentNowMa: Int?,
    val chargeCounterMah: Int?,
    val cycleCount: Int?,
)

class BatteryMonitor(private val context: Context) {

    private val bm = context.getSystemService(BatteryManager::class.java)

    fun states(): Flow<BatteryState> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) { trySend(parse(intent)) }
        }
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        sticky?.let { trySend(parse(it)) }
        awaitClose { context.unregisterReceiver(receiver) }
    }

    /** One-shot read from the sticky battery broadcast (usable from background work). */
    fun current(): BatteryState? =
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let(::parse)

    /** Re-reads the instantaneous current (not broadcast by the system). */
    fun currentNowMa(): Int? = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        .takeIf { it != Int.MIN_VALUE && it != 0 }?.let { normalizeCurrent(it) }

    private fun parse(i: Intent): BatteryState {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val health = i.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val tempRaw = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val voltRaw = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
        val cycles = if (Build.VERSION.SDK_INT >= 34) i.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1) else -1
        val counter = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        return BatteryState(
            levelPercent = if (level >= 0 && scale > 0) level * 100 / scale else null,
            status = when (status) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                BatteryManager.BATTERY_STATUS_FULL -> "Full"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
                else -> UNAVAILABLE
            },
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
            plugged = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
                else -> "Unplugged"
            },
            health = when (health) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
                else -> UNAVAILABLE
            },
            healthGood = when (health) {
                BatteryManager.BATTERY_HEALTH_GOOD -> true
                BatteryManager.BATTERY_HEALTH_UNKNOWN -> null
                else -> false
            },
            temperatureC = tempRaw.takeIf { it != Int.MIN_VALUE && it > -400 }?.let { it / 10f },
            voltageV = voltRaw.takeIf { it > 0 }?.let { if (it > 1000) it / 1000f else it.toFloat() },
            technology = i.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.ifBlank { null } ?: UNAVAILABLE,
            currentNowMa = currentNowMa(),
            chargeCounterMah = counter.takeIf { it > 0 && it != Int.MIN_VALUE }?.let { it / 1000 },
            cycleCount = cycles.takeIf { it >= 0 },
        )
    }

    // Spec says µA, but some OEMs report mA. Values under 20 000 are treated as mA already.
    private fun normalizeCurrent(raw: Int): Int = if (kotlin.math.abs(raw) > 20_000) raw / 1000 else raw
}
