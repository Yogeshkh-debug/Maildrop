package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MaildropApp
import com.example.data.SyncResult
import java.util.concurrent.TimeUnit

class InboxSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MaildropApp ?: return Result.success()
        val prefs = app.container.preferencesRepository.getSnapshot()
        if (!prefs.backgroundAlertsEnabled) return Result.success()

        val now = System.currentTimeMillis()
        val accounts = app.container.mailRepository.getAllAccounts()
            .filter { it.expiresAt == null || it.expiresAt > now }

        var encounteredError = false
        for (account in accounts) {
            when (val result = app.container.mailRepository.syncAccount(account)) {
                is SyncResult.Success -> {
                    result.newMessages.forEach { message ->
                        NotificationHelper.showNewEmailNotification(
                            applicationContext,
                            message,
                            account.address
                        )
                    }
                }
                is SyncResult.Error -> {
                    if (result.isOffline) encounteredError = true
                }
            }
        }

        app.container.appUpdateRepository.checkForUpdate()
            .onSuccess { update ->
                if (update != null &&
                    prefs.notifiedUpdateKey != update.updateKey &&
                    NotificationHelper.showUpdateAvailableNotification(applicationContext, update)
                ) {
                    app.container.preferencesRepository.setNotifiedUpdateKey(update.updateKey)
                }
            }

        return if (encounteredError) Result.retry() else Result.success()
    }

    companion object {
        private const val WORK_NAME = "maildrop_periodic_inbox_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<InboxSyncWorker>(15, TimeUnit.MINUTES)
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
