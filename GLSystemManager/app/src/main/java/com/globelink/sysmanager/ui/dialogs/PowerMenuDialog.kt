package com.globelink.sysmanager.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlDanger
import com.globelink.sysmanager.ui.theme.GlDivider
import com.globelink.sysmanager.ui.theme.GlSurface
import com.globelink.sysmanager.ui.theme.GlSurfaceVariant
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.MontserratFamily

enum class PowerAction { SLEEP, RESTART, SHUTDOWN, CANCEL }

@Composable
fun PowerMenuDialog(
    onAction: (PowerAction) -> Unit
) {
    val sleepFocus = remember { FocusRequester() }
    val restartFocus = remember { FocusRequester() }
    val shutdownFocus = remember { FocusRequester() }
    val cancelFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { sleepFocus.requestFocus() }

    Dialog(onDismissRequest = { onAction(PowerAction.CANCEL) }) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(GlSurface)
                .border(1.dp, GlDivider, RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "⚡ Güç Seçenekleri",
                    fontFamily = MontserratFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = GlTextPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = GlDivider)
                Spacer(modifier = Modifier.height(12.dp))

                PowerMenuRow(
                    label = "😴  Uyku Modu",
                    focusRequester = sleepFocus,
                    nextFocus = restartFocus,
                    prevFocus = cancelFocus,
                    onClick = { onAction(PowerAction.SLEEP) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                PowerMenuRow(
                    label = "🔄  Yeniden Başlat",
                    focusRequester = restartFocus,
                    nextFocus = shutdownFocus,
                    prevFocus = sleepFocus,
                    onClick = { onAction(PowerAction.RESTART) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                PowerMenuRow(
                    label = "⏻   Kapat",
                    focusRequester = shutdownFocus,
                    nextFocus = cancelFocus,
                    prevFocus = restartFocus,
                    dangerous = true,
                    onClick = { onAction(PowerAction.SHUTDOWN) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                PowerMenuRow(
                    label = "✕   İptal",
                    focusRequester = cancelFocus,
                    nextFocus = sleepFocus,
                    prevFocus = shutdownFocus,
                    onClick = { onAction(PowerAction.CANCEL) }
                )
            }
        }
    }
}

@Composable
private fun PowerMenuRow(
    label: String,
    focusRequester: FocusRequester,
    nextFocus: FocusRequester,
    prevFocus: FocusRequester,
    dangerous: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused) (if (dangerous) GlDanger else GlBlue) else Color.Transparent
    val bgColor = if (focused) (if (dangerous) GlDanger.copy(alpha = 0.15f) else GlBlue.copy(alpha = 0.15f)) else GlSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .focusRequester(focusRequester)
            .focusProperties { down = nextFocus; up = prevFocus }
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.DirectionCenter) &&
                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP
                ) {
                    onClick()
                    true
                } else false
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label,
            fontFamily = InterFamily,
            fontSize = 15.sp,
            color = if (focused) GlTextPrimary else GlTextSecondary
        )
    }
}
