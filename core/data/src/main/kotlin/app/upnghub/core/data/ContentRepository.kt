package app.upnghub.core.data

import app.upnghub.core.database.ContentDao
import app.upnghub.core.database.FaqEntity
import app.upnghub.core.database.GuideEntity
import app.upnghub.core.database.LinkEntity
import app.upnghub.core.database.SurveyEntity
import app.upnghub.core.database.TopicEntity
import app.upnghub.core.model.ContentSource
import app.upnghub.core.model.ContentStatus
import app.upnghub.core.model.Faq
import app.upnghub.core.model.Guide
import app.upnghub.core.model.Link
import app.upnghub.core.model.SearchResult
import app.upnghub.core.model.SearchResultType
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

    fun topicDetail(slug: String): Flow<TopicDetail?> = combine(
        dao.observeTopic(slug),
        dao.observeGuidesForTopic(slug),
        dao.observeFaqsForTopic(slug),
        dao.observeLinksForTopic(slug),
    ) { topic, guides, faqs, links ->
        topic?.let {
            TopicDetail(
                topic = it.toModel(),
                guides = guides.map(GuideEntity::toModel),
                faqs = faqs.map(FaqEntity::toModel),
                links = links.map(LinkEntity::toModel),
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

    fun popularGuides(): Flow<List<Guide>> = dao.observePopularGuides().map { it.map(GuideEntity::toModel) }

    fun faqs(): Flow<List<Faq>> = dao.observeFaqs().map { it.map(FaqEntity::toModel) }

    fun systems(): Flow<List<Link>> = dao.observeSystems().map { it.map(LinkEntity::toModel) }

    suspend fun link(id: String): Link? = dao.getLink(id)?.toModel()

    suspend fun faq(id: String): Faq? = dao.getFaq(id)?.toModel()

    fun surveys(): Flow<List<Survey>> = dao.observeSurveys().map { it.mapNotNull(SurveyEntity::toModel) }

    fun openSurveys(now: () -> Instant = Instant::now): Flow<List<Survey>> =
        surveys().map { list -> list.filter { it.isOpen(now()) } }

    suspend fun search(query: String): List<SearchResult> {
        val fts = toFtsQuery(query) ?: return emptyList()
        return dao.search(fts, SearchResult.SNIPPET_MARK_START, SearchResult.SNIPPET_MARK_END)
            .mapNotNull { it.toModel() }
            // Topics first, then guides, FAQs, links and notices, like the grouped results screen.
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
 * matches "registration fees". Returns null when nothing searchable is left.
 */
internal fun toFtsQuery(input: String): String? {
    val terms = input.lowercase()
        .split(Regex("""[^\p{L}\p{N}]+"""))
        .filter { it.isNotBlank() }
        .take(8)
    if (terms.isEmpty()) return null
    return terms.joinToString(" ") { "$it*" }
}

private val RESULT_ORDER = listOf(
    SearchResultType.TOPIC,
    SearchResultType.GUIDE,
    SearchResultType.FAQ,
    SearchResultType.LINK,
    SearchResultType.NOTICE,
)
