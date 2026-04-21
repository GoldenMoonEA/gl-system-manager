package com.globelink.sysmanager.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.CleaningServices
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
import com.globelink.sysmanager.ui.dialogs.TemperatureDialog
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
        if (backPressedOnce) {
            (context as? android.app.Activity)?.finish()
        } else {
            backPressedOnce = true
            Toast.makeText(context, "Çıkmak için tekrar basın", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(backPressedOnce) {
        if (backPressedOnce) {
            delay(2000)
            backPressedOnce = false
        }
    }

    // Focus requesters for the 6 grid buttons
    val btn1Focus = remember { FocusRequester() }
    val btn2Focus = remember { FocusRequester() }
    val btn3Focus = remember { FocusRequester() }
    val btn4Focus = remember { FocusRequester() }
    val btn5Focus = remember { FocusRequester() }
    val btn6Focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(100)
        btn1Focus.requestFocus()
    }

    val ramFormatted = FormatUtil.formatMb(state.ramInfo.usedMb)
    val ramTotal = FormatUtil.formatMb(state.ramInfo.totalMb)
    val tempStr = FormatUtil.formatTemp(state.thermalInfo.dominantTemp)
    val uptimeStr = FormatUtil.formatUptime(state.uptimeMs)

    Box(modifier = Modifier.fillMaxSize().background(GlBackground)) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlHeader(
                rootStatus = state.rootStatus,
                ramUsed = ramFormatted,
                ramTotal = ramTotal,
                temperature = tempStr,
                tempLevel = state.thermalInfo.tempLevel()
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f).padding(horizontal = 48.dp, vertical = 32.dp),
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    GlButton(
                        title = "RAM Temizle",
                        subtitle = state.ramClean.subtitle.ifEmpty { "Arka plan süreçleri kapat" },
                        icon = Icons.Default.Memory,
                        onClick = { viewModel.cleanRam() },
                        state = state.ramClean.state,
                        focusRequester = btn1Focus,
                        onFocused = {},
                        modifier = Modifier.height(120.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Cache Temizle",
                        subtitle = state.cacheClean.subtitle.ifEmpty { "Önbellek temizle" },
                        icon = Icons.Default.CleaningServices,
                        onClick = { viewModel.cleanCache() },
                        state = state.cacheClean.state,
                        focusRequester = btn2Focus,
                        onFocused = {},
                        modifier = Modifier.height(120.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Yeniden Başlat",
                        subtitle = state.restart.subtitle.ifEmpty { "Cihazı yeniden başlat" },
                        icon = Icons.Default.RestartAlt,
                        onClick = { viewModel.requestRestart() },
                        state = state.restart.state,
                        focusRequester = btn3Focus,
                        onFocused = {},
                        modifier = Modifier.height(120.dp)
                    )
                }
                item {
                    GlButton(
                        title = "RAM Durumu",
                        subtitle = "${(state.ramInfo.usedPercent * 100).toInt()}% kullanımda",
                        icon = Icons.Default.Memory,
                        onClick = { viewModel.showRamStatus() },
                        focusRequester = btn4Focus,
                        onFocused = {},
                        modifier = Modifier.height(120.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Sıcaklık",
                        subtitle = tempStr,
                        icon = Icons.Default.Thermostat,
                        onClick = { viewModel.showTemperature() },
                        focusRequester = btn5Focus,
                        onFocused = {},
                        modifier = Modifier.height(120.dp)
                    )
                }
                item {
                    GlButton(
                        title = "Güç Menüsü",
                        subtitle = "Güç seçenekleri",
                        icon = Icons.Default.PowerSettingsNew,
                        onClick = { viewModel.showPowerMenu() },
                        focusRequester = btn6Focus,
                        onFocused = {},
                        modifier = Modifier.height(120.dp)
                    )
                }
            }

            GlProgressBar(
                visible = state.progressVisible,
                message = state.progressMessage,
                success = state.progressSuccess
            )

            GlFooter(
                uptime = uptimeStr,
                batteryLevel = state.batteryLevel
            )
        }

        // Dialogs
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
            PowerMenuDialog(
                onAction = { action ->
                    viewModel.hidePowerMenu()
                    when (action) {
                        PowerAction.SLEEP -> {
                            // AccessibilityService handles actual sleep; fallback: just close
                        }
                        PowerAction.RESTART -> viewModel.requestRestart()
                        PowerAction.SHUTDOWN -> {
                            // Root shutdown; no-op without root
                        }
                        PowerAction.CANCEL -> {}
                    }
                }
            )
        }
    }
}
