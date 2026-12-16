package com.example.droidscope.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class Accent { Purple, Blue, Green, Orange, Pink }
enum class TempUnit { Celsius, Fahrenheit }
enum class SizeUnit { Decimal, Binary }

data class AppSettings(
    val accent: Accent = Accent.Purple,
    val tempUnit: TempUnit = TempUnit.Celsius,
    val sizeUnit: SizeUnit = SizeUnit.Decimal,
    val autoRefresh: Boolean = true,
    val refreshSeconds: Int = 1,
    val recordHistory: Boolean = true,
    val historyIntervalMinutes: Int = 15,
    val backgroundHistory: Boolean = true,
)

/** WorkManager's minimum periodic interval is 15 minutes. */
val HISTORY_INTERVALS = listOf(15, 30, 60)

private val Context.dataStore by preferencesDataStore("settings")

class SettingsRepository(private val context: Context) {
    private object K {
        val accent = stringPreferencesKey("accent")
        val temp = stringPreferencesKey("temp_unit")
        val size = stringPreferencesKey("size_unit")
        val autoRefresh = booleanPreferencesKey("auto_refresh")
        val refresh = intPreferencesKey("refresh_seconds")
        val history = booleanPreferencesKey("record_history")
        val historyInterval = intPreferencesKey("history_interval")
        val background = booleanPreferencesKey("background_history")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        val d = AppSettings()
        AppSettings(
            accent = p[K.accent]?.let { runCatching { Accent.valueOf(it) }.getOrNull() } ?: d.accent,
            tempUnit = p[K.temp]?.let { runCatching { TempUnit.valueOf(it) }.getOrNull() } ?: d.tempUnit,
            sizeUnit = p[K.size]?.let { runCatching { SizeUnit.valueOf(it) }.getOrNull() } ?: d.sizeUnit,
            autoRefresh = p[K.autoRefresh] ?: d.autoRefresh,
            refreshSeconds = p[K.refresh] ?: d.refreshSeconds,
            recordHistory = p[K.history] ?: d.recordHistory,
            historyIntervalMinutes = (p[K.historyInterval] ?: d.historyIntervalMinutes).let { m -> HISTORY_INTERVALS.firstOrNull { it >= m } ?: 60 },
            backgroundHistory = p[K.background] ?: d.backgroundHistory,
        )
    }

    suspend fun setAccent(v: Accent) = context.dataStore.edit { it[K.accent] = v.name }
    suspend fun setTempUnit(v: TempUnit) = context.dataStore.edit { it[K.temp] = v.name }
    suspend fun setSizeUnit(v: SizeUnit) = context.dataStore.edit { it[K.size] = v.name }
    suspend fun setAutoRefresh(v: Boolean) = context.dataStore.edit { it[K.autoRefresh] = v }
    suspend fun setRefreshSeconds(v: Int) = context.dataStore.edit { it[K.refresh] = v }
    suspend fun setRecordHistory(v: Boolean) = context.dataStore.edit { it[K.history] = v }
    suspend fun setHistoryInterval(v: Int) = context.dataStore.edit { it[K.historyInterval] = v }
    suspend fun setBackgroundHistory(v: Boolean) = context.dataStore.edit { it[K.background] = v }
}
