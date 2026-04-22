package com.globelink.sysmanager.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globelink.sysmanager.domain.model.AppFilter
import com.globelink.sysmanager.domain.model.AppInfo
import com.globelink.sysmanager.ui.theme.GlBackground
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
fun AppManagerScreen(
    viewModel: AppManagerViewModel,
    onClose: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val closeFocus = remember { FocusRequester() }
    val searchFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { closeFocus.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GlBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GlSurface)
                    .padding(horizontal = 48.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "📱 Uygulama Yöneticisi",
                    fontFamily = MontserratFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = GlTextPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SearchField(
                        query = state.searchQuery,
                        onQueryChange = { viewModel.search(it) },
                        focusRequester = searchFocus
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    AppCloseButton(focusRequester = closeFocus, onClick = onClose)
                }
            }

            // Filter tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GlSurface)
                    .padding(horizontal = 48.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppFilter.entries.forEach { filter ->
                    FilterTab(
                        label = when (filter) {
                            AppFilter.ALL -> "Tümü"
                            AppFilter.USER -> "Kullanıcı"
                            AppFilter.SYSTEM -> "Sistem"
                            AppFilter.DISABLED -> "Devre Dışı"
                        },
                        isSelected = state.filter == filter,
                        onClick = { viewModel.loadApps(filter) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Toplam: ${state.totalCount} uygulama",
                    fontFamily = InterFamily,
                    fontSize = 12.sp,
                    color = GlTextSecondary
                )
            }

            HorizontalDivider(color = GlDivider)

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GlBlue)
                }
            } else {
                val listState = rememberLazyListState()
                val ownPackageName = LocalContext.current.packageName
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 48.dp, vertical = 8.dp)
                ) {
                    items(state.filteredApps) { app ->
                        AppRow(
                            app = app,
                            isRooted = viewModel.isRooted,
                            ownPackageName = ownPackageName,
                            onForceStop = { viewModel.forceStop(app) },
                            onClearData = { viewModel.clearData(app) },
                            onUninstall = { viewModel.uninstall(app) },
                            onToggleEnable = { viewModel.toggleEnable(app) }
                        )
                        HorizontalDivider(color = GlDivider)
                    }
                }
            }

            // Action message bar
            if (state.actionMessage.isNotEmpty()) {
                LaunchedEffect(state.actionMessage) {
                    kotlinx.coroutines.delay(2000)
                    viewModel.clearMessage()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlBlue.copy(alpha = 0.15f))
                        .padding(horizontal = 48.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "✓ ${state.actionMessage}",
                        fontFamily = InterFamily,
                        fontSize = 13.sp,
                        color = GlSuccess
                    )
                }
            }
        }
    }
}

private val GlAmber = Color(0xFFFF6D00)

@Composable
private fun AppRow(
    app: AppInfo,
    isRooted: Boolean,
    ownPackageName: String,
    onForceStop: () -> Unit,
    onClearData: () -> Unit,
    onUninstall: () -> Unit,
    onToggleEnable: () -> Unit
) {
    val isSelf = app.packageName == ownPackageName
    val toggleEnabled = isRooted && !isSelf

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                fontFamily = InterFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = if (app.isEnabled) GlTextPrimary else GlTextSecondary
            )
            Text(
                text = "${app.packageName} • ${FormatUtil.formatBytes(app.sizeBytes)}",
                fontFamily = InterFamily,
                fontSize = 11.sp,
                color = GlTextSecondary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallActionButton(label = "Durdur", color = GlWarning, onClick = onForceStop)
            if (isRooted) {
                SmallActionButton(label = "Temizle", color = GlBlue, onClick = onClearData)
            }
            if (!app.isSystem) {
                SmallActionButton(label = "Kaldır", color = GlDanger, onClick = onUninstall)
            }
            SmallActionButton(
                label = if (app.isEnabled) "Devre Dışı" else "Etkinleştir",
                color = if (app.isEnabled) GlAmber else GlSuccess,
                enabled = toggleEnabled,
                onClick = if (isSelf) ({}) else onToggleEnable
            )
        }
    }
}

@Composable
private fun SmallActionButton(
    label: String,
    color: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val effectiveColor = if (enabled) color else GlTextSecondary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (focused && enabled) effectiveColor.copy(alpha = 0.25f)
                else effectiveColor.copy(alpha = 0.1f)
            )
            .border(1.dp, if (focused && enabled) effectiveColor else Color.Transparent, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.DirectionCenter) &&
                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP
                ) { onClick(); true } else false
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, fontFamily = InterFamily, fontSize = 12.sp, color = effectiveColor)
    }
}

@Composable
private fun FilterTab(label: String, isSelected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                when {
                    isSelected -> GlBlue.copy(alpha = 0.2f)
                    focused -> GlSurfaceVariant
                    else -> Color.Transparent
                }
            )
            .border(
                1.dp,
                if (isSelected) GlBlue else if (focused) GlTextSecondary else Color.Transparent,
                RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.DirectionCenter) &&
                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP
                ) { onClick(); true } else false
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = InterFamily,
            fontSize = 12.sp,
            color = if (isSelected) GlBlue else GlTextSecondary
        )
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .width(200.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(GlSurfaceVariant)
            .border(1.dp, if (focused) GlBlue else Color.Transparent, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Ara",
            tint = GlTextSecondary,
            modifier = Modifier.width(16.dp).height(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.isFocused },
            textStyle = TextStyle(
                fontFamily = InterFamily,
                fontSize = 13.sp,
                color = GlTextPrimary
            ),
            cursorBrush = SolidColor(GlBlue),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            singleLine = true,
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text("Ara…", fontFamily = InterFamily, fontSize = 13.sp, color = GlTextSecondary)
                }
                inner()
            }
        )
    }
}

@Composable
private fun AppCloseButton(focusRequester: FocusRequester, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (focused) GlDanger.copy(alpha = 0.2f) else GlSurfaceVariant)
            .border(1.dp, if (focused) GlDanger else Color.Transparent, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.DirectionCenter ||
                            event.key == Key.Escape || event.key == Key.Back) &&
                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP
                ) { onClick(); true } else false
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Kapat",
            tint = if (focused) GlDanger else GlTextSecondary,
            modifier = Modifier.width(18.dp).height(18.dp)
        )
    }
}
