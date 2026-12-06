package app.upnghub.core.data

import android.util.Log
import app.upnghub.core.model.NotificationSettings
import app.upnghub.core.model.PushTopic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The student's notice alert choices, and keeping FCM topic subscriptions in step with them.
 *
 * Subscriptions are applied as a diff against the topics the app last subscribed to, so a
 * normal app start makes no network calls. Topics that fail (no signal) are retried on the
 * next app start or settings change.
 */
@Singleton
class NotificationSettingsRepository @Inject internal constructor(
    private val preferences: HubPreferences,
    private val registrar: PushRegistrar,
) {
    private val mutex = Mutex()

    val settings: Flow<NotificationSettings> = combine(
        preferences.pushTopics,
        preferences.notificationPromptShown,
    ) { topics, promptShown ->
        NotificationSettings(
            topics = topics.toPushTopics(),
            pushAvailable = registrar.isAvailable,
            promptShown = promptShown,
        )
    }

    val pushAvailable: Boolean get() = registrar.isAvailable

    suspend fun setTopicEnabled(topic: PushTopic, enabled: Boolean) {
        val current = preferences.pushTopics.first().toPushTopics()
        val updated = if (enabled) current + topic else current - topic
        preferences.setPushTopics(updated.map { it.id }.toSet())
        applySubscriptions()
    }

    suspend fun markPromptShown() = preferences.setNotificationPromptShown()

    /** Subscribes to and unsubscribes from topics until FCM matches the saved choices. */
    suspend fun applySubscriptions() = mutex.withLock {
        if (!registrar.isAvailable) return@withLock
        val wanted = preferences.pushTopics.first().toPushTopics().map { it.id }.toSet()
        val applied = preferences.appliedPushTopics().toMutableSet()
        for (topic in wanted - applied) {
            runCatching { registrar.subscribe(topic) }
                .onSuccess { applied += topic }
                .onFailure { Log.w(TAG, "Subscribe to $topic failed", it) }
        }
        for (topic in applied - wanted) {
            runCatching { registrar.unsubscribe(topic) }
                .onSuccess { applied -= topic }
                .onFailure { Log.w(TAG, "Unsubscribe from $topic failed", it) }
        }
        preferences.setAppliedPushTopics(applied)
    }

    /** FCM issued a new registration token: topic subscriptions may be gone, so redo them all. */
    suspend fun onPushTokenChanged() {
        preferences.setAppliedPushTopics(null)
        applySubscriptions()
    }

    private fun Set<String>?.toPushTopics(): Set<PushTopic> =
        this?.mapNotNull(PushTopic::fromId)?.toSet() ?: PushTopic.defaults

    private companion object {
        const val TAG = "PushTopics"
    }
}
