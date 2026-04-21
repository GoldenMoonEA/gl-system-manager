package com.globelink.sysmanager

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.StrictMode
import com.globelink.sysmanager.data.local.GlDatabase
import com.globelink.sysmanager.services.MonitorService
import com.globelink.sysmanager.util.ActionLogger
import timber.log.Timber

class GlApplication : Application() {

    lateinit var actionLogger: ActionLogger
        private set

    override fun onCreate() {
        super.onCreate()

        val isDebug = applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0

        if (isDebug) {
            Timber.plant(Timber.DebugTree())
            installStrictMode()
        } else {
            Timber.plant(ReleaseTree())
        }

        val db = GlDatabase.getInstance(this)
        actionLogger = ActionLogger(db.actionLogDao())

        createNotificationChannels()
    }

    private fun installStrictMode() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectAll()
                .penaltyLog()
                .build()
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedSqlLiteObjects()
                .detectLeakedClosableObjects()
                .detectActivityLeaks()
                .penaltyLog()
                .build()
        )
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

private class ReleaseTree : Timber.Tree() {
    override fun isLoggable(tag: String?, priority: Int) = priority >= android.util.Log.WARN

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (t != null) {
            android.util.Log.e(tag ?: "GL", message, t)
        } else {
            android.util.Log.println(priority, tag ?: "GL", message)
        }
    }
}
