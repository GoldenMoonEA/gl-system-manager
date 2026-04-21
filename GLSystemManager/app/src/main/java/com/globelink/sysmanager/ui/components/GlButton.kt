package com.globelink.sysmanager.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlBlueDark
import com.globelink.sysmanager.ui.theme.GlDanger
import com.globelink.sysmanager.ui.theme.GlDangerDim
import com.globelink.sysmanager.ui.theme.GlSuccess
import com.globelink.sysmanager.ui.theme.GlSuccessDim
import com.globelink.sysmanager.ui.theme.GlSurfaceVariant
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.MontserratFamily

enum class GlButtonState { Normal, Loading, Success, Error }

@Composable
fun GlButton(
    title: String,
    subtitle: String = "",
    icon: ImageVector,
    onClick: () -> Unit,
    state: GlButtonState = GlButtonState.Normal,
    accentColor: Color = GlBlue,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocused: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = when {
            focused && state == GlButtonState.Normal -> 1.08f
            else -> 1.0f
        },
        animationSpec = tween(durationMillis = 150, easing = EaseInOut),
        label = "scale"
    )

    val elevation by animateFloatAsState(
        targetValue = if (focused) 12f else 0f,
        animationSpec = tween(150),
        label = "elevation"
    )

    val bgBrush = when {
        focused && state == GlButtonState.Normal ->
            Brush.verticalGradient(listOf(Color(0xFF1A237E), Color(0xFF283593)))
        state == GlButtonState.Success ->
            Brush.verticalGradient(listOf(GlSuccessDim, GlSuccessDim))
        state == GlButtonState.Error ->
            Brush.verticalGradient(listOf(GlDangerDim, GlDangerDim))
        else ->
            Brush.verticalGradient(listOf(Color(0xFF2A2A2A), Color(0xFF222222)))
    }

    val borderColor: Color? = when {
        focused && state == GlButtonState.Normal -> GlBlue
        state == GlButtonState.Success -> GlSuccess
        state == GlButtonState.Error -> GlDanger
        else -> null
    }

    val iconColor by animateColorAsState(
        targetValue = when {
            focused || state == GlButtonState.Normal -> GlTextSecondary
            state == GlButtonState.Success -> GlSuccess
            state == GlButtonState.Error -> GlDanger
            else -> GlTextSecondary
        },
        animationSpec = tween(150),
        label = "iconColor"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (state == GlButtonState.Success) 1.03f else 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "pulse"
    )

    val finalScale = scale * if (state == GlButtonState.Success) pulseScale else 1f

    Surface(
        modifier = modifier
            .scale(finalScale)
            .shadow(
                elevation = elevation.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = accentColor.copy(alpha = 0.4f),
                spotColor = accentColor.copy(alpha = 0.6f)
            )
            .focusRequester(focusRequester)
            .onFocusChanged { focusState ->
                focused = focusState.isFocused
                if (focusState.isFocused) onFocused()
            }
            .focusable()
            .onKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.DirectionCenter) &&
                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP &&
                    state == GlButtonState.Normal
                ) {
                    onClick()
                    true
                } else false
            },
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = borderColor?.let { BorderStroke(2.dp, it) }
    ) {
        Box(
            modifier = Modifier
                .background(bgBrush)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (state == GlButtonState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        color = GlBlue,
                        strokeWidth = 3.dp
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = when (state) {
                            GlButtonState.Success -> GlSuccess
                            GlButtonState.Error -> GlDanger
                            else -> if (focused) GlTextPrimary else Color(0xFFCCCCCC)
                        },
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = title,
                    fontFamily = InterFamily,
                    fontSize = 14.sp,
                    color = if (focused || state != GlButtonState.Normal) GlTextPrimary else GlTextSecondary,
                    textAlign = TextAlign.Center
                )
                if (subtitle.isNotEmpty() && state == GlButtonState.Normal) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = InterFamily,
                        fontSize = 11.sp,
                        color = GlTextSecondary.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
                if (state == GlButtonState.Success && subtitle.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = InterFamily,
                        fontSize = 12.sp,
                        color = GlSuccess,
                        textAlign = TextAlign.Center
                    )
                }
                if (state == GlButtonState.Error && subtitle.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = InterFamily,
                        fontSize = 12.sp,
                        color = GlDanger,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
