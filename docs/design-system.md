# GL System Manager — Design System

## Philosophy
**10-foot UI.** User is 2-3 metre uzakta, elinde remote. Her şey okunabilir, odaklanılabilir, hızlı anlaşılır olmalı.  
Referans: Android TV Design Guidelines + Apple TV Human Interface (TV geneli prensipler).

---

## Grid Layout — Main Screen

```
┌─────────────────────────────────────────────────────────┐
│  [GL LOGO]  GL System Manager       RAM: 2.1/4GB  🌡48° │  ← Header (64dp height)
├─────────────────────────────────────────────────────────┤
│                                                         │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐             │
│  │  🧹 RAM  │  │ 🗑 CACHE │  │ 🔄 RESTART│             │
│  │  Temizle │  │  Temizle │  │           │             │
│  └──────────┘  └──────────┘  └──────────┘             │
│                                                         │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐             │
│  │ 📊 RAM   │  │ 🌡 SICAK │  │ ⚡ GÜÇ   │             │
│  │  Durumu  │  │  LIK     │  │  MENÜSÜ  │             │
│  └──────────┘  └──────────┘  └──────────┘             │
│                                                         │
├─────────────────────────────────────────────────────────┤
│  v1.0.0           Uptime: 2g 14s 33dk          🔋 87%  │  ← Footer (40dp height)
└─────────────────────────────────────────────────────────┘
```

**Phase 4+ grid expands to 2×5 (10 buttons).**

---

## Spacing Scale

```
xs  =  4dp
sm  =  8dp
md  = 16dp
lg  = 24dp
xl  = 32dp
xxl = 48dp
```

Buttons: internal padding `24dp horizontal × 20dp vertical`  
Grid gap: `16dp`  
Screen edge margin: `48dp left/right, 32dp top/bottom`

---

## Color Tokens (Full)

```xml
<!-- res/values/colors.xml -->
<color name="gl_background">#0A0A0A</color>
<color name="gl_surface">#141414</color>
<color name="gl_surface_variant">#1E1E1E</color>
<color name="gl_surface_elevated">#242424</color>

<color name="gl_blue">#2979FF</color>
<color name="gl_blue_light">#448AFF</color>
<color name="gl_blue_dark">#1565C0</color>
<color name="gl_blue_glow">#332979FF</color>  <!-- 20% alpha for shadow -->

<color name="gl_success">#00E676</color>
<color name="gl_success_dim">#1A00E676</color>
<color name="gl_warning">#FFD740</color>
<color name="gl_warning_dim">#1AFFD740</color>
<color name="gl_danger">#FF1744</color>
<color name="gl_danger_dim">#1AFF1744</color>

<color name="gl_text_primary">#FFFFFF</color>
<color name="gl_text_secondary">#9E9E9E</color>
<color name="gl_text_disabled">#424242</color>
<color name="gl_text_on_accent">#FFFFFF</color>

<color name="gl_divider">#1FFFFFFF</color>  <!-- 12% white -->
```

---

## Typography Scale

```kotlin
// ui/theme/GlTypography.kt
val GlTypography = Typography(
    // Screen title
    displayLarge = TextStyle(
        fontFamily = MontserratFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    // Section header
    headlineMedium = TextStyle(
        fontFamily = MontserratFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    // Button label
    titleMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp
    ),
    // Body / dialog text
    bodyLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    // Status bar / footer
    labelSmall = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        color = Color(0xFF9E9E9E)
    )
)
```

Font files go in `res/font/`:
- `montserrat_bold.ttf`
- `montserrat_semibold.ttf`
- `inter_regular.ttf`
- `inter_medium.ttf`
- `jetbrains_mono_regular.ttf` (terminal only)

---

## GlButton Spec (Compose)

```kotlin
@Composable
fun GlButton(
    title: String,
    subtitle: String = "",
    icon: ImageVector,
    onClick: () -> Unit,
    state: GlButtonState = GlButtonState.Normal,
    accentColor: Color = GlBlue,
    modifier: Modifier = Modifier
)

enum class GlButtonState { Normal, Loading, Success, Error }
```

### Visual States

| State | Background | Border | Icon | Text | Scale |
|---|---|---|---|---|---|
| Normal | `#1E1E1E` | none | `TextSecondary` | `TextSecondary` | 1.0 |
| Focused | `#1A237E→#283593` gradient | 2dp `GlBlue` | `White` | `White` | 1.08 |
| Pressed | `GlBlue` solid | none | `White` | `White` | 0.96 |
| Loading | `#1E1E1E` | none | CircularProgress | `TextSecondary` | 1.0 |
| Success | `#1A00E676` | 1dp `Success` | `Success` color | `TextPrimary` | 1.0 (pulse) |
| Error | `#1AFF1744` | 1dp `Danger` | shake anim | `Danger` | 1.0 |

