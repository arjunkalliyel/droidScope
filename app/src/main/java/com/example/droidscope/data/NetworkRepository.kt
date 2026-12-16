package com.example.droidscope.data

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

enum class Transport { WiFi, Cellular, Ethernet, Vpn, None, Other }

data class WifiDetails(
    val ssid: String?,          // null = hidden by Android (needs location permission + location on)
    val rssiDbm: Int?,
    val signalLevel: Int?,      // 0..4
    val linkSpeedMbps: Int?,
    val frequencyMhz: Int?,
    val standard: String?,
)

data class NetworkSnapshot(
    val connected: Boolean,
    val transport: Transport,
    val validated: Boolean,
    val metered: Boolean,
    val ipv4: String?,
    val ipv6: String?,
    val gateway: String?,
    val dns: List<String>,
    val interfaceName: String?,
    val downstreamKbps: Int?,
    val upstreamKbps: Int?,
    val wifi: WifiDetails?,
    val carrier: String?,
)

data class Traffic(val rxBytes: Long, val txBytes: Long)

data class PingResult(val seq: Int, val ms: Float?)   // null = timed out / failed

class NetworkRepository(private val context: Context) {
    private val cm = context.getSystemService(ConnectivityManager::class.java)
    private val wm = context.applicationContext.getSystemService(WifiManager::class.java)
    private val tm = context.getSystemService(TelephonyManager::class.java)

