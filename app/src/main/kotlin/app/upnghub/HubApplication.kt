package app.upnghub

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import app.upnghub.core.data.NotificationSettingsRepository
import app.upnghub.core.data.SyncManager
import app.upnghub.core.data.SyncScheduler
import app.upnghub.push.NoticeNotifier
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class HubApplication : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var syncManager: SyncManager
    @Inject lateinit var syncScheduler: SyncScheduler
    @Inject lateinit var noticeNotifier: NoticeNotifier
    @Inject lateinit var notificationSettings: NotificationSettingsRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Channels must exist before any push arrives, including console-sent ones.
        noticeNotifier.createChannels()
        appScope.launch {
            // Catch up on topic changes that failed earlier (for example with no signal).
            notificationSettings.applySubscriptions()
        }
        appScope.launch {
            // First launch: import the bundled snapshot so the app is useful with no signal.
            syncManager.ensureSeeded()
            syncScheduler.schedule()
            // Then check for newer content if the last check is older than 6 hours.
            syncManager.sync(force = false)
        }
    }
}
