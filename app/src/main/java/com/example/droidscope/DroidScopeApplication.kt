package com.example.droidscope

import android.app.Application
import com.example.droidscope.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class DroidScopeApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val settings by lazy { SettingsRepository(this) }
}
