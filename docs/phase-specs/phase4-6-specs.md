# Phase 4 — Advanced Tools (4 Buttons)

## Goal
10 buton tamamlanıyor. App Manager, Battery, Network, One-Click Optimize.

## Button 7: Uygulama Yöneticisi

### UI: Full Screen Overlay (not dialog)
```
┌─────────────────────────────────────────────────────┐
│ 📱 Uygulama Yöneticisi          [🔍 Ara] [Filtre ▼] │
├─────────────────────────────────────────────────────┤
│ [Sistem] [Kullanıcı] [Devre Dışı]   Toplam: 147 app │
├─────────────────────────────────────────────────────┤
│ ▶ com.example.app          [Force Stop] [Temizle]   │
│   45 MB • Son kullanım: 2 saat önce   [Kaldır]      │
│─────────────────────────────────────────────────────│
│ ▶ com.another.app          [Force Stop] [Temizle]   │
│   120 MB • Son kullanım: 1 gün önce   [Kaldır]      │
└─────────────────────────────────────────────────────┘
```

### Data Loading
```kotlin
suspend fun getInstalledApps(filter: AppFilter): List<AppInfo> {
    val pm = context.packageManager
    val flags = PackageManager.GET_META_DATA
    return pm.getInstalledApplications(flags)
        .filter { app ->
            when (filter) {
                AppFilter.USER -> (app.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                AppFilter.SYSTEM -> (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                AppFilter.DISABLED -> !pm.getApplicationInfo(app.packageName, 0).enabled
                AppFilter.ALL -> true
            }
        }
        .map { app ->
            AppInfo(
                packageName = app.packageName,
                label = pm.getApplicationLabel(app).toString(),
                sizeBytes = getAppSize(app.packageName), // PackageStats
                icon = pm.getApplicationIcon(app),
                isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                isEnabled = pm.getApplicationInfo(app.packageName, 0).enabled
            )
        }
        .sortedBy { it.label }
}
```

### Actions
```kotlin
// Force Stop
Shell.cmd("am force-stop ${app.packageName}").exec()

// Clear Data (root)
Shell.cmd("pm clear ${app.packageName}").exec()

// Uninstall user app
context.startActivity(Intent(Intent.ACTION_DELETE, 
    Uri.parse("package:${app.packageName}")))

// Disable system app (root)
Shell.cmd("pm disable ${app.packageName}").exec()

// Enable system app (root)
Shell.cmd("pm enable ${app.packageName}").exec()

// Export APK (root)
Shell.cmd("cp ${app.sourceDir} /sdcard/${app.packageName}.apk").exec()
```

## Button 8: Batarya Optimizasyonu

> Note: Android TV boxes may not have a battery — check with `BatteryManager` first.
> If no battery detected: show "Bu cihazda batarya algılanamadı. Güç ayarları gösteriliyor."
> Then show: wakelock stats, power save mode toggle.

### Battery Info (if available)
```kotlin
val bm = context.getSystemService(BatteryManager::class.java)
val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
val status = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS)
val currentNow = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) // µA
val chargeCounter = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) // µAh
```

### Wakelock Detection (Root)
```bash
# Active wakelocks
cat /sys/kernel/debug/wakeup_sources | head -20

# Alternative (no root, needs BATTERY_STATS permission — usually granted via adb)
dumpsys batterystats | grep -A2 "Wake lock"
```

### Power Save Toggle (Root)
```bash
# Enable battery saver
settings put global low_power 1

# Disable battery saver  
settings put global low_power 0
```

### Doze Mode
```kotlin
// Check if device is in doze
val pm = context.getSystemService(PowerManager::class.java)
val isDozing = pm.isDeviceIdleMode

// Request whitelist (opens system dialog)
val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
    Uri.parse("package:${context.packageName}"))
context.startActivity(intent)
```

## Button 9: Ağ Araçları

### UI: Tab-based dialog
```
[Genel] [Ping] [İstatistikler] [DNS]
```

