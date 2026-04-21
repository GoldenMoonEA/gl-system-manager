package com.globelink.sysmanager.ui.screens

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.globelink.sysmanager.data.root.RootExecutor
import com.globelink.sysmanager.data.root.isSuccess
import com.globelink.sysmanager.data.root.output
import com.globelink.sysmanager.data.root.error
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.BufferedReader
import java.io.InputStreamReader

enum class DevTab { TERMINAL, LOGCAT, BUILD_PROP, CPU_GOVERNOR, SYSTEM_DUMP, KERNEL_INFO, ACTION_LOG }
enum class LogcatLevel(val tag: String) {
    ALL("*:V"), DEBUG("*:D"), INFO("*:I"), WARN("*:W"), ERROR("*:E")
}

data class TerminalLine(val text: String, val type: Type = Type.OUTPUT) {
    enum class Type { COMMAND, OUTPUT, ERROR }
}

data class LogcatLine(val raw: String, val level: Char)

data class BuildProp(val key: String, val value: String, val modified: Boolean = false)

data class CpuGovernorInfo(
    val currentGovernor: String,
    val availableGovernors: List<String>,
    val currentFreqMhz: Int,
    val minFreqMhz: Int,
    val maxFreqMhz: Int,
    val coreCount: Int
)

data class DevPanelState(
    val selectedTab: DevTab = DevTab.TERMINAL,
    // Terminal
    val terminalLines: List<TerminalLine> = listOf(
        TerminalLine("GL System Manager — Root Terminal", TerminalLine.Type.OUTPUT),
        TerminalLine("Root komutları için libsu kullanılıyor", TerminalLine.Type.OUTPUT)
    ),
    val commandHistory: List<String> = emptyList(),
    val historyIndex: Int = -1,
    val terminalInput: String = "",
    val terminalLoading: Boolean = false,
    // Logcat
    val logcatLines: List<LogcatLine> = emptyList(),
    val logcatFilter: LogcatLevel = LogcatLevel.WARN,
    val logcatRunning: Boolean = false,
    // Build.prop
    val buildProps: List<BuildProp> = emptyList(),
    val propSearch: String = "",
    val propLoading: Boolean = false,
    val propSaveStatus: String = "",
    // CPU Governor
    val cpuInfo: CpuGovernorInfo? = null,
    val cpuLoading: Boolean = false,
    val cpuStatus: String = "",
    // System Dump
    val sysDump: String = "",
    val sysDumpLoading: Boolean = false,
    // Kernel Info
    val kernelInfo: String = ""
)

class DevPanelViewModel(app: Application) : AndroidViewModel(app) {

    private val context: Context = app.applicationContext
    private val rootExecutor = RootExecutor()

    private val _state = MutableStateFlow(DevPanelState())
    val state: StateFlow<DevPanelState> = _state.asStateFlow()

    var isRooted = false

    private var logcatJob: Job? = null
    private val MAX_TERMINAL_LINES = 10_000
    private val MAX_LOGCAT_LINES = 500

    init {
        loadKernelInfo()
    }

    fun selectTab(tab: DevTab) {
        _state.value = _state.value.copy(selectedTab = tab)
        when (tab) {
            DevTab.BUILD_PROP -> if (_state.value.buildProps.isEmpty()) loadBuildProps()
            DevTab.CPU_GOVERNOR -> if (_state.value.cpuInfo == null) loadCpuInfo()
            DevTab.KERNEL_INFO -> if (_state.value.kernelInfo.isEmpty()) loadKernelInfo()
            DevTab.LOGCAT -> if (!_state.value.logcatRunning) startLogcat()
            else -> {}
        }
    }

    // ── Terminal ─────────────────────────────────────────────────────────────

    fun setTerminalInput(text: String) {
        _state.value = _state.value.copy(terminalInput = text, historyIndex = -1)
    }

    fun executeCommand() {
        val cmd = _state.value.terminalInput.trim()
        if (cmd.isEmpty()) return
        val history = (_state.value.commandHistory + cmd).takeLast(50)
        val lines = (_state.value.terminalLines + TerminalLine("$ $cmd", TerminalLine.Type.COMMAND))
            .takeLast(MAX_TERMINAL_LINES)
        _state.value = _state.value.copy(
            terminalInput = "",
            commandHistory = history,
            historyIndex = -1,
            terminalLines = lines,
            terminalLoading = true
        )
        viewModelScope.launch {
            val result = rootExecutor.executeAsync(cmd, timeoutMs = 10_000L)
            val outputLines = if (result.isSuccess) {
                val out = result.output
                if (out.isBlank()) listOf(TerminalLine("(çıktı yok)", TerminalLine.Type.OUTPUT))
                else out.lines().filter { it.isNotBlank() }.map { TerminalLine(it, TerminalLine.Type.OUTPUT) }
            } else {
                listOf(TerminalLine(result.error.ifEmpty { "Hata oluştu" }, TerminalLine.Type.ERROR))
            }
            val updated = (_state.value.terminalLines + outputLines).takeLast(MAX_TERMINAL_LINES)
            _state.value = _state.value.copy(terminalLines = updated, terminalLoading = false)
        }
    }

