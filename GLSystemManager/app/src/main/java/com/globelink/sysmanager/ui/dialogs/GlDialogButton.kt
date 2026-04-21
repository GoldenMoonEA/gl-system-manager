package com.globelink.sysmanager.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlDanger
import com.globelink.sysmanager.ui.theme.GlSurfaceVariant
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.InterFamily

@Composable
fun GlDialogButton(
    label: String,
    focusRequester: FocusRequester,
    otherFocus: FocusRequester,
    isRight: Boolean,
    dangerous: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        focused && dangerous -> GlDanger
        focused -> GlBlue
        else -> Color.Transparent
    }
    val bgColor = when {
        focused && dangerous -> GlDanger.copy(alpha = 0.2f)
        focused -> GlBlue.copy(alpha = 0.2f)
        else -> GlSurfaceVariant
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .focusRequester(focusRequester)
            .focusProperties {
                if (isRight) left = otherFocus else right = otherFocus
            }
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
