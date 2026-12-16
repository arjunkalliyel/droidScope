package com.example.droidscope.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.droidscope.data.NetworkRepository
import com.example.droidscope.data.NetworkSnapshot
import com.example.droidscope.data.PingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TrafficRate(val downBytesPerSec: Long, val upBytesPerSec: Long)

data class PingState(
    val host: String = "1.1.1.1",
    val port: Int = 443,
    val running: Boolean = false,
    val resolvedIp: String? = null,
    val error: String? = null,
    val results: List<PingResult> = emptyList(),
) {
    private val ok get() = results.mapNotNull { it.ms }
    val min get() = ok.minOrNull()
    val avg get() = ok.takeIf { it.isNotEmpty() }?.average()?.toFloat()
    val max get() = ok.maxOrNull()
    /** Mean absolute difference between consecutive successful pings. */
    val jitter get() = ok.zipWithNext { a, b -> kotlin.math.abs(a - b) }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
    val lossPercent get() = if (results.isEmpty()) null else results.count { it.ms == null } * 100f / results.size
}

enum class SpeedPhase { Idle, Ping, Download, Upload, Done, Failed }

data class SpeedState(
    val phase: SpeedPhase = SpeedPhase.Idle,
    val liveMbps: Float = 0f,
    val pingMs: Float? = null,
    val downloadMbps: Float? = null,
    val uploadMbps: Float? = null,
    val error: String? = null,
)

const val PING_COUNT = 10

class NetworkViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = NetworkRepository(app)

    private val _net = MutableStateFlow<NetworkSnapshot?>(null)
    val net: StateFlow<NetworkSnapshot?> = _net.asStateFlow()

    private val _rate = MutableStateFlow<TrafficRate?>(null)
    val rate: StateFlow<TrafficRate?> = _rate.asStateFlow()
    private val _rateHistory = MutableStateFlow<List<Pair<Float, Float>>>(emptyList())
    val rateHistory: StateFlow<List<Pair<Float, Float>>> = _rateHistory.asStateFlow()

    private val _ping = MutableStateFlow(PingState())
    val ping: StateFlow<PingState> = _ping.asStateFlow()
    private var pingJob: Job? = null

    private val _speed = MutableStateFlow(SpeedState())
    val speed: StateFlow<SpeedState> = _speed.asStateFlow()
    private var speedJob: Job? = null

    init {
        viewModelScope.launch { repo.changes().collect { refresh() } }
        // Signal strength and traffic change without callbacks, so poll them.
        viewModelScope.launch {
            var last = withContext(Dispatchers.IO) { repo.traffic() }
            var lastT = System.nanoTime()
            while (isActive) {
                delay(1000)
                refresh()
                val now = withContext(Dispatchers.IO) { repo.traffic() }
                val t = System.nanoTime()
                if (now != null && last != null) {
                    val secs = (t - lastT) / 1e9
                    val r = TrafficRate(((now.rxBytes - last.rxBytes) / secs).toLong().coerceAtLeast(0), ((now.txBytes - last.txBytes) / secs).toLong().coerceAtLeast(0))
                    _rate.value = r
                    _rateHistory.update { (it + (r.downBytesPerSec.toFloat() to r.upBytesPerSec.toFloat())).takeLast(HISTORY_POINTS) }
                }
                last = now; lastT = t
            }
        }
    }

    fun refresh() = viewModelScope.launch { _net.value = withContext(Dispatchers.IO) { repo.snapshot() } }

    fun setPingTarget(host: String, port: Int) { if (!_ping.value.running) _ping.update { it.copy(host = host.trim(), port = port) } }

    fun startPing() {
        if (pingJob?.isActive == true) return
        val target = _ping.value
        pingJob = viewModelScope.launch {
            _ping.value = target.copy(running = true, results = emptyList(), error = null, resolvedIp = null)
            val addr = repo.resolve(target.host)
            if (addr == null) { _ping.update { it.copy(running = false, error = "Could not resolve ${target.host}") }; return@launch }
            _ping.update { it.copy(resolvedIp = addr.hostAddress) }
            repeat(PING_COUNT) { i ->
                val ms = repo.tcpPing(addr, target.port)
                _ping.update { it.copy(results = it.results + PingResult(i + 1, ms)) }
                if (i < PING_COUNT - 1) delay(500)
            }
            _ping.update { it.copy(running = false) }
        }
    }

    fun stopPing() { pingJob?.cancel(); _ping.update { it.copy(running = false) } }

    fun startSpeedTest() {
        if (speedJob?.isActive == true) return
        speedJob = viewModelScope.launch {
            _speed.value = SpeedState(phase = SpeedPhase.Ping)
            val addr = repo.resolve("speed.cloudflare.com")
            if (addr == null) { _speed.value = SpeedState(SpeedPhase.Failed, error = "No internet connection"); return@launch }
            val pings = (1..5).mapNotNull { repo.tcpPing(addr, 443) }
            _speed.update { it.copy(pingMs = pings.minOrNull(), phase = SpeedPhase.Download, liveMbps = 0f) }
            val down = repo.downloadTest { mb -> _speed.update { it.copy(liveMbps = mb) } }
            if (down == null) { _speed.update { it.copy(phase = SpeedPhase.Failed, error = "Download test failed") }; return@launch }
            _speed.update { it.copy(downloadMbps = down, phase = SpeedPhase.Upload, liveMbps = 0f) }
            val up = repo.uploadTest { mb -> _speed.update { it.copy(liveMbps = mb) } }
            _speed.update { it.copy(uploadMbps = up, phase = if (up == null) SpeedPhase.Failed else SpeedPhase.Done,
                error = if (up == null) "Upload test failed" else null, liveMbps = 0f) }
        }
    }

    fun cancelSpeedTest() { speedJob?.cancel(); _speed.value = SpeedState() }
}