    fun historyUp() {
        val history = _state.value.commandHistory
        if (history.isEmpty()) return
        val newIdx = (_state.value.historyIndex + 1).coerceAtMost(history.size - 1)
        _state.value = _state.value.copy(
            historyIndex = newIdx,
            terminalInput = history[history.size - 1 - newIdx]
        )
    }

    fun historyDown() {
        val idx = _state.value.historyIndex
        if (idx <= 0) {
            _state.value = _state.value.copy(historyIndex = -1, terminalInput = "")
            return
        }
        val history = _state.value.commandHistory
        val newIdx = idx - 1
        _state.value = _state.value.copy(
            historyIndex = newIdx,
            terminalInput = history[history.size - 1 - newIdx]
        )
    }

    fun clearTerminal() {
        _state.value = _state.value.copy(
            terminalLines = listOf(TerminalLine("GL System Manager — Root Terminal"))
        )
    }

    // ── Logcat ───────────────────────────────────────────────────────────────

    fun setLogcatFilter(level: LogcatLevel) {
        _state.value = _state.value.copy(logcatFilter = level, logcatLines = emptyList())
        if (_state.value.logcatRunning) {
            stopLogcat()
            startLogcat()
        }
    }

    fun startLogcat() {
        if (_state.value.logcatRunning) return
        _state.value = _state.value.copy(logcatRunning = true, logcatLines = emptyList())
        logcatJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val filter = _state.value.logcatFilter.tag
                val process = Runtime.getRuntime().exec(arrayOf("logcat", "-v", "time", filter))
                val reader = BufferedReader(InputStreamReader(process.inputStream))
                var line: String?
                while (isActive) {
                    line = reader.readLine() ?: break
                    val level = parseLogcatLevel(line)
                    val logLine = LogcatLine(line, level)
                    val current = _state.value.logcatLines
                    val updated = if (current.size >= MAX_LOGCAT_LINES) {
                        current.drop(50) + logLine
                    } else {
                        current + logLine
                    }
                    _state.value = _state.value.copy(logcatLines = updated)
                }
                process.destroy()
            } catch (e: Exception) {
                Timber.e(e, "Logcat error")
            }
            _state.value = _state.value.copy(logcatRunning = false)
        }
    }

    fun stopLogcat() {
        logcatJob?.cancel()
        logcatJob = null
        _state.value = _state.value.copy(logcatRunning = false)
    }

    private fun parseLogcatLevel(line: String): Char = when {
        line.contains("/E ") || line.contains(" E/") -> 'E'
        line.contains("/W ") || line.contains(" W/") -> 'W'
        line.contains("/I ") || line.contains(" I/") -> 'I'
        line.contains("/D ") || line.contains(" D/") -> 'D'
        else -> 'V'
    }

    // ── Build.prop ───────────────────────────────────────────────────────────

    fun loadBuildProps() {
        _state.value = _state.value.copy(propLoading = true, buildProps = emptyList())
        viewModelScope.launch {
            val result = rootExecutor.executeAsync("getprop", timeoutMs = 10_000L)
            if (result.isSuccess) {
                val propRegex = Regex("\\[(.+)]: \\[(.*)\\]")
                val props = result.output.lines()
                    .mapNotNull { line -> propRegex.find(line)?.let { BuildProp(it.groupValues[1], it.groupValues[2]) } }
                    .sortedBy { it.key }
                _state.value = _state.value.copy(buildProps = props, propLoading = false)
            } else {
                _state.value = _state.value.copy(
                    propLoading = false,
                    propSaveStatus = if (!isRooted) "Root erişimi gerekli" else "getprop komutu başarısız"
                )
            }
        }
    }

    fun setPropSearch(query: String) {
        _state.value = _state.value.copy(propSearch = query)
    }

    fun editProp(key: String, newValue: String) {
        val updated = _state.value.buildProps.map {
            if (it.key == key) it.copy(value = newValue, modified = true) else it
        }
        _state.value = _state.value.copy(buildProps = updated)
    }

    fun saveBuildProps() {
        val modified = _state.value.buildProps.filter { it.modified }
        if (modified.isEmpty()) return
        viewModelScope.launch {
            var failCount = 0
            modified.forEach { prop ->
                val result = rootExecutor.executeAsync("setprop \"${prop.key}\" \"${prop.value}\"")
                if (!result.isSuccess) failCount++
            }
            val status = if (failCount == 0)
                "Kaydedildi (${modified.size} özellik). Kalıcı değişiklik için yeniden başlatın."
            else
                "$failCount özellik kaydedilemedi. Root erişimi gerekebilir."
            _state.value = _state.value.copy(
                propSaveStatus = status,
                buildProps = _state.value.buildProps.map { it.copy(modified = false) }
            )
        }
    }

    // ── CPU Governor ─────────────────────────────────────────────────────────

    fun loadCpuInfo() {
        _state.value = _state.value.copy(cpuLoading = true)
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) { readCpuGovernorInfo() }
            _state.value = _state.value.copy(cpuInfo = info, cpuLoading = false)
        }
    }

    private suspend fun readCpuGovernorInfo(): CpuGovernorInfo {
        val govResult = rootExecutor.executeAsync("cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")
        val currentGov = if (govResult.isSuccess) govResult.output.trim() else "unknown"

        val availResult = rootExecutor.executeAsync("cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors")
        val available = if (availResult.isSuccess)
            availResult.output.trim().split(" ").filter { it.isNotBlank() }
        else listOf(currentGov)

        val freqResult = rootExecutor.executeAsync("cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
        val curFreq = freqResult.output.trim().toLongOrNull()?.div(1000)?.toInt() ?: 0

        val minResult = rootExecutor.executeAsync("cat /sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_min_freq")
        val minFreq = minResult.output.trim().toLongOrNull()?.div(1000)?.toInt() ?: 0

        val maxResult = rootExecutor.executeAsync("cat /sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
        val maxFreq = maxResult.output.trim().toLongOrNull()?.div(1000)?.toInt() ?: 0

        val coreResult = rootExecutor.executeAsync("nproc --all")
        val cores = coreResult.output.trim().toIntOrNull() ?: Runtime.getRuntime().availableProcessors()

        return CpuGovernorInfo(currentGov, available, curFreq, minFreq, maxFreq, cores)
    }

    fun setGovernor(governor: String) {
        val coreCount = _state.value.cpuInfo?.coreCount ?: 1
        viewModelScope.launch {
            _state.value = _state.value.copy(cpuLoading = true, cpuStatus = "")
            val cmds = (0 until coreCount).joinToString(" && ") { i ->
                "echo $governor > /sys/devices/system/cpu/cpu$i/cpufreq/scaling_governor"
            }
            val result = rootExecutor.executeAsync(cmds)
            val status = if (result.isSuccess) "$governor tüm çekirdeklere uygulandı"
            else "Uygulama başarısız: ${result.error.take(60)}"
            loadCpuInfo()
            _state.value = _state.value.copy(cpuStatus = status, cpuLoading = false)
        }
    }

    // ── System Dump ──────────────────────────────────────────────────────────

    fun runSystemDump(command: String) {
        _state.value = _state.value.copy(sysDumpLoading = true, sysDump = "")
        viewModelScope.launch {
            val result = rootExecutor.executeAsync(command, timeoutMs = 15_000L)
            val output = if (result.isSuccess) result.output
            else "Hata: ${result.error}\n\n(Bazı dump'lar root erişimi gerektirir)"
            _state.value = _state.value.copy(sysDump = output, sysDumpLoading = false)
        }
    }

    // ── Kernel Info ──────────────────────────────────────────────────────────

    fun loadKernelInfo() {
        viewModelScope.launch {
            val unameResult = rootExecutor.executeAsync("uname -a")
            val procResult = rootExecutor.executeAsync("cat /proc/version")
            val hostnameResult = rootExecutor.executeAsync("cat /proc/sys/kernel/hostname")
            val archResult = rootExecutor.executeAsync("uname -m")
            val sb = StringBuilder()
            sb.appendLine("=== Kernel Bilgisi ===")
            sb.appendLine()
            if (unameResult.isSuccess) sb.appendLine("uname -a:").appendLine(unameResult.output).appendLine()
            if (procResult.isSuccess) sb.appendLine("/proc/version:").appendLine(procResult.output).appendLine()
            if (hostnameResult.isSuccess) sb.appendLine("Hostname: ${hostnameResult.output.trim()}").appendLine()
            if (archResult.isSuccess) sb.appendLine("Mimari: ${archResult.output.trim()}")
            _state.value = _state.value.copy(kernelInfo = sb.toString())
        }
    }

    override fun onCleared() {
        stopLogcat()
        super.onCleared()
    }
}
