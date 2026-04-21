package com.globelink.sysmanager.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import com.globelink.sysmanager.domain.model.AppProcessInfo
import com.globelink.sysmanager.domain.model.RamInfo
import com.globelink.sysmanager.domain.model.ThermalInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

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
}
