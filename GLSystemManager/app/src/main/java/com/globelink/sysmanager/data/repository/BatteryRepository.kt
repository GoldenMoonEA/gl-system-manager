package com.globelink.sysmanager.data.repository

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.Settings
import com.globelink.sysmanager.data.root.RootExecutor
import com.globelink.sysmanager.data.root.isSuccess
import com.globelink.sysmanager.domain.model.BatteryInfo
import timber.log.Timber

class BatteryRepository(
    private val context: Context,
    private val rootExecutor: RootExecutor
) {

    fun getBatteryInfo(): BatteryInfo {
        return try {
            val bm = context.getSystemService(BatteryManager::class.java)
            val pm = context.getSystemService(PowerManager::class.java)
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

            val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val hasBattery = level >= 0

            val status = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS)
            val currentNow = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            val chargeCounter = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
            val tempRaw = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

            BatteryInfo(
                hasBattery = hasBattery && level > 0,
                level = level.coerceAtLeast(0),
                status = status,
                currentNowMa = (currentNow / 1000),
                chargeCounterMah = (chargeCounter / 1000),
                temperatureCelsius = tempRaw / 10f,
                isPowerSaveMode = pm.isPowerSaveMode,
                isDozing = pm.isDeviceIdleMode,
                voltage = voltage
            )
        } catch (e: Exception) {
            Timber.e(e, "Failed to get battery info")
            BatteryInfo(false, 0, 0, 0, 0, 0f, false, false, 0)
        }
    }

    suspend fun setPowerSave(enable: Boolean, isRooted: Boolean): Boolean {
        if (isRooted) {
            val value = if (enable) "1" else "0"
            val result = rootExecutor.executeAsync("settings put global low_power $value")
            if (result.isSuccess) return true
        }
        return false
    }

    fun requestIgnoreBatteryOptimizations() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Timber.e(e, "Failed to open battery optimization settings")
        }
    }

    fun openBatterySettings() {
        try {
            val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Timber.e(e, "Failed to open battery settings")
        }
    }

    fun getBatteryStatusText(status: Int): String = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Şarj Oluyor"
        BatteryManager.BATTERY_STATUS_FULL -> "Dolu"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Deşarj Oluyor"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Şarj Olmuyor"
        else -> "Bilinmiyor"
    }
}
