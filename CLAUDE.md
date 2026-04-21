# GL System Manager — Claude Code Project Brief

## Project Identity
**GL System Manager** is a premium Android TV system management application.  
Single APK, root + non-root hybrid, D-pad-only navigation, dark UI optimized for 10-foot viewing distance.  
Package: `com.globelink.sysmanager` | Min SDK: 21 | Target SDK: 34 | Language: Kotlin

---

## Architecture & Tech Stack

| Layer | Choice | Reason |
|---|---|---|
| UI | **Jetpack Compose for TV** (androidx.tv) | Modern, no Leanback legacy debt |
| Architecture | **MVVM + Repository** | Testable, lifecycle-aware |
| Async | **Kotlin Coroutines + Flow** | Structured concurrency for root cmds |
| Root execution | **libsu** (`com.github.topjohnwu.libsu`) | Industry standard, NOT ProcessBuilder |
| Database | **Room** | App usage stats, action history |
| Preferences | **DataStore** | Replace SharedPreferences |
| Background | **WorkManager** | Scheduled optimize tasks |
| Logging | **Timber** | Debug verbose / release error-only |
| DI | **Manual** (Hilt optional Phase 8+) | Keep it simple early |

> **NEVER** use `ProcessBuilder` + `su` directly. Always use `libsu` Shell API.  
> **NEVER** use `RootBeer` for root command execution — it is detection-only.

---

## Project File Structure

```
GLSystemManager/
├── CLAUDE.md                          ← This file
├── docs/
│   ├── phase-specs/
│   │   ├── phase1-core.md
│   │   ├── phase2-ui.md
│   │   ├── phase3-features.md
│   │   ├── phase4-advanced.md
│   │   ├── phase5-devtools.md
│   │   └── phase6-services.md
│   ├── design-system.md
│   ├── root-commands-reference.md
│   └── tv-navigation-rules.md
├── app/
│   ├── src/main/
│   │   ├── java/com/globelink/sysmanager/
│   │   │   ├── MainActivity.kt
│   │   │   ├── ui/
│   │   │   │   ├── theme/           ← GlTheme, Colors, Typography
│   │   │   │   ├── screens/         ← MainScreen, SettingsScreen, DevScreen
│   │   │   │   ├── components/      ← GlButton, GlCard, GlDialog, GlHeader
│   │   │   │   └── dialogs/         ← ConfirmDialog, DetailDialog, ProgressDialog
│   │   │   ├── domain/
│   │   │   │   ├── model/           ← RamInfo, ThermalInfo, AppInfo, BatteryInfo
│   │   │   │   └── usecase/         ← CleanRamUseCase, GetThermalUseCase, etc.
│   │   │   ├── data/
│   │   │   │   ├── repository/      ← SystemRepository, AppRepository
│   │   │   │   ├── root/            ← RootExecutor, RootCommands (libsu)
│   │   │   │   ├── system/          ← SystemInfoReader (no-root APIs)
│   │   │   │   └── local/           ← Room DB, DAO, entities
│   │   │   ├── services/
│   │   │   │   ├── MonitorService.kt
│   │   │   │   ├── AccessibilityPowerService.kt
│   │   │   │   └── OverlayService.kt
│   │   │   ├── workers/
│   │   │   │   └── ScheduledOptimizeWorker.kt
│   │   │   ├── receivers/
│   │   │   │   └── BootReceiver.kt
│   │   │   └── util/
│   │   │       ├── RootDetector.kt
│   │   │       ├── FormatUtil.kt    ← MB/GB, Turkish number format
│   │   │       └── SoundUtil.kt
│   │   ├── res/
│   │   │   ├── values/colors.xml    ← GL color palette
│   │   │   ├── values/strings.xml   ← TR + EN
│   │   │   ├── raw/                 ← focus.ogg, click.ogg
│   │   │   └── xml/
│   │   │       ├── accessibility_service_config.xml
│   │   │       └── backup_rules.xml
│   │   └── AndroidManifest.xml
│   ├── build.gradle
│   └── proguard-rules.pro
├── build.gradle
└── settings.gradle
```

