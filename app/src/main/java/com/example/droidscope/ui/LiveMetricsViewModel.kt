package com.example.droidscope.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.droidscope.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LiveMetrics(
    val cpu: CpuInfo? = null,
    val memory: MemoryInfo? = null,
    val storage: StorageInfo? = null,
    val battery: BatteryState? = null,
    val thermal: ThermalState = ThermalState(null, null),
    val cpuHistory: List<Float> = emptyList(),
    val ramHistory: List<Float> = emptyList(),
    val batteryCurrentHistory: List<Float> = emptyList(),
)

const val HISTORY_POINTS = 60
/** Sampling interval used when Auto Refresh is switched off. */
const val SLOW_REFRESH_SECONDS = 30

/**
 * Samples device metrics while the app is open; shared by every live screen.
 * Also writes a history snapshot to Room every [AppSettings.historyIntervalMinutes] when enabled.
 */
class LiveMetricsViewModel(app: Application) : AndroidViewModel(app) {
    val repo = DeviceInfoRepository(app)
    val sensors = SensorRepository(app)
    val settingsRepo = SettingsRepository(app)
    private val batteryMonitor = BatteryMonitor(app)
    private val thermal = ThermalMonitor(app)
    private val recorder = SnapshotRecorder(app)

    val settings: StateFlow<AppSettings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _state = MutableStateFlow(LiveMetrics())
    val state: StateFlow<LiveMetrics> = _state.asStateFlow()

    init {
        // Keep the background job in step with settings (records while the app is closed).
        viewModelScope.launch {
            settings.drop(1).map { it.recordHistory to it.backgroundHistory to it.historyIntervalMinutes }.distinctUntilChanged()
                .collect { HistoryWorker.schedule(app, settings.value) }
        }
        viewModelScope.launch {
            batteryMonitor.states().collect { b -> _state.update { it.copy(battery = b) } }
        }
        viewModelScope.launch {
            while (isActive) {
                sample()
                maybeRecordSnapshot()
                val s = settings.value
                delay(1000L * if (s.autoRefresh) s.refreshSeconds else SLOW_REFRESH_SECONDS)
            }
        }
    }

    private suspend fun sample() {
        val cpu: CpuInfo; val mem: MemoryInfo; val storage: StorageInfo; val th: ThermalState; val current: Int?
        withContext(Dispatchers.IO) {
            cpu = repo.cpu(); mem = repo.memory(); storage = repo.storage(); th = thermal.read(); current = batteryMonitor.currentNowMa()
        }
        _state.update { s ->
            s.copy(
                cpu = cpu, memory = mem, storage = storage, thermal = th,
                battery = s.battery?.copy(currentNowMa = current),
                cpuHistory = cpu.frequencyLoadPercent?.let { (s.cpuHistory + it).takeLast(HISTORY_POINTS) } ?: s.cpuHistory,
                ramHistory = (s.ramHistory + mem.usedPercent).takeLast(HISTORY_POINTS),
                batteryCurrentHistory = current?.let { (s.batteryCurrentHistory + it.toFloat()).takeLast(HISTORY_POINTS) }
                    ?: s.batteryCurrentHistory,
            )
        }
    }

    private suspend fun maybeRecordSnapshot() {
        val s = settings.value
        if (!s.recordHistory || _state.value.memory == null) return
        val last = withContext(Dispatchers.IO) { recorder.lastTimestamp() } ?: 0L
        if (System.currentTimeMillis() - last >= s.historyIntervalMinutes * 60_000L) recordSnapshot()
    }

    /** Writes the current readings as a history point (also called when a report is generated). */
    suspend fun recordSnapshot() = withContext(Dispatchers.IO) { recorder.record() }
}
