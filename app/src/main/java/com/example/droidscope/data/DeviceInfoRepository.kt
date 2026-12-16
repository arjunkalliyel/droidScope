package com.example.droidscope.data

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.Display
import java.io.File
import kotlin.math.sqrt

data class DisplayInfo(
    val widthPx: Int,
    val heightPx: Int,
    val refreshRateHz: Float,
    val supportedRefreshRates: List<Float>,
    val densityDpi: Int,
    val diagonalInches: Double?,
    val hdr: Boolean?,
)

data class CoreInfo(val index: Int, val curKhz: Long?, val minKhz: Long?, val maxKhz: Long?)

data class CpuInfo(
    val coreCount: Int,
    val socName: String,
    val hardware: String,
    val abis: List<String>,
    val is64Bit: Boolean,
    val cores: List<CoreInfo>,
) {
    val maxKhz: Long? get() = cores.mapNotNull { it.maxKhz }.maxOrNull()

    /** Clusters cores sharing the same max frequency (e.g. 1×prime, 4×big, 3×little). */
    val clusters: List<Pair<Int, Long?>>
        get() = cores.groupBy { it.maxKhz }.map { (k, v) -> v.size to k }
            .sortedByDescending { it.second ?: 0 }

    /**
     * Android 8+ blocks /proc/stat for apps, so true CPU utilisation is not readable.
     * This is the average current frequency as a share of max frequency — an honest proxy, labelled as such in UI.
     */
    val frequencyLoadPercent: Float?
        get() {
            val pairs = cores.filter { (it.curKhz ?: 0) > 0 && (it.maxKhz ?: 0) > 0 }
            if (pairs.isEmpty()) return null
            return pairs.map { it.curKhz!!.toFloat() / it.maxKhz!! }.average().toFloat() * 100f
        }
    val avgCurKhz: Long? get() = cores.mapNotNull { it.curKhz }.takeIf { it.isNotEmpty() }?.average()?.toLong()
}

data class MemoryInfo(val totalBytes: Long, val availableBytes: Long, val lowMemory: Boolean) {
    val usedBytes get() = totalBytes - availableBytes
    val usedPercent get() = if (totalBytes > 0) usedBytes * 100f / totalBytes else 0f
}

data class StorageInfo(val totalBytes: Long, val freeBytes: Long) {
    val usedBytes get() = totalBytes - freeBytes
    val usedPercent get() = if (totalBytes > 0) usedBytes * 100f / totalBytes else 0f
}

class DeviceInfoRepository(private val context: Context) {

    val deviceName: String
        get() = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"

    fun androidRows(): List<Pair<String, String>> = buildList {
        add("Android Version" to Build.VERSION.RELEASE)
        add("SDK Version" to Build.VERSION.SDK_INT.toString())
        add("Build Number" to Build.DISPLAY)
        add("Security Patch" to (Build.VERSION.SECURITY_PATCH.ifBlank { UNAVAILABLE }))
        add("Build Type" to Build.TYPE)
        add("Kernel" to (System.getProperty("os.version") ?: UNAVAILABLE))
        add("Java VM" to (System.getProperty("java.vm.version")?.let { "ART $it" } ?: UNAVAILABLE))
        add("Bootloader" to Build.BOOTLOADER.ifBlank { UNAVAILABLE })
    }

    fun deviceRows(): List<Pair<String, String>> = buildList {
        add("Manufacturer" to Build.MANUFACTURER)
        add("Brand" to Build.BRAND)
        add("Model" to Build.MODEL)
        add("Device" to Build.DEVICE)
        add("Product" to Build.PRODUCT)
        add("Board" to Build.BOARD)
    }

    fun hardwareRows(cpu: CpuInfo, mem: MemoryInfo, storage: StorageInfo, unit: SizeUnit = SizeUnit.Decimal): List<Pair<String, String>> = buildList {
        add("SoC" to cpu.socName)
        add("Hardware" to cpu.hardware)
        add("CPU Cores" to cpu.coreCount.toString())
        add("Max Frequency" to formatGhz(cpu.maxKhz))
        add("Architecture" to if (cpu.is64Bit) "64-bit" else "32-bit")
        add("Supported ABIs" to cpu.abis.joinToString(", "))
        add("Total RAM" to formatBytes(mem.totalBytes, unit))
        add("Internal Storage" to formatBytes(storage.totalBytes, unit))
    }

    fun display(): DisplayInfo {
        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm.getDisplay(Display.DEFAULT_DISPLAY)
        val mode = display.mode
        val metrics = context.resources.displayMetrics
        val w = mode.physicalWidth
        val h = mode.physicalHeight
        val realDm = DisplayMetrics().also {
            @Suppress("DEPRECATION") display.getRealMetrics(it)
        }
        val diag = if (realDm.xdpi > 0 && realDm.ydpi > 0) {
            val x = w / realDm.xdpi.toDouble(); val y = h / realDm.ydpi.toDouble()
            sqrt(x * x + y * y)
        } else null
        val hdr = if (Build.VERSION.SDK_INT >= 26) display.isHdr else null
        return DisplayInfo(
            widthPx = minOf(w, h), heightPx = maxOf(w, h),
            refreshRateHz = display.refreshRate,
            supportedRefreshRates = display.supportedModes
                .filter { it.physicalWidth == w && it.physicalHeight == h }
                .map { it.refreshRate }.distinct().sorted(),
            densityDpi = metrics.densityDpi,
            diagonalInches = diag?.takeIf { it in 2.0..30.0 },
            hdr = hdr,
        )
    }

    fun cpu(): CpuInfo {
        val count = Runtime.getRuntime().availableProcessors()
        val cores = (0 until count).map { i ->
            val base = "/sys/devices/system/cpu/cpu$i/cpufreq"
            CoreInfo(i, readLong("$base/scaling_cur_freq"), readLong("$base/cpuinfo_min_freq"), readLong("$base/cpuinfo_max_freq"))
        }
        val soc = if (Build.VERSION.SDK_INT >= 31 && Build.SOC_MODEL != Build.UNKNOWN)
            "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}" else Build.HARDWARE
        return CpuInfo(
            coreCount = count,
            socName = soc,
            hardware = Build.HARDWARE,
            abis = Build.SUPPORTED_ABIS.toList(),
            is64Bit = Build.SUPPORTED_64_BIT_ABIS.isNotEmpty(),
            cores = cores,
        )
    }

    fun memory(): MemoryInfo {
        val am = context.getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        return MemoryInfo(mi.totalMem, mi.availMem, mi.lowMemory)
    }

    fun storage(): StorageInfo {
        val stat = StatFs(Environment.getDataDirectory().path)
        return StorageInfo(stat.totalBytes, stat.availableBytes)
    }

    private fun readLong(path: String): Long? = try {
        File(path).readText().trim().toLongOrNull()
    } catch (_: Exception) { null }
}
