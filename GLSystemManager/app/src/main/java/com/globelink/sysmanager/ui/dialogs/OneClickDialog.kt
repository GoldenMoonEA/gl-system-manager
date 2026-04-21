package com.globelink.sysmanager.ui.dialogs

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.globelink.sysmanager.domain.model.OptimizeReport
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlDivider
import com.globelink.sysmanager.ui.theme.GlSuccess
import com.globelink.sysmanager.ui.theme.GlSurface
import com.globelink.sysmanager.ui.theme.GlSurfaceVariant
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.MontserratFamily
import com.globelink.sysmanager.util.FormatUtil

data class OptimizeProgress(
    val step: Int = 0,
    val totalSteps: Int = 4,
    val message: String = "Başlatılıyor…",
    val isComplete: Boolean = false,
    val report: OptimizeReport? = null
)

@Composable
fun OneClickDialog(
    progress: OptimizeProgress,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(progress.isComplete) {
        if (progress.isComplete) closeFocus.requestFocus()
    }

    val progressFraction = if (progress.totalSteps > 0)
        progress.step.toFloat() / progress.totalSteps else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(400),
        label = "progress"
    )

    Dialog(onDismissRequest = { if (progress.isComplete) onDismiss() }) {
        Box(
            modifier = Modifier
                .widthIn(min = 400.dp, max = 480.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(GlSurface)
                .border(1.dp, GlDivider, RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (progress.isComplete) "✅ Optimizasyon Tamamlandı" else "⚡ Tek Tuşla Optimize",
                    fontFamily = MontserratFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = if (progress.isComplete) GlSuccess else GlTextPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (!progress.isComplete) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = GlBlue,
                        trackColor = GlSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = progress.message,
                        fontFamily = InterFamily,
                        fontSize = 13.sp,
                        color = GlTextSecondary
                    )
                    Text(
                        text = "${progress.step}/${progress.totalSteps} adım",
                        fontFamily = InterFamily,
                        fontSize = 11.sp,
                        color = GlTextSecondary
                    )
                } else {
                    HorizontalDivider(color = GlDivider)
                    Spacer(modifier = Modifier.height(12.dp))
                    progress.report?.let { report ->
                        OptimizeResultRow("RAM Boşaltıldı", "+${report.ramFreedMb} MB")
                        OptimizeResultRow("Cache Temizlendi", FormatUtil.formatBytes(report.cacheClearedBytes))
                        OptimizeResultRow("Kapatılan Uygulama", "${report.appsKilled}")
                        if (report.fstrimDone) OptimizeResultRow("Dosya Sistemi", "Optimize Edildi")
                        OptimizeResultRow("Süre", "${report.durationMs / 1000f} sn")
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    GlDialogButton(
                        label = "Tamam",
                        focusRequester = closeFocus,
                        otherFocus = closeFocus,
                        isRight = true,
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun OptimizeResultRow(label: String, value: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary, modifier = Modifier.weight(1f))
        Text(value, fontFamily = InterFamily, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = GlSuccess)
    }
}
