# Phase 1 — Core Scaffold

## Goal
APK yüklenip çalışıyor, root tespiti yapıyor, 2×3 placeholder grid görünüyor.

## Deliverables
- [ ] `settings.gradle` + `build.gradle` (project + app level)
- [ ] `AndroidManifest.xml` (tüm izinler dahil)
- [ ] `MainActivity.kt` (Compose for TV entry point)
- [ ] `ui/theme/GlTheme.kt` (renkler, tipografi)
- [ ] `util/RootDetector.kt` (8 method)
- [ ] `ui/screens/MainScreen.kt` (boş 2×3 grid)
- [ ] `ui/components/GlButton.kt` (placeholder, state yok)
- [ ] Debug APK builds without error

## RootDetector — 8 Methods
```kotlin
class RootDetector(private val context: Context) {
    
    fun isRooted(): Boolean = checkSuBinary() 
        || checkSuWhich() 
        || checkMagiskApp() 
        || checkSuperSUApp() 
        || checkBuildTags() 
        || checkDangerousProps() 
        || checkRWPaths() 
        || canExecuteSuCommand()
    
    // 1. Check common su paths
    private fun checkSuBinary(): Boolean
    
    // 2. which su command
    private fun checkSuWhich(): Boolean
    
    // 3. Magisk package installed
    private fun checkMagiskApp(): Boolean
    
    // 4. SuperSU package installed
    private fun checkSuperSUApp(): Boolean
    
    // 5. ro.build.tags contains "test-keys"
    private fun checkBuildTags(): Boolean
    
    // 6. ro.debuggable = 1 or ro.secure = 0
    private fun checkDangerousProps(): Boolean
    
    // 7. /system remounted rw
    private fun checkRWPaths(): Boolean
    
    // 8. Try running "su -c id"
    private fun canExecuteSuCommand(): Boolean
}
```

## Required Permissions (AndroidManifest.xml)
```xml
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.KILL_BACKGROUND_PROCESSES" />
<uses-permission android:name="android.permission.REQUEST_DELETE_PACKAGES" />
<uses-permission android:name="android.permission.PACKAGE_USAGE_STATS" tools:ignore="ProtectedPermissions" />
<uses-permission android:name="android.permission.BATTERY_STATS" tools:ignore="ProtectedPermissions" />
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.VIBRATE" />
<uses-feature android:name="android.software.leanback" android:required="false" />
<uses-feature android:name="android.hardware.touchscreen" android:required="false" />
```

## Gradle Dependencies
```kotlin
// libsu
implementation("com.github.topjohnwu.libsu:core:5.2.2")
implementation("com.github.topjohnwu.libsu:service:5.2.2")

// Compose for TV
implementation("androidx.tv:tv-foundation:1.0.0")
implementation("androidx.tv:tv-material:1.0.0")

// Timber
implementation("com.jakewharton.timber:timber:5.0.1")

// DataStore
implementation("androidx.datastore:datastore-preferences:1.1.1")

// Room
implementation("androidx.room:room-runtime:2.6.1")
ksp("androidx.room:room-compiler:2.6.1")
implementation("androidx.room:room-ktx:2.6.1")

// WorkManager
implementation("androidx.work:work-runtime-ktx:2.9.0")

// Fonts (download via Google Fonts Gradle plugin or add TTF files manually)
```

## Acceptance Criteria
- `./gradlew assembleDebug` succeeds with 0 errors
- APK installs on Android TV emulator API 34
- Root status shown in UI (ROOTED / NOT ROOTED)
- 6 placeholder buttons visible, D-pad navigable
- No crashes on launch

---

# Phase 2 — UI/UX Design System

## Goal
Göze hitap eden, profesyonel TV arayüzü. Bütün animasyonlar, ses efektleri, responsive layout.

## Deliverables
- [ ] `GlButton.kt` — full state machine (Normal/Focused/Loading/Success/Error)
- [ ] `GlHeader.kt` — logo + RAM + temp indicator
- [ ] `GlFooter.kt` — version + uptime + battery
- [ ] `GlDialog.kt` — confirm + detail variants
- [ ] `GlProgressBar.kt` — operation status bar
- [ ] `SoundUtil.kt` — SoundPool wrapper
- [ ] `ui/theme/GlTheme.kt` — complete with Montserrat + Inter fonts
- [ ] Focus animation: scale 1.08 + glow
- [ ] D-pad tab order correct (left→right, top→bottom, wrap)
- [ ] Sound on focus change and click