### Animations
```kotlin
// Focus scale animation
val scale by animateFloatAsState(
    targetValue = if (focused) 1.08f else 1.0f,
    animationSpec = tween(durationMillis = 150, easing = EaseInOut)
)

// Glow shadow (focused only)
Modifier.shadow(
    elevation = if (focused) 12.dp else 0.dp,
    shape = RoundedCornerShape(12.dp),
    ambientColor = GlBlue.copy(alpha = 0.4f),
    spotColor = GlBlue.copy(alpha = 0.6f)
)
```

---

## Dialog System

### Confirm Dialog (destructive actions)
```
┌──────────────────────────────┐
│  ⚠️  Yeniden Başlat          │
│                              │
│  Cihaz 3 saniye içinde       │
│  yeniden başlayacak.         │
│                              │
│  [  İPTAL  ]  [  BAŞLAT  ]  │
└──────────────────────────────┘
```
- Countdown timer shown in confirm button label: `BAŞLAT (3)`
- ESC / Back = cancel
- Confirm button focused by default for destructive (user must explicitly move to cancel)

### Detail Dialog (info display)
```
┌──────────────────────────────────────────┐
│  📊 RAM Durumu                           │
│  ─────────────────────────────           │
│  Toplam:      3.8 GB                     │
│  Kullanılan:  2.1 GB  ████████░░  55%   │
│  Boş:         1.7 GB                     │
│  ─────────────────────────────           │
│  En çok RAM kullanan uygulamalar:        │
│  1. com.example.app      412 MB          │
│  2. com.another.app      287 MB          │
│  ─────────────────────────────           │
│                              [  KAPAT  ] │
└──────────────────────────────────────────┘
```

---

## Header Component

```kotlin
@Composable
fun GlHeader(
    rootStatus: RootStatus,  // ROOTED / NOT_ROOTED / CHECKING
    ramUsed: String,         // "2.1 GB"
    ramTotal: String,        // "4.0 GB"  
    temperature: String,     // "48°C"
    tempLevel: TempLevel     // NORMAL / WARM / HOT / CRITICAL
)
```

Temperature color rules:
- < 60°C → `Success`
- 60–75°C → `Warning`
- 75–85°C → `Danger` (blinking)
- > 85°C → `Danger` (fast blink + notification)

---

## Progress/Status Bar (Operations)

Full-width bar appears at bottom of screen during any operation:
```
[████████████░░░░░░░░░░] 60%  RAM temizleniyor...  
```
- Slides up from bottom with `300ms EaseOut`
- Slides down after completion with 1500ms delay
- Color: `GlBlue` fill, success turns `Success` green

---

## Sound Effects

All sounds are optional (DataStore preference `sound_enabled`).

| Event | File | Duration |
|---|---|---|
| D-pad focus change | `raw/focus.ogg` | ~30ms, very subtle |
| Button press | `raw/click.ogg` | ~50ms, tactile feel |
| Operation success | `raw/success.ogg` | ~200ms, positive chime |
| Operation error | `raw/error.ogg` | ~200ms, soft buzz |
| Critical warning | `raw/alert.ogg` | ~500ms, attention-getting |

Use `SoundPool`, not `MediaPlayer` (latency matters on TV).

---

## Responsive Breakpoints

| Resolution | Grid | Button size | Font scale |
|---|---|---|---|
| 1920×1080 (FHD) | 3×2 → 3×4 | 200×120dp | 1.0× |
| 1280×720 (HD) | 3×2 → 3×4 | 160×100dp | 0.9× |
| 3840×2160 (4K) | 3×2 → 3×4 | 240×140dp | 1.2× |

Use `WindowSizeClass` or screen width dp to select layout.

---

## Icon Guidelines

Use **Material Symbols Rounded** (variable font, filled style):
- RAM: `memory`
- Cache: `cleaning_services`
- Restart: `restart_alt`
- Temperature: `thermometer`
- Power: `power_settings_new`
- App Manager: `apps`
- Network: `wifi`
- Battery: `battery_charging_full`
- Dev Panel: `developer_mode`
- Settings: `settings`

Icon size in buttons: `32dp`  
Icon size in dialogs/header: `24dp`
