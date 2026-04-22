package com.globelink.sysmanager

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import com.globelink.sysmanager.util.GlStrings
import com.globelink.sysmanager.util.LocaleHelper
import java.util.Locale
import com.globelink.sysmanager.data.local.GlDatabase
import com.globelink.sysmanager.services.MonitorService
import com.globelink.sysmanager.util.ActionLogger
import timber.log.Timber

class GlApplication : Application() {

    override fun attachBaseContext(base: Context) {
        val lang = base.getSharedPreferences("gl_prefs", Context.MODE_PRIVATE)
            .getString("language", "tr") ?: "tr"
        android.util.Log.e("GL_LOCALE", "App attachBaseContext lang=$lang")
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration()
        config.setLocale(locale)
        super.attachBaseContext(base.createConfigurationContext(config))
    }


    lateinit var actionLogger: ActionLogger
        private set

    override fun onCreate() {
        super.onCreate()

        val isDebug = applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0

        if (isDebug) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(ReleaseTree())
        }

        GlStrings.setLang(LocaleHelper.read(this))

        val db = GlDatabase.getInstance(this)
        actionLogger = ActionLogger(db.actionLogDao())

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
