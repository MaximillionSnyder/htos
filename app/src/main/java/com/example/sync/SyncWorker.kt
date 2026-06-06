package com.example.sync

import android.content.Context
import android.util.Log
import androidx.work.*
import com.example.data.AppDatabase
import com.example.data.SyncRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class SyncWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {

    companion object {
        private const val TAG = "SyncWorker"
        private const val WORK_NAME = "com.example.sync.SyncWorker"

        fun startPeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            // Run periodic sync every 3 hours for background auto sync
            val workRequest = PeriodicWorkRequestBuilder<SyncWorker>(3, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    10000L,
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
            Log.d(TAG, "Periodic sync background task scheduled successfully.")
        }

        fun stopPeriodicSync(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Log.d(TAG, "Periodic sync background task canceled.")
        }
    }

    override suspend fun doWork(): Result {
        val repository = SyncRepository(applicationContext)

        // Check if auto sync is active
        if (!repository.tokenManager.isAutoSyncEnabled) {
            Log.d(TAG, "Auto sync is disabled by user. Exiting task.")
            return Result.success()
        }

        // Verify connected status
        if (!repository.tokenManager.isHuaweiConnected || !repository.tokenManager.isStravaConnected) {
            Log.w(TAG, "Required services are not connected. Exiting task.")
            return Result.success()
        }

        Log.d(TAG, "Starting automatic background synchronization...")

        try {
            // 1. Fetch latest workouts from Huawei Health (7 days window)
            val fetchResult = repository.fetchHuaweiWorkouts(7)
            if (fetchResult.isFailure) {
                Log.e(TAG, "Autosync error: failed to fetch Huawei records", fetchResult.exceptionOrNull())
            }

            // 2. Load all pending local workouts and sync them sequence-by-sequence
            val db = AppDatabase.getDatabase(applicationContext)
            val pendingList = db.activityRecordDao().getPendingRecordsFlow().first()

            Log.d(TAG, "Found ${pendingList.size} pending activity records to auto-sync.")

            var syncSucceededCount = 0
            var syncFailedCount = 0
            var lastSuccessName = ""
            var lastFailName = ""
            var lastFailError = ""

            for (record in pendingList) {
                val syncResult = repository.syncToStrava(record.id)
                if (syncResult.isSuccess) {
                    syncSucceededCount++
                    lastSuccessName = record.name
                } else {
                    syncFailedCount++
                    lastFailName = record.name
                    lastFailError = syncResult.exceptionOrNull()?.localizedMessage ?: "Error de red o expiración"
                    Log.e(TAG, "Autosync failed to sync item ${record.id} to Strava", syncResult.exceptionOrNull())
                }
            }

            Log.d(TAG, "Autosync complete. Successfully synced $syncSucceededCount activity records.")

            // Send notification status updates based on the outcome
            if (syncSucceededCount > 0 && syncFailedCount == 0) {
                if (syncSucceededCount == 1) {
                    NotificationHelper.showSuccessNotification(applicationContext, lastSuccessName)
                } else {
                    NotificationHelper.showBatchSuccessNotification(applicationContext, syncSucceededCount)
                }
            } else if (syncFailedCount > 0) {
                if (syncSucceededCount == 0 && syncFailedCount == 1) {
                    NotificationHelper.showFailureNotification(applicationContext, lastFailName, lastFailError)
                } else {
                    NotificationHelper.showBatchFailureNotification(applicationContext, syncSucceededCount, syncFailedCount)
                }
            }

            return Result.success()

        } catch (e: Exception) {
            Log.e(TAG, "Critical exception in autosync worker execution loop", e)
            return Result.retry()
        }
    }
}
