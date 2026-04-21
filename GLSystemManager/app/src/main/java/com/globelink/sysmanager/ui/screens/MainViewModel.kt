package com.globelink.sysmanager.ui.screens

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.globelink.sysmanager.data.repository.SystemRepository
import com.globelink.sysmanager.data.root.RootExecutor
import com.globelink.sysmanager.data.system.SystemInfoReader
import com.globelink.sysmanager.domain.model.AppProcessInfo
import com.globelink.sysmanager.domain.model.RamInfo
import com.globelink.sysmanager.domain.model.RootStatus
import com.globelink.sysmanager.domain.model.ThermalInfo
import com.globelink.sysmanager.domain.model.TempLevel
import com.globelink.sysmanager.domain.model.tempLevel
import com.globelink.sysmanager.ui.components.GlButtonState
import com.globelink.sysmanager.util.FormatUtil
import com.globelink.sysmanager.util.RootDetector
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

data class ButtonUiState(
    val state: GlButtonState = GlButtonState.Normal,
    val subtitle: String = ""
)

data class MainUiState(
    val rootStatus: RootStatus = RootStatus.CHECKING,
    val ramInfo: RamInfo = RamInfo(0, 0, false),
    val thermalInfo: ThermalInfo = ThermalInfo(emptyMap(), 0f, 0f),
    val batteryLevel: Int = 0,
    val uptimeMs: Long = 0L,
    val ramClean: ButtonUiState = ButtonUiState(),
    val cacheClean: ButtonUiState = ButtonUiState(),
    val restart: ButtonUiState = ButtonUiState(),
    val topProcesses: List<AppProcessInfo> = emptyList(),
    val thermalHistory: List<Float> = emptyList(),
    val showRamDialog: Boolean = false,
    val showTempDialog: Boolean = false,
    val showRestartConfirm: Boolean = false,
    val showPowerMenu: Boolean = false,
    val showAccessibilityPrompt: Boolean = false,
    val progressVisible: Boolean = false,
    val progressMessage: String = "",
    val progressSuccess: Boolean = false
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val context: Context = app.applicationContext
    private val rootExecutor = RootExecutor()
    private val systemInfoReader = SystemInfoReader(context)
    private val repository = SystemRepository(context, rootExecutor, systemInfoReader)
    private val rootDetector = RootDetector(context)

    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    private var isRooted = false
    private val thermalBuffer = ArrayDeque<Float>(60)

    init {
        detectRoot()
        startDataRefresh()
    }

    private fun detectRoot() {
        viewModelScope.launch {
            _state.value = _state.value.copy(rootStatus = RootStatus.CHECKING)
            val rooted = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                rootDetector.isRooted()
            }
            isRooted = rooted
            _state.value = _state.value.copy(
                rootStatus = if (rooted) RootStatus.ROOTED else RootStatus.NOT_ROOTED
            )
        }
    }

    private fun startDataRefresh() {
        viewModelScope.launch {
            while (true) {
                refreshData()
                delay(2000)
            }
        }
    }

    private suspend fun refreshData() {
        try {
            val ram = repository.getRamInfo()
            val thermal = repository.getThermalInfo()
            val battery = repository.getBatteryLevel()
            val uptime = repository.getUptimeMs()
            val processes = repository.getRunningProcesses()

            val temp = thermal.dominantTemp
            if (thermalBuffer.size >= 60) thermalBuffer.removeFirst()
            thermalBuffer.addLast(temp)

            _state.value = _state.value.copy(
                ramInfo = ram,
                thermalInfo = thermal,
                batteryLevel = battery,
                uptimeMs = uptime,
                topProcesses = processes,
                thermalHistory = thermalBuffer.toList()
            )

            if (thermal.tempLevel() == TempLevel.CRITICAL) {
                Timber.w("CRITICAL TEMP: ${temp}°C")
            }
        } catch (e: Exception) {
            Timber.e(e, "Data refresh error")
        }
    }

    fun cleanRam() {
        if (_state.value.ramClean.state == GlButtonState.Loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                ramClean = ButtonUiState(GlButtonState.Loading),
                progressVisible = true,
                progressMessage = "RAM temizleniyor…",
                progressSuccess = false
            )
            val result = repository.cleanRam(isRooted)
            val newState = if (result.success) {
                val msg = if (result.freedMb > 0) "${result.freedMb} MB temizlendi" else "Temizlendi"
                ButtonUiState(GlButtonState.Success, msg)
            } else {
                ButtonUiState(GlButtonState.Error, translateError(result.error))
            }
            _state.value = _state.value.copy(
                ramClean = newState,
                progressVisible = true,
                progressMessage = newState.subtitle,
                progressSuccess = result.success
            )
            delay(2500)
            _state.value = _state.value.copy(
                ramClean = ButtonUiState(),
                progressVisible = false
            )
        }
    }

    fun cleanCache() {
        if (_state.value.cacheClean.state == GlButtonState.Loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                cacheClean = ButtonUiState(GlButtonState.Loading),
                progressVisible = true,
                progressMessage = "Cache temizleniyor…"
            )
            val result = repository.cleanCache(isRooted)
            val newState = if (result.success) {
                val freed = if (result.freedMb > 0) FormatUtil.formatMb(result.freedMb) + " temizlendi" else "Temizlendi"
                ButtonUiState(GlButtonState.Success, freed)
            } else {
                ButtonUiState(GlButtonState.Error, translateError(result.error))
            }
            _state.value = _state.value.copy(
                cacheClean = newState,
                progressVisible = true,
                progressMessage = newState.subtitle,
                progressSuccess = result.success
            )
            delay(2500)
            _state.value = _state.value.copy(
                cacheClean = ButtonUiState(),
                progressVisible = false
            )
        }
    }

    fun requestRestart() {
        _state.value = _state.value.copy(showRestartConfirm = true)
    }

    fun confirmRestart() {
        _state.value = _state.value.copy(showRestartConfirm = false)
        viewModelScope.launch {
            _state.value = _state.value.copy(
                restart = ButtonUiState(GlButtonState.Loading),
                progressVisible = true,
                progressMessage = "Yeniden başlatılıyor…"
            )
            repository.reboot(isRooted)
            delay(3000)
            _state.value = _state.value.copy(
                restart = ButtonUiState(GlButtonState.Error, "Root erişimi gerekli"),
                progressVisible = false
            )
            delay(2000)
            _state.value = _state.value.copy(restart = ButtonUiState())
        }
    }

    fun showRamStatus() {
        _state.value = _state.value.copy(showRamDialog = true)
    }

    fun hideRamStatus() {
        _state.value = _state.value.copy(showRamDialog = false)
    }

    fun showTemperature() {
        _state.value = _state.value.copy(showTempDialog = true)
    }

    fun hideTemperature() {
        _state.value = _state.value.copy(showTempDialog = false)
    }

    fun showPowerMenu() {
        val accessService = com.globelink.sysmanager.services.AccessibilityPowerService.instance
        if (accessService != null) {
            accessService.showPowerMenu()
        } else {
            _state.value = _state.value.copy(showPowerMenu = true)
        }
    }

    fun hidePowerMenu() {
        _state.value = _state.value.copy(showPowerMenu = false)
    }

    fun hideRestartConfirm() {
        _state.value = _state.value.copy(showRestartConfirm = false)
    }

    fun hideAccessibilityPrompt() {
        _state.value = _state.value.copy(showAccessibilityPrompt = false)
    }

    private fun translateError(rawError: String): String = when {
        rawError.contains("Permission denied", ignoreCase = true) -> "İzin reddedildi. Root erişimi gerekli."
        rawError.contains("not found", ignoreCase = true) -> "Komut bulunamadı."
        rawError.contains("Read-only", ignoreCase = true) -> "Sistem bölümü salt okunur."
        rawError.contains("timeout", ignoreCase = true) -> "İşlem zaman aşımına uğradı."
        rawError.isNotEmpty() -> "İşlem başarısız oldu."
        else -> "Root erişimi gerekli."
    }
}
