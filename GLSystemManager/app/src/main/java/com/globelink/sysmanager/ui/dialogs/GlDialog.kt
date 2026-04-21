package com.globelink.sysmanager.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.globelink.sysmanager.ui.theme.GlDivider
import com.globelink.sysmanager.ui.theme.GlSurface
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.MontserratFamily
import kotlinx.coroutines.delay

@Composable
fun GlConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Onayla",
    cancelLabel: String = "İptal",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dangerous: Boolean = false,
    countdownSeconds: Int = 0
) {
    val cancelFocus = remember { FocusRequester() }
    val confirmFocus = remember { FocusRequester() }
    var countdown by remember { mutableStateOf(countdownSeconds) }
    val confirmText = if (countdown > 0) "$confirmLabel ($countdown)" else confirmLabel

    LaunchedEffect(Unit) {
        if (!dangerous) confirmFocus.requestFocus() else cancelFocus.requestFocus()
        if (countdownSeconds > 0) {
            while (countdown > 0) {
                delay(1000)
                countdown--
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(GlSurface)
                .border(1.dp, GlDivider, RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            Column {
                Text(
                    text = title,
                    fontFamily = MontserratFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = GlTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = GlDivider)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    fontFamily = InterFamily,
                    fontSize = 14.sp,
                    color = GlTextSecondary
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    GlDialogButton(
                        label = cancelLabel,
                        focusRequester = cancelFocus,
                        otherFocus = confirmFocus,
                        isRight = false,
                        onClick = onDismiss
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    GlDialogButton(
                        label = confirmText,
                        focusRequester = confirmFocus,
                        otherFocus = cancelFocus,
                        isRight = true,
                        dangerous = dangerous,
                        onClick = { if (countdown == 0) onConfirm() }
                    )
                }
            }
        }
    }
}

