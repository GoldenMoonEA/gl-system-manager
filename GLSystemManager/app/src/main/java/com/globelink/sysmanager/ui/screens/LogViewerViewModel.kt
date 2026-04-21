package com.globelink.sysmanager.ui.screens

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.globelink.sysmanager.data.local.ActionLogEntity
import com.globelink.sysmanager.data.local.ActionResult
import com.globelink.sysmanager.data.local.ActionType
import com.globelink.sysmanager.data.local.GlDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import timber.log.Timber

data class LogViewerState(
    val logs: List<ActionLogEntity> = emptyList(),
    val filteredLogs: List<ActionLogEntity> = emptyList(),
    val selectedFilter: String = "ALL",
    val isClearing: Boolean = false,
    val clearDone: Boolean = false,
    val totalCount: Int = 0
)

class LogViewerViewModel(app: Application) : AndroidViewModel(app) {

    private val context: Context = app.applicationContext
    private val db = GlDatabase.getInstance(context)
    private val dao = db.actionLogDao()

    private val _state = MutableStateFlow(LogViewerState())
    val state: StateFlow<LogViewerState> = _state.asStateFlow()

    val filterOptions = listOf("ALL") + ActionType.values().map { it.name }

    init {
        observeLogs()
    }

    private fun observeLogs() {
        viewModelScope.launch {
            dao.observeRecent(500).collectLatest { logs ->
                val filtered = applyFilter(logs, _state.value.selectedFilter)
                _state.value = _state.value.copy(
                    logs = logs,
                    filteredLogs = filtered,
                    totalCount = logs.size
                )
            }
        }
    }

    fun setFilter(filter: String) {
        val filtered = applyFilter(_state.value.logs, filter)
        _state.value = _state.value.copy(selectedFilter = filter, filteredLogs = filtered)
    }

    private fun applyFilter(logs: List<ActionLogEntity>, filter: String): List<ActionLogEntity> =
        if (filter == "ALL") logs else logs.filter { it.actionType == filter }

    fun clearAll() {
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(isClearing = true)
            try {
                dao.clearAll()
                _state.value = _state.value.copy(isClearing = false, clearDone = true)
            } catch (e: Exception) {
                Timber.e(e, "Log clear failed")
                _state.value = _state.value.copy(isClearing = false)
            }
        }
    }

    fun resetClearDone() {
        _state.value = _state.value.copy(clearDone = false)
    }

    fun resultColor(result: String): Long = when (result) {
        ActionResult.SUCCESS.name -> 0xFF00E676L
        ActionResult.FAILURE.name -> 0xFFFF1744L
        ActionResult.PARTIAL.name -> 0xFFFFD740L
        else -> 0xFF9E9E9EL
    }
}
