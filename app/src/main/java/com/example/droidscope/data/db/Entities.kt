package com.example.droidscope.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ReportType(val title: String) {
    FULL("Device Health Report"),
    SYSTEM("System Report"),
    PERFORMANCE("Performance Report"),
    BATTERY("Battery Report"),
    SENSORS("Sensors Report"),
    HARDWARE("Hardware Test Report"),
}

/** A saved diagnostic report. [contentJson] holds sections of label/value rows captured at [createdAt]. */
@Entity(tableName = "reports", indices = [Index("createdAt")])
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: ReportType,
    val createdAt: Long,
    val deviceName: String,
    val summary: String,
    val contentJson: String,
)

/** A point-in-time metric sample for the History tab. Null = not reported by the device. */
@Entity(tableName = "snapshots", indices = [Index("timestamp")])
data class SnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val batteryLevel: Int?,
    val batteryTempC: Float?,
    val charging: Boolean?,
    val ramUsedPercent: Float?,
    val cpuFreqLoadPercent: Float?,
    val storageUsedPercent: Float?,
    val thermalStatus: String?,
)
