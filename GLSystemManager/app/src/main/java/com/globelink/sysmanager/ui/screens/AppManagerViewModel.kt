package com.globelink.sysmanager.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.globelink.sysmanager.data.repository.AppRepository
import com.globelink.sysmanager.data.root.RootExecutor
import com.globelink.sysmanager.domain.model.AppFilter
import com.globelink.sysmanager.domain.model.AppInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

data class AppManagerUiState(
    val apps: List<AppInfo> = emptyList(),
    val filteredApps: List<AppInfo> = emptyList(),
    val filter: AppFilter = AppFilter.USER,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val actionMessage: String = "",
    val totalCount: Int = 0
)

class AppManagerViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = AppRepository(app.applicationContext, RootExecutor())

    private val _state = MutableStateFlow(AppManagerUiState(isLoading = true))
    val state: StateFlow<AppManagerUiState> = _state.asStateFlow()

    var isRooted: Boolean = false

    init {
        loadApps(AppFilter.USER)
    }

    fun loadApps(filter: AppFilter) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, filter = filter)
            val apps = repository.getInstalledApps(filter)
            _state.value = _state.value.copy(
                apps = apps,
                filteredApps = applySearch(apps, _state.value.searchQuery),
                isLoading = false,
                totalCount = apps.size
            )
        }
    }

    fun search(query: String) {
        val filtered = applySearch(_state.value.apps, query)
        _state.value = _state.value.copy(searchQuery = query, filteredApps = filtered)
    }

    private fun applySearch(apps: List<AppInfo>, query: String): List<AppInfo> {
        if (query.isBlank()) return apps
        val q = query.lowercase()
        return apps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    fun forceStop(app: AppInfo) {
        viewModelScope.launch {
            val ok = repository.forceStop(app.packageName, isRooted)
            _state.value = _state.value.copy(
                actionMessage = if (ok) "${app.label} durduruldu" else "Durdurulamadı"
            )
        }
    }

    fun clearData(app: AppInfo) {
        viewModelScope.launch {
            val ok = repository.clearAppData(app.packageName, isRooted)
            _state.value = _state.value.copy(
                actionMessage = if (ok) "${app.label} verileri temizlendi" else "Root erişimi gerekli"
            )
        }
    }

    fun uninstall(app: AppInfo) {
        repository.uninstallApp(app.packageName)
    }

    fun toggleEnable(app: AppInfo) {
        viewModelScope.launch {
            val ok = if (app.isEnabled) {
                repository.disableApp(app.packageName, isRooted)
            } else {
                repository.enableApp(app.packageName, isRooted)
            }
            if (ok) loadApps(_state.value.filter)
            _state.value = _state.value.copy(
                actionMessage = if (ok) "Uygulama güncellendi" else "Root erişimi gerekli"
            )
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(actionMessage = "")
    }
}
