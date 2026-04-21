package com.globelink.sysmanager.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globelink.sysmanager.ui.theme.GlBackground
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlBlueLight
import com.globelink.sysmanager.ui.theme.GlDanger
import com.globelink.sysmanager.ui.theme.GlDivider
import com.globelink.sysmanager.ui.theme.GlSuccess
import com.globelink.sysmanager.ui.theme.GlSurface
import com.globelink.sysmanager.ui.theme.GlSurfaceVariant
import com.globelink.sysmanager.ui.theme.GlTextPrimary
import com.globelink.sysmanager.ui.theme.GlTextSecondary
import com.globelink.sysmanager.ui.theme.GlWarning
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.JetBrainsMonoFamily
import com.globelink.sysmanager.ui.theme.MontserratFamily
import androidx.lifecycle.viewmodel.compose.viewModel

private val TerminalBg = Color(0xFF050505)

@Composable
fun DevPanelScreen(
    viewModel: DevPanelViewModel,
    onClose: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    BackHandler { onClose() }

    val tabFocusers = remember { Array(DevTab.values().size) { FocusRequester() } }
    LaunchedEffect(Unit) { tabFocusers[0].requestFocus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GlBackground)
    ) {
        // ── Header ────────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GlSurface)
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Geliştirici Paneli",
                fontFamily = MontserratFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = GlBlueLight,
                modifier = Modifier.weight(1f)
            )
            DevSmallButton("✕ Kapat", onClick = onClose)
        }

        // ── Tab bar ───────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GlSurface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DevTab.values().forEachIndexed { index, tab ->
                val label = when (tab) {
                    DevTab.TERMINAL -> "Terminal"
                    DevTab.LOGCAT -> "Logcat"
                    DevTab.BUILD_PROP -> "Build.prop"
                    DevTab.CPU_GOVERNOR -> "CPU"
                    DevTab.SYSTEM_DUMP -> "Dump"
                    DevTab.KERNEL_INFO -> "Kernel"
                    DevTab.ACTION_LOG -> "İşlem Log"
                }
                DevTabButton(
                    label = label,
                    isSelected = state.selectedTab == tab,
                    focusRequester = tabFocusers[index],
                    onClick = { viewModel.selectTab(tab) }
                )
            }
        }

        HorizontalDivider(color = GlDivider)

        // ── Content ───────────────────────────────────────────────────────────
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (state.selectedTab) {
                DevTab.TERMINAL -> TerminalTab(state, viewModel)
                DevTab.LOGCAT -> LogcatTab(state, viewModel)
                DevTab.BUILD_PROP -> BuildPropTab(state, viewModel)
                DevTab.CPU_GOVERNOR -> CpuGovernorTab(state, viewModel)
                DevTab.SYSTEM_DUMP -> SystemDumpTab(state, viewModel)
                DevTab.KERNEL_INFO -> KernelInfoTab(state)
                DevTab.ACTION_LOG -> {
                    val logVm: LogViewerViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    LogViewerScreen(viewModel = logVm, onClose = { viewModel.selectTab(DevTab.TERMINAL) })
                }
            }
        }
    }
}

// ── Tab button ────────────────────────────────────────────────────────────────

@Composable
private fun DevTabButton(
    label: String,
    isSelected: Boolean,
    focusRequester: FocusRequester,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val highlighted = isSelected || focused

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlighted) GlBlue.copy(alpha = 0.2f) else GlSurfaceVariant)
            .border(1.dp, if (highlighted) GlBlue else Color.Transparent, RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .focusRequester(focusRequester)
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
            fontSize = 13.sp,
            color = if (highlighted) GlTextPrimary else GlTextSecondary
        )
    }
}

// ── Shared small button ───────────────────────────────────────────────────────

