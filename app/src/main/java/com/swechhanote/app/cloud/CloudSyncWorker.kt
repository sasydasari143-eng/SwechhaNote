package com.swechhanote.app.cloud

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.chittilekkalu.app.data.ChittiRepository
import com.chittilekkalu.app.data.EmiRepository
import com.chittilekkalu.app.notifications.ReminderScheduler as ChittiReminderScheduler
import com.swechhanote.app.data.SwechhaRepository
import com.swechhanote.app.expense.ExpenseRepository
import com.swechhanote.app.reminder.ReminderScheduler
import com.swechhanote.app.widget.WidgetUpdater
import java.util.concurrent.TimeUnit

class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val cloud = CloudSyncManager(applicationContext)
        if (!cloud.userState.value.isSignedIn) return Result.success()

        // 1. Notes Sync
        val cloudNotes = cloud.fetchAllCloudNotesOnce() ?: return Result.retry()
        val repo = SwechhaRepository(applicationContext)
        val localBefore = repo.loadNotesSync().associateBy { it.id }
        val settings = repo.loadSettings()

        if (settings.notificationsEnabled) {
            cloudNotes.forEach { remote ->
                val prev = localBefore[remote.id]
                val isFromOtherDevice = remote.updatedByDeviceId.isNotBlank() &&
                    remote.updatedByDeviceId != cloud.deviceId
                if (isFromOtherDevice && (prev == null || remote.updatedAtMillis > prev.updatedAtMillis)) {
                    ReminderScheduler.showCloudSyncNotification(applicationContext, remote)
                }
            }
        }
        repo.replaceAllFromCloud(cloudNotes)
        ReminderScheduler.syncAllReminders(applicationContext, cloudNotes)

        // 2. Chittis & EMIs Sync
        cloud.fetchAllChittisOnce()?.let { ChittiRepository(applicationContext).saveAll(it) }
        cloud.fetchAllEmisOnce()?.let { EmiRepository(applicationContext).saveAll(it) }
        ChittiReminderScheduler.rescheduleAll(applicationContext)

        // 3. Expenses Sync
        cloud.fetchAllExpensesOnce()?.let { ExpenseRepository(applicationContext).replaceAllFromCloud(it) }

        WidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "swechha_cloud_periodic_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}