package com.globelink.sysmanager.ui.dialogs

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import com.globelink.sysmanager.domain.model.NetworkInfo
import com.globelink.sysmanager.domain.model.PingResult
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
import com.globelink.sysmanager.util.FormatUtil

enum class NetworkTab { GENERAL, PING, STATS, DNS }

@Composable
fun NetworkDialog(
    networkInfo: NetworkInfo,
    pingResult: PingResult?,
    isPinging: Boolean,
    onPing: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(NetworkTab.GENERAL) }
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocus.requestFocus() }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .widthIn(min = 480.dp, max = 600.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(GlSurface)
                .border(1.dp, GlDivider, RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            Column {
                Text(
                    text = "🌐 Ağ Araçları",
                    fontFamily = MontserratFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = GlTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Tabs
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                    NetworkTab.entries.forEach { tab ->
                        NetworkTabButton(
                            label = when (tab) {
                                NetworkTab.GENERAL -> "Genel"
                                NetworkTab.PING -> "Ping"
                                NetworkTab.STATS -> "İstatistik"
                                NetworkTab.DNS -> "DNS"
                            },
                            isSelected = selectedTab == tab,
                            onClick = { selectedTab = tab }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = GlDivider)
                Spacer(modifier = Modifier.height(12.dp))

                when (selectedTab) {
                    NetworkTab.GENERAL -> NetworkGeneralTab(networkInfo)
                    NetworkTab.PING -> NetworkPingTab(pingResult, isPinging, onPing)
                    NetworkTab.STATS -> NetworkStatsTab(networkInfo)
                    NetworkTab.DNS -> NetworkDnsTab(networkInfo)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                    GlDialogButton(label = "Kapat", focusRequester = closeFocus, otherFocus = closeFocus, isRight = true, onClick = onDismiss)
                }
            }
        }
    }
}

@Composable
private fun NetworkTabButton(label: String, isSelected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected || focused) GlBlue.copy(alpha = 0.2f) else Color.Transparent)
            .border(1.dp, if (isSelected) GlBlue else if (focused) GlTextSecondary else Color.Transparent, RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.DirectionCenter) &&
                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP
                ) { onClick(); true } else false
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontFamily = InterFamily, fontSize = 12.sp, color = if (isSelected) GlBlue else GlTextSecondary)
    }
}

@Composable
private fun NetworkGeneralTab(info: NetworkInfo) {
    Column {
        val connType = when {
            info.isEthernet -> "Ethernet"
            info.isWifi -> "Wi-Fi"
            info.isConnected -> "Mobil"
            else -> "Bağlantı Yok"
        }
        val connColor = if (info.isConnected) GlSuccess else GlDanger
        NetRow("Bağlantı", connType, connColor)
        if (info.isWifi && info.ssid.isNotEmpty()) {
            NetRow("SSID", info.ssid)
            NetRow("Sinyal", "${"▓".repeat(info.signalLevel)}${"░".repeat(5 - info.signalLevel)} ${info.signalLevel * 20}%")
        }
        info.ipAddresses.forEachIndexed { i, ip ->
            NetRow("IP ${i + 1}", ip)
        }
    }
}

@Composable
private fun NetworkPingTab(result: PingResult?, isPinging: Boolean, onPing: (String) -> Unit) {
    Column {
        if (isPinging) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.width(20.dp).height(20.dp), strokeWidth = 2.dp, color = GlBlue)
                Spacer(modifier = Modifier.width(8.dp))
                Text("8.8.8.8 ping atılıyor…", fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary)
            }
        } else if (result != null) {
            val color = if (result.reachable) GlSuccess else GlDanger
            NetRow("Host", result.host)
            NetRow("Durum", if (result.reachable) "Erişilebilir" else "Erişilemiyor", color)
            if (result.reachable) {
                NetRow("Ort. Gecikme", "${result.avgMs} ms")
                NetRow("Min / Max", "${result.minMs} / ${result.maxMs} ms")
                NetRow("Paket Kaybı", "%${result.packetLoss}", if (result.packetLoss > 0) GlWarning else GlSuccess)
            }
        } else {
            Text("Ping testi başlatmak için butona basın.", fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            PingButton("8.8.8.8", onPing)
            PingButton("1.1.1.1", onPing)
            PingButton("google.com", onPing)
        }
    }
}

@Composable
private fun PingButton(host: String, onPing: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (focused) GlBlue.copy(alpha = 0.2f) else GlSurfaceVariant)
            .border(1.dp, if (focused) GlBlue else Color.Transparent, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.DirectionCenter) &&
                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP
                ) { onPing(host); true } else false
            },
        contentAlignment = Alignment.Center
    ) {
        Text(host, fontFamily = InterFamily, fontSize = 12.sp, color = if (focused) GlTextPrimary else GlTextSecondary)
    }
}

@Composable
private fun NetworkStatsTab(info: NetworkInfo) {
    Column {
        NetRow("Toplam İndirme", FormatUtil.formatBytes(info.totalRxBytes))
        NetRow("Toplam Yükleme", FormatUtil.formatBytes(info.totalTxBytes))
        NetRow("Toplam Trafik", FormatUtil.formatBytes(info.totalRxBytes + info.totalTxBytes))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "* Cihaz son yeniden başlatmasından bu yana",
            fontFamily = InterFamily,
            fontSize = 11.sp,
            color = GlTextSecondary
        )
    }
}

@Composable
private fun NetworkDnsTab(info: NetworkInfo) {
    Column {
        NetRow("Birincil DNS", info.dns1.ifEmpty { "Bilinmiyor" })
        NetRow("İkincil DNS", info.dns2.ifEmpty { "Bilinmiyor" })
    }
}

@Composable
private fun NetRow(label: String, value: String, valueColor: Color = GlTextPrimary) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary, modifier = Modifier.width(140.dp))
        Text(value, fontFamily = InterFamily, fontSize = 13.sp, color = valueColor)
    }
}