@Composable
fun DevSmallButton(
    label: String,
    active: Boolean = false,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val highlighted = active || focused

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (highlighted) GlBlue.copy(alpha = 0.25f) else GlSurfaceVariant)
            .border(1.dp, if (highlighted) GlBlue else Color.Transparent, RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .focusRequester(focusRequester)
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
            color = if (highlighted) GlTextPrimary else GlTextSecondary
        )
    }
}

// ── Terminal Tab ──────────────────────────────────────────────────────────────

@Composable
private fun TerminalTab(state: DevPanelState, viewModel: DevPanelViewModel) {
    val listState = rememberLazyListState()
    val inputFocus = remember { FocusRequester() }

    LaunchedEffect(state.terminalLines.size) {
        if (state.terminalLines.isNotEmpty()) {
            listState.animateScrollToItem(state.terminalLines.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(TerminalBg)
                .padding(8.dp)
        ) {
            items(state.terminalLines) { line ->
                Text(
                    text = line.text,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    color = when (line.type) {
                        TerminalLine.Type.COMMAND -> GlBlueLight
                        TerminalLine.Type.ERROR -> GlDanger
                        TerminalLine.Type.OUTPUT -> GlTextPrimary
                    }
                )
            }
            if (state.terminalLoading) {
                item {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp).padding(top = 4.dp),
                        color = GlBlue,
                        strokeWidth = 2.dp
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$ ", fontFamily = JetBrainsMonoFamily, fontSize = 14.sp, color = GlBlueLight)
            BasicTextField(
                value = state.terminalInput,
                onValueChange = { viewModel.setTerminalInput(it) },
                modifier = Modifier
                    .weight(1f)
                    .background(GlSurface, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .focusRequester(inputFocus)
                    .onKeyEvent { event ->
                        when {
                            event.key == Key.Enter &&
                                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP -> {
                                viewModel.executeCommand(); true
                            }
                            event.key == Key.DirectionUp &&
                                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN -> {
                                viewModel.historyUp(); true
                            }
                            event.key == Key.DirectionDown &&
                                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN -> {
                                viewModel.historyDown(); true
                            }
                            else -> false
                        }
                    },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 14.sp,
                    color = GlTextPrimary
                ),
                singleLine = true,
                cursorBrush = SolidColor(GlBlue)
            )
            Spacer(Modifier.width(8.dp))
            DevSmallButton("Temizle") { viewModel.clearTerminal() }
        }

        LaunchedEffect(Unit) { inputFocus.requestFocus() }
    }
}

// ── Logcat Tab ────────────────────────────────────────────────────────────────

@Composable
private fun LogcatTab(state: DevPanelState, viewModel: DevPanelViewModel) {
    val listState = rememberLazyListState()

    LaunchedEffect(state.logcatLines.size) {
        if (state.logcatLines.isNotEmpty()) {
            listState.animateScrollToItem(state.logcatLines.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogcatLevel.values().forEach { level ->
                DevSmallButton(level.name, active = state.logcatFilter == level) {
                    viewModel.setLogcatFilter(level)
                }
            }
            Spacer(Modifier.weight(1f))
            DevSmallButton(if (state.logcatRunning) "⏹ Durdur" else "▶ Başlat") {
                if (state.logcatRunning) viewModel.stopLogcat() else viewModel.startLogcat()
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "${state.logcatLines.size} satır",
            fontFamily = InterFamily,
            fontSize = 11.sp,
            color = GlTextSecondary
        )
        Spacer(Modifier.height(4.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(TerminalBg)
                .padding(8.dp)
        ) {
            items(state.logcatLines) { line ->
                Text(
                    text = line.raw,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = when (line.level) {
                        'E' -> GlDanger
                        'W' -> GlWarning
                        'I' -> GlBlueLight
                        'D' -> GlTextSecondary
                        else -> Color(0xFF555555)
                    },
                    maxLines = 1
                )
            }
        }
    }
}

// ── Build.prop Tab ────────────────────────────────────────────────────────────

@Composable
private fun BuildPropTab(state: DevPanelState, viewModel: DevPanelViewModel) {
    val filtered = remember(state.buildProps, state.propSearch) {
        if (state.propSearch.isEmpty()) state.buildProps
        else state.buildProps.filter {
            it.key.contains(state.propSearch, ignoreCase = true) ||
                    it.value.contains(state.propSearch, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicTextField(
                value = state.propSearch,
                onValueChange = { viewModel.setPropSearch(it) },
                modifier = Modifier
                    .weight(1f)
                    .background(GlSurfaceVariant, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                textStyle = TextStyle(fontFamily = InterFamily, fontSize = 14.sp, color = GlTextPrimary),
                singleLine = true,
                decorationBox = { inner ->
                    if (state.propSearch.isEmpty()) {
                        Text("Özellik ara…", fontFamily = InterFamily, fontSize = 14.sp, color = GlTextSecondary)
                    }
                    inner()
                },
                cursorBrush = SolidColor(GlBlue)
            )
            DevSmallButton("Yenile") { viewModel.loadBuildProps() }
            DevSmallButton("Kaydet") { viewModel.saveBuildProps() }
        }

        if (state.propSaveStatus.isNotEmpty()) {
            Text(
                text = state.propSaveStatus,
                fontFamily = InterFamily,
                fontSize = 12.sp,
                color = if (state.propSaveStatus.contains("başarısız") || state.propSaveStatus.contains("gerekli"))
                    GlDanger else GlSuccess,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        if (state.propLoading) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GlBlue)
            }
        } else if (state.buildProps.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Build.prop yüklenebilmesi için root erişimi gereklidir.",
                        fontFamily = InterFamily, color = GlTextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    DevSmallButton("Yükle") { viewModel.loadBuildProps() }
                }
            }
        } else {
            Text(
                "${filtered.size} / ${state.buildProps.size} özellik",
                fontFamily = InterFamily, fontSize = 11.sp, color = GlTextSecondary
            )
            Spacer(Modifier.height(4.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.key }) { prop ->
                    BuildPropRow(prop, onEdit = { viewModel.editProp(prop.key, it) })
                }
            }
        }
    }
}

@Composable
private fun BuildPropRow(prop: BuildProp, onEdit: (String) -> Unit) {
    var editing by remember(prop.key) { mutableStateOf(false) }
    var editValue by remember(prop.key, prop.value) { mutableStateOf(prop.value) }
    var focused by remember { mutableStateOf(false) }
    val editFocus = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                when {
                    prop.modified -> GlBlue.copy(alpha = 0.08f)
                    focused -> GlSurfaceVariant.copy(alpha = 0.5f)
                    else -> Color.Transparent
                }
            )
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .focusable()
            .onKeyEvent { event ->
                if ((event.key == Key.Enter || event.key == Key.DirectionCenter) &&
                    event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP
                ) {
                    editing = !editing
                    if (editing) editFocus.requestFocus()
                    true
                } else false
            }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (prop.modified) "* ${prop.key}" else prop.key,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = if (prop.modified) GlWarning else GlBlueLight,
                modifier = Modifier.weight(1f)
            )
        }
        if (editing) {
            BasicTextField(
                value = editValue,
                onValueChange = { editValue = it },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = GlTextPrimary),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GlSurface, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .focusRequester(editFocus)
                    .onKeyEvent { event ->
                        if (event.key == Key.Enter &&
                            event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP
                        ) {
                            onEdit(editValue); editing = false; true
                        } else false
                    },
                cursorBrush = SolidColor(GlBlue)
            )
        } else {
            Text(
                text = prop.value.ifEmpty { "(boş)" },
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = GlTextSecondary
            )
        }
    }
    HorizontalDivider(color = GlDivider, thickness = 0.5.dp)
}

