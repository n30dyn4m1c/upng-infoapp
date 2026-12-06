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

@Entity(tableName = "notices")
data class NoticeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val bodyMarkdown: String,
    val category: String,
    val publishedAtEpochMs: Long,
    val expiresAtEpochMs: Long?,
    val pinned: Boolean,
    val urgent: Boolean,
    val source: String,
    val sourceUrl: String?,
    /** Attachments as a JSON array of {"title", "url"} objects. */
    val linksJson: String,
)

/**
 * Notices the student has opened. This is user data, not content: content syncs never clear it.
 * Rows for notices that no longer exist are pruned after each sync.
 */
@Entity(tableName = "notice_reads")
data class NoticeReadEntity(
    @PrimaryKey val noticeId: String,
    val readAtEpochMs: Long,
)

/** A notice row joined with its read state. */
data class NoticeWithReadState(
    @androidx.room.Embedded val notice: NoticeEntity,
    val isRead: Boolean,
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
)

data class SearchHit(
    val type: String,
    val refId: String,
    val title: String,
    val snippet: String,
)