### Network Info
```kotlin
val cm = context.getSystemService(ConnectivityManager::class.java)
val activeNetwork = cm.activeNetwork
val capabilities = cm.getNetworkCapabilities(activeNetwork)
val isWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
val isEthernet = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true

// IP Address
val linkProperties = cm.getLinkProperties(activeNetwork)
val ipAddresses = linkProperties?.linkAddresses?.map { it.address.hostAddress }

// WiFi signal (WifiManager)
val wm = context.getSystemService(WifiManager::class.java)
val rssi = wm.connectionInfo.rssi
val signalLevel = WifiManager.calculateSignalLevel(rssi, 5) // 0-4
```

### Ping Implementation
```kotlin
suspend fun ping(host: String = "8.8.8.8", count: Int = 4): PingResult {
    return withContext(Dispatchers.IO) {
        val process = Runtime.getRuntime().exec("ping -c $count -W 2 $host")
        val output = process.inputStream.bufferedReader().readText()
        process.waitFor()
        parsePingOutput(output) // extract avg latency, packet loss
    }
}

data class PingResult(
    val avgMs: Float,
    val minMs: Float,
    val maxMs: Float,
    val packetLoss: Int,  // percentage
    val reachable: Boolean
)
```

### Traffic Stats (No root)
```kotlin
val uid = context.applicationInfo.uid
val rxBytes = TrafficStats.getUidRxBytes(uid)
val txBytes = TrafficStats.getUidTxBytes(uid)
val totalRx = TrafficStats.getTotalRxBytes()
val totalTx = TrafficStats.getTotalTxBytes()
```

## Button 10: Tek Tuşla Optimize

### Sequence (with progress reporting)
```kotlin
suspend fun oneClickOptimize(): OptimizeReport {
    val report = OptimizeReport()
    
    // Step 1/4: RAM clean
    emit(Progress(25, "RAM temizleniyor..."))
    report.ramBefore = getRamInfo()
    cleanRam()
    report.ramAfter = getRamInfo()
    
    // Step 2/4: Cache clean
    emit(Progress(50, "Cache temizleniyor..."))
    cleanCache()
    report.cacheFreed = calculateCacheFreed()
    
    // Step 3/4: Kill background
    emit(Progress(75, "Arka plan uygulamaları kapatılıyor..."))
    killBackgroundApps()
    
    // Step 4/4: Filesystem trim (root only)
    emit(Progress(90, "Dosya sistemi optimize ediliyor..."))
    if (isRooted) fstrim()
    
    emit(Progress(100, "Tamamlandı!"))
    return report
}
```

### Result Dialog
```
┌──────────────────────────────────┐
│  ✅ Optimizasyon Tamamlandı      │
│                                  │
│  RAM Boşaltıldı:    +847 MB      │
│  Cache Temizlendi:  2.3 GB       │
│  Kapatılan Uygulama: 12          │
│  Süre:              4.2 sn       │
│                                  │
│              [ TAMAM ]           │
└──────────────────────────────────┘
```

---

# Phase 5 — Developer Panel (Hidden)

## Trigger: D-pad UP pressed 5 times in 3 seconds on main screen

```kotlin
// In MainScreen.kt
var upPressCount by remember { mutableStateOf(0) }
var lastUpPressTime by remember { mutableStateOf(0L) }

fun onKeyUp() {
    val now = System.currentTimeMillis()
    if (now - lastUpPressTime > 3000) upPressCount = 0
    lastUpPressTime = now
    upPressCount++
    if (upPressCount >= 5) {
        upPressCount = 0
        // Open dev panel
        navController.navigate("dev_panel")
    }
}
```

## Dev Panel Features

### 5.1 Terminal Emulator
- Text input via on-screen keyboard (Android TV keyboard)
- Command history (last 50 commands)
- Monospace font (JetBrains Mono)
- Colorized output (ANSI basic colors)
- Scroll output
- Max output buffer: 10,000 lines (ring buffer)

