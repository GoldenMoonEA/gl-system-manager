package com.globelink.sysmanager

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.globelink.sysmanager.services.MonitorService
import timber.log.Timber

class GlApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            Timber.plant(Timber.DebugTree())
        }
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        nm.createNotificationChannel(
            NotificationChannel(
                MonitorService.CHANNEL_ID,
                "GL Monitor Servisi",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Sistem izleme servisi bildirimleri"
                setShowBadge(false)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                MonitorService.CHANNEL_ALERTS_ID,
                "GL Kritik Uyarılar",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Kritik sıcaklık ve RAM uyarıları"
            }
        )
    }
}
