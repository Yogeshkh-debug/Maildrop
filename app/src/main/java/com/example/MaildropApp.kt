package com.example

import android.app.Application
import com.example.notifications.InboxSyncWorker
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MaildropApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannel(this)
        NotificationHelper.ensureUpdatesChannel(this)
        appScope.launch {
            val prefs = container.preferencesRepository.getSnapshot()
            if (prefs.backgroundAlertsEnabled) {
                InboxSyncWorker.schedule(this@MaildropApp)
            }
        }
    }
}
