package com.globelink.sysmanager.data.repository

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager
import android.os.storage.StorageManager
import com.globelink.sysmanager.data.root.RootExecutor
import com.globelink.sysmanager.data.root.RootResult
import com.globelink.sysmanager.data.root.isSuccess
import com.globelink.sysmanager.data.root.error
import com.globelink.sysmanager.data.system.SystemInfoReader
import com.globelink.sysmanager.domain.model.AppProcessInfo
import com.globelink.sysmanager.domain.model.RamInfo
import com.globelink.sysmanager.domain.model.ThermalInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

data class CleanResult(val success: Boolean, val freedMb: Long = 0L, val error: String = "")

class SystemRepository(
    private val context: Context,
    private val rootExecutor: RootExecutor,
    private val systemInfoReader: SystemInfoReader
) {

    fun getRamInfo(): RamInfo = systemInfoReader.getRamInfo()

    suspend fun getThermalInfo(): ThermalInfo = systemInfoReader.getThermalInfo()

    fun getBatteryLevel(): Int = systemInfoReader.getBatteryLevel()

    fun getBatteryPlugged(): Boolean = systemInfoReader.getBatteryPlugged()

    fun getUptimeMs(): Long = systemInfoReader.getUptimeMs()

    fun getRunningProcesses(): List<AppProcessInfo> = systemInfoReader.getRunningProcesses()

    suspend fun cleanRam(isRooted: Boolean): CleanResult = withContext(Dispatchers.IO) {
        val before = getRamInfo()
        if (isRooted) {
            val result = rootExecutor.executeAsync("sync && echo 3 > /proc/sys/vm/drop_caches && am kill-all")
            if (result.isSuccess) {
                val after = getRamInfo()
                val freed = after.availMb - before.availMb
                CleanResult(success = true, freedMb = maxOf(0L, freed))
            } else {
                rootlessFallbackCleanRam(before)
            }
        } else {
            rootlessFallbackCleanRam(before)
        }
    }

    private fun rootlessFallbackCleanRam(before: RamInfo): CleanResult {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val processes = am.runningAppProcesses ?: emptyList()
            processes.filter { it.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE }
                .forEach { proc ->
                    proc.pkgList?.forEach { pkg ->
                        try { am.killBackgroundProcesses(pkg) } catch (e: Exception) { }
                    }
                }
            val after = getRamInfo()
            val freed = after.availMb - before.availMb
            CleanResult(success = true, freedMb = maxOf(0L, freed))
        } catch (e: Exception) {
            Timber.e(e, "Rootless RAM clean failed")
            CleanResult(success = false, error = e.message ?: "")
        }
    }

    suspend fun cleanCache(isRooted: Boolean): CleanResult = withContext(Dispatchers.IO) {
        if (isRooted) {
            val result = rootExecutor.executeAsync("pm clear-cache-all 2>/dev/null || true && sync && echo 3 > /proc/sys/vm/drop_caches")
            if (result.isSuccess) {
                CleanResult(success = true, freedMb = 0L)
            } else {
                rootlessFallbackCleanCache()
            }
        } else {
            rootlessFallbackCleanCache()
        }
    }

    private fun rootlessFallbackCleanCache(): CleanResult {
        return try {
            val sm = context.getSystemService(StorageManager::class.java)
            val storageUuid = sm.getUuidForPath(context.cacheDir)
            val allocatable = sm.getAllocatableBytes(storageUuid)
            sm.allocateBytes(storageUuid, allocatable)
            CleanResult(success = true, freedMb = allocatable / 1_048_576L)
        } catch (e: Exception) {
            Timber.e(e, "Rootless cache clean failed")
            CleanResult(success = true, freedMb = 0L)
        }
    }

    suspend fun reboot(isRooted: Boolean): CleanResult = withContext(Dispatchers.IO) {
        if (isRooted) {
            val result = rootExecutor.executeAsync("reboot")
            if (result.isSuccess) CleanResult(success = true)
            else rootlessReboot()
        } else {
            rootlessReboot()
        }
    }

    private fun rootlessReboot(): CleanResult {
        return try {
            val pm = context.getSystemService(PowerManager::class.java)
            pm.reboot(null)
            CleanResult(success = true)
        } catch (e: Exception) {
            Timber.e(e, "Rootless reboot failed")
            CleanResult(success = false, error = e.message ?: "")
        }
    }
}
