# Root Commands Reference

All commands run via `Shell.cmd(command).exec()` from **libsu**.  
Always include rootless fallback. Always run on `Dispatchers.IO`. Always 5s timeout.

---

## RAM Operations

### Drop Caches (Root)
```bash
sync && echo 3 > /proc/sys/vm/drop_caches
```
- `sync` flushes filesystem buffers first (required)
- `echo 3` drops pagecache + dentries + inodes
- Returns: nothing (check success via `isSuccess`)

### Kill Background Apps (Root alternative)
```bash
am kill-all
```
- Kills all cached background processes
- Combine with drop_caches for maximum effect

### Rootless RAM Fallback
```kotlin
val am = context.getSystemService(ActivityManager::class.java)
am.killBackgroundProcesses(packageName) // requires KILL_BACKGROUND_PROCESSES permission
// For all apps, iterate getRunningAppProcesses()
```

### RAM Info Reading (No root needed)
```kotlin
val mi = ActivityManager.MemoryInfo()
activityManager.getMemoryInfo(mi)
val availMb = mi.availMem / 1048576L
val totalMb = mi.totalMem / 1048576L
val isLow = mi.lowMemory
```

---

## Cache Operations

### System Cache Drop (Root)
```bash
sync && echo 3 > /proc/sys/vm/drop_caches
```

### App Data Cache Clean (Root)
```bash
pm clear-cache-all 2>/dev/null || true
```
> Note: `pm clear-cache-all` is available API 26+. On older, must iterate per package.

### Per-App Cache (Root)
```bash
pm clear-cache <package.name>
```

### Rootless Cache
```kotlin
val sm = context.getSystemService(StorageManager::class.java)
val storageUuid = sm.getUuidForPath(context.cacheDir)
val allocatable = sm.getAllocatableBytes(storageUuid)
sm.allocateBytes(storageUuid, allocatable)
```

---

## Reboot Operations

### Full Reboot (Root)
```bash
reboot
```

### Recovery Reboot (Root)
```bash
reboot recovery
```

### Bootloader / Fastboot (Root)
```bash
reboot bootloader
```

### Rootless Reboot
```kotlin
// Requires android.permission.REBOOT in manifest (system/privileged only)
val pm = context.getSystemService(PowerManager::class.java)
pm.reboot(null)  // null = normal reboot
```
> On non-system apps without root: show "Root required for this operation" message.

---

## Temperature Reading

### Thermal Zone Read (Root/No-root, file access)
```bash
for zone in /sys/class/thermal/thermal_zone*/temp; do
  echo "$zone: $(cat $zone)"
done
```
Parse output to find CPU zone (usually `thermal_zone0` or named `cpu-thermal`).

### Kotlin File Read (May not need root)
```kotlin
fun readThermalZones(): Map<String, Float> {
    val result = mutableMapOf<String, Float>()
    File("/sys/class/thermal").listFiles()?.forEach { zoneDir ->
        val typeFile = File(zoneDir, "type")
        val tempFile = File(zoneDir, "temp")
        if (typeFile.exists() && tempFile.exists()) {
            val type = typeFile.readText().trim()
            val tempMilliC = tempFile.readText().trim().toLongOrNull() ?: 0L
            result[type] = tempMilliC / 1000f
        }
    }
    return result
}
```

### Battery Temperature Fallback
```kotlin
val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
val temp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
val tempCelsius = temp / 10f
```

---

## CPU Information

### CPU Info (No root)
```bash
cat /proc/cpuinfo
```
Parse in Kotlin: look for `processor`, `model name`, `cpu MHz`

### CPU Governor (Root)
```bash
# Read current governor
cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor

# Set performance mode
for cpu in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do
  echo performance > $cpu
done

# Set powersave
for cpu in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do
  echo powersave > $cpu
done
```

Available governors: `cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors`

### CPU Frequency (Root)
```bash
# Max frequency
cat /sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq

# Current frequency (all cores)
for f in /sys/devices/system/cpu/cpu*/cpufreq/scaling_cur_freq; do cat $f; done
```

---

## Storage / Filesystem

### Filesystem Trim (Root — IMPORTANT for flash longevity)
```bash
fstrim -v /data
fstrim -v /cache
fstrim -v /system
```

### Storage Info (No root)
```kotlin
val stat = StatFs(Environment.getDataDirectory().path)
val totalBytes = stat.blockCountLong * stat.blockSizeLong
val freeBytes = stat.availableBlocksLong * stat.blockSizeLong
```

---

## SELinux