**When adding files, always match this structure. Never create files outside these directories.**

---

## Design System — MANDATORY

Read `docs/design-system.md` before writing any UI code.  
Summary of non-negotiable rules:

### Color Palette
```kotlin
// Background hierarchy (OLED-safe)
Background      = #0A0A0A   // root canvas
Surface         = #141414   // cards, dialogs
SurfaceVariant  = #1E1E1E   // elevated surfaces

// Accent (Globelink brand)
GlBlue          = #2979FF   // primary action
GlBlueLight     = #448AFF   // focus glow
GlBlueDark      = #1565C0   // pressed

// Semantic
Success         = #00E676   // green — operation OK
Warning         = #FFD740   // amber — attention
Danger          = #FF1744   // red — destructive / critical
TextPrimary     = #FFFFFF
TextSecondary   = #9E9E9E
```

### Typography
- Header: **Montserrat Bold** (downloaded, not system font)
- Body: **Inter Regular / Medium**
- Mono (terminal): **JetBrains Mono**

### Focus & Navigation Rules
- Focused element: `scale(1.08)` + `2dp GlBlue border` + `8dp blue glow shadow`
- Focus change: `150ms EaseInOut` animation
- Sound: `focus.ogg` on focus change, `click.ogg` on select
- **NO mouse/touch targets** — every interactive element must be D-pad reachable
- Tab order must be explicit via `focusProperties` in Compose
- Back button always exits dialog before exiting screen before exiting app

### Button Component (`GlButton`)
```
State: Normal  → gradient(#1E1E1E → #2A2A2A), no border
State: Focused → gradient(#1A237E → #283593), 2dp blue border, glow
State: Active  → scale(0.96), GlBlue fill
State: Error   → Danger color flash (300ms), shake animation
State: Loading → circular progress replace icon, disabled
```

---

## Root Execution — MANDATORY PATTERN

**Always use this pattern. Never deviate.**

```kotlin
// RootExecutor.kt — the ONLY way to run root commands
class RootExecutor {
    
    fun execute(command: String, timeoutSec: Long = 5): RootResult {
        return try {
            val result = Shell.cmd(command).exec()
            if (result.isSuccess) {
                RootResult.Success(result.out.joinToString("\n"))
            } else {
                RootResult.Failure(result.err.joinToString("\n"))
            }
        } catch (e: Exception) {
            RootResult.Failure(e.message ?: "Unknown error")
        }
    }
    
    suspend fun executeAsync(command: String): RootResult = 
        withContext(Dispatchers.IO) { execute(command) }
}

sealed class RootResult {
    data class Success(val output: String) : RootResult()
    data class Failure(val error: String) : RootResult()
}
```

**Every root operation MUST:**
1. Run on `Dispatchers.IO`
2. Have 5-second timeout (use coroutine `withTimeout`)
3. Have a rootless fallback
4. Never show raw error output to user — translate to human-readable Turkish/English
5. Log command + result via Timber (debug builds only)

---

## Rootless Fallback — MANDATORY

Every feature must work without root (degraded but functional):

| Feature | Root | Rootless Fallback |
|---|---|---|
| RAM clean | `echo 3 > /proc/sys/vm/drop_caches` | `ActivityManager.killBackgroundProcesses()` |
| Cache clean | `/data/cache` rm | `StorageManager.allocateBytes()` |
| Reboot | `reboot` shell | `PowerManager.reboot()` (requires permission) |
| Temperature | `/sys/class/thermal/thermal_zone*/temp` | `BatteryManager.EXTRA_TEMPERATURE` |
| CPU info | `/proc/cpuinfo` | `Build.*` constants |
| Power menu | Shell GLOBAL_ACTION | `AccessibilityService.performGlobalAction()` |