// ── CPU Governor Tab ──────────────────────────────────────────────────────────

@Composable
private fun CpuGovernorTab(state: DevPanelState, viewModel: DevPanelViewModel) {
    if (state.cpuLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = GlBlue)
        }
        return
    }

    val info = state.cpuInfo
    if (info == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("CPU bilgisi yüklenemedi.", fontFamily = InterFamily, color = GlTextSecondary)
                Spacer(Modifier.height(12.dp))
                DevSmallButton("Yenile") { viewModel.loadCpuInfo() }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CpuInfoCard("Mevcut Governor", info.currentGovernor)
            CpuInfoCard("Çekirdek", "${info.coreCount}")
            CpuInfoCard("Mevcut Frek.", if (info.currentFreqMhz > 0) "${info.currentFreqMhz} MHz" else "—")
            CpuInfoCard("Min / Max", "${info.minFreqMhz} / ${info.maxFreqMhz} MHz")
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Preset Seçenekler",
            fontFamily = MontserratFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = GlTextPrimary
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DevSmallButton("⚡ Performans") { viewModel.setGovernor("performance") }
            DevSmallButton("⚖ Dengeli") { viewModel.setGovernor("schedutil") }
            DevSmallButton("🔋 Güç Tasarrufu") { viewModel.setGovernor("powersave") }
            DevSmallButton("Yenile") { viewModel.loadCpuInfo() }
        }

        if (info.availableGovernors.size > 1) {
            Spacer(Modifier.height(20.dp))
            Text(
                "Tüm Governor'lar",
                fontFamily = InterFamily,
                fontSize = 13.sp,
                color = GlTextSecondary
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                info.availableGovernors.forEach { gov ->
                    DevSmallButton(gov, active = gov == info.currentGovernor) {
                        viewModel.setGovernor(gov)
                    }
                }
            }
        }

        if (state.cpuStatus.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = state.cpuStatus,
                fontFamily = InterFamily,
                fontSize = 13.sp,
                color = if (state.cpuStatus.contains("başarısız")) GlDanger else GlSuccess
            )
        }
    }
}

