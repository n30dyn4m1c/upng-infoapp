package app.upnghub.core.data

import app.upnghub.core.database.ContentDao
import app.upnghub.core.database.ChecklistItemEntity
import app.upnghub.core.database.ContactEntity
import app.upnghub.core.database.FaqEntity
import app.upnghub.core.database.KeyDateEntity
import app.upnghub.core.database.GuideEntity
import app.upnghub.core.database.LinkEntity
import app.upnghub.core.database.ServiceStatusEntity
import app.upnghub.core.database.SurveyEntity
import app.upnghub.core.database.TopicEntity
import app.upnghub.core.model.ChecklistItem
import app.upnghub.core.model.Contact
import app.upnghub.core.model.ContentSource
import app.upnghub.core.model.ContentStatus
import app.upnghub.core.model.Faq
import app.upnghub.core.model.Guide
import app.upnghub.core.model.KeyDate
import app.upnghub.core.model.Link
import app.upnghub.core.model.SearchResult
import app.upnghub.core.model.SearchResultType
import app.upnghub.core.model.ServiceStatus
import app.upnghub.core.model.SynonymDictionary
import app.upnghub.core.model.Troubleshooter
import app.upnghub.core.model.Survey
import app.upnghub.core.model.Topic
import app.upnghub.core.model.TopicDetail
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Read-only access to content. Every screen reads from here; only [SyncManager] writes. */
@Singleton
class ContentRepository @Inject internal constructor(
    private val dao: ContentDao,
    private val preferences: HubPreferences,
    private val config: ContentConfig,
) {
    fun topics(): Flow<List<Topic>> = dao.observeTopics().map { it.map(TopicEntity::toModel) }

    /** A task group with its content, filtered to what applies to the student's setup answers. */
    fun topicDetail(slug: String): Flow<TopicDetail?> = combine(
        dao.observeTopic(slug),
        dao.observeGuidesForTopic(slug),
        dao.observeFaqsForTopic(slug),
        dao.observeLinksForTopic(slug),
        dao.observeContactsForTopic(slug),
        preferences.profile,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val topic = values[0] as TopicEntity?
        val profile = values[5] as app.upnghub.core.model.StudentProfile
        topic?.let {
            TopicDetail(
                topic = it.toModel(),
                guides = (values[1] as List<GuideEntity>).map(GuideEntity::toModel).filter { g -> g.audience.includes(profile) },
                faqs = (values[2] as List<FaqEntity>).map(FaqEntity::toModel),
                links = (values[3] as List<LinkEntity>).map(LinkEntity::toModel).filter { l -> l.isFor(profile) },
                contacts = (values[4] as List<ContactEntity>).map(ContactEntity::toModel),
            )
        }
    }

    fun guide(slug: String): Flow<Guide?> = dao.observeGuide(slug).map { it?.toModel() }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun relatedGuides(slug: String): Flow<List<Guide>> = guide(slug).flatMapLatest { guide ->
        if (guide == null || guide.related.isEmpty()) {
            flowOf(emptyList())
        } else {
            dao.observeGuides(guide.related).map { rows ->
                val bySlug = rows.associateBy { it.slug }
                guide.related.mapNotNull { bySlug[it]?.toModel() }
            }
        }
    }

    fun popularGuides(): Flow<List<Guide>> = combine(dao.observePopularGuides(), preferences.profile) { rows, profile ->
        rows.map(GuideEntity::toModel).filter { it.audience.includes(profile) }
    }

    /** Guides in the order given, skipping any that no longer exist. */
    fun guides(slugs: Collection<String>): Flow<List<Guide>> =
        if (slugs.isEmpty()) {
            flowOf(emptyList())
        } else {
            dao.observeGuides(slugs.toList()).map { rows ->
                val bySlug = rows.associateBy { it.slug }
                slugs.mapNotNull { bySlug[it]?.toModel() }
            }
        }

    /** Links in the order given, for a guide's "Forms and links" section. */
    fun links(ids: List<String>): Flow<List<Link>> =
        if (ids.isEmpty()) {
            flowOf(emptyList())
        } else {
            dao.observeLinks(ids).map { rows ->
                val byId = rows.associateBy { it.id }
                ids.mapNotNull { byId[it]?.toModel() }
            }
        }

    fun contacts(): Flow<List<Contact>> = dao.observeContacts().map { it.map(ContactEntity::toModel) }

    fun urgentContacts(): Flow<List<Contact>> = dao.observeUrgentContacts().map { it.map(ContactEntity::toModel) }

    fun contacts(ids: List<String>): Flow<List<Contact>> =
        if (ids.isEmpty()) {
            flowOf(emptyList())
        } else {
            dao.observeContacts(ids).map { rows ->
                val byId = rows.associateBy { it.id }
                ids.mapNotNull { byId[it]?.toModel() }
            }
        }

    /** Key dates that apply to the student, earliest first. */
    fun keyDates(): Flow<List<KeyDate>> = combine(dao.observeKeyDates(), preferences.profile) { rows, profile ->
        rows.mapNotNull(KeyDateEntity::toModel).filter { it.audience.includes(profile) }
    }

    fun checklist(): Flow<List<ChecklistItem>> = dao.observeChecklist().map { it.map(ChecklistItemEntity::toModel) }

    fun faqs(): Flow<List<Faq>> = dao.observeFaqs().map { it.map(FaqEntity::toModel) }

    fun systems(): Flow<List<Link>> = dao.observeSystems().map { it.map(LinkEntity::toModel) }

    /** Systems for the student's campus: for example only their own Moodle site. */
    fun systemsForProfile(): Flow<List<Link>> = combine(systems(), preferences.profile) { links, profile ->
        links.filter { it.isFor(profile) }
    }

    suspend fun link(id: String): Link? = dao.getLink(id)?.toModel()

    suspend fun faq(id: String): Faq? = dao.getFaq(id)?.toModel()

    fun surveys(): Flow<List<Survey>> = dao.observeSurveys().map { it.mapNotNull(SurveyEntity::toModel) }

    fun openSurveys(now: () -> Instant = Instant::now): Flow<List<Survey>> =
        surveys().map { list -> list.filter { it.isOpen(now()) } }

    /** Every core system's last published status, in content order. */
    fun serviceStatus(): Flow<List<ServiceStatus>> = dao.observeServiceStatus().map { it.map(ServiceStatusEntity::toModel) }

    /** Systems for the student's campus: Taurama students don't see Waigani's Moodle. */
    fun serviceStatusForProfile(): Flow<List<ServiceStatus>> = combine(serviceStatus(), preferences.profile) { list, profile ->
        list.filter { it.isFor(profile) }
    }

    fun troubleshooters(): Flow<List<Troubleshooter>> = dao.observeTroubleshooters().map { rows -> rows.mapNotNull { it.toModel() } }

    fun troubleshooter(id: String): Flow<Troubleshooter?> = dao.observeTroubleshooter(id).map { it?.toModel() }

    /** The office Prepare help request emails: the contact marked `escalation` in contacts.json. */
    fun escalationContact(): Flow<Contact?> = dao.observeContacts().map { rows -> rows.firstOrNull { it.escalation }?.toModel() }

    suspend fun search(query: String): List<SearchResult> {
        // Synonyms ("paswod", "usis", "kard") are expanded through the index's tags column.
        val synonyms = SynonymDictionary(dao.allSynonymGroups().map { it.toModel() })
        val fts = synonyms.ftsQuery(query) ?: return emptyList()
        return dao.search(fts, SearchResult.SNIPPET_MARK_START, SearchResult.SNIPPET_MARK_END)
            .mapNotNull { it.toModel() }
            // Topics first, then guides, FAQs, contacts and links, like the grouped results screen.
            .sortedBy { RESULT_ORDER.indexOf(it.type) }
    }

    fun contentStatus(): Flow<ContentStatus> = preferences.syncMetadata.map { meta ->
        ContentStatus(
            builtAt = meta.contentBuiltAtEpochMs?.let(Instant::ofEpochMilli),
            lastSyncedAt = meta.lastSyncedAtEpochMs?.let(Instant::ofEpochMilli),
            source = when (meta.source) {
                SyncManager.SOURCE_SEED -> ContentSource.SEED
                SyncManager.SOURCE_NETWORK -> ContentSource.NETWORK
                else -> ContentSource.NONE
            },
            syncEnabled = config.syncEnabled,
        )
    }
}

/**
 * Turns free text into a safe FTS4 query: each word becomes a prefix term, so "regist fee"
 * matches "registration fees". Returns null when nothing searchable is left. Kept for callers
 * without synonyms; search itself uses [SynonymDictionary.ftsQuery].
 */
internal fun toFtsQuery(input: String): String? = SynonymDictionary.EMPTY.ftsQuery(input)

private val RESULT_ORDER = listOf(
    SearchResultType.TOPIC,
    SearchResultType.TROUBLESHOOTER,
    SearchResultType.GUIDE,
    SearchResultType.FAQ,
    SearchResultType.CONTACT,
    SearchResultType.LINK,
)
