package com.example.droidscope.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class CameraResult(val id: String, val facing: String, val opened: Boolean, val hasFlash: Boolean)

/** Thin wrappers over Android hardware APIs. Each test reports only what actually happened. */
class HardwareTester(private val context: Context) {
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val pm = context.packageManager

    val hasCamera get() = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    val hasMicrophone get() = pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
    val hasFlash get() = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)

    val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)

    val hasVibrator get() = vibrator?.hasVibrator() == true

    /** Opens and immediately closes every camera. Requires CAMERA permission. */
    @SuppressLint("MissingPermission")
    suspend fun testCameras(): List<CameraResult> = cameraManager.cameraIdList.map { id ->
        val ch = cameraManager.getCameraCharacteristics(id)
        val facing = when (ch.get(CameraCharacteristics.LENS_FACING)) {
            CameraCharacteristics.LENS_FACING_BACK -> "Back"
            CameraCharacteristics.LENS_FACING_FRONT -> "Front"
            CameraCharacteristics.LENS_FACING_EXTERNAL -> "External"
            else -> "Unknown"
        }
        val opened = withTimeoutOrNull(4000) {
            suspendCancellableCoroutine { cont ->
                try {
                    cameraManager.openCamera(id, object : CameraDevice.StateCallback() {
                        override fun onOpened(d: CameraDevice) { d.close(); if (cont.isActive) cont.resume(true) }
                        override fun onDisconnected(d: CameraDevice) { d.close(); if (cont.isActive) cont.resume(false) }
                        override fun onError(d: CameraDevice, e: Int) { d.close(); if (cont.isActive) cont.resume(false) }
                    }, Handler(Looper.getMainLooper()))
                } catch (_: Exception) { if (cont.isActive) cont.resume(false) }
            }
        } ?: false
        CameraResult(id, facing, opened, ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true)
    }

    private fun flashCameraId(): String? = cameraManager.cameraIdList.firstOrNull {
        cameraManager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
    }

    /** Returns false if no flash or torch could not be set. */
    fun setTorch(on: Boolean): Boolean = try {
        flashCameraId()?.let { cameraManager.setTorchMode(it, on); true } ?: false
    } catch (_: Exception) { false }

    fun vibrate() {
        val v = vibrator ?: return
        v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400, 200, 700), -1))
    }

    /** Plays a tone sweep (440 → 1760 Hz) through the media stream. */
    suspend fun playTone(durationMs: Int = 1500) = withContext(Dispatchers.Default) {
        val rate = 44100
        val n = rate * durationMs / 1000
        val buf = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val f = 440.0 * Math.pow(4.0, i.toDouble() / n)
            phase += 2 * PI * f / rate
            val env = minOf(1.0, i / 2000.0, (n - i) / 2000.0)
            buf[i] = (sin(phase) * env * Short.MAX_VALUE * 0.8).toInt().toShort()
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(n * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(buf, 0, n)
            track.play()
            delay(durationMs + 150L)
        } finally { track.release() }
    }

    /**
     * Records for [durationMs], reporting normalised level (0..1) via [onLevel]. Returns peak level.
     * Requires RECORD_AUDIO permission.
     */
    @SuppressLint("MissingPermission")
    suspend fun recordLevels(durationMs: Long = 4000, onLevel: (Float) -> Unit): Float? = withContext(Dispatchers.IO) {
        val rate = 44100
        val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return@withContext null
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 2)
        } catch (_: Exception) { return@withContext null }
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return@withContext null }
        val buf = ShortArray(min)
        var peak = 0f
        try {
            rec.startRecording()
            val end = System.currentTimeMillis() + durationMs
            while (isActive && System.currentTimeMillis() < end) {
                val read = rec.read(buf, 0, buf.size)
                if (read > 0) {
                    var m = 0
                    for (i in 0 until read) m = maxOf(m, abs(buf[i].toInt()))
                    val level = m / 32767f
                    peak = maxOf(peak, level)
                    onLevel(level)
                }
            }
        } finally { rec.stop(); rec.release() }
        peak
    }
}
