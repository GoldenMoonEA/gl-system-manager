package com.globelink.sysmanager.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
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
import androidx.compose.ui.window.DialogProperties
import com.globelink.sysmanager.domain.model.DeviceInfo
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlDivider
import com.globelink.sysmanager.ui.theme.GlSurface
import com.globelink.sysmanager.ui.theme.GlSurfaceVariant
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.MontserratFamily
import kotlinx.coroutines.launch

@Composable
fun SystemInfoDialog(
    deviceInfo: DeviceInfo,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { closeFocus.requestFocus() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.90f)
                .clip(RoundedCornerShape(12.dp))
                .background(GlSurface)
                .border(1.dp, GlBlue.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
        ) {
            // ── Başlık ────────────────────────────────────────────────────────
            Text(
                text = "Sistem Bilgisi",
                fontFamily = MontserratFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = GlTextPrimary,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp)
            )
            HorizontalDivider(color = GlDivider)

            // ── İçerik ────────────────────────────────────────────────────────
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // ── [Cihaz] ──────────────────────────────────────────────────
                item { CategoryHeader("Cihaz") }
                item { InfoRow("Üretici", deviceInfo.manufacturer) }
                item { InfoRow("Model", deviceInfo.model) }
                item { InfoRow("Android", "${deviceInfo.androidVersion} (API ${deviceInfo.apiLevel})") }
                item { InfoRow("Build Numarası", deviceInfo.buildNumber) }
                item { InfoRow("Güvenlik Yaması", deviceInfo.securityPatch) }
                item { InfoRow("Bootloader", deviceInfo.bootloader) }
                item { InfoRow("Parmak İzi", deviceInfo.fingerprint) }

                // ── [İşlemci] ─────────────────────────────────────────────────
                item { CategoryHeader("İşlemci") }
                item { InfoRow("CPU Modeli", deviceInfo.cpuModel) }
                item { InfoRow("Çekirdek Sayısı", "${deviceInfo.cpuCores} çekirdek") }
                item { InfoRow("Maks Frekans", deviceInfo.cpuMaxFreq) }
                item { InfoRow("CPU Mimarisi", deviceInfo.cpuAbi) }
                item { InfoRow("Desteklenen ABI", deviceInfo.supportedAbis) }
                item { InfoRow("GPU", deviceInfo.gpuRenderer) }
                item { InfoRow("GPU Üretici", deviceInfo.gpuVendor) }

                // ── [Bellek] ──────────────────────────────────────────────────
                item { CategoryHeader("Bellek") }
                item { InfoRow("RAM Toplam", "${deviceInfo.ramTotalMb} MB") }
                item { InfoRow("RAM Kullanılan", "${deviceInfo.ramUsedMb} MB") }
                item { InfoRow("RAM Boş", "${deviceInfo.ramFreeMb} MB") }
                item { InfoRow("Depolama Toplam", deviceInfo.totalStorageGb) }
                item { InfoRow("Depolama Boş", deviceInfo.freeStorageGb) }

                // ── [Ekran] ───────────────────────────────────────────────────
                item { CategoryHeader("Ekran") }
                item { InfoRow("Çözünürlük", "${deviceInfo.resolutionWidth} × ${deviceInfo.resolutionHeight}") }
                item { InfoRow("Yoğunluk", "${deviceInfo.displayDensityDpi} dpi") }

                // ── [Sistem] ──────────────────────────────────────────────────
                item { CategoryHeader("Sistem") }
                item { InfoRow("Kernel", deviceInfo.kernelVersion) }
                item { InfoRow("SELinux", deviceInfo.selinuxStatus) }
                item { InfoRow("Root", if (deviceInfo.isRooted) "Rooted ✓" else "Root Yok") }
                item { InfoRow("Çalışma Süresi", deviceInfo.uptimeFormatted) }
                item { InfoRow("Uygulama Sayısı", "${deviceInfo.totalAppCount} uygulama") }

                // ── [Ağ] ──────────────────────────────────────────────────────
                item { CategoryHeader("Ağ") }
                item { InfoRow("WiFi IP", deviceInfo.wifiIp) }
                item { InfoRow("Ethernet IP", deviceInfo.ethernetIp) }
                item { InfoRow("MAC Adresi", deviceInfo.macAddress) }

                item { Spacer(Modifier.height(12.dp)) }
            }

            HorizontalDivider(color = GlDivider)

            // ── Kapat butonu ──────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "↑↓  kaydır  •  ",
                    fontFamily = InterFamily,
                    fontSize = 11.sp,
                    color = GlTextSecondary
                )
                SysInfoCloseButton(
                    label = "Kapat",
                    focusRequester = closeFocus,
                    onClick = onDismiss,
                    onScrollUp = { scope.launch { listState.animateScrollToItem((listState.firstVisibleItemIndex - 4).coerceAtLeast(0)) } },
                    onScrollDown = { scope.launch { listState.animateScrollToItem((listState.firstVisibleItemIndex + 4).coerceAtMost(34)) } }
                )
            }
        }
    }
}

@Composable
private fun CategoryHeader(title: String) {
    Spacer(Modifier.height(14.dp))
    Text(
        text = title.uppercase(),
        fontFamily = MontserratFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        color = GlBlue,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(4.dp))
    HorizontalDivider(color = GlBlue.copy(alpha = 0.25f))
    Spacer(Modifier.height(2.dp))
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontFamily = InterFamily,
            fontSize = 12.sp,
            color = GlTextSecondary,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            fontFamily = InterFamily,
            fontSize = 12.sp,
            color = GlTextPrimary,
            modifier = Modifier.weight(0.6f)
        )
    }
}

@Composable
private fun SysInfoCloseButton(
    label: String,
    focusRequester: FocusRequester,
    onClick: () -> Unit,
    onScrollUp: () -> Unit = {},
    onScrollDown: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (focused) GlBlue.copy(alpha = 0.2f) else GlSurfaceVariant)
            .border(1.dp, if (focused) GlBlue else Color.Transparent, RoundedCornerShape(8.dp))
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.nativeKeyEvent.action != android.view.KeyEvent.ACTION_DOWN) return@onKeyEvent false
                when (event.key) {
                    Key.Enter, Key.DirectionCenter -> { onClick(); true }
                    Key.DirectionUp -> { onScrollUp(); true }
                    Key.DirectionDown -> { onScrollDown(); true }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = InterFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (focused) GlTextPrimary else GlTextSecondary
        )
    }
}
