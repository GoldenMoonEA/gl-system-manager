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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.globelink.sysmanager.domain.model.AppProcessInfo
import com.globelink.sysmanager.domain.model.RamInfo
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

@Composable
fun RamStatusDialog(
    ramInfo: RamInfo,
    topProcesses: List<AppProcessInfo>,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocus.requestFocus() }

    val usedPercent = ramInfo.usedPercent
    val barColor = when {
        usedPercent > 0.8f -> GlDanger
        usedPercent > 0.5f -> GlWarning
        else -> GlSuccess
    }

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
                    text = "📊 RAM Durumu",
                    fontFamily = MontserratFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = GlTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = GlDivider)
                Spacer(modifier = Modifier.height(12.dp))

                RamRow("Toplam", FormatUtil.formatMb(ramInfo.totalMb))
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Kullanılan", fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary, modifier = Modifier.weight(0.4f))
                    Text(FormatUtil.formatMb(ramInfo.usedMb), fontFamily = InterFamily, fontSize = 13.sp, color = GlTextPrimary, modifier = Modifier.weight(0.25f))
                    LinearProgressIndicator(
                        progress = { usedPercent },
                        modifier = Modifier.weight(0.25f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = barColor,
                        trackColor = GlSurfaceVariant
                    )
                    Spacer(modifier = Modifier.weight(0.02f))
                    Text("${(usedPercent * 100).toInt()}%", fontFamily = InterFamily, fontSize = 11.sp, color = barColor, modifier = Modifier.weight(0.08f))
                }
                Spacer(modifier = Modifier.height(4.dp))
                RamRow("Boş", FormatUtil.formatMb(ramInfo.availMb))

                if (topProcesses.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = GlDivider)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "En çok RAM kullanan uygulamalar:",
                        fontFamily = InterFamily,
                        fontSize = 12.sp,
                        color = GlTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    topProcesses.take(5).forEachIndexed { i, proc ->
                        val shortName = proc.packageName.substringAfterLast(".")
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text("${i + 1}.", fontFamily = InterFamily, fontSize = 12.sp, color = GlTextSecondary, modifier = Modifier.weight(0.05f))
                            Text(shortName, fontFamily = InterFamily, fontSize = 12.sp, color = GlTextPrimary, modifier = Modifier.weight(0.7f))
                            Text(FormatUtil.formatBytes(proc.memoryKb * 1024), fontFamily = InterFamily, fontSize = 12.sp, color = GlTextSecondary, modifier = Modifier.weight(0.25f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                    GlDialogButton(label = "Kapat", focusRequester = closeFocus, otherFocus = closeFocus, isRight = true, onClick = onDismiss)
                }
            }
        }
    }
}

@Composable
private fun RamRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary, modifier = Modifier.weight(0.4f))
        Text(value, fontFamily = InterFamily, fontSize = 13.sp, color = GlTextPrimary)
    }
}
