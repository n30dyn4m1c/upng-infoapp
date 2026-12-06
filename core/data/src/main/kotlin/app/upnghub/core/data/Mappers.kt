package app.upnghub.core.data

import app.upnghub.core.database.FaqEntity
import app.upnghub.core.database.GuideEntity
import app.upnghub.core.database.LinkEntity
import app.upnghub.core.database.SearchHit
import app.upnghub.core.database.SurveyEntity
import app.upnghub.core.database.TopicEntity
import app.upnghub.core.model.Faq
import app.upnghub.core.model.Guide
import app.upnghub.core.model.Link
import app.upnghub.core.model.SearchResult
import app.upnghub.core.model.SearchResultType
import app.upnghub.core.model.Survey
import app.upnghub.core.model.SurveyMode
import app.upnghub.core.model.Topic
import app.upnghub.core.network.FaqDto
import app.upnghub.core.network.GuideDto
import app.upnghub.core.network.LinkDto
import app.upnghub.core.network.SurveyDto
import app.upnghub.core.network.TopicDto
import java.time.Instant
import java.time.LocalDate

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
