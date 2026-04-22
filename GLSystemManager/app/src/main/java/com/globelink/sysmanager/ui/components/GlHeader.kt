package com.globelink.sysmanager.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globelink.sysmanager.domain.model.RootStatus
import com.globelink.sysmanager.domain.model.TempLevel
import com.globelink.sysmanager.ui.theme.GlBackground
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlDanger
import com.globelink.sysmanager.ui.theme.GlDivider
import com.globelink.sysmanager.ui.theme.GlSuccess
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.GlWarning
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.MontserratFamily

@Composable
fun GlHeader(
    rootStatus: RootStatus,
    ramUsed: String,
    ramTotal: String,
    temperature: String,
    tempLevel: TempLevel,
    showTemperature: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tempColor by animateColorAsState(
        targetValue = when (tempLevel) {
            TempLevel.NORMAL -> GlSuccess
            TempLevel.WARM -> GlWarning
            TempLevel.HOT, TempLevel.CRITICAL -> GlDanger
        },
        animationSpec = tween(300),
        label = "tempColor"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "blink")
    val blinkAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (tempLevel == TempLevel.HOT || tempLevel == TempLevel.CRITICAL) 0.2f else 1f,
        animationSpec = infiniteRepeatable(
            tween(if (tempLevel == TempLevel.CRITICAL) 300 else 600),
            RepeatMode.Reverse
        ),
        label = "blink"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(GlBackground)
            .padding(horizontal = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "GL",
                fontFamily = MontserratFamily,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontSize = 20.sp,
                color = GlBlue
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "System Manager",
                fontFamily = MontserratFamily,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontSize = 18.sp,
                color = GlTextPrimary
            )
            Spacer(modifier = Modifier.width(12.dp))
            val rootColor = when (rootStatus) {
                RootStatus.ROOTED -> GlSuccess
                RootStatus.NOT_ROOTED -> GlWarning
                RootStatus.CHECKING -> GlTextSecondary
            }
            val rootText = when (rootStatus) {
                RootStatus.ROOTED -> "ROOT"
                RootStatus.NOT_ROOTED -> "NO ROOT"
                RootStatus.CHECKING -> "..."
            }
            Text(
                text = rootText,
                fontFamily = InterFamily,
                fontSize = 10.sp,
                color = rootColor,
                modifier = Modifier
                    .background(rootColor.copy(alpha = 0.15f), shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Memory,
                contentDescription = "RAM",
                tint = GlTextSecondary,
                modifier = Modifier.width(16.dp).height(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$ramUsed / $ramTotal",
                fontFamily = InterFamily,
                fontSize = 13.sp,
                color = GlTextSecondary
            )
            if (showTemperature) {
                Spacer(modifier = Modifier.width(16.dp))
                Icon(
                    imageVector = Icons.Default.Thermostat,
                    contentDescription = "Temp",
                    tint = tempColor,
                    modifier = Modifier
                        .width(16.dp)
                        .height(16.dp)
                        .alpha(blinkAlpha)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = temperature,
                    fontFamily = InterFamily,
                    fontSize = 13.sp,
                    color = tempColor,
                    modifier = Modifier.alpha(blinkAlpha)
                )
            }
        }
    }
}
