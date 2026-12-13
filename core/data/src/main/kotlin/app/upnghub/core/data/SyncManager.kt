package app.upnghub.core.data

import android.content.Context
import android.util.Log
import app.upnghub.core.database.CollectionStateEntity
import app.upnghub.core.database.ContentDao
import app.upnghub.core.network.Collections
import app.upnghub.core.network.ContentClient
import app.upnghub.core.network.ChecklistItemDto
import app.upnghub.core.network.ContactDto
import app.upnghub.core.network.FaqDto
import app.upnghub.core.network.KeyDateDto
import app.upnghub.core.network.GuideDto
import app.upnghub.core.network.LinkDto
import app.upnghub.core.network.ManifestDto
import app.upnghub.core.network.ManifestResult
import app.upnghub.core.network.ServiceStatusDto
import app.upnghub.core.network.SurveyDto
import app.upnghub.core.network.SynonymGroupDto
import app.upnghub.core.network.TroubleshooterDto
import app.upnghub.core.network.TopicDto
import app.upnghub.core.network.changedCollections
import app.upnghub.core.network.decodeCollection
import app.upnghub.core.network.decodeManifest
import app.upnghub.core.network.isCompatible
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import java.time.Instant
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class SyncState(
    val isSyncing: Boolean = false,
    val lastError: String? = null,
)

sealed interface SyncResult {
    data object Disabled : SyncResult
    data object UpToDate : SyncResult
    data class Updated(val collections: List<String>) : SyncResult
    data object NeedsAppUpdate : SyncResult
    data class Failed(val error: Throwable) : SyncResult
}

/**
 * Keeps Room in step with the content bundle.
 *
 * 1. [ensureSeeded] imports the snapshot bundled in the APK on first launch (and after an app
 *    update that ships a newer snapshot), so the app works with no connection.
 * 2. [sync] fetches the hosted manifest with If-None-Match, downloads only collections whose
 *    hash changed, and applies them in one transaction.
 */
@Singleton
class SyncManager @Inject internal constructor(
    @ApplicationContext private val context: Context,
    private val config: ContentConfig,
    private val client: ContentClient,
    private val dao: ContentDao,
    private val writer: ContentWriter,
    private val preferences: HubPreferences,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(SyncState())
    val state: StateFlow<SyncState> = _state.asStateFlow()

    suspend fun ensureSeeded(): Unit = mutex.withLock {
        withContext<Unit>(Dispatchers.IO) {
            val seed = decodeManifest(readSeed("manifest.json"))
            val seedBuiltAt = Instant.parse(seed.builtAt).toEpochMilli()
            val stored = preferences.currentSyncMetadata()
            val hasContent = dao.collectionStateCount() > 0
            if (hasContent && (stored.contentBuiltAtEpochMs ?: 0L) >= seedBuiltAt) return@withContext

            val changed = if (hasContent) {
                changedCollections(seed, dao.collectionStates().associate { it.name to it.hash })
            } else {
                Collections.ALL.filter { it in seed.collections }
            }
            writer.apply(download(seed, changed) { file, serializer ->
                @Suppress("UNCHECKED_CAST")
                decodeCollection(readSeed(file), serializer as KSerializer<Any?>)
            })
            // Reset the ETag so the next network sync compares hashes against the seed.
            preferences.recordContent(seedBuiltAt, SOURCE_SEED, etag = null, syncedAtEpochMs = null)
            Log.i(TAG, "Imported seed content built at ${seed.builtAt}: $changed")
        }
    }

    /**
     * Syncs with the hosted bundle. With [force] false it does nothing if the last successful
     * check was less than [MIN_INTERVAL_HOURS] ago.
     */
    suspend fun sync(force: Boolean = false): SyncResult {
        if (!config.syncEnabled) return SyncResult.Disabled
        ensureSeeded()
        return mutex.withLock {
            val metadata = preferences.currentSyncMetadata()
            val now = System.currentTimeMillis()
            val last = metadata.lastSyncedAtEpochMs
            if (!force && last != null && now - last < TimeUnit.HOURS.toMillis(MIN_INTERVAL_HOURS)) {
                return@withLock SyncResult.UpToDate
            }
            _state.update { it.copy(isSyncing = true) }
            val result = runCatching { syncLocked(metadata.manifestEtag, now) }
                .getOrElse { SyncResult.Failed(it) }
            _state.update {
                SyncState(isSyncing = false, lastError = (result as? SyncResult.Failed)?.error?.message)
            }
            if (result is SyncResult.Failed) Log.w(TAG, "Sync failed", result.error)
            result
        }
    }

    private suspend fun syncLocked(etag: String?, now: Long): SyncResult {
        val manifest = when (val response = client.fetchManifest(config.baseUrl, etag)) {
            ManifestResult.NotModified -> {
                preferences.recordSyncCheck(now)
                return SyncResult.UpToDate
            }
            is ManifestResult.Updated -> response
        }
        if (!manifest.manifest.isCompatible(config.appVersionCode)) return SyncResult.NeedsAppUpdate

        val changed = changedCollections(manifest.manifest, dao.collectionStates().associate { it.name to it.hash })
        if (changed.isNotEmpty()) {
            writer.apply(download(manifest.manifest, changed) { file, serializer ->
                @Suppress("UNCHECKED_CAST")
                client.fetchCollection(config.baseUrl, file, serializer as KSerializer<Any?>)
            })
        }
        preferences.recordContent(
            builtAtEpochMs = Instant.parse(manifest.manifest.builtAt).toEpochMilli(),
            source = SOURCE_NETWORK,
            etag = manifest.etag,
            syncedAtEpochMs = now,
        )
        return if (changed.isEmpty()) SyncResult.UpToDate else SyncResult.Updated(changed)
    }

    private suspend fun download(
        manifest: ManifestDto,
        names: List<String>,
        read: suspend (file: String, serializer: KSerializer<*>) -> List<*>,
    ): ContentUpdate {
        suspend fun <T> load(name: String, serializer: KSerializer<T>): List<T>? {
            if (name !in names) return null
            val ref = manifest.collections.getValue(name)
            @Suppress("UNCHECKED_CAST")
            return read(ref.file, serializer) as List<T>
        }
        return ContentUpdate(
            topics = load(Collections.TOPICS, TopicDto.serializer()),
            guides = load(Collections.GUIDES, GuideDto.serializer()),
            faqs = load(Collections.FAQS, FaqDto.serializer()),
            links = load(Collections.LINKS, LinkDto.serializer()),
            surveys = load(Collections.SURVEYS, SurveyDto.serializer()),
            contacts = load(Collections.CONTACTS, ContactDto.serializer()),
            dates = load(Collections.DATES, KeyDateDto.serializer()),
            checklist = load(Collections.CHECKLIST, ChecklistItemDto.serializer()),
            status = load(Collections.STATUS, ServiceStatusDto.serializer()),
            troubleshooters = load(Collections.TROUBLESHOOTERS, TroubleshooterDto.serializer()),
            synonyms = load(Collections.SYNONYMS, SynonymGroupDto.serializer()),
            states = names.map { name ->
                val ref = manifest.collections.getValue(name)
                CollectionStateEntity(name, ref.hash, ref.count)
            },
        )
    }

    private fun readSeed(file: String): String =
        context.assets.open("$SEED_DIR/$file").bufferedReader().use { it.readText() }

    internal companion object {
        const val TAG = "SyncManager"
        const val SEED_DIR = "seed"
        const val SOURCE_SEED = "seed"
        const val SOURCE_NETWORK = "network"
        const val MIN_INTERVAL_HOURS = 6L
    }
}
