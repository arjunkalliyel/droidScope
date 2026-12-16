package com.example.droidscope.data

import com.example.droidscope.data.db.ReportEntity
import com.example.droidscope.data.db.ReportType
import com.example.droidscope.ui.LiveMetrics
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReportSection(val title: String, val rows: List<Pair<String, String>>)

/** Builds reports strictly from values the device reported at generation time. */
class ReportGenerator(
    private val repo: DeviceInfoRepository,
    private val sensors: SensorRepository,
) {
    fun generate(type: ReportType, m: LiveMetrics, settings: AppSettings): ReportEntity {
        val sections = when (type) {
            ReportType.FULL -> listOf(health(m), system(), display(), performance(m, settings), battery(m, settings), sensorSection())
            ReportType.SYSTEM -> listOf(system(), hardware(m, settings), display())
            ReportType.PERFORMANCE -> listOf(performance(m, settings), cores(m))
            ReportType.BATTERY -> listOf(battery(m, settings))
            ReportType.SENSORS -> listOf(sensorSection())
            ReportType.HARDWARE -> listOf(ReportSection("Hardware", listOf("Results" to "Run the Hardware Test to create this report")))
        }
        return ReportEntity(
            type = type,
            createdAt = System.currentTimeMillis(),
            deviceName = repo.deviceName,
            summary = summary(type, m, settings),
            contentJson = encode(sections),
        )
    }

    private fun summary(type: ReportType, m: LiveMetrics, s: AppSettings): String = when (type) {
        ReportType.FULL -> "Health: ${LiveMetricsHealth.evaluate(m).label}"
        ReportType.SYSTEM -> "Android ${android.os.Build.VERSION.RELEASE} · ${m.cpu?.coreCount ?: "?"} cores"
        ReportType.PERFORMANCE -> "RAM ${m.memory?.usedPercent?.fmt(0) ?: "—"}% used · Thermal ${m.thermal.status ?: "n/a"}"
        ReportType.BATTERY -> "${m.battery?.levelPercent?.let { "$it%" } ?: "—"} · ${m.battery?.health ?: UNAVAILABLE} · ${formatTemp(m.battery?.temperatureC, s.tempUnit)}"
        ReportType.HARDWARE -> "Hardware test"
        ReportType.SENSORS -> sensors.all().let { l -> "${l.count { it.available }} of ${l.size} common sensors present" }
    }

    /** For reports whose content was produced elsewhere (e.g. interactive hardware tests). */
    fun custom(type: ReportType, summary: String, sections: List<ReportSection>) = ReportEntity(
        type = type, createdAt = System.currentTimeMillis(), deviceName = repo.deviceName,
        summary = summary, contentJson = encode(sections),
    )

    private fun health(m: LiveMetrics) = LiveMetricsHealth.evaluate(m).let {
        ReportSection("Overall Health", listOf("Status" to it.label, "Details" to it.message))
    }

    private fun system() = ReportSection("System", repo.deviceRows() + repo.androidRows())

    private fun hardware(m: LiveMetrics, s: AppSettings): ReportSection {
        val cpu = m.cpu ?: repo.cpu(); val mem = m.memory ?: repo.memory(); val st = m.storage ?: repo.storage()
        return ReportSection("Hardware", repo.hardwareRows(cpu, mem, st, s.sizeUnit))
    }

    private fun display() = repo.display().let { d ->
        ReportSection("Display", listOf(
            "Resolution" to "${d.widthPx} × ${d.heightPx}",
            "Refresh Rate" to "${d.refreshRateHz.fmt(0)} Hz",
            "Supported Rates" to (d.supportedRefreshRates.joinToString(" / ") { it.fmt(0) }.ifBlank { null }?.let { "$it Hz" } ?: UNAVAILABLE),
            "Screen Size" to (d.diagonalInches?.let { "${it.fmt(1)}\"" } ?: UNAVAILABLE),
            "Pixel Density" to "${d.densityDpi} dpi",
        ))
    }

    private fun performance(m: LiveMetrics, s: AppSettings) = ReportSection("Performance", listOf(
        "CPU Frequency Load" to (m.cpu?.frequencyLoadPercent?.let { "${it.fmt(0)}%" } ?: UNAVAILABLE),
        "Avg Core Frequency" to formatGhz(m.cpu?.avgCurKhz),
        "RAM Used" to (m.memory?.let { "${formatBytes(it.usedBytes, s.sizeUnit)} / ${formatBytes(it.totalBytes, s.sizeUnit)} (${it.usedPercent.fmt(0)}%)" } ?: UNAVAILABLE),
        "Storage Used" to (m.storage?.let { "${formatBytes(it.usedBytes, s.sizeUnit)} / ${formatBytes(it.totalBytes, s.sizeUnit)} (${it.usedPercent.fmt(0)}%)" } ?: UNAVAILABLE),
        "Thermal Status" to (m.thermal.status ?: UNAVAILABLE),
        "Thermal Headroom" to (m.thermal.headroom?.let { "${(it * 100).fmt(0)}%" } ?: UNAVAILABLE),
    ))

    private fun cores(m: LiveMetrics) = ReportSection("CPU Cores",
        m.cpu?.cores?.map { "Core ${it.index}" to "${if (it.curKhz == null) "Offline" else formatGhz(it.curKhz)} (max ${formatGhz(it.maxKhz)})" }
            ?: listOf("Cores" to UNAVAILABLE))

    private fun battery(m: LiveMetrics, s: AppSettings) = m.battery.let { b ->
        ReportSection("Battery", listOf(
            "Level" to (b?.levelPercent?.let { "$it%" } ?: UNAVAILABLE),
            "Status" to (b?.status ?: UNAVAILABLE),
            "Health" to (b?.health ?: UNAVAILABLE),
            "Temperature" to formatTemp(b?.temperatureC, s.tempUnit),
            "Voltage" to (b?.voltageV?.let { "${it.fmt(2)} V" } ?: UNAVAILABLE),
            "Power Source" to (b?.plugged ?: UNAVAILABLE),
            "Technology" to (b?.technology ?: UNAVAILABLE),
            "Current Now" to (b?.currentNowMa?.let { "$it mA" } ?: UNAVAILABLE),
            "Remaining Charge" to (b?.chargeCounterMah?.let { "$it mAh" } ?: UNAVAILABLE),
            "Charge Cycles" to (b?.cycleCount?.toString() ?: UNAVAILABLE),
        ))
    }

    private fun sensorSection() = ReportSection("Sensors",
        sensors.all().map { it.spec.name to (if (it.available) "Present${it.vendor?.let { v -> " · $v" } ?: ""}" else "Not available") } +
            ("Total reported by system" to sensors.totalSensorCount().toString()))

    companion object {
        fun encode(sections: List<ReportSection>): String = JSONArray().apply {
            sections.forEach { sec ->
                put(JSONObject().put("title", sec.title).put("rows", JSONArray().apply {
                    sec.rows.forEach { (k, v) -> put(JSONArray().put(k).put(v)) }
                }))
            }
        }.toString()

        fun decode(json: String): List<ReportSection> = runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i); val rows = o.getJSONArray("rows")
                ReportSection(o.getString("title"), (0 until rows.length()).map { j ->
                    rows.getJSONArray(j).let { it.getString(0) to it.getString(1) }
                })
            }
        }.getOrDefault(emptyList())

        private val dateFmt get() = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
        fun formatDate(ts: Long): String = dateFmt.format(Date(ts))

        fun toPlainText(r: ReportEntity): String = buildString {
            appendLine("DroidScope — ${r.type.title}")
            appendLine("${r.deviceName} · ${formatDate(r.createdAt)}")
            appendLine(r.summary)
            decode(r.contentJson).forEach { sec ->
                appendLine(); appendLine("■ ${sec.title}")
                sec.rows.forEach { (k, v) -> appendLine("  $k: $v") }
            }
        }
    }
}
