package com.globelink.sysmanager.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.widget.Toast
import com.globelink.sysmanager.domain.model.tempLevel
import com.globelink.sysmanager.ui.components.GlButton
import com.globelink.sysmanager.ui.components.GlButtonState
import com.globelink.sysmanager.ui.components.GlFooter
import com.globelink.sysmanager.ui.components.GlHeader
import com.globelink.sysmanager.ui.components.GlProgressBar
import com.globelink.sysmanager.ui.dialogs.GlConfirmDialog
import com.globelink.sysmanager.ui.dialogs.PowerAction
import com.globelink.sysmanager.ui.dialogs.PowerMenuDialog
import com.globelink.sysmanager.ui.dialogs.RamStatusDialog
import com.globelink.sysmanager.ui.dialogs.SystemInfoDialog
import com.globelink.sysmanager.ui.dialogs.TemperatureDialog
import com.globelink.sysmanager.ui.dialogs.BatteryDialog
import com.globelink.sysmanager.ui.dialogs.NetworkDialog
import com.globelink.sysmanager.ui.dialogs.OneClickDialog
import com.globelink.sysmanager.ui.theme.GlBackground
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlDanger
import com.globelink.sysmanager.ui.theme.GlSuccess
import com.globelink.sysmanager.ui.theme.GlWarning
import com.globelink.sysmanager.util.FormatUtil
import com.globelink.sysmanager.util.GlStrings
import kotlinx.coroutines.delay

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    var backPressedOnce by remember { mutableStateOf(false) }

    BackHandler {
        if (state.showSystemInfoDialog) { viewModel.hideSystemInfo(); return@BackHandler }
        if (state.showSettings) { viewModel.hideSettings(); return@BackHandler }
        if (state.showLogViewer) { viewModel.hideLogViewer(); return@BackHandler }
        if (state.showAppManager) { viewModel.hideAppManager(); return@BackHandler }
        if (backPressedOnce) {
            (context as? android.app.Activity)?.finish()
        } else {
            backPressedOnce = true
            Toast.makeText(context, GlStrings.exitConfirm, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(backPressedOnce) {
        if (backPressedOnce) { delay(2000); backPressedOnce = false }
    }

    // Full-screen overlays ───────────────────────────────────────────────────

    if (state.showDevPanel) {
        val devVm: DevPanelViewModel = viewModel()
        LaunchedEffect(Unit) { devVm.isRooted = viewModel.isRooted }
        DevPanelScreen(viewModel = devVm, onClose = { viewModel.hideDevPanel() })
        return
    }

    if (state.showAppManager) {
        val appManagerVm: AppManagerViewModel = viewModel()
        LaunchedEffect(Unit) { appManagerVm.isRooted = viewModel.isRooted }
        AppManagerScreen(viewModel = appManagerVm, onClose = { viewModel.hideAppManager() })
        return
    }

    if (state.showSettings) {
        val settingsVm: SettingsViewModel = viewModel()
        SettingsScreen(viewModel = settingsVm, onClose = { viewModel.hideSettings() })
        return
    }

    if (state.showLogViewer) {
        val logVm: LogViewerViewModel = viewModel()
        LogViewerScreen(viewModel = logVm, onClose = { viewModel.hideLogViewer() })
        return
    }

    val btnFocus = remember { Array(16) { FocusRequester() } }
    LaunchedEffect(Unit) { delay(100); btnFocus[0].requestFocus() }

    val ramFormatted = FormatUtil.formatMb(state.ramInfo.usedMb)
    val ramTotal = FormatUtil.formatMb(state.ramInfo.totalMb)
    val tempStr = FormatUtil.formatTemp(state.thermalInfo.dominantTemp)
    val uptimeStr = FormatUtil.formatUptime(state.uptimeMs)

    Box(modifier = Modifier
        .fillMaxSize()
        .background(GlBackground)
        .onPreviewKeyEvent { event ->
            if (event.key == Key.DirectionUp &&
                event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN
            ) {
                viewModel.onDevTriggerUp()
            }
            false
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlHeader(
                rootStatus = state.rootStatus,
                ramUsed = ramFormatted,
                ramTotal = ramTotal,
                temperature = tempStr,
                tempLevel = state.thermalInfo.tempLevel(),
                showTemperature = state.thermalInfo.dominantTemp > 0f
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ── Row 1 — Phase 3 core ──────────────────────────────────────
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlButton(
                        title = GlStrings.ramClean,
                        subtitle = state.ramClean.subtitle.ifEmpty { GlStrings.ramCleanSub },
                        icon = Icons.Default.Memory,
                        onClick = { viewModel.cleanRam() },
                        state = state.ramClean.state,
                        focusRequester = btnFocus[0],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.cacheClean,
                        subtitle = state.cacheClean.subtitle.ifEmpty { GlStrings.cacheCleanSub },
                        icon = Icons.Default.CleaningServices,
                        onClick = { viewModel.cleanCache() },
                        state = state.cacheClean.state,
                        focusRequester = btnFocus[1],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.restart,
                        subtitle = state.restart.subtitle.ifEmpty { GlStrings.restartSub },
                        icon = Icons.Default.RestartAlt,
                        onClick = { viewModel.requestRestart() },
                        state = state.restart.state,
                        focusRequester = btnFocus[2],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.ramStatus,
                        subtitle = "${(state.ramInfo.usedPercent * 100).toInt()}% ${GlStrings.inUse}",
                        icon = Icons.Default.Memory,
                        onClick = { viewModel.showRamStatus() },
                        focusRequester = btnFocus[3],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.temperature,
                        subtitle = tempStr,
                        icon = Icons.Default.Thermostat,
                        onClick = { viewModel.showTemperature() },
                        focusRequester = btnFocus[4],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                // ── Row 2 — Phase 4 advanced ──────────────────────────────────
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlButton(
                        title = GlStrings.appManager,
                        subtitle = GlStrings.appManagerSub,
                        icon = Icons.Default.Apps,
                        onClick = { viewModel.showAppManager() },
                        focusRequester = btnFocus[5],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.battery,
                        subtitle = when {
                            state.batteryLevel >= 95 && state.batteryPlugged -> GlStrings.powerManagement
                            state.batteryLevel > 0 -> "%${state.batteryLevel}"
                            else -> GlStrings.powerManagement
                        },
                        icon = Icons.Default.BatteryChargingFull,
                        onClick = { viewModel.showBattery() },
                        focusRequester = btnFocus[6],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.network,
                        subtitle = GlStrings.networkSub,
                        icon = Icons.Default.Wifi,
                        onClick = { viewModel.showNetwork() },
                        focusRequester = btnFocus[7],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.oneClick,
                        subtitle = state.oneClick.subtitle.ifEmpty { GlStrings.oneClickSub },
                        icon = Icons.Default.FlashOn,
                        onClick = { viewModel.startOneClickOptimize() },
                        state = state.oneClick.state,
                        focusRequester = btnFocus[8],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.powerMenu,
                        subtitle = GlStrings.powerMenuSub,
                        icon = Icons.Default.PowerSettingsNew,
                        onClick = { viewModel.showPowerMenu() },
                        focusRequester = btnFocus[9],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                // ── Row 3 — Phase 10 ultimate ─────────────────────────────────
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlButton(
                        title = GlStrings.gameMode,
                        subtitle = if (state.gameModeActive) GlStrings.gameModeActiveSub else GlStrings.gameModeInactiveSub,
                        icon = Icons.Default.SportsEsports,
                        onClick = { viewModel.toggleGameMode() },
                        state = state.gameMode.state,
                        accentColor = if (state.gameModeActive) GlSuccess else GlBlue,
                        focusRequester = btnFocus[10],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.movieMode,
                        subtitle = if (state.movieModeActive) GlStrings.movieModeActiveSub else GlStrings.movieModeInactiveSub,
                        icon = Icons.Default.MovieFilter,
                        onClick = { viewModel.toggleMovieMode() },
                        state = state.movieMode.state,
                        accentColor = if (state.movieModeActive) GlWarning else GlBlue,
                        focusRequester = btnFocus[11],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.adBlocker,
                        subtitle = if (state.adBlockerActive) GlStrings.adBlockerActiveSub else GlStrings.adBlockerSub,
                        icon = Icons.Default.Block,
                        onClick = { viewModel.toggleAdBlocker() },
                        state = state.adBlocker.state,
                        accentColor = if (state.adBlockerActive) GlSuccess else GlDanger,
                        focusRequester = btnFocus[12],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.logHistory,
                        subtitle = GlStrings.logHistorySub,
                        icon = Icons.Default.History,
                        onClick = { viewModel.showLogViewer() },
                        focusRequester = btnFocus[13],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.settings,
                        subtitle = GlStrings.settingsSub,
                        icon = Icons.Default.Settings,
                        onClick = { viewModel.showSettings() },
                        focusRequester = btnFocus[14],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    GlButton(
                        title = GlStrings.systemInfo,
                        subtitle = GlStrings.systemInfoSub,
                        icon = Icons.Default.Info,
                        onClick = { viewModel.showSystemInfo() },
                        focusRequester = btnFocus[15],
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

            GlProgressBar(
                visible = state.progressVisible,
                message = state.progressMessage,
                success = state.progressSuccess
            )

            GlFooter(uptime = uptimeStr, batteryLevel = state.batteryLevel, batteryPlugged = state.batteryPlugged)
        }

        // ── Dialogs ──────────────────────────────────────────────────────────

        if (state.showRestartConfirm) {
            GlConfirmDialog(
                title = GlStrings.restartConfirmTitle,
                message = GlStrings.restartConfirmMsg,
                confirmLabel = GlStrings.start,
                cancelLabel = GlStrings.cancel,
                onConfirm = { viewModel.confirmRestart() },
                onDismiss = { viewModel.hideRestartConfirm() },
                dangerous = true,
                countdownSeconds = 3
            )
        }

        if (state.showRamDialog) {
            RamStatusDialog(
                ramInfo = state.ramInfo,
                topProcesses = state.topProcesses,
                onDismiss = { viewModel.hideRamStatus() }
            )
        }

        if (state.showTempDialog) {
            TemperatureDialog(
                thermalInfo = state.thermalInfo,
                thermalHistory = state.thermalHistory,
                onDismiss = { viewModel.hideTemperature() }
            )
        }

        if (state.showPowerMenu) {
            PowerMenuDialog(onAction = { action ->
                viewModel.hidePowerMenu()
                when (action) {
                    PowerAction.RESTART -> viewModel.requestRestart()
                    else -> {}
                }
            })
        }

        if (state.showBatteryDialog) {
            BatteryDialog(
                batteryInfo = state.batteryInfo,
                onPowerSaveToggle = { viewModel.togglePowerSave(it) },
                onOpenSettings = { viewModel.openBatterySettings(); viewModel.hideBattery() },
                onDismiss = { viewModel.hideBattery() }
            )
        }

        if (state.showNetworkDialog) {
            NetworkDialog(
                networkInfo = state.networkInfo,
                pingResult = state.pingResult,
                isPinging = state.isPinging,
                onPing = { viewModel.ping(it) },
                onDismiss = { viewModel.hideNetwork() }
            )
        }

        if (state.showOneClickDialog) {
            OneClickDialog(
                progress = state.optimizeProgress,
                onDismiss = { viewModel.hideOneClickDialog() }
            )
        }

        if (state.showSystemInfoDialog) {
            SystemInfoDialog(
                deviceInfo = state.deviceInfo,
                onDismiss = { viewModel.hideSystemInfo() }
            )
        }
    }
}