@Composable
private fun CpuInfoCard(label: String, value: String) {
    Column(
        modifier = Modifier
            .background(GlSurface, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(label, fontFamily = InterFamily, fontSize = 11.sp, color = GlTextSecondary)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            fontFamily = MontserratFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = GlTextPrimary
        )
    }
}

// ── System Dump Tab ───────────────────────────────────────────────────────────

@Composable
private fun SystemDumpTab(state: DevPanelState, viewModel: DevPanelViewModel) {
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DevSmallButton("meminfo") { viewModel.runSystemDump("dumpsys meminfo") }
            DevSmallButton("cpuinfo") { viewModel.runSystemDump("dumpsys cpuinfo") }
            DevSmallButton("battery") { viewModel.runSystemDump("dumpsys battery") }
            DevSmallButton("wifi") { viewModel.runSystemDump("dumpsys wifi") }
            DevSmallButton("activity") { viewModel.runSystemDump("dumpsys activity") }
        }
        Spacer(Modifier.height(8.dp))

        if (state.sysDumpLoading) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GlBlue)
            }
        } else if (state.sysDump.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "Yukarıdan bir dump seçin",
                    fontFamily = InterFamily,
                    color = GlTextSecondary,
                    fontSize = 13.sp
                )
            }
        } else {
            val lines = remember(state.sysDump) { state.sysDump.lines() }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(TerminalBg)
                    .padding(8.dp)
            ) {
                items(lines) { line ->
                    Text(
                        text = line,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = GlTextPrimary
                    )
                }
            }
        }
    }
}

// ── Kernel Info Tab ───────────────────────────────────────────────────────────

@Composable
private fun KernelInfoTab(state: DevPanelState) {
    if (state.kernelInfo.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = GlBlue)
        }
        return
    }

    val lines = remember(state.kernelInfo) { state.kernelInfo.lines() }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TerminalBg)
            .padding(16.dp)
    ) {
        items(lines) { line ->
            Text(
                text = line,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                color = if (line.startsWith("===")) GlBlueLight else GlTextPrimary
            )
        }
    }
}