### Read Status
```bash
getenforce
```
Returns: `Enforcing`, `Permissive`, or `Disabled`

### Toggle (Root)
```bash
setenforce 0   # Permissive
setenforce 1   # Enforcing
```
> ⚠️ Persistent across reboots requires build.prop or init.d script.

---

## Build.prop Editor

### Read All Props
```bash
getprop
```

### Read Specific Prop
```bash
getprop ro.product.model
```

### Set Prop (Root — runtime only, NOT persistent)
```bash
setprop persist.sys.usb.config mtp
```

### Persistent Edit (Root — modifies file)
```bash
# Backup first
cp /system/build.prop /system/build.prop.bak

# Remount system rw
mount -o remount,rw /system

# Use sed to replace/add
sed -i 's/^ro.sf.lcd_density=.*/ro.sf.lcd_density=240/' /system/build.prop

# Add new property
echo "persist.gl.custom=value" >> /system/build.prop

# Remount ro
mount -o remount,ro /system
```
> ⚠️ Always backup before editing. Corrupt build.prop = bootloop.

### Recommended Tweaks (Phase 10)
```bash
# Reduce VM heap aggressiveness
dalvik.vm.heapstartsize=16m
dalvik.vm.heaptargetutilization=0.75
dalvik.vm.heapgrowthlimit=192m

# WiFi scan throttle
wifi.supplicant_scan_interval=180

# Smooth scrolling
ro.min_pointer_dur=8
windowsmgr.max_events_per_sec=60
```

---

## Network Tools

### Ping (Kotlin, no root)
```kotlin
val runtime = Runtime.getRuntime()
val process = runtime.exec("ping -c 4 8.8.8.8")
val reader = BufferedReader(InputStreamReader(process.inputStream))
// parse output for avg latency
```

### Network Interfaces (Root for full, no-root for basic)
```bash
ip addr show          # all interfaces
ip route show         # routing table
cat /proc/net/dev     # traffic stats
```

### Hostname / DNS
```bash
getprop net.dns1      # primary DNS
getprop net.dns2      # secondary DNS
getprop dhcp.wlan0.ipaddress  # IP from DHCP
```

---

## Power Menu (AccessibilityService)

```kotlin
class GlAccessibilityService : AccessibilityService() {
    fun showPowerMenu() {
        performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
    }
    
    fun goHome() {
        performGlobalAction(GLOBAL_ACTION_HOME)
    }
    
    fun goBack() {
        performGlobalAction(GLOBAL_ACTION_BACK)
    }
}
```

Service config: `res/xml/accessibility_service_config.xml`  
```xml
<accessibility-service
    android:accessibilityEventTypes="typeAllMask"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagDefault"
    android:canPerformGestures="true"
    android:description="@string/accessibility_description"
    android:notificationTimeout="100"
    android:settingsActivity="com.globelink.sysmanager.ui.screens.SettingsScreen" />
```

---

## App Management

### List All Packages
```bash
pm list packages -f          # with APK path
pm list packages -3          # user-installed only
pm list packages -s          # system only
pm list packages -d          # disabled only
```

### Force Stop
```bash
am force-stop <package.name>
```

### Clear App Data
```bash
pm clear <package.name>
```

### Uninstall App
```bash
pm uninstall <package.name>          # user app
pm uninstall -k <package.name>       # keep data
pm uninstall --user 0 <package.name> # system app for current user
```

### Disable/Enable System App
```bash
pm disable <package.name>
pm enable <package.name>
```

---

## Logcat (Dev Panel)

### Capture Logcat
```bash
logcat -d -t 1000                    # last 1000 lines, dump and exit
logcat -d -t 500 *:E                 # errors only
logcat -d -t 200 -s GLSysManager:V  # app tag only
```

### Clear Logcat Buffer
```bash
logcat -c
```

---

## Error Codes → User Messages

```kotlin
fun translateRootError(rawError: String): String = when {
    rawError.contains("Permission denied") -> 
        if (isTurkish) "İzin reddedildi. Root erişimi gerekli."
        else "Permission denied. Root access required."
    rawError.contains("not found") ->
        if (isTurkish) "Komut bulunamadı."
        else "Command not found."
    rawError.contains("Read-only file system") ->
        if (isTurkish) "Sistem bölümü salt okunur modda."
        else "System partition is read-only."
    rawError.contains("timeout") ->
        if (isTurkish) "İşlem zaman aşımına uğradı (5s)."
        else "Operation timed out (5s)."
    else ->
        if (isTurkish) "İşlem başarısız oldu."
        else "Operation failed."
}
```
