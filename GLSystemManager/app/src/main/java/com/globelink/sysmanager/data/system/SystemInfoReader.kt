package com.globelink.sysmanager.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import android.os.SystemClock
import android.opengl.EGL14
import android.opengl.GLES20
import com.globelink.sysmanager.domain.model.AppProcessInfo
import com.topjohnwu.superuser.Shell
import com.globelink.sysmanager.domain.model.DeviceInfo
import com.globelink.sysmanager.domain.model.RamInfo
import com.globelink.sysmanager.domain.model.ThermalInfo
import com.globelink.sysmanager.util.FormatUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface

class SystemInfoReader(private val context: Context) {

    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    fun getRamInfo(): RamInfo {
        val mi = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(mi)
        return RamInfo(
            totalMb = mi.totalMem / 1_048_576L,
            availMb = mi.availMem / 1_048_576L,
            isLowMemory = mi.lowMemory
        )
    }

    suspend fun getThermalInfo(): ThermalInfo = withContext(Dispatchers.IO) {
        val zones = mutableMapOf<String, Float>()
        try {
            File("/sys/class/thermal").listFiles()?.forEach { zoneDir ->
                val typeFile = File(zoneDir, "type")
                val tempFile = File(zoneDir, "temp")
                if (typeFile.exists() && tempFile.exists()) {
                    val type = typeFile.readText().trim()
                    val tempMilliC = tempFile.readText().trim().toLongOrNull() ?: 0L
                    zones[type] = tempMilliC / 1000f
                }
            }
        } catch (e: Exception) {
            Timber.d("Thermal zones not accessible: ${e.message}")
        }
        val maxTemp = zones.values.maxOrNull() ?: 0f
        val batteryTemp = getBatteryTemp()
        ThermalInfo(zones = zones, maxTemp = maxTemp, batteryTemp = batteryTemp)
    }

