package com.globelink.sysmanager.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.globelink.sysmanager.domain.model.tempLevel
import com.globelink.sysmanager.ui.components.GlButton
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import com.globelink.sysmanager.ui.components.GlFooter
import com.globelink.sysmanager.ui.components.GlHeader
import com.globelink.sysmanager.ui.components.GlProgressBar
import com.globelink.sysmanager.ui.dialogs.GlConfirmDialog
import com.globelink.sysmanager.ui.dialogs.PowerAction
import com.globelink.sysmanager.ui.dialogs.PowerMenuDialog
import com.globelink.sysmanager.ui.dialogs.RamStatusDialog
import com.globelink.sysmanager.ui.dialogs.TemperatureDialog
import com.globelink.sysmanager.ui.dialogs.BatteryDialog
import com.globelink.sysmanager.ui.dialogs.NetworkDialog
import com.globelink.sysmanager.ui.dialogs.OneClickDialog
import com.globelink.sysmanager.ui.theme.GlBackground
import com.globelink.sysmanager.util.FormatUtil
import kotlinx.coroutines.delay
import android.widget.Toast

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    var backPressedOnce by remember { mutableStateOf(false) }

    BackHandler {
        if (state.showAppManager) { viewModel.hideAppManager(); return@BackHandler }
        if (backPressedOnce) {
            (context as? android.app.Activity)?.finish()
        } else {
            backPressedOnce = true
            Toast.makeText(context, "Çıkmak için tekrar basın", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(backPressedOnce) {
        if (backPressedOnce) { delay(2000); backPressedOnce = false }
    }

    // Dev Panel full-screen overlay (Phase 5)
    if (state.showDevPanel) {
        val devVm: DevPanelViewModel = viewModel()
        LaunchedEffect(Unit) { devVm.isRooted = viewModel.isRooted }
        DevPanelScreen(viewModel = devVm, onClose = { viewModel.hideDevPanel() })
        return
    }

    // App Manager full-screen overlay
    if (state.showAppManager) {
        val appManagerVm: AppManagerViewModel = viewModel()
        LaunchedEffect(Unit) { appManagerVm.isRooted = viewModel.isRooted }
        AppManagerScreen(viewModel = appManagerVm, onClose = { viewModel.hideAppManager() })
        return
    }

    val btnFocus = remember { Array(10) { FocusRequester() } }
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
            false // never consume — let normal navigation work
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlHeader(
                rootStatus = state.rootStatus,
                ramUsed = ramFormatted,
                ramTotal = ramTotal,
                temperature = tempStr,
                tempLevel = state.thermalInfo.tempLevel()
            )

            // 2-row × 5-col grid (10 buttons) — fills all available vertical space
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.weight(1f).padding(horizontal = 48.dp, vertical = 24.dp),
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Row 1 — Phase 3
                item {
                    GlButton(
                        title = "RAM Temizle",
                        subtitle = state.ramClean.subtitle.ifEmpty { "Arka plan kapat" },
                        icon = Icons.Default.Memory,
                        onClick = { viewModel.cleanRam() },
                        state = state.ramClean.state,
                        focusRequester = btnFocus[0],
                        modifier = Modifier.height(130.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Cache Temizle",
                        subtitle = state.cacheClean.subtitle.ifEmpty { "Önbellek temizle" },
                        icon = Icons.Default.CleaningServices,
                        onClick = { viewModel.cleanCache() },
                        state = state.cacheClean.state,
                        focusRequester = btnFocus[1],
                        modifier = Modifier.height(130.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Yeniden Başlat",
                        subtitle = state.restart.subtitle.ifEmpty { "Cihazı yeniden başlat" },
                        icon = Icons.Default.RestartAlt,
                        onClick = { viewModel.requestRestart() },
                        state = state.restart.state,
                        focusRequester = btnFocus[2],
                        modifier = Modifier.height(130.dp)
                    )
                }
                item {
                    GlButton(
                        title = "RAM Durumu",
                        subtitle = "${(state.ramInfo.usedPercent * 100).toInt()}% kullanımda",
                        icon = Icons.Default.Memory,
                        onClick = { viewModel.showRamStatus() },
                        focusRequester = btnFocus[3],
                        modifier = Modifier.height(130.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Sıcaklık",
                        subtitle = tempStr,
                        icon = Icons.Default.Thermostat,
                        onClick = { viewModel.showTemperature() },
                        focusRequester = btnFocus[4],
                        modifier = Modifier.height(130.dp)
                    )
                }
                // Row 2 — Phase 4
                item {
                    GlButton(
                        title = "Uygulama Yön.",
                        subtitle = "Uygulama yönetimi",
                        icon = Icons.Default.Apps,
                        onClick = { viewModel.showAppManager() },
                        focusRequester = btnFocus[5],
                        modifier = Modifier.height(130.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Batarya",
                        subtitle = if (state.batteryLevel > 0) "%${state.batteryLevel}" else "Güç Yönetimi",
                        icon = Icons.Default.BatteryChargingFull,
                        onClick = { viewModel.showBattery() },
                        focusRequester = btnFocus[6],
                        modifier = Modifier.height(130.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Ağ Araçları",
                        subtitle = "Ping & istatistik",
                        icon = Icons.Default.Wifi,
                        onClick = { viewModel.showNetwork() },
                        focusRequester = btnFocus[7],
                        modifier = Modifier.height(130.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Tek Tuş Optimize",
                        subtitle = state.oneClick.subtitle.ifEmpty { "Hepsini temizle" },
                        icon = Icons.Default.FlashOn,
                        onClick = { viewModel.startOneClickOptimize() },
                        state = state.oneClick.state,
                        focusRequester = btnFocus[8],
                        modifier = Modifier.height(130.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Güç Menüsü",
                        subtitle = "Güç seçenekleri",
                        icon = Icons.Default.PowerSettingsNew,
                        onClick = { viewModel.showPowerMenu() },
                        focusRequester = btnFocus[9],
                        modifier = Modifier.height(130.dp)
                    )
                }
            }

            GlProgressBar(
                visible = state.progressVisible,
                message = state.progressMessage,
                success = state.progressSuccess
            )

            GlFooter(uptime = uptimeStr, batteryLevel = state.batteryLevel)
        }

        // ─── Dialogs ─────────────────────────────────────────────────────────

        if (state.showRestartConfirm) {
            GlConfirmDialog(
                title = "⚠️ Yeniden Başlat",
                message = "Cihaz yeniden başlayacak. Emin misiniz?",
                confirmLabel = "Başlat",
                cancelLabel = "İptal",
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
    }
}
