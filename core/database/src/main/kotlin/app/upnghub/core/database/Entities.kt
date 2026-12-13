package app.upnghub.core.database

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val slug: String,
    val title: String,
    val icon: String,
    val summary: String,
    val sortOrder: Int,
)

@Entity(tableName = "guides")
data class GuideEntity(
    @PrimaryKey val slug: String,
    val topic: String,
    val title: String,
    val summary: String,
    val bodyMarkdown: String,
    /** ISO-8601 date. */
    val reviewedAt: String,
    val owner: String,
    /** Related guide slugs, comma separated. */
    val related: String,
    val popular: Boolean,
    val inShort: String,
    /** ISO-8601 date, or null. */
    val reviewDue: String?,
    /** Link ids, comma separated. */
    val links: String,
    /** Contact ids, comma separated. */
    val contacts: String,
    /** Campus ids, comma separated. Empty means every campus. */
    val campuses: String,
    /** Student type ids, comma separated. Empty means every student. */
    val students: String,
    /** Search terms and synonyms, comma separated. Indexed, never shown. */
    val keywords: String,
)

@Entity(tableName = "faqs")
data class FaqEntity(
    @PrimaryKey val id: String,
    val topic: String,
    val question: String,
    val answerMarkdown: String,
)

@Entity(tableName = "links")
data class LinkEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val description: String,
    val topic: String?,
    val isSystem: Boolean,
    val loginGuide: String?,
    val sortOrder: Int,
    /** Campus ids, comma separated. Empty means every campus. */
    val campuses: String,
    val fileType: String?,
    val sizeBytes: Long?,
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val name: String,
    val summary: String,
    /** Newline separated. */
    val phones: String,
    /** Newline separated. */
    val emails: String,
    /** Newline separated. */
    val hours: String,
    val location: String,
    val topic: String?,
    val guide: String?,
    val urgent: Boolean,
    val sortOrder: Int,
    val note: String,
    val source: String?,
    val reviewedAt: String?,
    /** The office Prepare help request emails. */
    val escalation: Boolean = false,
)

@Entity(tableName = "key_dates")
data class KeyDateEntity(
    @PrimaryKey val id: String,
    val title: String,
    /** ISO-8601 dates, so they sort as text. */
    val start: String,
    val end: String?,
    val detail: String,
    val guide: String?,
    val source: String?,
    val campuses: String,
    val students: String,
)

@Entity(tableName = "checklist")
data class ChecklistItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val guide: String?,
    val sortOrder: Int,
)

@Entity(tableName = "surveys")
data class SurveyEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val opensAtEpochMs: Long?,
    val closesAtEpochMs: Long?,
    val type: String,
    val url: String?,
    val requiresSignIn: Boolean,
)

@Entity(tableName = "service_status")
data class ServiceStatusEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** Campus ids, comma separated. Empty means every campus. */
    val campusScope: String,
    val status: String,
    val summary: String,
    /** ISO-8601 date or instant, as published. */
    val updatedAt: String?,
    val relatedGuideSlug: String?,
    val source: String?,
    val sortOrder: Int,
)

@Entity(tableName = "troubleshooters")
data class TroubleshooterEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val serviceId: String?,
    val topic: String?,
    val startNodeId: String,
    /** The decision tree's nodes as JSON (the bundle's own format), read whole by the wizard. */
    val nodesJson: String,
    val sortOrder: Int,
)

@Entity(tableName = "synonym_groups")
data class SynonymGroupEntity(
    @PrimaryKey val id: String,
    /** Newline separated. */
    val terms: String,
)

/** The content hash of each collection currently stored, as listed in the bundle manifest. */
@Entity(tableName = "collection_state")
data class CollectionStateEntity(
    @PrimaryKey val name: String,
    val hash: String,
    val itemCount: Int,
)

/**
 * Offline full-text index over every searchable item. Rebuilt whenever content changes.
 * [type] is a SearchResultType name and [refId] the item's slug or id.
 */
@Fts4(notIndexed = ["type", "refId"])
@Entity(tableName = "search_index")
data class SearchIndexEntity(
    val type: String,
    val refId: String,
    val title: String,
    val body: String,
    /** Synonym group tags (see SynonymDictionary), so "paswod" finds password guides. Never shown. */
    val tags: String = "",
)

data class SearchHit(
    val type: String,
    val refId: String,
    val title: String,
    val snippet: String,
)
