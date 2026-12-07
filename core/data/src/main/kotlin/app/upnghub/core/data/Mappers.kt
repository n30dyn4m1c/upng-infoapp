package app.upnghub.core.data

import app.upnghub.core.database.ChecklistItemEntity
import app.upnghub.core.database.ContactEntity
import app.upnghub.core.database.FaqEntity
import app.upnghub.core.database.KeyDateEntity
import app.upnghub.core.database.GuideEntity
import app.upnghub.core.database.LinkEntity
import app.upnghub.core.database.SearchHit
import app.upnghub.core.database.SurveyEntity
import app.upnghub.core.database.TopicEntity
import app.upnghub.core.model.Audience
import app.upnghub.core.model.Campus
import app.upnghub.core.model.ChecklistItem
import app.upnghub.core.model.Contact
import app.upnghub.core.model.Faq
import app.upnghub.core.model.KeyDate
import app.upnghub.core.model.StudentType
import app.upnghub.core.model.Guide
import app.upnghub.core.model.Link
import app.upnghub.core.model.SearchResult
import app.upnghub.core.model.SearchResultType
import app.upnghub.core.model.Survey
import app.upnghub.core.model.SurveyMode
import app.upnghub.core.model.Topic
import app.upnghub.core.network.ChecklistItemDto
import app.upnghub.core.network.ContactDto
import app.upnghub.core.network.FaqDto
import app.upnghub.core.network.KeyDateDto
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
    inShort = inShort,
    reviewDue = reviewDue,
    links = links.joinToString(","),
    contacts = contacts.joinToString(","),
    campuses = campuses.joinToString(","),
    students = students.joinToString(","),
    keywords = keywords.joinToString(","),
)

internal fun FaqDto.toEntity() = FaqEntity(id, topic, question, answer)

internal fun LinkDto.toEntity() = LinkEntity(
    id = id,
    title = title,
    url = url,
    description = description,
    topic = topic,
    isSystem = isSystem,
    loginGuide = loginGuide,
    sortOrder = order,
    campuses = campuses.joinToString(","),
    fileType = fileType,
    sizeBytes = sizeBytes,
)

internal fun ContactDto.toEntity() = ContactEntity(
    id = id,
    name = name,
    summary = summary,
    phones = phones.joinToString("\n"),
    emails = emails.joinToString("\n"),
    hours = hours.joinToString("\n"),
    location = location,
    topic = topic,
    guide = guide,
    urgent = urgent,
    sortOrder = order,
    note = note,
    source = source,
    reviewedAt = reviewedAt,
)

internal fun KeyDateDto.toEntity() = KeyDateEntity(
    id = id,
    title = title,
    start = start,
    end = end,
    detail = detail,
    guide = guide,
    source = source,
    campuses = campuses.joinToString(","),
    students = students.joinToString(","),
)

internal fun ChecklistItemDto.toEntity() = ChecklistItemEntity(id, title, guide, order)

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
    related = related.splitList(),
    popular = popular,
    inShort = inShort,
    reviewDue = reviewDue?.toDateOrNull(),
    links = links.splitList(),
    contacts = contacts.splitList(),
    audience = audience(campuses, students),
)

internal fun FaqEntity.toModel() = Faq(id, topic, question, answerMarkdown)

internal fun LinkEntity.toModel() = Link(
    id = id,
    title = title,
    url = url,
    description = description,
    topic = topic,
    isSystem = isSystem,
    loginGuide = loginGuide,
    order = sortOrder,
    campuses = campuses.splitList().mapNotNull(Campus::fromId).toSet(),
    fileType = fileType,
    sizeBytes = sizeBytes,
)

internal fun ContactEntity.toModel() = Contact(
    id = id,
    name = name,
    summary = summary,
    phones = phones.lines().filter { it.isNotBlank() },
    emails = emails.lines().filter { it.isNotBlank() },
    hours = hours.lines().filter { it.isNotBlank() },
    location = location,
    topic = topic,
    guide = guide,
    urgent = urgent,
    order = sortOrder,
    note = note,
    source = source,
    reviewedAt = reviewedAt?.toDateOrNull(),
)

/** Returns null for a date that doesn't parse, so one bad item never hides the others. */
internal fun KeyDateEntity.toModel(): KeyDate? {
    val startDate = start.toDateOrNull() ?: return null
    return KeyDate(
        id = id,
        title = title,
        start = startDate,
        end = end?.toDateOrNull(),
        detail = detail,
        guide = guide,
        source = source,
        audience = audience(campuses, students),
    )
}

internal fun ChecklistItemEntity.toModel() = ChecklistItem(id, title, guide, sortOrder)

private fun String.splitList(): List<String> = split(',').map { it.trim() }.filter { it.isNotEmpty() }

private fun String.toDateOrNull(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()

private fun audience(campuses: String, students: String) = Audience(
    campuses = campuses.splitList().mapNotNull(Campus::fromId).toSet(),
    students = students.splitList().mapNotNull(StudentType::fromId).toSet(),
)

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
