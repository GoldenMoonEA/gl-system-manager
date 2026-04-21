package com.globelink.sysmanager.ui.dialogs

import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.globelink.sysmanager.domain.model.BatteryInfo
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlDanger
import com.globelink.sysmanager.ui.theme.GlDivider
import com.globelink.sysmanager.ui.theme.GlSuccess
import com.globelink.sysmanager.ui.theme.GlSurface
import com.globelink.sysmanager.ui.theme.GlSurfaceVariant
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.GlWarning
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.MontserratFamily

@Composable
fun BatteryDialog(
    batteryInfo: BatteryInfo,
    onPowerSaveToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    val powerSaveFocus = remember { FocusRequester() }
    val settingsFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocus.requestFocus() }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .widthIn(min = 400.dp, max = 560.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(GlSurface)
                .border(1.dp, GlDivider, RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            Column {
                Text(
                    text = "🔋 Batarya Optimizasyonu",
                    fontFamily = MontserratFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = GlTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = GlDivider)
                Spacer(modifier = Modifier.height(12.dp))

                if (!batteryInfo.hasBattery) {
                    Text(
                        text = "Bu cihazda batarya algılanamadı.\nGüç ayarları gösteriliyor.",
                        fontFamily = InterFamily,
                        fontSize = 13.sp,
                        color = GlWarning
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                } else {
                    val levelColor = when {
                        batteryInfo.level > 50 -> GlSuccess
                        batteryInfo.level > 20 -> GlWarning
                        else -> GlDanger
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Seviye", fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary, modifier = Modifier.width(120.dp))
                        LinearProgressIndicator(
                            progress = { batteryInfo.level / 100f },
                            modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = levelColor,
                            trackColor = GlSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${batteryInfo.level}%", fontFamily = InterFamily, fontSize = 13.sp, color = levelColor)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    BatteryRow("Durum", when (batteryInfo.status) {
                        BatteryManager.BATTERY_STATUS_CHARGING -> "Şarj Oluyor"
                        BatteryManager.BATTERY_STATUS_FULL -> "Dolu"
                        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Deşarj Oluyor"
                        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Şarj Olmuyor"
                        else -> "Bilinmiyor"
                    })
                    BatteryRow("Sıcaklık", "${batteryInfo.temperatureCelsius}°C")
                    BatteryRow("Gerilim", "${batteryInfo.voltage} mV")
                    if (batteryInfo.currentNowMa != 0) BatteryRow("Akım", "${batteryInfo.currentNowMa} mA")
                    if (batteryInfo.chargeCounterMah != 0) BatteryRow("Kapasite", "${batteryInfo.chargeCounterMah} mAh")
                    Spacer(modifier = Modifier.height(4.dp))
                    BatteryRow("Güç Tasarrufu", if (batteryInfo.isPowerSaveMode) "Açık" else "Kapalı")
                    BatteryRow("Doze Modu", if (batteryInfo.isDozing) "Aktif" else "Pasif")
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = GlDivider)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Action buttons
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    BatteryActionButton(
                        label = if (batteryInfo.isPowerSaveMode) "Güç Tasarrufu Kapat" else "Güç Tasarrufu Aç",
                        focusRequester = powerSaveFocus,
                        nextFocus = settingsFocus,
                        onClick = { onPowerSaveToggle(!batteryInfo.isPowerSaveMode) }
                    )
                    BatteryActionButton(
                        label = "Güç Ayarları",
                        focusRequester = settingsFocus,
                        nextFocus = closeFocus,
                        onClick = onOpenSettings
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    GlDialogButton(label = "Kapat", focusRequester = closeFocus, otherFocus = settingsFocus, isRight = true, onClick = onDismiss)
                }
            }
        }
    }
}

@Composable
private fun BatteryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary, modifier = Modifier.width(120.dp))
        Text(value, fontFamily = InterFamily, fontSize = 13.sp, color = GlTextPrimary)
    }
}

@Composable
private fun BatteryActionButton(
    label: String,
    focusRequester: FocusRequester,
    nextFocus: FocusRequester,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (focused) GlBlue.copy(alpha = 0.2f) else GlSurfaceVariant)
            .border(1.dp, if (focused) GlBlue else Color.Transparent, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .focusRequester(focusRequester)
            .focusProperties { right = nextFocus }
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.DirectionCenter) &&
                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP
                ) { onClick(); true } else false
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontFamily = InterFamily, fontSize = 12.sp, color = if (focused) GlTextPrimary else GlTextSecondary)
    }
}
