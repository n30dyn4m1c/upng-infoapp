package app.upnghub.core.data

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncManager: SyncManager,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = when (syncManager.sync(force = true)) {
        is SyncResult.Failed -> if (runAttemptCount < 3) Result.retry() else Result.failure()
        else -> Result.success()
    }
}

/** Schedules background syncs. With data saver on, they wait for Wi-Fi. */
@Singleton
class SyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val config: ContentConfig,
    private val preferences: HubPreferences,
) {
    suspend fun schedule() {
        val workManager = WorkManager.getInstance(context)
        if (!config.syncEnabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val dataSaver = preferences.dataSaver.first()
        val request = PeriodicWorkRequestBuilder<SyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(if (dataSaver) NetworkType.UNMETERED else NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build(),
            )
            .build()
        workManager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    /**
     * Syncs as soon as there is a connection, for example after a push about a new notice.
     * Not expedited: on Android 11 and older that would need a foreground service, and a
     * normal one-off job usually runs within seconds anyway.
     */
    suspend fun syncSoon() {
        if (!config.syncEnabled) return
        val dataSaver = preferences.dataSaver.first()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(if (dataSaver) NetworkType.UNMETERED else NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(ONE_OFF_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    private companion object {
        const val WORK_NAME = "content-sync"
        const val ONE_OFF_WORK_NAME = "content-sync-now"
    }
}
