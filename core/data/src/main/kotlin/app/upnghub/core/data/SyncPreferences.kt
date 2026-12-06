package app.upnghub.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.hubPreferences: DataStore<Preferences> by preferencesDataStore(name = "hub_preferences")

internal data class SyncMetadata(
    val manifestEtag: String?,
    val contentBuiltAtEpochMs: Long?,
    val lastSyncedAtEpochMs: Long?,
    val source: String?,
)

/** Small key-value settings: sync bookkeeping and user preferences. */
@Singleton
class HubPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val store = context.hubPreferences

    private object Keys {
        val etag = stringPreferencesKey("manifest_etag")
        val builtAt = longPreferencesKey("content_built_at")
        val lastSyncedAt = longPreferencesKey("last_synced_at")
        val source = stringPreferencesKey("content_source")
        val dataSaver = booleanPreferencesKey("data_saver")
        val pushTopics = stringSetPreferencesKey("push_topics")
        val appliedPushTopics = stringSetPreferencesKey("applied_push_topics")
        val notificationPromptShown = booleanPreferencesKey("notification_prompt_shown")
    }

    internal val syncMetadata: Flow<SyncMetadata> = store.data.map {
        SyncMetadata(it[Keys.etag], it[Keys.builtAt], it[Keys.lastSyncedAt], it[Keys.source])
    }

    internal suspend fun currentSyncMetadata(): SyncMetadata = syncMetadata.first()

    internal suspend fun recordContent(builtAtEpochMs: Long, source: String, etag: String?, syncedAtEpochMs: Long?) {
        store.edit {
            it[Keys.builtAt] = builtAtEpochMs
            it[Keys.source] = source
            if (etag != null) it[Keys.etag] = etag else it.remove(Keys.etag)
            if (syncedAtEpochMs != null) it[Keys.lastSyncedAt] = syncedAtEpochMs
        }
    }

    internal suspend fun recordSyncCheck(syncedAtEpochMs: Long) {
        store.edit { it[Keys.lastSyncedAt] = syncedAtEpochMs }
    }

    /** When on, background sync waits for an unmetered connection (usually Wi-Fi). */
    val dataSaver: Flow<Boolean> = store.data.map { it[Keys.dataSaver] ?: false }

    suspend fun setDataSaver(enabled: Boolean) {
        store.edit { it[Keys.dataSaver] = enabled }
    }

    /** FCM topic ids the student wants. Null until they change anything (then defaults apply). */
    internal val pushTopics: Flow<Set<String>?> = store.data.map { it[Keys.pushTopics] }

    internal suspend fun setPushTopics(topics: Set<String>) {
        store.edit { it[Keys.pushTopics] = topics }
    }

    /** FCM topic ids this install is currently subscribed to, as far as the app knows. */
    internal suspend fun appliedPushTopics(): Set<String> = store.data.first()[Keys.appliedPushTopics] ?: emptySet()

    internal suspend fun setAppliedPushTopics(topics: Set<String>?) {
        store.edit { if (topics == null) it.remove(Keys.appliedPushTopics) else it[Keys.appliedPushTopics] = topics }
    }

    internal val notificationPromptShown: Flow<Boolean> = store.data.map { it[Keys.notificationPromptShown] ?: false }

    internal suspend fun setNotificationPromptShown() {
        store.edit { it[Keys.notificationPromptShown] = true }
    }
}
