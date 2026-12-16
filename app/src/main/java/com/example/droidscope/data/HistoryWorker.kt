package com.example.droidscope.data

import android.content.Context
import androidx.work.*
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Records a history snapshot while DroidScope is closed. Android decides the exact timing (Doze may delay it). */
class HistoryWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val settings = SettingsRepository(applicationContext).settings.first()
        if (!settings.recordHistory || !settings.backgroundHistory) return Result.success()
        val recorder = SnapshotRecorder(applicationContext)
        // Skip if the app (or a previous run) recorded recently.
        val last = recorder.lastTimestamp() ?: 0L
        val minGap = settings.historyIntervalMinutes * 60_000L * 8 / 10
        if (System.currentTimeMillis() - last < minGap) return Result.success()
        return runCatching { recorder.record() }.fold({ Result.success() }, { Result.retry() })
    }

    companion object {
        private const val NAME = "history-snapshots"

        fun schedule(context: Context, settings: AppSettings) {
            val wm = WorkManager.getInstance(context)
            if (!settings.recordHistory || !settings.backgroundHistory) { wm.cancelUniqueWork(NAME); return }
            val req = PeriodicWorkRequestBuilder<HistoryWorker>(settings.historyIntervalMinutes.toLong(), TimeUnit.MINUTES).build()
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
