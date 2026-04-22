package com.globelink.sysmanager.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globelink.sysmanager.ui.theme.GlBackground
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlDivider
import com.globelink.sysmanager.ui.theme.GlSurface
import com.globelink.sysmanager.ui.theme.GlSurfaceVariant
import com.globelink.sysmanager.ui.theme.GlTextDisabled
import com.globelink.sysmanager.util.GlStrings
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.LocalAccentColor
import com.globelink.sysmanager.ui.theme.MontserratFamily

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onClose: () -> Unit) {
    val settings by viewModel.settings.collectAsState()
    val currentLang by viewModel.currentLang.collectAsState()

    BackHandler { onClose() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GlBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 48.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = LocalAccentColor.current,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = GlStrings.settings,
                fontFamily = MontserratFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = GlTextPrimary
            )
        }

        HorizontalDivider(color = GlDivider, thickness = 1.dp)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp)
        ) {
            item {
                SettingsSectionHeader(GlStrings.general)
            }
            item {
                SettingsSelectorRow(
                    icon = Icons.Default.Refresh,
                    title = GlStrings.autoRefresh,
                    subtitle = GlStrings.autoRefreshSub,
                    options = listOf("1s", "2s", "5s", "10s"),
                    selected = when (settings.autoRefreshIntervalSec) {
                        1 -> 0; 2 -> 1; 5 -> 2; 10 -> 3; else -> 1
                    },
                    onSelect = { viewModel.setRefreshInterval(listOf(1, 2, 5, 10)[it]) }
                )
            }
            item {
                SettingsSelectorRow(
                    icon = Icons.Default.Language,
                    title = GlStrings.language,
                    subtitle = GlStrings.languageSub,
                    options = listOf(GlStrings.turkish, GlStrings.english),
                    selected = if (currentLang == "en") 1 else 0,
                    onSelect = { viewModel.setLanguage(if (it == 1) "en" else "tr") }
                )
            }
            item {
                SettingsSelectorRow(
                    icon = Icons.Default.Palette,
                    title = GlStrings.accentColor,
                    subtitle = GlStrings.accentColorSub,
                    options = listOf(GlStrings.colorBlue, GlStrings.colorGreen, GlStrings.colorOrange, GlStrings.colorPurple),
                    selected = when (settings.accentColor) {
                        "green" -> 1; "orange" -> 2; "purple" -> 3; else -> 0
                    },
                    onSelect = {
                        viewModel.setAccentColor(
                            listOf("blue", "green", "orange", "purple")[it]
                        )
                    }
                )
            }

            item {
                Spacer(Modifier.height(8.dp))
                SettingsSectionHeader(GlStrings.notifAndSound)
            }
            item {
                SettingsToggleRow(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = GlStrings.soundEffects,
                    subtitle = GlStrings.soundEffectsSub,
                    checked = settings.soundEnabled,
                    onToggle = viewModel::setSound
                )
            }
            item {
                SettingsToggleRow(
                    icon = Icons.Default.Notifications,
                    title = GlStrings.notifications,
                    subtitle = GlStrings.notificationsSub,
                    checked = settings.notificationsEnabled,
                    onToggle = viewModel::setNotifications
                )
            }
            item {
                SettingsToggleRow(
                    icon = Icons.Default.Widgets,
                    title = GlStrings.floatWidget,
                    subtitle = GlStrings.floatWidgetSub,
                    checked = settings.floatWidgetEnabled,
                    onToggle = viewModel::setFloatWidget
                )
            }

            item {
                Spacer(Modifier.height(8.dp))
                SettingsSectionHeader(GlStrings.automation)
            }
            item {
                SettingsToggleRow(
                    icon = Icons.Default.PlayArrow,
                    title = GlStrings.startOnBoot,
                    subtitle = GlStrings.startOnBootSub,
                    checked = settings.startOnBoot,
                    onToggle = viewModel::setStartOnBoot
                )
            }
            item {
                SettingsToggleRow(
                    icon = Icons.Default.History,
                    title = GlStrings.actionLog,
                    subtitle = GlStrings.actionLogSub,
                    checked = settings.logEnabled,
                    onToggle = viewModel::setLogEnabled
                )
            }
            item {
                SettingsToggleRow(
                    icon = Icons.Default.Schedule,
                    title = GlStrings.nightOptimize,
                    subtitle = GlStrings.nightOptimizeSub,
                    checked = settings.nightOptimizeEnabled,
                    onToggle = viewModel::setNightOptimize
                )
            }
            item {
                SettingsToggleRow(
                    icon = Icons.Default.AutoMode,
                    title = GlStrings.keyCombo,
                    subtitle = GlStrings.keyComboSub,
                    checked = true,
                    onToggle = {}
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        fontFamily = MontserratFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = LocalAccentColor.current,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(bottom = 4.dp, start = 4.dp)
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val accent = LocalAccentColor.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused) accent.copy(alpha = 0.18f) else GlSurface)
            .then(
                if (focused) Modifier.border(1.dp, accent, RoundedCornerShape(10.dp))
                else Modifier
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.DirectionCenter) &&
                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP
                ) {
                    onToggle(!checked)
                    true
                } else false
            }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (focused) accent else GlTextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = GlTextPrimary
            )
            Text(
                text = subtitle,
                fontFamily = InterFamily,
                fontSize = 11.sp,
                color = GlTextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = GlBackground,
                checkedTrackColor = accent,
                uncheckedThumbColor = GlTextSecondary,
                uncheckedTrackColor = GlSurfaceVariant
            )
        )
    }
}

@Composable
private fun SettingsSelectorRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val accent = LocalAccentColor.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused) accent.copy(alpha = 0.18f) else GlSurface)
            .then(
                if (focused) Modifier.border(1.dp, accent, RoundedCornerShape(10.dp))
                else Modifier
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.nativeKeyEvent.action != android.view.KeyEvent.ACTION_DOWN) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        if (selected > 0) onSelect(selected - 1)
                        true
                    }
                    Key.DirectionRight -> {
                        if (selected < options.size - 1) onSelect(selected + 1)
                        true
                    }
                    else -> false
                }
            }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (focused) accent else GlTextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = GlTextPrimary
            )
            Text(
                text = subtitle,
                fontFamily = InterFamily,
                fontSize = 11.sp,
                color = GlTextSecondary
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (focused) {
                Icon(
                    Icons.Default.ChevronLeft,
                    contentDescription = null,
                    tint = if (selected > 0) accent else GlTextDisabled,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = options[selected],
                fontFamily = InterFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = accent
            )
            if (focused) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = if (selected < options.size - 1) accent else GlTextDisabled,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
