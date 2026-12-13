package app.upnghub.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import app.upnghub.core.model.Campus
import app.upnghub.core.model.StudentProfile
import app.upnghub.core.model.StudentType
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

/**
 * Small key-value settings: sync bookkeeping, and the student's own data (setup answers, saved
 * guides, checklist progress). Student data stays on the phone and is never sent anywhere.
 */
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
        val campus = stringPreferencesKey("profile_campus")
        val studentType = stringPreferencesKey("profile_student_type")
        val setupDone = booleanPreferencesKey("setup_done")
        val savedGuides = stringSetPreferencesKey("saved_guides")
        val checklistDone = stringSetPreferencesKey("checklist_done")
        val checklistHidden = booleanPreferencesKey("checklist_hidden")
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

    val profile: Flow<StudentProfile> = store.data.map {
        StudentProfile(Campus.fromId(it[Keys.campus]), StudentType.fromId(it[Keys.studentType]))
    }

    /** Whether the student has answered or skipped the two setup questions. */
    val setupDone: Flow<Boolean> = store.data.map { it[Keys.setupDone] ?: false }

    suspend fun saveProfile(profile: StudentProfile) {
        store.edit {
            profile.campus?.let { c -> it[Keys.campus] = c.id } ?: it.remove(Keys.campus)
            profile.studentType?.let { t -> it[Keys.studentType] = t.id } ?: it.remove(Keys.studentType)
            it[Keys.setupDone] = true
        }
    }

    val savedGuides: Flow<Set<String>> = store.data.map { it[Keys.savedGuides] ?: emptySet() }

    suspend fun setGuideSaved(slug: String, saved: Boolean) {
        store.edit {
            val current = it[Keys.savedGuides] ?: emptySet()
            it[Keys.savedGuides] = if (saved) current + slug else current - slug
        }
    }

    val checklistDone: Flow<Set<String>> = store.data.map { it[Keys.checklistDone] ?: emptySet() }

    suspend fun setChecklistItemDone(id: String, done: Boolean) {
        store.edit {
            val current = it[Keys.checklistDone] ?: emptySet()
            it[Keys.checklistDone] = if (done) current + id else current - id
        }
    }

    /** The student dismissed the checklist card on Home. It stays available from Browse and Saved. */
    val checklistHidden: Flow<Boolean> = store.data.map { it[Keys.checklistHidden] ?: false }

    suspend fun setChecklistHidden(hidden: Boolean) {
        store.edit { it[Keys.checklistHidden] = hidden }
    }

    /**
     * "Did this solve your problem?" answers. Only a local count per guide is kept: it is never
     * sent anywhere, and there is no tracking SDK.
     */
    fun helpfulCount(slug: String): Flow<Int> = store.data.map { it[helpfulKey(slug)] ?: 0 }

    suspend fun markHelpful(slug: String) {
        store.edit {
            val key = helpfulKey(slug)
            it[key] = (it[key] ?: 0) + 1
        }
    }

    private fun helpfulKey(slug: String) = intPreferencesKey("helpful_$slug")
}