    fun getBatteryTemp(): Float {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            temp / 10f
        } catch (e: Exception) {
            0f
        }
    }

    fun getBatteryLevel(): Int {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            (level * 100 / scale)
        } catch (e: Exception) {
            0
        }
    }

    fun getBatteryPlugged(): Boolean {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            plugged > 0
        } catch (e: Exception) {
            false
        }
    }

    fun getUptimeMs(): Long = SystemClock.elapsedRealtime()

    fun getRunningProcesses(): List<AppProcessInfo> {
        return try {
            val processes = activityManager.runningAppProcesses ?: return emptyList()
            val memInfoArray = activityManager.getProcessMemoryInfo(
                processes.map { it.pid }.toIntArray()
            )
            processes.mapIndexed { i, proc ->
                AppProcessInfo(
                    packageName = proc.processName,
                    pid = proc.pid,
                    importance = proc.importance,
                    memoryKb = memInfoArray.getOrNull(i)?.totalPss?.toLong() ?: 0L
                )
            }.sortedByDescending { it.memoryKb }
        } catch (e: Exception) {
            Timber.e(e, "Failed to get running processes")
            emptyList()
        }
    }

    suspend fun getDeviceInfo(): DeviceInfo = withContext(Dispatchers.IO) {
        val stat = try { StatFs("/data") } catch (e: Exception) { null }
        val totalBytes = stat?.let { it.blockCountLong * it.blockSizeLong } ?: 0L
        val freeBytes = stat?.let { it.availableBlocksLong * it.blockSizeLong } ?: 0L
        fun Long.toGb() = String.format("%.1f GB", this / 1_073_741_824.0)

        val metrics = context.resources.displayMetrics
        val abi = if (Build.SUPPORTED_ABIS.isNotEmpty()) Build.SUPPORTED_ABIS[0] else Build.CPU_ABI

        val mi = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(mi)

        val gpuInfo = getGpuInfo()
        val netInfo = getNetworkAddresses()

        DeviceInfo(
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE,
            apiLevel = Build.VERSION.SDK_INT,
            buildNumber = Build.DISPLAY,
            securityPatch = if (Build.VERSION.SDK_INT >= 23) Build.VERSION.SECURITY_PATCH else "—",
            bootloader = Build.BOOTLOADER,
            fingerprint = Build.FINGERPRINT.takeLast(60),
            cpuAbi = abi,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            cpuModel = getCpuModel(),
            cpuMaxFreq = getCpuMaxFreq(),
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            totalStorageGb = totalBytes.toGb(),
            freeStorageGb = freeBytes.toGb(),
            ramTotalMb = mi.totalMem / 1_048_576L,
            ramUsedMb = (mi.totalMem - mi.availMem) / 1_048_576L,
            ramFreeMb = mi.availMem / 1_048_576L,
            resolutionWidth = metrics.widthPixels,
            resolutionHeight = metrics.heightPixels,
            displayDensityDpi = metrics.densityDpi,
            kernelVersion = getKernelVersion(),
            gpuRenderer = gpuInfo.first,
            gpuVendor = gpuInfo.second,
            selinuxStatus = getSelinuxStatus(),
            isRooted = false,
            uptimeFormatted = FormatUtil.formatUptime(SystemClock.elapsedRealtime()),
            totalAppCount = getTotalAppCount(),
            wifiIp = netInfo.first,
            ethernetIp = netInfo.second,
            macAddress = netInfo.third
        )
    }

    private fun getKernelVersion(): String {
        return try {
            File("/proc/version").readText().trim().substringBefore(" (").trim()
        } catch (e: Exception) {
            Build.VERSION.INCREMENTAL
        }
    }

    private fun getCpuModel(): String {
        return try {
            File("/proc/cpuinfo").readLines().firstOrNull { line ->
                line.startsWith("Hardware", ignoreCase = true) ||
                line.startsWith("model name", ignoreCase = true)
            }?.substringAfter(":")?.trim() ?: Build.HARDWARE
        } catch (e: Exception) {
            Build.HARDWARE
        }
    }

    private fun getCpuMaxFreq(): String {
        return try {
            val freqKhz = File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
                .readText().trim().toLongOrNull() ?: return "Bilinmiyor"
            String.format("%.2f GHz", freqKhz / 1_000_000.0)
        } catch (e: Exception) {
            "Bilinmiyor"
        }
    }

    private fun getGpuInfo(): Pair<String, String> {
        return try {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) return "Bilinmiyor" to "Bilinmiyor"

            val ver = IntArray(2)
            if (!EGL14.eglInitialize(display, ver, 0, ver, 1)) return "Bilinmiyor" to "Bilinmiyor"

            val attribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<android.opengl.EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] == 0) {
                EGL14.eglTerminate(display)
                return "Bilinmiyor" to "Bilinmiyor"
            }

            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val ctx = EGL14.eglCreateContext(display, configs[0]!!, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (ctx == EGL14.EGL_NO_CONTEXT) {
                EGL14.eglTerminate(display)
                return "Bilinmiyor" to "Bilinmiyor"
            }

            val surfAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
            val surface = EGL14.eglCreatePbufferSurface(display, configs[0]!!, surfAttribs, 0)
            if (surface == EGL14.EGL_NO_SURFACE) {
                EGL14.eglDestroyContext(display, ctx)
                EGL14.eglTerminate(display)
                return "Bilinmiyor" to "Bilinmiyor"
            }

            if (!EGL14.eglMakeCurrent(display, surface, surface, ctx)) {
                EGL14.eglDestroySurface(display, surface)
                EGL14.eglDestroyContext(display, ctx)
                EGL14.eglTerminate(display)
                return "Bilinmiyor" to "Bilinmiyor"
            }

            val renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "Bilinmiyor"
            val vendor = GLES20.glGetString(GLES20.GL_VENDOR) ?: "Bilinmiyor"

            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, surface)
            EGL14.eglDestroyContext(display, ctx)
            EGL14.eglTerminate(display)

            renderer to vendor
        } catch (e: Exception) {
            Timber.e(e, "GPU info failed")
            "Bilinmiyor" to "Bilinmiyor"
        }
    }

    private fun getSelinuxStatus(): String {
        // 1. sysfs
        try {
            return when (File("/sys/fs/selinux/enforce").readText().trim()) {
                "1" -> "Enforcing"
                "0" -> "Permissive"
                else -> "Bilinmiyor"
            }
        } catch (_: Exception) {}
        // 2. root shell
        try {
            val result = Shell.cmd("getenforce").exec()
            if (result.isSuccess) {
                return when (result.out.joinToString("").trim().lowercase()) {
                    "enforcing" -> "Enforcing"
                    "permissive" -> "Permissive"
                    "disabled" -> "Disabled"
                    else -> "Enforcing"
                }
            }
        } catch (_: Exception) {}
        // 3. Android default
        return "Enforcing"
    }

    private fun getNetworkAddresses(): Triple<String, String, String> {
        var wifiIp = "—"
        var ethernetIp = "—"
        var macAddr = "—"
        // IP addresses
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return Triple(wifiIp, ethernetIp, macAddr)
            while (ifaces.hasMoreElements()) {
                val ni = ifaces.nextElement()
                if (ni.isLoopback || !ni.isUp) continue
                val name = ni.name.lowercase()
                for (addr in ni.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        when {
                            name.startsWith("wlan") && wifiIp == "—" -> wifiIp = ip
                            name.startsWith("eth") && ethernetIp == "—" -> ethernetIp = ip
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "getNetworkAddresses IP failed")
        }
        // MAC: wlan0 preferred, eth0 fallback
        for (ifName in listOf("wlan0", "eth0")) {
            try {
                val mac = NetworkInterface.getByName(ifName)?.hardwareAddress
                if (mac != null && mac.isNotEmpty()) {
                    macAddr = mac.joinToString(":") { "%02X".format(it) }
                    break
                }
            } catch (_: Exception) {}
        }
        return Triple(wifiIp, ethernetIp, macAddr)
    }

    private fun getTotalAppCount(): Int {
        return try {
            context.packageManager.getInstalledApplications(0).size
        } catch (e: Exception) {
            0
        }
    }
}