## Key Implementation: Focus Glow
```kotlin
@Composable
fun GlButton(...) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.08f else 1.0f,
        tween(150))
    val glowAlpha by animateFloatAsState(if (focused) 0.6f else 0.0f,
        tween(150))
    
    Box(
        modifier = Modifier
            .scale(scale)
            .shadow(
                elevation = if (focused) 16.dp else 0.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = GlBlue.copy(alpha = glowAlpha * 0.4f),
                spotColor = GlBlue.copy(alpha = glowAlpha)
            )
            .onFocusChanged { state ->
                focused = state.isFocused
                if (state.isFocused) soundUtil.playFocus()
            }
            .focusable()
    )
}
```

## Acceptance Criteria
- Focused button glows blue, scale 1.08
- Sound plays on focus/click (can be toggled off)
- Header shows correct RAM% and temperature
- Footer shows uptime updating every second
- Dialogs openable/closable with D-pad
- No lag on button navigation (60fps)

---

# Phase 3 — Core 6 Buttons

## Goal
Her buton tam fonksiyonel, root+rootsuz fallback, hata yönetimi çalışıyor.

## Read before coding: `docs/root-commands-reference.md`

## Button 1: RAM Temizle

### Flow
1. User presses button → state = `Loading`
2. Read RAM before: `ActivityManager.MemoryInfo`
3. Root: `sync && echo 3 > /proc/sys/vm/drop_caches && am kill-all`
4. Rootless: iterate running processes, call `killBackgroundProcesses`
5. Read RAM after
6. state = `Success`, show snackbar: "✓ 847 MB temizlendi"
7. If error: state = `Error`, show translated error message

### ViewModel
```kotlin
class MainViewModel : ViewModel() {
    val ramCleanState: StateFlow<ButtonState>
    fun cleanRam() {
        viewModelScope.launch {
            _ramCleanState.value = ButtonState.Loading
            val before = systemRepository.getRamInfo()
            val result = withTimeout(5000) { 
                systemRepository.cleanRam() 
            }
            val after = systemRepository.getRamInfo()
            val freed = before.availMb - after.availMb
            _ramCleanState.value = if (result.isSuccess)
                ButtonState.Success("${freed} MB temizlendi")
            else
                ButtonState.Error(translateRootError(result.error))
        }
    }
}
```

## Button 2: Cache Temizle

### Flow
1. Root: `pm clear-cache-all` + `echo 3 > /proc/sys/vm/drop_caches`
2. Rootless: `StorageManager.allocateBytes()`
3. Count bytes freed
4. Success: "✓ 2.3 GB cache temizlendi"

## Button 3: Yeniden Başlat

### Flow
1. Show `ConfirmDialog`: "Cihaz yeniden başlayacak. Emin misiniz?"
2. Confirm button countdown: `BAŞLAT (3)` → `BAŞLAT (2)` → `BAŞLAT (1)` → reboot
3. Root: `reboot`
4. Rootless: `PowerManager.reboot(null)`
5. If neither works: "Root erişimi gerekli" toast

## Button 4: RAM Durumu

### Flow
1. Press → open `DetailDialog`
2. Show: Toplam / Kullanılan / Boş + progress bar
3. `activityManager.getRunningAppProcesses()` → sort by importance/memory
4. List top 5 RAM consumers
5. Color code: <50% green, 50-80% warning, >80% danger

## Button 5: Sıcaklık

### Flow
1. Press → open `DetailDialog`
2. Show all thermal zones in a list
3. Highlight the highest
4. `LineChart` (last 60 readings, updated every second)
5. If > 85°C: critical warning dialog + sound

### Data Collection
```kotlin
// In MonitorService — collect every 1 second
val thermalReadings = ArrayDeque<Float>(60) // ring buffer

fun addReading(temp: Float) {
    if (thermalReadings.size >= 60) thermalReadings.removeFirst()
    thermalReadings.addLast(temp)
}
```

## Button 6: Güç Menüsü

### Priority Order
1. Try `AccessibilityService.performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)`
2. If service not enabled → show "Erişilebilirlik servisi gerekli" + open settings
3. Fallback: custom dialog with [Kapat] [Yeniden Başlat] [Uyku] options

### Custom Power Dialog (Fallback)
```
┌──────────────────────┐
│   ⚡ Güç Seçenekleri │
│                      │
│  [😴 Uyku Modu     ] │
│  [🔄 Yeniden Başlat] │
│  [⏻  Kapat         ] │
│  [✕  İptal         ] │
└──────────────────────┘
```

## Acceptance Criteria
- All 6 buttons produce visible feedback (loading → result)
- Root operations confirmed working on rooted emulator
- Rootless fallback works on non-rooted emulator
- No crash on any button
- Translated error messages (Turkish)
- RAM clean shows MB freed
- Restart shows countdown
- Temperature dialog updates live
