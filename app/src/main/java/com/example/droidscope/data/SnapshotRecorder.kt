package com.example.droidscope.data

import android.content.Context
import com.example.droidscope.data.db.DroidScopeDatabase
import com.example.droidscope.data.db.SnapshotEntity

/** Takes a fresh reading of every metric and stores it as a history point. Safe to call from a background worker. */
class SnapshotRecorder(private val context: Context) {
    private val db = DroidScopeDatabase.get(context)

    suspend fun lastTimestamp(): Long? = db.snapshots().lastTimestamp()

    suspend fun record() {
        val repo = DeviceInfoRepository(context)
        val battery = BatteryMonitor(context).current()
        val cpu = repo.cpu(); val mem = repo.memory(); val storage = repo.storage()
        val now = System.currentTimeMillis()
        db.snapshots().insert(
            SnapshotEntity(
                timestamp = now,
                batteryLevel = battery?.levelPercent,
                batteryTempC = battery?.temperatureC,
                charging = battery?.isCharging,
                ramUsedPercent = mem.usedPercent,
                cpuFreqLoadPercent = cpu.frequencyLoadPercent,
                storageUsedPercent = storage.usedPercent,
                thermalStatus = ThermalMonitor(context).read().status,
            )
        )
        db.snapshots().pruneOlderThan(now - RETENTION_MS)
    }

    companion object {
        const val RETENTION_MS = 30L * 24 * 60 * 60 * 1000
    }
}