---

## Phase Execution Rules

**Claude must follow these rules for every phase:**

1. **Read the phase spec first**: `docs/phase-specs/phase{N}-*.md` before writing any code
2. **One phase = one git commit**: `git commit -m "feat: Phase {N} — {description}"`
3. **Build must pass before proceeding**: Run `./gradlew assembleDebug` after each phase
4. **No placeholder code**: Every button must do something — no `TODO()` in deliverables
5. **Test on emulator**: After Phase 1, test with Android TV emulator API 34

---

## Phase Overview

| Phase | Goal | Deliverable |
|---|---|---|
| **1** | Project scaffold + RootDetector + empty grid UI | APK boots, detects root, shows button grid |
| **2** | Full TV UI design system | Glow buttons, focus sounds, animations, header |
| **3** | Core 6 buttons fully functional | RAM/Cache/Restart/RAM Info/Temp/Power |
| **4** | 4 advanced tools | App Manager, Battery Optimizer, Network Tools, One-Click |
| **5** | Hidden dev panel (5× UP) | Terminal, Logcat, build.prop editor, CPU governor |
| **6** | Background services | BootReceiver, MonitorService, Accessibility, WorkManager |
| **7** | Logging + Room DB | Action log, crash report, log viewer screen |
| **8** | Performance pass | Coroutines audit, <1s startup, APK <10MB, ProGuard |
| **9** | Settings screen | Language, sound, auto-refresh, notifications, theme |
| **10** | Ultimate features | Game Mode, Movie Mode, Key combos, Schedule optimize |

---

## Key Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Install to connected TV / emulator
./gradlew installDebug

# Run lint
./gradlew lint

# Clean build
./gradlew clean assembleDebug

# ADB install manually (if needed)
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Logcat filtered
adb logcat -s GLSysManager:V
```

---

## Code Quality Rules

- All new files: **Kotlin only** (no Java)
- Compose functions: named with `Gl` prefix for custom components (`GlButton`, `GlCard`)
- ViewModels: one per screen, suffix `ViewModel` (`MainViewModel`, `AppManagerViewModel`)
- Repository functions: return `Flow<Result<T>>` or `suspend fun` returning `Result<T>`
- Strings: **never hardcode** — always `stringResource()` or `strings.xml`
- Numbers displayed to user: use `FormatUtil.formatBytes()` (Turkish: comma decimal)
- Coroutines scope: use `viewModelScope` in VM, `lifecycleScope` in Activity
- Never block main thread — all I/O on `Dispatchers.IO`

---

## What Claude Gets Wrong — Fix These

- ❌ Using `ProcessBuilder("su")` — use `Shell.cmd()` from libsu
- ❌ Using `RootBeer` for executing root — it's detection only
- ❌ `focusable = true` without explicit D-pad order — always set `focusProperties`
- ❌ Hardcoded English strings — always add to `strings.xml` with TR/EN
- ❌ `Thread.sleep()` on main thread — always `delay()` in coroutine
- ❌ Catching generic `Exception` without logging — always `Timber.e(e)`
- ❌ Using `Leanback` components mixed with Compose — pick one, we use Compose for TV
- ❌ `build.prop` editor without root check — gate ALL destructive operations

---

## Reference Docs (Read On Demand)

When working on specific areas, read these before coding:

- **UI work** → `docs/design-system.md`
- **Root commands** → `docs/root-commands-reference.md`  
- **TV navigation** → `docs/tv-navigation-rules.md`
- **Phase details** → `docs/phase-specs/phase{N}-*.md`

---

## Distribution Note

This app is distributed via **APK sideload and XDA** — NOT Google Play Store.  
Root-level operations (drop_caches, reboot, build.prop) violate Play Store policy.  
Do NOT add Play Store metadata, in-app billing, or SafetyNet/Play Integrity checks.

---

*Last updated: 2025 | Maintainer: EA / Globelink*
