package com.example.droidscope.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.droidscope.data.AppSummary
import com.example.droidscope.data.AppsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppFilter { All, User, System }
enum class AppSort(val label: String) { Name("Name"), Installed("Recently installed"), Updated("Recently updated") }

class AppsViewModel(app: Application) : AndroidViewModel(app) {
    val repo = AppsRepository(app)

    private val _all = MutableStateFlow<List<AppSummary>?>(null)
    val query = MutableStateFlow("")
    val filter = MutableStateFlow(AppFilter.All)
    val sort = MutableStateFlow(AppSort.Name)

    /** null while loading. */
    val all: StateFlow<List<AppSummary>?> = _all.asStateFlow()

    val visible: StateFlow<List<AppSummary>> = combine(_all, query, filter, sort) { list, q, f, s ->
        (list ?: emptyList())
            .filter { when (f) { AppFilter.All -> true; AppFilter.User -> !it.isSystem; AppFilter.System -> it.isSystem } }
            .filter { q.isBlank() || it.label.contains(q, true) || it.packageName.contains(q, true) }
            .let { l ->
                when (s) {
                    AppSort.Name -> l
                    AppSort.Installed -> l.sortedByDescending { it.installedAt }
                    AppSort.Updated -> l.sortedByDescending { it.updatedAt }
                }
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { refresh() }

    fun refresh() = viewModelScope.launch {
        _all.value = withContext(Dispatchers.IO) { repo.list() }
    }
}
