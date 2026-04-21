package com.globelink.sysmanager.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import com.globelink.sysmanager.data.root.RootExecutor
import com.globelink.sysmanager.data.root.isSuccess
import com.globelink.sysmanager.domain.model.AppFilter
import com.globelink.sysmanager.domain.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

class AppRepository(
    private val context: Context,
    private val rootExecutor: RootExecutor
) {

    suspend fun getInstalledApps(filter: AppFilter): List<AppInfo> = withContext(Dispatchers.IO) {
        try {
            val pm = context.packageManager
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
                .filter { app ->
                    when (filter) {
                        AppFilter.USER -> (app.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                        AppFilter.SYSTEM -> (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        AppFilter.DISABLED -> !app.enabled
                        AppFilter.ALL -> true
                    }
                }
                .map { app ->
                    AppInfo(
                        packageName = app.packageName,
                        label = pm.getApplicationLabel(app).toString(),
                        sizeBytes = getAppSize(app.packageName),
                        icon = try { pm.getApplicationIcon(app) } catch (e: Exception) { null },
                        isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        isEnabled = app.enabled,
                        sourceDir = app.sourceDir ?: ""
                    )
                }
                .sortedBy { it.label.lowercase() }
        } catch (e: Exception) {
            Timber.e(e, "Failed to get installed apps")
            emptyList()
        }
    }

    private fun getAppSize(packageName: String): Long {
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            File(appInfo.sourceDir).length()
        } catch (e: Exception) {
            0L
        }
    }

    suspend fun forceStop(packageName: String, isRooted: Boolean): Boolean {
        if (isRooted) {
            val result = rootExecutor.executeAsync("am force-stop $packageName")
            if (result.isSuccess) return true
        }
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            am.killBackgroundProcesses(packageName)
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun clearAppData(packageName: String, isRooted: Boolean): Boolean {
        if (isRooted) {
            val result = rootExecutor.executeAsync("pm clear $packageName")
            return result.isSuccess
        }
        return false
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    suspend fun disableApp(packageName: String, isRooted: Boolean): Boolean {
        if (!isRooted) return false
        val result = rootExecutor.executeAsync("pm disable $packageName")
        return result.isSuccess
    }

    suspend fun enableApp(packageName: String, isRooted: Boolean): Boolean {
        if (!isRooted) return false
        val result = rootExecutor.executeAsync("pm enable $packageName")
        return result.isSuccess
    }

    suspend fun exportApk(packageName: String, sourceDir: String, isRooted: Boolean): Boolean {
        if (!isRooted) return false
        val result = rootExecutor.executeAsync("cp $sourceDir /sdcard/${packageName}.apk")
        return result.isSuccess
    }
}
