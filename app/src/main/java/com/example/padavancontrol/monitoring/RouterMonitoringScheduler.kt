package com.example.padavancontrol.monitoring

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.padavancontrol.data.MonitoringPreferences
import java.util.concurrent.TimeUnit

/**
 * Owns the unique periodic monitoring job. Keeping scheduling in one place
 * makes toggling monitoring and changing its interval take effect immediately
 * instead of waiting for the next app start or the old 15-minute period.
 */
object RouterMonitoringScheduler {

    const val WORK_NAME = "PadavanRouterMonitor"

    // Periodic work cannot run more often than every 15 minutes.
    private const val MIN_INTERVAL_MINUTES = 15L

    fun apply(context: Context, preferences: MonitoringPreferences) {
        if (!preferences.monitoringEnabled) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            return
        }

        val interval = preferences.monitorIntervalMinutes
            .toLong()
            .coerceAtLeast(MIN_INTERVAL_MINUTES)

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<RouterMonitorWorker>(interval, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
