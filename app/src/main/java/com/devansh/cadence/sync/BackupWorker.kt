package com.devansh.cadence.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.devansh.cadence.CadenceApplication
import com.devansh.cadence.data.LOCAL_OWNER_ID
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Nightly Drive backup.
 *
 * Runs daily at roughly midnight. WorkManager will not fire at an exact instant —
 * it batches work and respects Doze — so in practice this lands shortly after
 * midnight, and may be deferred while the device is in deep sleep. That's the
 * correct trade-off for a background backup; the manual button in Settings
 * covers the "I want it saved right now" case.
 */
class BackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? CadenceApplication ?: return Result.failure()

        // Nothing to back up for a signed-out user.
        if (app.sessionManager.ownerId.value == LOCAL_OWNER_ID) return Result.success()
        if (!GoogleConfig.isConfigured) return Result.success()

        // Reuse the consent already granted; this needs no UI once the user has
        // approved the drive.appdata scope once.
        val token = app.syncManager.silentAccessToken() ?: return Result.retry()

        return app.syncManager.push(token, automatic = true).fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() },
        )
    }

    companion object {
        private const val WORK_NAME = "cadence-nightly-backup"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(millisUntilNextMidnight(), TimeUnit.MILLISECONDS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                // KEEP so an app restart doesn't reset the schedule every launch.
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        private fun millisUntilNextMidnight(): Long {
            val now = Calendar.getInstance()
            val midnight = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return midnight.timeInMillis - now.timeInMillis
        }
    }
}
