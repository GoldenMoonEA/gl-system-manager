package com.globelink.sysmanager.services

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.globelink.sysmanager.MainActivity
import com.globelink.sysmanager.data.system.SystemInfoReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber

class MonitorService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var systemInfoReader: SystemInfoReader
    private var isRunning = false
    private var refreshIntervalMs = 5_000L

    private var lastCriticalTempAlert = 0L
    private var lastCriticalRamAlert = 0L
    private val ALERT_COOLDOWN_MS = 60_000L

    override fun onCreate() {
        super.onCreate()
        systemInfoReader = SystemInfoReader(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (isRunning) return START_STICKY
        startForeground(NOTIFICATION_ID, buildNotification("RAM: — | —°C"))
        isRunning = true
        monitorLoop()
        Timber.d("MonitorService started")
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isRunning = false
        scope.cancel()
        Timber.d("MonitorService stopped")
        super.onDestroy()
    }

    private fun monitorLoop() {
        scope.launch {
            while (isRunning) {
                try {
                    val ram = systemInfoReader.getRamInfo()
                    val thermal = systemInfoReader.getThermalInfo()
                    val temp = thermal.dominantTemp
                    val ramPct = (ram.usedPercent * 100).toInt()

                    val notifText = "RAM: ${ram.usedMb}MB (%${ramPct}) | ${temp.toInt()}°C"
                    updateNotification(notifText)

                    val broadcast = Intent(ACTION_UPDATE).apply {
                        putExtra(EXTRA_RAM_MB, ram.usedMb)
                        putExtra(EXTRA_RAM_PCT, ramPct)
                        putExtra(EXTRA_TEMP, temp)
                    }
                    sendBroadcast(broadcast)

                    val now = System.currentTimeMillis()
                    if (temp > 85f && now - lastCriticalTempAlert > ALERT_COOLDOWN_MS) {
                        sendAlert("Kritik Sıcaklık!", "Cihaz aşırı ısınıyor: ${temp.toInt()}°C")
                        lastCriticalTempAlert = now
                    }
                    if (ramPct > 95 && now - lastCriticalRamAlert > ALERT_COOLDOWN_MS) {
                        sendAlert("RAM Kritik!", "RAM kullanımı %${ramPct} seviyesinde")
                        lastCriticalRamAlert = now
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Monitor loop error")
                }
                delay(refreshIntervalMs)
            }
        }
    }

    private fun updateNotification(text: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, MonitorService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("GL Monitor çalışıyor")
            .setContentText(text)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Durdur", stopIntent)
            .setOngoing(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun sendAlert(title: String, message: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(this, CHANNEL_ALERTS_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ALERT_ID, notif)
        Timber.w("Critical alert: $title — $message")
    }

    companion object {
        const val CHANNEL_ID = "gl_monitor"
        const val CHANNEL_ALERTS_ID = "gl_alerts"
        const val NOTIFICATION_ID = 1001
        const val NOTIFICATION_ALERT_ID = 1002
        const val ACTION_UPDATE = "com.globelink.sysmanager.MONITOR_UPDATE"
        const val ACTION_STOP = "com.globelink.sysmanager.MONITOR_STOP"
        const val EXTRA_RAM_MB = "ram_mb"
        const val EXTRA_RAM_PCT = "ram_pct"
        const val EXTRA_TEMP = "temp"

        fun start(context: Context) {
            val intent = Intent(context, MonitorService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MonitorService::class.java))
        }
    }
}
