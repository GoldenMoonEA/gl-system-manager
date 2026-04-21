package com.globelink.sysmanager.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.globelink.sysmanager.services.MonitorService
import com.globelink.sysmanager.workers.ScheduledOptimizeWorker
import timber.log.Timber

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Timber.d("Boot tamamlandı — servisler başlatılıyor")
            MonitorService.start(context)
            ScheduledOptimizeWorker.schedule(context)
        }
    }
}