    /** Emits whenever the default network or its properties change. */
    fun changes(): Flow<Unit> = callbackFlow {
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(Unit) }
            override fun onLost(network: Network) { trySend(Unit) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { trySend(Unit) }
            override fun onLinkPropertiesChanged(network: Network, lp: LinkProperties) { trySend(Unit) }
        }
        trySend(Unit)
        cm.registerDefaultNetworkCallback(cb)
        awaitClose { cm.unregisterNetworkCallback(cb) }
    }

    fun snapshot(): NetworkSnapshot {
        val net = cm.activeNetwork
        val caps = net?.let { cm.getNetworkCapabilities(it) }
        val lp = net?.let { cm.getLinkProperties(it) }
        val transport = when {
            caps == null -> Transport.None
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> Transport.Vpn
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Transport.WiFi
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Transport.Cellular
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Transport.Ethernet
            else -> Transport.Other
        }
        val addrs = lp?.linkAddresses?.map { it.address }.orEmpty()
        val gateway = lp?.routes?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress
            ?: lp?.routes?.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress
        val wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        return NetworkSnapshot(
            connected = caps != null,
            transport = transport,
            validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
            metered = !(caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ?: true),
            ipv4 = addrs.firstOrNull { it is Inet4Address }?.hostAddress,
            ipv6 = addrs.firstOrNull { it !is Inet4Address && !it.isLinkLocalAddress }?.hostAddress?.substringBefore('%'),
            gateway = gateway?.takeIf { it != "0.0.0.0" && it != "::" },
            dns = lp?.dnsServers?.mapNotNull { it.hostAddress?.substringBefore('%') }.orEmpty(),
            interfaceName = lp?.interfaceName,
            downstreamKbps = caps?.linkDownstreamBandwidthKbps?.takeIf { it > 0 },
            upstreamKbps = caps?.linkUpstreamBandwidthKbps?.takeIf { it > 0 },
            wifi = if (wifiConnected) wifiDetails() else null,
            carrier = tm?.networkOperatorName?.ifBlank { null },
        )
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun wifiDetails(): WifiDetails? {
        val info: WifiInfo = wm?.connectionInfo ?: return null
        val ssid = info.ssid?.trim('"')?.takeIf { it.isNotBlank() && it != WifiManager.UNKNOWN_SSID.trim('<', '>') && it != "<unknown ssid>" }
        val rssi = info.rssi.takeIf { it in -126..-1 }
        val level = rssi?.let {
            if (Build.VERSION.SDK_INT >= 30) wm.calculateSignalLevel(it).coerceAtMost(4) else WifiManager.calculateSignalLevel(it, 5)
        }
        val standard = if (Build.VERSION.SDK_INT >= 30) when (info.wifiStandard) {
            4 -> "Wi-Fi 4 (802.11n)"
            5 -> "Wi-Fi 5 (802.11ac)"
            6 -> "Wi-Fi 6 (802.11ax)"
            7 -> "Wi-Fi 7 (802.11be)"
            1 -> "802.11a/b/g"
            else -> null
        } else null
        return WifiDetails(
            ssid = ssid,
            rssiDbm = rssi,
            signalLevel = level,
            linkSpeedMbps = info.linkSpeed.takeIf { it > 0 },
            frequencyMhz = info.frequency.takeIf { it > 0 },
            standard = standard,
        )
    }

    /** Device-wide bytes since boot; null if the kernel doesn't expose counters. */
    fun traffic(): Traffic? {
        val rx = TrafficStats.getTotalRxBytes(); val tx = TrafficStats.getTotalTxBytes()
        return if (rx == TrafficStats.UNSUPPORTED.toLong() || tx == TrafficStats.UNSUPPORTED.toLong()) null else Traffic(rx, tx)
    }

    /** Resolves [host] once (DNS time is excluded from the ping). */
    suspend fun resolve(host: String): InetAddress? = withContext(Dispatchers.IO) {
        runCatching { InetAddress.getByName(host) }.getOrNull()
    }

    /** "TCP ping": time to open a TCP connection. Android doesn't allow apps raw ICMP sockets. */
    suspend fun tcpPing(addr: InetAddress, port: Int, timeoutMs: Int = 2000): Float? = withContext(Dispatchers.IO) {
        val s = Socket()
        try {
            val t0 = System.nanoTime()
            s.connect(InetSocketAddress(addr, port), timeoutMs)
            (System.nanoTime() - t0) / 1_000_000f
        } catch (_: Exception) { null } finally { runCatching { s.close() } }
    }

    /**
     * Downloads from Cloudflare's public speed-test endpoint for up to [maxMs].
     * [onProgress] receives current Mbps. Returns final Mbps or null on failure.
     */
    suspend fun downloadTest(maxMs: Long = 10_000, onProgress: (Float) -> Unit): Float? = withContext(Dispatchers.IO) {
        // The endpoint caps a single request at 25 MB, so fetch chunks back-to-back until time runs out.
        val buf = ByteArray(64 * 1024)
        var total = 0L
        val start = System.nanoTime()
        var lastReport = start
        fun elapsedMs() = (System.nanoTime() - start) / 1_000_000
        try {
            while (currentCoroutineContext().isActive && elapsedMs() < maxMs && total < DOWNLOAD_MAX_BYTES) {
                val conn = (URL("$SPEED_HOST/__down?bytes=$DOWNLOAD_CHUNK_BYTES").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000; readTimeout = 5000; useCaches = false
                }
                try {
                    if (conn.responseCode != 200) break
                    conn.inputStream.use { input ->
                        while (currentCoroutineContext().isActive) {
                            val n = input.read(buf); if (n < 0) break
                            total += n
                            val now = System.nanoTime()
                            if (now - lastReport > 200_000_000L) { onProgress(mbps(total, now - start)); lastReport = now }
                            if (elapsedMs() > maxMs) break
                        }
                    }
                } finally { conn.disconnect() }
            }
            if (total < 100_000) null else mbps(total, System.nanoTime() - start).also(onProgress)
        } catch (_: Exception) {
            if (total > 1_000_000) mbps(total, System.nanoTime() - start).also(onProgress) else null
        }
    }

    /** Uploads to Cloudflare's speed-test endpoint for up to [maxMs]. Returns Mbps or null. */
    suspend fun uploadTest(maxMs: Long = 8_000, onProgress: (Float) -> Unit): Float? = withContext(Dispatchers.IO) {
        val conn = (URL("$SPEED_HOST/__up").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 5000; readTimeout = 10_000
            setFixedLengthStreamingMode(UPLOAD_BYTES)
            setRequestProperty("Content-Type", "application/octet-stream")
        }
        var total = 0L
        val start = System.nanoTime()
        try {
            conn.outputStream.use { out ->
                val buf = ByteArray(64 * 1024)
                var lastReport = start
                while (currentCoroutineContext().isActive && total < UPLOAD_BYTES) {
                    val n = minOf(buf.size.toLong(), UPLOAD_BYTES - total).toInt()
                    out.write(buf, 0, n); total += n
                    val now = System.nanoTime()
                    if (now - lastReport > 200_000_000L) { onProgress(mbps(total, now - start)); lastReport = now }
                    if ((now - start) / 1_000_000 > maxMs) break
                }
            }
            if (total >= UPLOAD_BYTES) runCatching { conn.responseCode }
            mbps(total, System.nanoTime() - start).also(onProgress)
        } catch (_: Exception) {
            // Stopping early aborts the request; the measured rate up to that point is still valid.
            if (total > 1_000_000) mbps(total, System.nanoTime() - start).also(onProgress) else null
        } finally { conn.disconnect() }
    }

    private fun mbps(bytes: Long, nanos: Long) = if (nanos <= 0) 0f else bytes * 8f / (nanos / 1e9f) / 1_000_000f

    companion object {
        const val SPEED_HOST = "https://speed.cloudflare.com"
        private const val DOWNLOAD_CHUNK_BYTES = 25_000_000L
        /** Caps data use on very fast links (with upload: ~125 MB per test). */
        private const val DOWNLOAD_MAX_BYTES = 100_000_000L
        private const val UPLOAD_BYTES = 25_000_000L
    }
}
