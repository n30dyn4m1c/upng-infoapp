package app.upnghub.core.data

import androidx.room.withTransaction
import app.upnghub.core.database.CollectionStateEntity
import app.upnghub.core.database.ContentDao
import app.upnghub.core.database.HubDatabase
import app.upnghub.core.database.SearchIndexEntity
import app.upnghub.core.model.SearchResultType
import app.upnghub.core.network.FaqDto
import app.upnghub.core.network.GuideDto
import app.upnghub.core.network.LinkDto
import app.upnghub.core.network.NoticeDto
import app.upnghub.core.network.SurveyDto
import app.upnghub.core.network.TopicDto
import javax.inject.Inject
import javax.inject.Singleton

/** Collections downloaded or read from the seed. A null list means "unchanged". */
internal data class ContentUpdate(
    val topics: List<TopicDto>? = null,
    val guides: List<GuideDto>? = null,
    val faqs: List<FaqDto>? = null,
    val links: List<LinkDto>? = null,
    val surveys: List<SurveyDto>? = null,
    val notices: List<NoticeDto>? = null,
    val states: List<CollectionStateEntity>,
)

/**
 * Replaces changed collections and rebuilds the search index in one transaction,
 * so screens never see a half-applied update.
 */
@Singleton
internal class ContentWriter @Inject constructor(
    private val db: HubDatabase,
    private val dao: ContentDao,
) {
    suspend fun apply(update: ContentUpdate) = db.withTransaction {
        update.topics?.let { dao.clearTopics(); dao.insertTopics(it.map(TopicDto::toEntity)) }
        update.guides?.let { dao.clearGuides(); dao.insertGuides(it.map(GuideDto::toEntity)) }
        update.faqs?.let { dao.clearFaqs(); dao.insertFaqs(it.map(FaqDto::toEntity)) }
        update.links?.let { dao.clearLinks(); dao.insertLinks(it.map(LinkDto::toEntity)) }
        update.surveys?.let { dao.clearSurveys(); dao.insertSurveys(it.map(SurveyDto::toEntity)) }
        update.notices?.let {
            dao.clearNotices()
            dao.insertNotices(it.mapNotNull(NoticeDto::toEntity))
            dao.pruneNoticeReads()
        }
        update.states.forEach { dao.upsertCollectionState(it) }
        rebuildSearchIndex()
    }

    private suspend fun rebuildSearchIndex() {
        dao.clearSearchIndex()
        val rows = buildList {
            dao.allTopics().forEach {
                add(SearchIndexEntity(SearchResultType.TOPIC.name, it.slug, it.title, it.summary))
            }
            dao.allGuides().forEach {
                add(SearchIndexEntity(SearchResultType.GUIDE.name, it.slug, it.title, it.summary + "\n" + it.bodyMarkdown.stripMarkdown()))
            }
            dao.allFaqs().forEach {
                add(SearchIndexEntity(SearchResultType.FAQ.name, it.id, it.question, it.answerMarkdown.stripMarkdown()))
            }
            dao.allLinks().forEach {
                add(SearchIndexEntity(SearchResultType.LINK.name, it.id, it.title, it.description))
            }
            dao.allNotices().forEach {
                add(SearchIndexEntity(SearchResultType.NOTICE.name, it.id, it.title, it.bodyMarkdown.stripMarkdown()))
            }
        }
        dao.insertSearchIndex(rows)
    }
}

private val markdownLink = Regex("""\[([^\]]+)]\([^)]*\)""")
private val markdownSyntax = Regex("""[*_`#>|]+""")

/** Rough Markdown-to-text for the search index and snippets. */
internal fun String.stripMarkdown(): String =
    replace(markdownLink, "$1").replace(markdownSyntax, " ").replace(Regex("""\s+"""), " ").trim()
