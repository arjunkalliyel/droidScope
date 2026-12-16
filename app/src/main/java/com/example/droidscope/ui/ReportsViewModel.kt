package com.example.droidscope.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.droidscope.data.*
import com.example.droidscope.data.db.DroidScopeDatabase
import com.example.droidscope.data.db.ReportEntity
import com.example.droidscope.data.db.ReportType
import com.example.droidscope.data.db.SnapshotEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val HISTORY_LIST_LIMIT = 200

class ReportsViewModel(app: Application) : AndroidViewModel(app) {
    private val db = DroidScopeDatabase.get(app)
    private val generator = ReportGenerator(DeviceInfoRepository(app), SensorRepository(app))

    val reports: StateFlow<List<ReportEntity>> =
        db.reports().observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Newest first. */
    val snapshots: StateFlow<List<SnapshotEntity>> =
        db.snapshots().observeRecent(HISTORY_LIST_LIMIT).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun report(id: Long): Flow<ReportEntity?> = db.reports().observe(id)

    fun generate(type: ReportType, live: LiveMetricsViewModel, onSaved: (Long) -> Unit) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                val id = withContext(Dispatchers.IO) {
                    db.reports().insert(generator.generate(type, live.state.value, live.settings.value))
                }
                live.recordSnapshot()
                onSaved(id)
            } finally { _busy.value = false }
        }
    }

    fun saveCustom(type: ReportType, summary: String, sections: List<ReportSection>, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val id = withContext(Dispatchers.IO) { db.reports().insert(generator.custom(type, summary, sections)) }
            onSaved(id)
        }
    }

    fun delete(id: Long) = viewModelScope.launch(Dispatchers.IO) { db.reports().delete(id) }
    fun clearReports() = viewModelScope.launch(Dispatchers.IO) { db.reports().clear() }
    fun clearHistory() = viewModelScope.launch(Dispatchers.IO) { db.snapshots().clear() }

    suspend fun allReportsText(): String = withContext(Dispatchers.IO) {
        db.reports().all().joinToString("\n\n————————————\n\n") { ReportGenerator.toPlainText(it) }
    }
}
