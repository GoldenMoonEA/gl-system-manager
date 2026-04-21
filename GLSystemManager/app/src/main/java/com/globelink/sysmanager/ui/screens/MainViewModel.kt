package com.globelink.sysmanager.ui.screens

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.globelink.sysmanager.GlApplication
import com.globelink.sysmanager.data.local.ActionType
import com.globelink.sysmanager.data.repository.BatteryRepository
import com.globelink.sysmanager.data.repository.NetworkRepository
import com.globelink.sysmanager.data.repository.SystemRepository
import com.globelink.sysmanager.data.root.RootExecutor
import com.globelink.sysmanager.data.root.isSuccess
import com.globelink.sysmanager.data.system.SystemInfoReader
import com.globelink.sysmanager.domain.model.AppProcessInfo
import com.globelink.sysmanager.domain.model.BatteryInfo
import com.globelink.sysmanager.domain.model.NetworkInfo
import com.globelink.sysmanager.domain.model.OptimizeReport
import com.globelink.sysmanager.domain.model.PingResult
import com.globelink.sysmanager.domain.model.RamInfo
import com.globelink.sysmanager.domain.model.RootStatus
import com.globelink.sysmanager.domain.model.ThermalInfo
import com.globelink.sysmanager.domain.model.TempLevel
import com.globelink.sysmanager.domain.model.tempLevel
import com.globelink.sysmanager.ui.components.GlButtonState
import com.globelink.sysmanager.ui.dialogs.OptimizeProgress
import com.globelink.sysmanager.util.ActionLogger
import com.globelink.sysmanager.util.FormatUtil
import com.globelink.sysmanager.util.RootDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val oneClick: ButtonUiState = ButtonUiState(),
    val topProcesses: List<AppProcessInfo> = emptyList(),
    val thermalHistory: List<Float> = emptyList(),
    // Phase 3 dialogs
    val showRamDialog: Boolean = false,
    val showTempDialog: Boolean = false,
    val showRestartConfirm: Boolean = false,
    val showPowerMenu: Boolean = false,
    val showAccessibilityPrompt: Boolean = false,
    // Phase 4 dialogs
    val showAppManager: Boolean = false,
    // Phase 5
    val showDevPanel: Boolean = false,
    val showBatteryDialog: Boolean = false,
    val showNetworkDialog: Boolean = false,
    val showOneClickDialog: Boolean = false,
    val batteryInfo: BatteryInfo = BatteryInfo(false, 0, 0, 0, 0, 0f, false, false, 0),
    val networkInfo: NetworkInfo = NetworkInfo(false, false, false, emptyList(), 0, "", "", "", 0L, 0L),
    val pingResult: PingResult? = null,
    val isPinging: Boolean = false,
    val optimizeProgress: OptimizeProgress = OptimizeProgress(),
    // Progress bar
    val progressVisible: Boolean = false,
    val progressMessage: String = "",
    val progressSuccess: Boolean = false
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val context: Context = app.applicationContext
    private val rootExecutor = RootExecutor()
    private val systemInfoReader = SystemInfoReader(context)
    private val repository = SystemRepository(context, rootExecutor, systemInfoReader)
    private val batteryRepository = BatteryRepository(context, rootExecutor)
    private val networkRepository = NetworkRepository(context)
    private val rootDetector = RootDetector(context)

    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    var isRooted = false
        private set

    private val actionLogger: ActionLogger = (app as GlApplication).actionLogger

    private val thermalBuffer = ArrayDeque<Float>(60)

    init {
        detectRoot()
        startDataRefresh()
    }

    private fun detectRoot() {
        viewModelScope.launch {
            _state.value = _state.value.copy(rootStatus = RootStatus.CHECKING)
            val rooted = withContext(Dispatchers.IO) { rootDetector.isRooted() }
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
                ramInfo = ram, thermalInfo = thermal, batteryLevel = battery,
                uptimeMs = uptime, topProcesses = processes, thermalHistory = thermalBuffer.toList()
            )
            if (thermal.tempLevel() == TempLevel.CRITICAL) Timber.w("CRITICAL TEMP: ${temp}°C")
        } catch (e: Exception) {
            Timber.e(e, "Data refresh error")
        }
    }

    // ─── Phase 3 ────────────────────────────────────────────────────────────

    fun cleanRam() {
        if (_state.value.ramClean.state == GlButtonState.Loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                ramClean = ButtonUiState(GlButtonState.Loading),
                progressVisible = true, progressMessage = "RAM temizleniyor…", progressSuccess = false
            )
            val result = repository.cleanRam(isRooted)
            val details = if (result.freedMb > 0) "${result.freedMb} MB temizlendi" else "Temizlendi"
            if (result.success) actionLogger.logSuccess(ActionType.RAM_CLEAN, details, isRooted)
            else actionLogger.logFailure(ActionType.RAM_CLEAN, translateError(result.error), isRooted)
            val newState = if (result.success) ButtonUiState(GlButtonState.Success, details)
            else ButtonUiState(GlButtonState.Error, translateError(result.error))
            _state.value = _state.value.copy(
                ramClean = newState, progressVisible = true,
                progressMessage = newState.subtitle, progressSuccess = result.success
            )
            delay(2500)
            _state.value = _state.value.copy(ramClean = ButtonUiState(), progressVisible = false)
        }
    }

    fun cleanCache() {
        if (_state.value.cacheClean.state == GlButtonState.Loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                cacheClean = ButtonUiState(GlButtonState.Loading),
                progressVisible = true, progressMessage = "Cache temizleniyor…"
            )
            val result = repository.cleanCache(isRooted)
            val details = if (result.freedMb > 0) FormatUtil.formatMb(result.freedMb) + " temizlendi" else "Temizlendi"
            if (result.success) actionLogger.logSuccess(ActionType.CACHE_CLEAN, details, isRooted)
            else actionLogger.logFailure(ActionType.CACHE_CLEAN, translateError(result.error), isRooted)
            val newState = if (result.success) ButtonUiState(GlButtonState.Success, details)
            else ButtonUiState(GlButtonState.Error, translateError(result.error))
            _state.value = _state.value.copy(
                cacheClean = newState, progressVisible = true,
                progressMessage = newState.subtitle, progressSuccess = result.success
            )
            delay(2500)
            _state.value = _state.value.copy(cacheClean = ButtonUiState(), progressVisible = false)
        }
    }

    fun requestRestart() { _state.value = _state.value.copy(showRestartConfirm = true) }
    fun hideRestartConfirm() { _state.value = _state.value.copy(showRestartConfirm = false) }

    fun confirmRestart() {
        _state.value = _state.value.copy(showRestartConfirm = false)
        viewModelScope.launch {
            _state.value = _state.value.copy(
                restart = ButtonUiState(GlButtonState.Loading),
                progressVisible = true, progressMessage = "Yeniden başlatılıyor…"
            )
            val rebootResult = repository.reboot(isRooted)
            if (rebootResult.success) actionLogger.logSuccess(ActionType.REBOOT, "Yeniden başlatma komutu gönderildi", isRooted)
            else actionLogger.logFailure(ActionType.REBOOT, "Root erişimi gerekli", isRooted)
            delay(3000)
            _state.value = _state.value.copy(
                restart = ButtonUiState(GlButtonState.Error, "Root erişimi gerekli"), progressVisible = false
            )
            delay(2000)
            _state.value = _state.value.copy(restart = ButtonUiState())
        }
    }

    fun showRamStatus() { _state.value = _state.value.copy(showRamDialog = true) }
    fun hideRamStatus() { _state.value = _state.value.copy(showRamDialog = false) }

    fun showTemperature() { _state.value = _state.value.copy(showTempDialog = true) }
    fun hideTemperature() { _state.value = _state.value.copy(showTempDialog = false) }

    fun showPowerMenu() {
        val accessService = com.globelink.sysmanager.services.AccessibilityPowerService.instance
        if (accessService != null) accessService.showPowerMenu()
        else _state.value = _state.value.copy(showPowerMenu = true)
    }
    fun hidePowerMenu() { _state.value = _state.value.copy(showPowerMenu = false) }
    fun hideAccessibilityPrompt() { _state.value = _state.value.copy(showAccessibilityPrompt = false) }

    // ─── Phase 5 — Developer Panel trigger ──────────────────────────────────

    private var devUpCount = 0
    private var devLastUpTime = 0L

    fun onDevTriggerUp() {
        val now = System.currentTimeMillis()
        if (now - devLastUpTime > 3000) devUpCount = 0
        devLastUpTime = now
        devUpCount++
        if (devUpCount >= 5) {
            devUpCount = 0
            _state.value = _state.value.copy(showDevPanel = true)
        }
    }

    fun hideDevPanel() { _state.value = _state.value.copy(showDevPanel = false) }

    // ─── Phase 4 ────────────────────────────────────────────────────────────

    fun showAppManager() { _state.value = _state.value.copy(showAppManager = true) }
    fun hideAppManager() { _state.value = _state.value.copy(showAppManager = false) }

    fun showBattery() {
        val info = batteryRepository.getBatteryInfo()
        _state.value = _state.value.copy(showBatteryDialog = true, batteryInfo = info)
    }
    fun hideBattery() { _state.value = _state.value.copy(showBatteryDialog = false) }

    fun togglePowerSave(enable: Boolean) {
        viewModelScope.launch {
            batteryRepository.setPowerSave(enable, isRooted)
            val updated = batteryRepository.getBatteryInfo()
            _state.value = _state.value.copy(batteryInfo = updated)
        }
    }

    fun openBatterySettings() { batteryRepository.openBatterySettings() }

    fun showNetwork() {
        val info = networkRepository.getNetworkInfo()
        _state.value = _state.value.copy(showNetworkDialog = true, networkInfo = info)
    }
    fun hideNetwork() { _state.value = _state.value.copy(showNetworkDialog = false, pingResult = null) }

    fun ping(host: String) {
        if (_state.value.isPinging) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isPinging = true, pingResult = null)
            val result = networkRepository.ping(host)
            _state.value = _state.value.copy(isPinging = false, pingResult = result)
        }
    }

    fun startOneClickOptimize() {
        if (_state.value.oneClick.state == GlButtonState.Loading) return
        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            _state.value = _state.value.copy(
                oneClick = ButtonUiState(GlButtonState.Loading),
                showOneClickDialog = true,
                optimizeProgress = OptimizeProgress(0, 4, "Başlatılıyor…")
            )

            // Step 1: RAM clean
            _state.value = _state.value.copy(optimizeProgress = OptimizeProgress(1, 4, "RAM temizleniyor…"))
            val ramBefore = repository.getRamInfo()
            val ramResult = repository.cleanRam(isRooted)
            val ramAfter = repository.getRamInfo()
            val ramFreed = maxOf(0L, ramAfter.availMb - ramBefore.availMb)

            // Step 2: Cache clean
            _state.value = _state.value.copy(optimizeProgress = OptimizeProgress(2, 4, "Cache temizleniyor…"))
            val cacheResult = repository.cleanCache(isRooted)

            // Step 3: Kill background apps
            _state.value = _state.value.copy(optimizeProgress = OptimizeProgress(3, 4, "Arka plan uygulamaları kapatılıyor…"))
            val appsKilled = killBackgroundApps()

            // Step 4: Fstrim (root only)
            _state.value = _state.value.copy(optimizeProgress = OptimizeProgress(4, 4, "Dosya sistemi optimize ediliyor…"))
            var fstrimDone = false
            if (isRooted) {
                val fstrimResult = rootExecutor.executeAsync("fstrim -v /data 2>/dev/null || true")
                fstrimDone = fstrimResult.isSuccess
            }
            delay(300)

            val duration = System.currentTimeMillis() - startMs
            val report = OptimizeReport(
                ramFreedMb = ramFreed,
                cacheClearedBytes = cacheResult.freedMb * 1_048_576L,
                appsKilled = appsKilled,
                fstrimDone = fstrimDone,
                durationMs = duration
            )
            actionLogger.logSuccess(
                ActionType.ONE_CLICK,
                "+${ramFreed}MB RAM, ${cacheResult.freedMb}MB cache, $appsKilled uygulama kapatıldı",
                isRooted
            )
            _state.value = _state.value.copy(
                oneClick = ButtonUiState(GlButtonState.Success, "+${ramFreed}MB boşaltıldı"),
                optimizeProgress = OptimizeProgress(4, 4, "Tamamlandı!", true, report)
            )
            delay(4000)
            if (!_state.value.showOneClickDialog) {
                _state.value = _state.value.copy(oneClick = ButtonUiState())
            }
        }
    }

    fun hideOneClickDialog() {
        _state.value = _state.value.copy(showOneClickDialog = false, oneClick = ButtonUiState())
    }

    private suspend fun killBackgroundApps(): Int = withContext(Dispatchers.IO) {
        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val processes = am.runningAppProcesses ?: return@withContext 0
            var killed = 0
            processes.filter { it.importance >= android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE }
                .forEach { proc ->
                    proc.pkgList?.forEach { pkg ->
                        try { am.killBackgroundProcesses(pkg); killed++ } catch (e: Exception) { }
                    }
                }
            killed
        } catch (e: Exception) { 0 }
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
