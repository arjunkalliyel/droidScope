package com.example.droidscope.data

import java.util.Locale

/** Shown whenever Android or the OEM does not expose a value. Never substitute invented data. */
const val UNAVAILABLE = "Unavailable"

/** Decimal (1 GB = 10⁹ B, as on the box) or binary (1 GiB = 2³⁰ B, as many tools report). */
fun formatBytes(bytes: Long, unit: SizeUnit = SizeUnit.Decimal): String {
    if (bytes < 0) return UNAVAILABLE
    val binary = unit == SizeUnit.Binary
    val g = if (binary) 1_073_741_824.0 else 1e9
    val m = if (binary) 1_048_576.0 else 1e6
    return if (bytes >= g) String.format(Locale.US, "%.1f %s", bytes / g, if (binary) "GiB" else "GB")
    else String.format(Locale.US, "%.0f %s", bytes / m, if (binary) "MiB" else "MB")
}

fun formatTemp(celsius: Float?, unit: TempUnit = TempUnit.Celsius): String = when {
    celsius == null -> UNAVAILABLE
    unit == TempUnit.Fahrenheit -> String.format(Locale.US, "%.1f°F", celsius * 9f / 5f + 32f)
    else -> String.format(Locale.US, "%.1f°C", celsius)
}

fun formatGhz(khz: Long?): String =
    if (khz == null || khz <= 0) UNAVAILABLE
    else if (khz >= 1_000_000) String.format(Locale.US, "%.2f GHz", khz / 1_000_000.0)
    else String.format(Locale.US, "%d MHz", khz / 1000)

fun Float.fmt(decimals: Int = 1): String = String.format(Locale.US, "%.${decimals}f", this)
fun Double.fmt(decimals: Int = 1): String = String.format(Locale.US, "%.${decimals}f", this)
