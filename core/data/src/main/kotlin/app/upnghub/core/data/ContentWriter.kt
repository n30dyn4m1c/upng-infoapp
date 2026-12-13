package app.upnghub.core.data

import androidx.room.withTransaction
import app.upnghub.core.database.CollectionStateEntity
import app.upnghub.core.database.ContentDao
import app.upnghub.core.database.HubDatabase
import app.upnghub.core.database.SearchIndexEntity
import app.upnghub.core.model.SearchResultType
import app.upnghub.core.model.SynonymDictionary
import app.upnghub.core.network.ServiceStatusDto
import app.upnghub.core.network.SynonymGroupDto
import app.upnghub.core.network.TroubleshooterDto
import app.upnghub.core.network.ChecklistItemDto
import app.upnghub.core.network.ContactDto
import app.upnghub.core.network.FaqDto
import app.upnghub.core.network.KeyDateDto
import app.upnghub.core.network.GuideDto
import app.upnghub.core.network.LinkDto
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
    val contacts: List<ContactDto>? = null,
    val dates: List<KeyDateDto>? = null,
    val checklist: List<ChecklistItemDto>? = null,
    val status: List<ServiceStatusDto>? = null,
    val troubleshooters: List<TroubleshooterDto>? = null,
    val synonyms: List<SynonymGroupDto>? = null,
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
        update.contacts?.let { dao.clearContacts(); dao.insertContacts(it.map(ContactDto::toEntity)) }
        update.dates?.let { dao.clearKeyDates(); dao.insertKeyDates(it.map(KeyDateDto::toEntity)) }
        update.checklist?.let { dao.clearChecklist(); dao.insertChecklist(it.map(ChecklistItemDto::toEntity)) }
        update.status?.let { dao.clearServiceStatus(); dao.insertServiceStatus(it.map(ServiceStatusDto::toEntity)) }
        update.troubleshooters?.let { dao.clearTroubleshooters(); dao.insertTroubleshooters(it.map(TroubleshooterDto::toEntity)) }
        update.synonyms?.let { dao.clearSynonymGroups(); dao.insertSynonymGroups(it.map(SynonymGroupDto::toEntity)) }
        update.states.forEach { dao.upsertCollectionState(it) }
        rebuildSearchIndex()
    }

    private suspend fun rebuildSearchIndex() {
        dao.clearSearchIndex()
        val synonyms = SynonymDictionary(dao.allSynonymGroups().map { it.toModel() })
        val rows = buildList {
            dao.allTopics().forEach {
                add(SearchIndexEntity(SearchResultType.TOPIC.name, it.slug, it.title, it.summary))
            }
            dao.allGuides().forEach {
                // Keywords hold local terms and synonyms ("uis, portal, erp") so students find
                // guides with the words they actually use. They are indexed but never shown.
                val body = listOf(it.inShort, it.summary, it.bodyMarkdown.stripMarkdown(), it.keywords.replace(',', ' '))
                add(SearchIndexEntity(SearchResultType.GUIDE.name, it.slug, it.title, body.joinToString("\n")))
            }
            dao.allFaqs().forEach {
                add(SearchIndexEntity(SearchResultType.FAQ.name, it.id, it.question, it.answerMarkdown.stripMarkdown()))
            }
            dao.allLinks().forEach {
                add(SearchIndexEntity(SearchResultType.LINK.name, it.id, it.title, it.description))
            }
            dao.allContacts().forEach {
                val body = listOf(it.summary, it.location, it.phones.replace('\n', ' '))
                add(SearchIndexEntity(SearchResultType.CONTACT.name, it.id, it.name, body.joinToString("\n")))
            }
            dao.allTroubleshooters().forEach {
                add(SearchIndexEntity(SearchResultType.TROUBLESHOOTER.name, it.id, it.title, it.summary))
            }
        }
        // Tag every row with the synonym groups it mentions (see SynonymDictionary).
        dao.insertSearchIndex(rows.map { it.copy(tags = synonyms.tagsFor(it.title + "\n" + it.body).joinToString(" ")) })
    }
}

private val markdownLink = Regex("""\[([^\]]+)]\([^)]*\)""")
private val markdownSyntax = Regex("""[*_`#>|]+""")

/** Rough Markdown-to-text for the search index and snippets. */
internal fun String.stripMarkdown(): String =
    replace(markdownLink, "$1").replace(markdownSyntax, " ").replace(Regex("""\s+"""), " ").trim()
