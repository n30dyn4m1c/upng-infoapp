package app.upnghub.push

import app.upnghub.core.data.NotificationSettingsRepository
import app.upnghub.core.data.SyncScheduler
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Receives notice pushes. FCM calls these methods on a background thread and may stop the
 * service as soon as they return, so the short work here runs to completion with runBlocking.
 */
@AndroidEntryPoint
class HubMessagingService : FirebaseMessagingService() {
    @Inject lateinit var notifier: NoticeNotifier
    @Inject lateinit var syncScheduler: SyncScheduler
    @Inject lateinit var notificationSettings: NotificationSettingsRepository

    override fun onMessageReceived(message: RemoteMessage) {
        PushMessage.parse(message.data, message.notification?.title, message.notification?.body)
            ?.let(notifier::show)
        // Fetch the new notice so it is on the phone (and readable offline) when tapped.
        runBlocking { syncScheduler.syncSoon() }
    }

    override fun onNewToken(token: String) {
        // Topic subscriptions belong to the old token; subscribe again. We never send the token anywhere.
        runBlocking { withTimeoutOrNull(TOKEN_TIMEOUT_MS) { notificationSettings.onPushTokenChanged() } }
    }

    private companion object {
        const val TOKEN_TIMEOUT_MS = 15_000L
    }
}