### 5.2 Logcat Viewer
```kotlin
// Live logcat with filter
val logcatProcess = Runtime.getRuntime().exec(
    arrayOf("logcat", "-v", "time", "*:W") // Warning level and above
)
val reader = BufferedReader(InputStreamReader(logcatProcess.inputStream))

// Filter options: ALL / ERROR / WARN / INFO / DEBUG / TAG:value
// Color: ERROR=red, WARN=yellow, INFO=blue, DEBUG=gray
```

### 5.3 Build.prop Editor
- Load all props: `getprop` → parse key=value
- Search/filter
- Edit value inline
- Mark modified props with `*` 
- Save button → root write sequence (backup first!)
- Reboot required banner after save

### 5.4 CPU Governor
```kotlin
data class CpuGovernorInfo(
    val currentGovernor: String,
    val availableGovernors: List<String>,
    val currentFreqMhz: Int,
    val minFreqMhz: Int,
    val maxFreqMhz: Int,
    val coreCount: Int
)
```
- Dropdown to select governor
- Apply to all cores via loop command
- Preset buttons: [Performans] [Dengeli] [Güç Tasarrufu]

### 5.5 System Dump
```bash
dumpsys meminfo
dumpsys cpuinfo  
dumpsys battery
dumpsys wifi
dumpsys package <name>
```
Show in scrollable text view with share/export option.

### 5.6 Kernel Info
```bash
uname -a        # kernel version
cat /proc/version
cat /proc/sys/kernel/hostname
```

---

# Phase 6 — Background Services

## BootReceiver
```kotlin
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Start MonitorService if enabled in DataStore
            // Schedule WorkManager tasks
        }
    }
}
```

## MonitorService (ForegroundService)
```kotlin
class MonitorService : Service() {
    // Runs every 5 seconds (configurable 1-30s in settings)
    // Collects: RAM, temperature, CPU freq
    // Posts updates via broadcast to UI
    // Shows critical notification if temp > 85°C or RAM > 95%
    
    // Notification channel: "gl_monitor"
    // Persistent notification: "GL Monitor çalışıyor — RAM: 2.1GB | 48°C"
    
    private fun monitorLoop() {
        CoroutineScope(Dispatchers.IO).launch {
            while (isRunning) {
                val ram = readRamInfo()
                val temp = readTemperature()
                broadcastUpdate(ram, temp)
                checkThresholds(ram, temp)
                delay(refreshIntervalMs)
            }
        }
    }
}
```

## WorkManager — Scheduled Optimize
```kotlin
class ScheduledOptimizeWorker(ctx: Context, params: WorkerParameters) 
    : CoroutineWorker(ctx, params) {
    
    override suspend fun doWork(): Result {
        return try {
            oneClickOptimize()
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "Scheduled optimize failed")
            Result.failure()
        }
    }
}

// Schedule: every night at 03:00 (Phase 10 feature, set up in Phase 6)
val nightOptimize = PeriodicWorkRequestBuilder<ScheduledOptimizeWorker>(24, TimeUnit.HOURS)
    .setInitialDelay(calculateDelayUntil3AM(), TimeUnit.MILLISECONDS)
    .setConstraints(Constraints.Builder()
        .setRequiresDeviceIdle(true)
        .build())
    .build()
WorkManager.getInstance(context).enqueueUniquePeriodicWork(
    "night_optimize",
    ExistingPeriodicWorkPolicy.KEEP,
    nightOptimize
)
```

## OverlayService (Float Widget — optional, Phase 6.4)
```kotlin
// Floating status widget — shows in corner of any app
// Toggle in Settings
// Shows: RAM bar + temperature
// Size: 120×60dp
// D-pad focusable when overlay is top window

val params = WindowManager.LayoutParams(
    WindowManager.LayoutParams.WRAP_CONTENT,
    WindowManager.LayoutParams.WRAP_CONTENT,
    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
    PixelFormat.TRANSLUCENT
)
```
