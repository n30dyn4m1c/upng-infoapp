package app.upnghub.core.data

import app.upnghub.core.database.FaqEntity
import app.upnghub.core.database.GuideEntity
import app.upnghub.core.database.LinkEntity
import app.upnghub.core.database.NoticeEntity
import app.upnghub.core.database.NoticeWithReadState
import app.upnghub.core.database.SearchHit
import app.upnghub.core.database.SurveyEntity
import app.upnghub.core.database.TopicEntity
import app.upnghub.core.model.Faq
import app.upnghub.core.model.Guide
import app.upnghub.core.model.Link
import app.upnghub.core.model.Notice
import app.upnghub.core.model.NoticeCategories
import app.upnghub.core.model.NoticeLink
import app.upnghub.core.model.SearchResult
import app.upnghub.core.model.SearchResultType
import app.upnghub.core.model.Survey
import app.upnghub.core.model.SurveyMode
import app.upnghub.core.model.Topic
import app.upnghub.core.network.FaqDto
import app.upnghub.core.network.GuideDto
import app.upnghub.core.network.ContentJson
import app.upnghub.core.network.LinkDto
import app.upnghub.core.network.NoticeDto
import app.upnghub.core.network.NoticeLinkDto
import app.upnghub.core.network.SurveyDto
import app.upnghub.core.network.TopicDto
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.builtins.ListSerializer

// Wire format -> database

internal fun TopicDto.toEntity() = TopicEntity(slug, title, icon, summary, order)

internal fun GuideDto.toEntity() = GuideEntity(
    slug = slug,
    topic = topic,
    title = title,
    summary = summary,
    bodyMarkdown = body,
    reviewedAt = reviewedAt,
    owner = owner,
    related = related.joinToString(","),
    popular = popular,
)

internal fun FaqDto.toEntity() = FaqEntity(id, topic, question, answer)

internal fun LinkDto.toEntity() = LinkEntity(id, title, url, description, topic, isSystem, loginGuide, order)

internal fun SurveyDto.toEntity() = SurveyEntity(
    id = id,
    title = title,
    description = description,
    opensAtEpochMs = opensAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() },
    closesAtEpochMs = closesAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() },
    type = type,
    url = url,
    requiresSignIn = requiresSignIn,
)

private val noticeLinksSerializer = ListSerializer(NoticeLinkDto.serializer())

/** Returns null for a notice without a valid publishedAt, so one bad item can't break a sync. */
internal fun NoticeDto.toEntity(): NoticeEntity? {
    val published = parseInstantOrNull(publishedAt) ?: return null
    return NoticeEntity(
        id = id,
        title = title,
        bodyMarkdown = body,
        category = NoticeCategories.normalize(category),
        publishedAtEpochMs = published,
        expiresAtEpochMs = expiresAt?.let(::parseInstantOrNull),
        pinned = pinned,
        urgent = urgent,
        source = source,
        sourceUrl = sourceUrl?.takeIf { it.startsWith("https://") },
        linksJson = ContentJson.default.encodeToString(
            noticeLinksSerializer,
            links.filter { it.url.startsWith("https://") || it.url.startsWith("upnghub://") },
        ),
    )
}

private fun parseInstantOrNull(value: String): Long? = runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()

// Database -> model

internal fun TopicEntity.toModel() = Topic(slug, title, icon, summary, sortOrder)

internal fun GuideEntity.toModel() = Guide(
    slug = slug,
    topic = topic,
    title = title,
    summary = summary,
    bodyMarkdown = bodyMarkdown,
    reviewedAt = runCatching { LocalDate.parse(reviewedAt) }.getOrDefault(LocalDate.of(1970, 1, 1)),
    owner = owner,
    related = related.split(',').filter { it.isNotBlank() },
    popular = popular,
)

internal fun FaqEntity.toModel() = Faq(id, topic, question, answerMarkdown)

internal fun LinkEntity.toModel() = Link(id, title, url, description, topic, isSystem, loginGuide, sortOrder)

internal fun SurveyEntity.toModel(): Survey? {
    val mode = when (type) {
        "external" -> SurveyMode.External(url ?: return null)
        "native" -> SurveyMode.Native
        else -> return null
    }
    return Survey(
        id = id,
        title = title,
        description = description,
        opensAt = opensAtEpochMs?.let(Instant::ofEpochMilli),
        closesAt = closesAtEpochMs?.let(Instant::ofEpochMilli),
        mode = mode,
        requiresSignIn = requiresSignIn,
    )
}

internal fun SearchHit.toModel(): SearchResult? {
    val resultType = runCatching { SearchResultType.valueOf(type) }.getOrNull() ?: return null
    return SearchResult(resultType, refId, title, snippet)
}

internal fun NoticeWithReadState.toModel(): Notice {
    val links = runCatching { ContentJson.default.decodeFromString(noticeLinksSerializer, notice.linksJson) }
        .getOrDefault(emptyList())
    return Notice(
        id = notice.id,
        title = notice.title,
        bodyMarkdown = notice.bodyMarkdown,
        category = notice.category,
        publishedAt = Instant.ofEpochMilli(notice.publishedAtEpochMs),
        expiresAt = notice.expiresAtEpochMs?.let(Instant::ofEpochMilli),
        pinned = notice.pinned,
        urgent = notice.urgent,
        source = notice.source,
        sourceUrl = notice.sourceUrl,
        links = links.map { NoticeLink(it.title, it.url) },
        isRead = isRead,
    )
}
