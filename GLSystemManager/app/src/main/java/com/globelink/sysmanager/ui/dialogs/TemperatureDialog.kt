package com.globelink.sysmanager.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.globelink.sysmanager.domain.model.ThermalInfo
import com.globelink.sysmanager.domain.model.TempLevel
import com.globelink.sysmanager.domain.model.tempLevel
import com.globelink.sysmanager.ui.theme.GlDanger
import com.globelink.sysmanager.ui.theme.GlDivider
import com.globelink.sysmanager.ui.theme.GlSuccess
import com.globelink.sysmanager.ui.theme.GlSurface
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.GlWarning
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.MontserratFamily
import com.globelink.sysmanager.util.FormatUtil

@Composable
fun TemperatureDialog(
    thermalInfo: ThermalInfo,
    thermalHistory: List<Float>,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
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
                    text = "🌡 Sıcaklık",
                    fontFamily = MontserratFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = GlTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = GlDivider)
                Spacer(modifier = Modifier.height(12.dp))

                val level = thermalInfo.tempLevel()
                val dominantColor = when (level) {
                    TempLevel.NORMAL -> GlSuccess
                    TempLevel.WARM -> GlWarning
                    TempLevel.HOT, TempLevel.CRITICAL -> GlDanger
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Maksimum", fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary, modifier = Modifier.weight(1f))
                    Text(
                        FormatUtil.formatTemp(thermalInfo.dominantTemp),
                        fontFamily = InterFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = dominantColor
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Batarya", fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary, modifier = Modifier.weight(1f))
                    Text(FormatUtil.formatTemp(thermalInfo.batteryTemp), fontFamily = InterFamily, fontSize = 13.sp, color = GlTextPrimary)
                }

                if (thermalInfo.zones.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = GlDivider)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Termal Bölgeler:", fontFamily = InterFamily, fontSize = 12.sp, color = GlTextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()).height(120.dp)) {
                        thermalInfo.zones.entries
                            .sortedByDescending { it.value }
                            .forEach { (zone, temp) ->
                                val zoneColor = when {
                                    temp > 75f -> GlDanger
                                    temp > 60f -> GlWarning
                                    else -> GlTextSecondary
                                }
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                    Text(zone, fontFamily = InterFamily, fontSize = 11.sp, color = GlTextSecondary, modifier = Modifier.weight(1f))
                                    Text(FormatUtil.formatTemp(temp), fontFamily = InterFamily, fontSize = 11.sp, color = zoneColor)
                                }
                            }
                    }
                }

                if (thermalHistory.size > 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = GlDivider)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Son ${thermalHistory.size} ölçüm:", fontFamily = InterFamily, fontSize = 12.sp, color = GlTextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    ThermalMiniChart(readings = thermalHistory)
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
private fun ThermalMiniChart(readings: List<Float>) {
    if (readings.isEmpty()) return
    val maxTemp = readings.maxOrNull() ?: 1f
    val minTemp = (readings.minOrNull() ?: 0f).coerceAtMost(maxTemp - 1f)
    val range = maxTemp - minTemp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(androidx.compose.ui.graphics.Color(0xFF111111))
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxWidth().height(40.dp)) {
            val width = size.width
            val height = size.height
            val step = if (readings.size > 1) width / (readings.size - 1) else width
            val points = readings.mapIndexed { i, v ->
                val x = i * step
                val y = height - ((v - minTemp) / range.coerceAtLeast(1f)) * height
                androidx.compose.ui.geometry.Offset(x, y)
            }
            for (i in 0 until points.size - 1) {
                drawLine(
                    color = androidx.compose.ui.graphics.Color(0xFF2979FF),
                    start = points[i],
                    end = points[i + 1],
                    strokeWidth = 2f
                )
            }
        }
    }
}
