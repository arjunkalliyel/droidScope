package com.example.droidscope.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow

enum class SensorCategory(val label: String) { Motion("Motion"), Environment("Environment"), Others("Others") }

data class SensorSpec(
    val type: Int,
    val name: String,
    val unit: String,
    val category: SensorCategory,
    val axes: List<String> = listOf("X", "Y", "Z"),
)

data class SensorDetails(
    val spec: SensorSpec,
    val available: Boolean,
    val vendor: String?,
    val hwName: String?,
    val maxRange: Float?,
    val resolution: Float?,
    val powerMa: Float?,
    val minDelayUs: Int?,
)

val KnownSensors = listOf(
    SensorSpec(Sensor.TYPE_ACCELEROMETER, "Accelerometer", "m/s²", SensorCategory.Motion),
    SensorSpec(Sensor.TYPE_GYROSCOPE, "Gyroscope", "rad/s", SensorCategory.Motion),
    SensorSpec(Sensor.TYPE_LINEAR_ACCELERATION, "Linear Acceleration", "m/s²", SensorCategory.Motion),
    SensorSpec(Sensor.TYPE_GRAVITY, "Gravity", "m/s²", SensorCategory.Motion),
    SensorSpec(Sensor.TYPE_ROTATION_VECTOR, "Rotation Vector", "", SensorCategory.Motion),
    SensorSpec(Sensor.TYPE_MAGNETIC_FIELD, "Magnetometer", "µT", SensorCategory.Environment),
    SensorSpec(Sensor.TYPE_LIGHT, "Light Sensor", "lux", SensorCategory.Environment, listOf("Illuminance")),
    SensorSpec(Sensor.TYPE_PRESSURE, "Pressure", "hPa", SensorCategory.Environment, listOf("Pressure")),
    SensorSpec(Sensor.TYPE_AMBIENT_TEMPERATURE, "Ambient Temperature", "°C", SensorCategory.Environment, listOf("Temp")),
    SensorSpec(Sensor.TYPE_RELATIVE_HUMIDITY, "Humidity", "%", SensorCategory.Environment, listOf("Humidity")),
    SensorSpec(Sensor.TYPE_PROXIMITY, "Proximity", "cm", SensorCategory.Others, listOf("Distance")),
)

class SensorRepository(context: Context) {
    private val sm = context.getSystemService(SensorManager::class.java)

    fun details(spec: SensorSpec): SensorDetails {
        val s = sm.getDefaultSensor(spec.type)
        return SensorDetails(
            spec, s != null, s?.vendor, s?.name, s?.maximumRange, s?.resolution, s?.power, s?.minDelay,
        )
    }

    fun all(): List<SensorDetails> = KnownSensors.map(::details)

    fun totalSensorCount(): Int = sm.getSensorList(Sensor.TYPE_ALL).size

    fun maxRange(type: Int): Float? = sm.getDefaultSensor(type)?.maximumRange

    fun readings(type: Int, delay: Int = SensorManager.SENSOR_DELAY_UI): Flow<FloatArray> {
        val sensor = sm.getDefaultSensor(type) ?: return emptyFlow()
        return callbackFlow {
            val l = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) { trySend(e.values.clone()) }
                override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            }
            sm.registerListener(l, sensor, delay)
            awaitClose { sm.unregisterListener(l) }
        }
    }
}
