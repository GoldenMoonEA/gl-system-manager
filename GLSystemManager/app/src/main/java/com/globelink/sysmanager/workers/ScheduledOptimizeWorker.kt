package com.globelink.sysmanager.workers

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.globelink.sysmanager.data.repository.SystemRepository
import com.globelink.sysmanager.data.root.RootExecutor
import com.globelink.sysmanager.data.system.SystemInfoReader
import com.globelink.sysmanager.util.RootDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ScheduledOptimizeWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        return try {
            Timber.d("ScheduledOptimizeWorker: başlatılıyor")
            val context = applicationContext
            val rootExecutor = RootExecutor()
            val systemInfoReader = SystemInfoReader(context)
            val repository = SystemRepository(context, rootExecutor, systemInfoReader)
            val isRooted = withContext(Dispatchers.IO) { RootDetector(context).isRooted() }

            repository.cleanRam(isRooted)
            repository.cleanCache(isRooted)
            if (isRooted) {
                rootExecutor.executeAsync("fstrim -v /data 2>/dev/null || true")
            }

            Timber.d("ScheduledOptimizeWorker: başarıyla tamamlandı")
            Result.success()
        } catch (e: Exception) {
            Timber.e(e, "ScheduledOptimizeWorker: hata")
            Result.failure()
        }
    }

    companion object {
        private const val WORK_NAME = "night_optimize"

        fun schedule(context: Context) {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 3)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (!after(now)) add(Calendar.DAY_OF_MONTH, 1)
            }
            val delayMs = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<ScheduledOptimizeWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresDeviceIdle(true)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            Timber.d("ScheduledOptimizeWorker: planlandı, gecikme=${delayMs / 1000}s")
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Timber.d("ScheduledOptimizeWorker: iptal edildi")
        }
    }
}
