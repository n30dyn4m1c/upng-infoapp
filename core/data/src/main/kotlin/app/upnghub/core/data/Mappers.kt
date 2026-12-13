package app.upnghub.core.data

import app.upnghub.core.database.ChecklistItemEntity
import app.upnghub.core.database.ContactEntity
import app.upnghub.core.database.FaqEntity
import app.upnghub.core.database.KeyDateEntity
import app.upnghub.core.database.GuideEntity
import app.upnghub.core.database.LinkEntity
import app.upnghub.core.database.SearchHit
import app.upnghub.core.database.ServiceStatusEntity
import app.upnghub.core.database.SynonymGroupEntity
import app.upnghub.core.database.TroubleshooterEntity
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
import app.upnghub.core.model.OptionTarget
import app.upnghub.core.model.ServiceState
import app.upnghub.core.model.ServiceStatus
import app.upnghub.core.model.SynonymGroup
import app.upnghub.core.model.Troubleshooter
import app.upnghub.core.model.TroubleshooterNode
import app.upnghub.core.model.TroubleshooterOption
import app.upnghub.core.network.ChecklistItemDto
import app.upnghub.core.network.ContentJson
import app.upnghub.core.network.ServiceStatusDto
import app.upnghub.core.network.SynonymGroupDto
import app.upnghub.core.network.TroubleshooterDto
import app.upnghub.core.network.TroubleshooterNodeDto
import kotlinx.serialization.builtins.ListSerializer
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
    escalation = escalation,
)

internal fun ServiceStatusDto.toEntity() = ServiceStatusEntity(
    id = id,
    name = name,
    campusScope = campusScope.joinToString(","),
    status = status,
    summary = summary,
    updatedAt = updatedAt,
    relatedGuideSlug = relatedGuideSlug,
    source = source,
    sortOrder = order,
)

private val nodesSerializer = ListSerializer(TroubleshooterNodeDto.serializer())

internal fun TroubleshooterDto.toEntity() = TroubleshooterEntity(
    id = id,
    title = title,
    summary = summary,
    serviceId = serviceId,
    topic = topic,
    startNodeId = startNodeId,
    nodesJson = ContentJson.default.encodeToString(nodesSerializer, nodes),
    sortOrder = order,
)

internal fun SynonymGroupDto.toEntity() = SynonymGroupEntity(id, terms.joinToString("\n"))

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
    escalation = escalation,
)

internal fun ServiceStatusEntity.toModel() = ServiceStatus(
    id = id,
    name = name,
    campusScope = campusScope.splitList().mapNotNull(Campus::fromId).toSet(),
    state = ServiceState.fromId(status),
    summary = summary,
    updatedAt = updatedAt?.toInstantOrNull(),
    relatedGuideSlug = relatedGuideSlug?.takeIf { it.isNotBlank() },
    source = source,
    order = sortOrder,
)

/** Null when the stored tree doesn't parse, so one bad tree never hides the others. */
internal fun TroubleshooterEntity.toModel(): Troubleshooter? {
    val nodes = runCatching { ContentJson.default.decodeFromString(nodesSerializer, nodesJson) }.getOrNull() ?: return null
    return Troubleshooter(
        id = id,
        title = title,
        summary = summary,
        serviceId = serviceId,
        topic = topic,
        startNodeId = startNodeId,
        nodes = nodes.map { node ->
            TroubleshooterNode(
                id = node.id,
                question = node.question,
                detail = node.detail,
                options = node.options.mapNotNull { option ->
                    val target: OptionTarget? = option.next?.let { OptionTarget.Next(it) }
                        ?: option.guideSlug?.let { OptionTarget.Guide(it) }
                        ?: option.escalate?.let { OptionTarget.Escalate(it.issueCategory) }
                    target?.let { TroubleshooterOption(option.label, it) }
                },
            )
        },
        order = sortOrder,
    )
}

internal fun SynonymGroupEntity.toModel() = SynonymGroup(id, terms.lines().filter { it.isNotBlank() })

/** Accepts "2026-12-13" (start of day, UTC) or a full ISO-8601 instant. */
private fun String.toInstantOrNull(): Instant? =
    runCatching { Instant.parse(this) }.getOrNull()
        ?: toDateOrNull()?.atStartOfDay(java.time.ZoneOffset.UTC)?.toInstant()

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
