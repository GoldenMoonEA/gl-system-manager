package com.globelink.sysmanager.util

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import timber.log.Timber
import java.io.File

class RootDetector(private val context: Context) {

    suspend fun isRooted(): Boolean = coroutineScope {
        val dSuBinary      = async { checkSuBinary() }
        val dSuWhich       = async { checkSuWhich() }
        val dMagisk        = async { checkMagiskApp() }
        val dSuperSU       = async { checkSuperSUApp() }
        val dCanExec       = async { canExecuteSuCommand() }
        // ADB-root indicators — run in parallel but do NOT count as real root
        val dBuildTags     = async { checkBuildTags() }
        val dDangerousProps = async { checkDangerousProps() }
        val dRwPaths       = async { checkRWPaths() }

        val suBinary  = dSuBinary.await()
        val suWhich   = dSuWhich.await()
        val magisk    = dMagisk.await()
        val superSU   = dSuperSU.await()
        val canExec   = dCanExec.await()
        dBuildTags.await()
        dDangerousProps.await()
        dRwPaths.await()

        val result = suBinary || suWhich || magisk || superSU || canExec
        Timber.d("Root detection result: $result (su=$suBinary, which=$suWhich, magisk=$magisk, supersu=$superSU, exec=$canExec)")
        result
    }

    private fun checkSuBinary(): Boolean {
        val paths = arrayOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su",
            "/data/local/xbin/su", "/data/local/bin/su", "/data/local/su",
            "/system/sd/xbin/su", "/system/bin/failsafe/su", "/su/bin/su"
        )
        return paths.any { File(it).exists() }
    }

    private fun checkSuWhich(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("which", "su"))
            process.inputStream.bufferedReader().readLine()?.isNotEmpty() == true
        } catch (e: Exception) {
            false
        }
    }

    private fun checkMagiskApp(): Boolean {
        val packages = arrayOf(
            "com.topjohnwu.magisk",
            "io.github.huskydg.magisk",
            "com.fox2code.mmm"
        )
        return packages.any { isPackageInstalled(it) }
    }

    private fun checkSuperSUApp(): Boolean {
        val packages = arrayOf(
            "eu.chainfire.supersu",
            "com.noshufou.android.su",
            "com.koushikdutta.superuser",
            "com.zachspong.temprootremovejb",
            "com.ramdroid.appquarantine"
        )
        return packages.any { isPackageInstalled(it) }
    }

    private fun checkBuildTags(): Boolean {
        val buildTags = android.os.Build.TAGS ?: return false
        return buildTags.contains("test-keys")
    }

    private fun checkDangerousProps(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("getprop"))
            val output = process.inputStream.bufferedReader().readText()
            (output.contains("ro.debuggable=1") || output.contains("ro.secure=0"))
        } catch (e: Exception) {
            false
        }
    }

    private fun checkRWPaths(): Boolean {
        val paths = arrayOf("/system", "/system/bin", "/system/sbin", "/system/xbin",
            "/vendor/bin", "/sbin", "/etc")
        return paths.any {
            try {
                val file = File(it)
                file.exists() && file.canWrite()
            } catch (e: Exception) {
                false
            }
        }
    }

    private fun canExecuteSuCommand(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val output = process.inputStream.bufferedReader().readLine() ?: ""
            process.waitFor()
            output.contains("uid=0")
        } catch (e: Exception) {
            false
        }
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }
}
