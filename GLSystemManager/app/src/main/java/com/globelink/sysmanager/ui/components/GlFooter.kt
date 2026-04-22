package com.globelink.sysmanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globelink.sysmanager.ui.theme.GlBackground
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.InterFamily

@Composable
fun GlFooter(
    version: String = "v1.0.0",
    uptime: String,
    batteryLevel: Int,
    batteryPlugged: Boolean = false,
    modifier: Modifier = Modifier
) {
    val batteryText = when {
        batteryLevel >= 95 && batteryPlugged -> "⚡ Adaptör"
        batteryLevel <= 0 -> "⚡ Adaptör"
        else -> "🔋 $batteryLevel%"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(GlBackground)
            .padding(horizontal = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = version,
            fontFamily = InterFamily,
            fontSize = 11.sp,
            color = GlTextSecondary
        )
        Text(
            text = "Çalışma: $uptime",
            fontFamily = InterFamily,
            fontSize = 11.sp,
            color = GlTextSecondary
        )
        Text(
            text = batteryText,
            fontFamily = InterFamily,
            fontSize = 11.sp,
            color = GlTextSecondary
        )
    }
}
